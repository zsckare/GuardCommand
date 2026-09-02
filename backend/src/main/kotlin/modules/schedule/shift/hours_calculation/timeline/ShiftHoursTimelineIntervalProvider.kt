package com.modules.schedule.shift.hours_calculation.timeline

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationBasis
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationInterval
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursBreakInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationTimeline
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursType
import java.time.Instant

/**
 * Resolves the effective included intervals for one explicit timeline.
 *
 * Resuelve los intervalos efectivos incluidos para un timeline explícito.
 *
 * No timezone math is performed here. All geometry is already UTC.
 *
 * Aquí no se realiza matemática de timezone. Toda la geometría ya es UTC.
 */
class ShiftHoursTimelineIntervalProvider {

    fun resolve(
        shift: ShiftHoursCalculationInput,
        timeline: ShiftHoursCalculationTimeline,
    ): List<ShiftHoursAccumulationInterval> =
        when (timeline) {
            ShiftHoursCalculationTimeline.SCHEDULED ->
                resolveScheduled(shift)

            ShiftHoursCalculationTimeline.PAYROLL ->
                resolvePayroll(shift)

            ShiftHoursCalculationTimeline.BILLING ->
                resolveBilling(shift)
        }

    /**
     * Payroll remains an explicit timeline even while it is projected.
     * Scheduled geometry is only the source of the projection until both
     * Payroll clocks exist.
     *
     * Payroll sigue siendo un timeline explícito aun cuando está proyectado.
     * La geometría Scheduled solamente es la fuente de la proyección hasta
     * que existan ambos clocks de Payroll.
     */
    private fun resolvePayroll(
        shift: ShiftHoursCalculationInput,
    ): List<ShiftHoursAccumulationInterval> =
        if (
            shift.payrollClockInUtc != null &&
            shift.payrollClockOutUtc != null
        ) {
            resolveActualTimeline(
                shift = shift,
                timelineStart = shift.payrollClockInUtc,
                timelineEnd = shift.payrollClockOutUtc,
                treatment = { it.payrollTreatment },
            )
        } else {
            resolveProjectedTimeline(shift)
        }

    /**
     * Billing remains an explicit timeline even while it is projected.
     * Scheduled geometry is only the source of the projection until both
     * Billing clocks exist.
     *
     * Billing sigue siendo un timeline explícito aun cuando está proyectado.
     * La geometría Scheduled solamente es la fuente de la proyección hasta
     * que existan ambos clocks de Billing.
     */
    private fun resolveBilling(
        shift: ShiftHoursCalculationInput,
    ): List<ShiftHoursAccumulationInterval> =
        if (
            shift.billingClockInUtc != null &&
            shift.billingClockOutUtc != null
        ) {
            resolveActualTimeline(
                shift = shift,
                timelineStart = shift.billingClockInUtc,
                timelineEnd = shift.billingClockOutUtc,
                treatment = { it.billingTreatment },
            )
        } else {
            resolveProjectedTimeline(shift)
        }

    /**
     * Creates projected work from PostgreSQL-resolved Scheduled geometry.
     * Scheduled Break geometry remains excluded from projected work.
     *
     * Crea trabajo proyectado usando geometría Scheduled ya resuelta por
     * PostgreSQL. La geometría Scheduled de Breaks permanece excluida.
     */
    private fun resolveProjectedTimeline(
        shift: ShiftHoursCalculationInput,
    ): List<ShiftHoursAccumulationInterval> =
        resolveScheduled(shift)

    private fun resolveScheduled(
        shift: ShiftHoursCalculationInput,
    ): List<ShiftHoursAccumulationInterval> {
        val breakRanges =
            shift.breaks
                .mapNotNull { breakInput ->
                    val start = breakInput.scheduledStartUtc
                    val end = breakInput.scheduledEndUtc
                    if (start == null || end == null) null
                    else clip(start, end, shift.scheduledStartUtc, shift.scheduledEndUtc)
                }
                .sortedBy { it.first }

        validateNoOverlap(breakRanges)

        return subtractRanges(
            start = shift.scheduledStartUtc,
            end = shift.scheduledEndUtc,
            excluded = breakRanges,
        ).map { (start, end) ->
            ShiftHoursAccumulationInterval(
                startUtc = start,
                endUtc = end,
                basis = ShiftHoursAccumulationBasis.PROJECTED,
                overtimeEligible = true,
                baseType = ShiftHoursType.REGULAR,
            )
        }
    }

    private fun resolveActualTimeline(
        shift: ShiftHoursCalculationInput,
        timelineStart: Instant?,
        timelineEnd: Instant?,
        treatment: (ShiftHoursBreakInput) -> String?,
    ): List<ShiftHoursAccumulationInterval> {
        if (timelineStart == null || timelineEnd == null) {
            return emptyList()
        }

        val actualStart = requireNotNull(timelineStart)
        val actualEnd = requireNotNull(timelineEnd)
        require(actualEnd > actualStart)

        val breaks =
            shift.breaks
                .mapNotNull { breakInput ->
                    val range = resolveBreakRange(breakInput)
                        ?: return@mapNotNull null
                    val clipped = clip(range.first, range.second, actualStart, actualEnd)
                        ?: return@mapNotNull null
                    ResolvedBreakTreatment(
                        start = clipped.first,
                        end = clipped.second,
                        treatment = normalizeTreatment(treatment(breakInput)),
                    )
                }
                .sortedBy { it.start }

        validateNoOverlap(breaks.map { it.start to it.end })

        val output = mutableListOf<ShiftHoursAccumulationInterval>()
        var cursor = actualStart

        breaks.forEach { currentBreak ->
            if (cursor < currentBreak.start) {
                output += workInterval(cursor, currentBreak.start)
            }

            when (currentBreak.treatment) {
                BreakTreatment.NONE -> Unit

                BreakTreatment.BASE ->
                    output += ShiftHoursAccumulationInterval(
                        startUtc = currentBreak.start,
                        endUtc = currentBreak.end,
                        basis = ShiftHoursAccumulationBasis.WORKED,
                        overtimeEligible = false,
                        baseType = ShiftHoursType.BASE,
                    )

                BreakTreatment.WORK ->
                    output += workInterval(currentBreak.start, currentBreak.end)
            }

            cursor = maxOf(cursor, currentBreak.end)
        }

        if (cursor < actualEnd) {
            output += workInterval(cursor, actualEnd)
        }

        return output
    }

    private fun workInterval(start: Instant, end: Instant) =
        ShiftHoursAccumulationInterval(
            startUtc = start,
            endUtc = end,
            basis = ShiftHoursAccumulationBasis.WORKED,
            overtimeEligible = true,
            baseType = ShiftHoursType.REGULAR,
        )

    /**
     * Actual Break clocks take precedence. Otherwise use Scheduled UTC geometry.
     *
     * Los clocks reales del Break tienen precedencia. En caso contrario se usa
     * la geometría Scheduled UTC.
     */
    private fun resolveBreakRange(
        breakInput: ShiftHoursBreakInput,
    ): Pair<Instant, Instant>? {
        val actualStart = breakInput.employeeClockInUtc
        val actualEnd = breakInput.employeeClockOutUtc
        if (actualStart != null && actualEnd != null && actualEnd > actualStart) {
            return actualStart to actualEnd
        }

        if (actualStart != null && breakInput.durationMinutes != null && breakInput.durationMinutes > 0) {
            return actualStart to actualStart.plusSeconds(
                breakInput.durationMinutes.toLong() * 60L
            )
        }

        val scheduledStart = breakInput.scheduledStartUtc
        val scheduledEnd = breakInput.scheduledEndUtc
        if (scheduledStart != null && scheduledEnd != null && scheduledEnd > scheduledStart) {
            return scheduledStart to scheduledEnd
        }

        return null
    }

    private fun subtractRanges(
        start: Instant,
        end: Instant,
        excluded: List<Pair<Instant, Instant>>,
    ): List<Pair<Instant, Instant>> {
        val output = mutableListOf<Pair<Instant, Instant>>()
        var cursor = start
        excluded.forEach { range ->
            if (cursor < range.first) output += cursor to range.first
            cursor = maxOf(cursor, range.second)
        }
        if (cursor < end) output += cursor to end
        return output
    }

    private fun clip(
        start: Instant,
        end: Instant,
        containerStart: Instant,
        containerEnd: Instant,
    ): Pair<Instant, Instant>? {
        val clippedStart = maxOf(start, containerStart)
        val clippedEnd = minOf(end, containerEnd)
        return if (clippedEnd > clippedStart) clippedStart to clippedEnd else null
    }

    private fun validateNoOverlap(ranges: List<Pair<Instant, Instant>>) {
        for (index in 1 until ranges.size) {
            require(ranges[index].first >= ranges[index - 1].second) {
                "Shift Hours Break intervals cannot overlap."
            }
        }
    }

    private fun normalizeTreatment(raw: String?): BreakTreatment =
        when (raw?.trim()?.uppercase()) {
            null, "", "NONE" -> BreakTreatment.NONE
            "BASE" -> BreakTreatment.BASE
            "WORK" -> BreakTreatment.WORK
            else -> error("Unsupported Shift Hours Break treatment '$raw'.")
        }

    private enum class BreakTreatment {
        NONE,
        BASE,
        WORK,
    }

    private data class ResolvedBreakTreatment(
        val start: Instant,
        val end: Instant,
        val treatment: BreakTreatment,
    )
}
