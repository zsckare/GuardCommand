package com.modules.schedule.shift.hours_calculation.timeline

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationInterval
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationTimeline
import java.time.Instant

/**
 * Splits effective intervals only at UTC boundaries supplied by PostgreSQL.
 *
 * Divide intervalos efectivos únicamente en fronteras UTC proporcionadas
 * por PostgreSQL.
 */
class ShiftHoursCalculationSliceProvider {

    fun resolve(
        shift: ShiftHoursCalculationInput,
        timeline: ShiftHoursCalculationTimeline,
        intervals: List<ShiftHoursAccumulationInterval>,
    ): List<ShiftHoursCalculationSlice> {
        if (intervals.isEmpty()) return emptyList()

        val metadata = metadata(shift, timeline)
        val splitDayBoundaries =
            if (metadata.splitDay) metadata.dayBoundaries else emptyList()

        val allBoundaries =
            (splitDayBoundaries + metadata.weekBoundaries)
                .distinct()
                .sorted()

        val pieces = intervals.flatMap { interval -> split(interval, allBoundaries) }

        val grouped = linkedMapOf<SliceKey, MutableList<ShiftHoursAccumulationInterval>>()
        pieces.forEach { interval ->
            val dayStart =
                if (metadata.splitDay) {
                    latestStart(metadata.dayStart, metadata.dayBoundaries, interval.startUtc)
                } else {
                    metadata.dayStart
                }

            val weekStart =
                latestStart(
                    shift.operationalWeek.rangeStartUtc,
                    metadata.weekBoundaries,
                    interval.startUtc,
                )

            grouped.getOrPut(SliceKey(dayStart, weekStart)) { mutableListOf() } += interval
        }

        return grouped.map { (key, value) ->
            ShiftHoursCalculationSlice(
                calculationDayStartUtc = key.dayStartUtc,
                operationalWeekStartUtc = key.weekStartUtc,
                intervals = value,
            )
        }
    }

    private fun metadata(
        shift: ShiftHoursCalculationInput,
        timeline: ShiftHoursCalculationTimeline,
    ): TimelineMetadata =
        when (timeline) {
            ShiftHoursCalculationTimeline.SCHEDULED ->
                TimelineMetadata(
                    dayStart = shift.scheduledDayStartUtc,
                    dayBoundaries = shift.scheduledDayBoundariesUtc,
                    weekBoundaries = shift.scheduledWeekBoundariesUtc,
                    splitDay = true,
                )

            ShiftHoursCalculationTimeline.PAYROLL ->
                if (
                    shift.payrollClockInUtc != null &&
                    shift.payrollClockOutUtc != null
                ) {
                    TimelineMetadata(
                        dayStart = requireNotNull(shift.payrollDayStartUtc) {
                            "Payroll day start is required when Payroll clocks exist."
                        },
                        dayBoundaries = shift.payrollDayBoundariesUtc,
                        weekBoundaries = shift.payrollWeekBoundariesUtc,
                        splitDay = shift.payrollSplitDay,
                    )
                } else {
                    projectedMetadata(
                        shift = shift,
                        splitDay = shift.payrollSplitDay,
                    )
                }

            ShiftHoursCalculationTimeline.BILLING ->
                if (
                    shift.billingClockInUtc != null &&
                    shift.billingClockOutUtc != null
                ) {
                    TimelineMetadata(
                        dayStart = requireNotNull(shift.billingDayStartUtc) {
                            "Billing day start is required when Billing clocks exist."
                        },
                        dayBoundaries = shift.billingDayBoundariesUtc,
                        weekBoundaries = shift.billingWeekBoundariesUtc,
                        splitDay = shift.billingSplitDay,
                    )
                } else {
                    projectedMetadata(
                        shift = shift,
                        splitDay = shift.billingSplitDay,
                    )
                }
        }

    /**
     * Projected Payroll/Billing uses Scheduled UTC boundaries already resolved
     * by PostgreSQL. Kotlin does not reconstruct local-midnight or week starts.
     *
     * Payroll/Billing proyectado usa fronteras UTC Scheduled ya resueltas por
     * PostgreSQL. Kotlin no reconstruye medianoches locales ni inicios de semana.
     */
    private fun projectedMetadata(
        shift: ShiftHoursCalculationInput,
        splitDay: Boolean,
    ): TimelineMetadata =
        TimelineMetadata(
            dayStart = shift.scheduledDayStartUtc,
            dayBoundaries = shift.scheduledDayBoundariesUtc,
            weekBoundaries = shift.scheduledWeekBoundariesUtc,
            splitDay = splitDay,
        )

    private fun split(
        interval: ShiftHoursAccumulationInterval,
        boundaries: List<Instant>,
    ): List<ShiftHoursAccumulationInterval> {
        val inside = boundaries.filter { it > interval.startUtc && it < interval.endUtc }
        if (inside.isEmpty()) return listOf(interval)

        val points = listOf(interval.startUtc) + inside + interval.endUtc
        return points.zipWithNext { start, end ->
            interval.copy(startUtc = start, endUtc = end)
        }
    }

    private fun latestStart(
        initial: Instant,
        boundaries: List<Instant>,
        cursor: Instant,
    ): Instant =
        boundaries
            .asSequence()
            .filter { it <= cursor }
            .maxOrNull()
            ?: initial

    private data class TimelineMetadata(
        val dayStart: Instant,
        val dayBoundaries: List<Instant>,
        val weekBoundaries: List<Instant>,
        val splitDay: Boolean,
    )

    private data class SliceKey(
        val dayStartUtc: Instant,
        val weekStartUtc: Instant,
    )
}
