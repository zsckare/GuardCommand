package com.modules.schedule.shift.hours_calculation

import com.modules.schedule.shift.hours_calculation.accumulator.ShiftHoursWorkedProjectedAccumulator
import com.modules.schedule.shift.hours_calculation.daily.DailyOvertimeClassifier
import com.modules.schedule.shift.hours_calculation.holiday.ShiftHoursHolidayClassifier
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationInterval
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationSnapshot
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationContext
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationTimeline
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursDailyAccumulationSnapshot
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursSegment
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursWeeklyAccumulationSnapshot
import com.modules.schedule.shift.hours_calculation.seventhday.SeventhDayAccumulator
import com.modules.schedule.shift.hours_calculation.seventhday.SeventhDayContext
import com.modules.schedule.shift.hours_calculation.seventhday.SeventhDayHoursClassifier
import com.modules.schedule.shift.hours_calculation.timeline.ShiftHoursCalculationSliceProvider
import com.modules.schedule.shift.hours_calculation.timeline.ShiftHoursTimelineIntervalProvider
import com.modules.schedule.shift.hours_calculation.weekly.WeeklyOvertimeClassifier
import java.time.Instant
import java.util.UUID

/**
 * Stateless orchestration engine for Scheduled, Payroll and Billing hours.
 *
 * Motor de orquestación sin estado para horas Scheduled, Payroll y Billing.
 *
 * PostgreSQL owns timezone-sensitive boundaries. Kotlin only consumes UTC
 * Instants and processes effective intervals in strict chronological order.
 *
 * PostgreSQL es dueño de las fronteras sensibles al timezone. Kotlin solamente
 * consume Instants UTC y procesa intervalos efectivos en orden cronológico.
 */
class ShiftHoursCalculationEngine(
    private val dailyOvertimeClassifier: DailyOvertimeClassifier = DailyOvertimeClassifier(),
    private val weeklyOvertimeClassifier: WeeklyOvertimeClassifier = WeeklyOvertimeClassifier(),
    private val seventhDayHoursClassifier: SeventhDayHoursClassifier = SeventhDayHoursClassifier(),
    private val holidayClassifier: ShiftHoursHolidayClassifier = ShiftHoursHolidayClassifier(),
    private val intervalProvider: ShiftHoursTimelineIntervalProvider = ShiftHoursTimelineIntervalProvider(),
    private val sliceProvider: ShiftHoursCalculationSliceProvider = ShiftHoursCalculationSliceProvider(),
) {

    fun calculate(
        shift: ShiftHoursCalculationInput,
        context: ShiftHoursCalculationContext,
    ): ShiftHoursCalculationResult =
        calculate(listOf(shift), context).single()

    fun calculate(
        shifts: List<ShiftHoursCalculationInput>,
        context: ShiftHoursCalculationContext,
    ): List<ShiftHoursCalculationResult> {
        if (shifts.isEmpty()) return emptyList()

        val timeline = context.timeline
        val prepared = shifts
            .map { shift -> prepareShift(shift, timeline) }
            .sortedWith(
                compareBy<PreparedShift>(
                    { it.timelineStart ?: Instant.MAX },
                    { it.shift.shiftId.toString() },
                )
            )

        val builders = prepared.associate { it.shift.shiftId to ResultBuilder(it.shift) }

        val dailyAccumulators = mutableMapOf<DailyAccumulatorKey, ShiftHoursWorkedProjectedAccumulator>()
        val weeklyAccumulators = mutableMapOf<WeeklyAccumulatorKey, ShiftHoursWorkedProjectedAccumulator>()
        val seventhAccumulators = mutableMapOf<WeeklyAccumulatorKey, SeventhDayAccumulator>()

        /*
         * Flatten to effective interval pieces before sorting. This prevents a
         * long cross-midnight Shift from consuming tomorrow's hours before a
         * different Shift that starts earlier tomorrow.
         *
         * Aplanamos a piezas de intervalo efectivo antes de ordenar. Esto evita
         * que un Shift largo cross-midnight consuma horas de mañana antes que
         * otro Shift que comienza más temprano mañana.
         */
        val workItems = prepared
            .flatMap { preparedShift ->
                preparedShift.slices.flatMap { slice ->
                    slice.intervals.map { interval ->
                        WorkItem(
                            shift = preparedShift.shift,
                            calculationDayStartUtc = slice.calculationDayStartUtc,
                            operationalWeekStartUtc = slice.operationalWeekStartUtc,
                            interval = interval,
                        )
                    }
                }
            }
            .sortedWith(
                compareBy<WorkItem>(
                    { it.interval.startUtc },
                    { it.interval.endUtc },
                    { it.shift.shiftId.toString() },
                )
            )

        workItems.forEach { item ->
            val builder = builders.getValue(item.shift.shiftId)
            val employeeId = item.shift.employeeId

            if (employeeId == null) {
                processUnassignedItem(
                    item = item,
                    builder = builder,
                )
                return@forEach
            }

            val dailyKey = DailyAccumulatorKey(
                employeeId = employeeId,
                timeline = timeline,
                calculationDayStartUtc = item.calculationDayStartUtc,
            )
            val weeklyKey = WeeklyAccumulatorKey(
                employeeId = employeeId,
                timeline = timeline,
                operationalWeekStartUtc = item.operationalWeekStartUtc,
            )

            val dailyAccumulator = dailyAccumulators.getOrPut(dailyKey) {
                ShiftHoursWorkedProjectedAccumulator()
            }
            val weeklyAccumulator = weeklyAccumulators.getOrPut(weeklyKey) {
                ShiftHoursWorkedProjectedAccumulator()
            }
            val seventhAccumulator = seventhAccumulators.getOrPut(weeklyKey) {
                SeventhDayAccumulator()
            }

            val dailyBefore = dailyAccumulator.snapshot()
            val weeklyBefore = weeklyAccumulator.snapshot()

            builder.captureDailyBefore(item.calculationDayStartUtc, dailyBefore)
            builder.captureWeeklyBefore(item.operationalWeekStartUtc, weeklyBefore)

            val dailyResult = dailyOvertimeClassifier.classify(
                shift = item.shift,
                intervals = listOf(item.interval),
                accumulatedSecondsBeforeShift = dailyAccumulator.accumulatedSeconds,
            )

            val weeklyResult = weeklyOvertimeClassifier.classify(
                shift = item.shift,
                dailyResult = dailyResult,
                accumulatedSecondsBeforeShift = weeklyAccumulator.accumulatedSeconds,
            )

            val seventhContext = SeventhDayContext(
                accumulatedDayCountBefore = seventhAccumulator.accumulatedDayCount,
                isSeventhDay = seventhAccumulator.isSeventhDay(item.calculationDayStartUtc),
            )

            val seventhResult = seventhDayHoursClassifier.classify(
                shift = item.shift,
                inputResult = weeklyResult,
                context = seventhContext,
                accumulatedSecondsBeforeShift = dailyAccumulator.accumulatedSeconds,
            )

            val holidayResult = holidayClassifier.classify(
                shift = item.shift,
                inputResult = seventhResult,
            )

            builder.segments += holidayResult.segments

            addEligibleInterval(dailyAccumulator, item.interval)
            addEligibleInterval(weeklyAccumulator, item.interval)

            if (item.interval.overtimeEligible) {
                seventhAccumulator.add(item.calculationDayStartUtc)
            }

            builder.captureDailyAfter(item.calculationDayStartUtc, dailyAccumulator.snapshot())
            builder.captureWeeklyAfter(item.operationalWeekStartUtc, weeklyAccumulator.snapshot())
        }

        return prepared.map { preparedShift ->
            builders.getValue(preparedShift.shift.shiftId).build()
        }
    }

    private fun prepareShift(
        shift: ShiftHoursCalculationInput,
        timeline: ShiftHoursCalculationTimeline,
    ): PreparedShift {
        val intervals = intervalProvider.resolve(shift, timeline)
        val slices = if (intervals.isEmpty()) {
            emptyList()
        } else {
            sliceProvider.resolve(
                shift = shift,
                timeline = timeline,
                intervals = intervals,
            )
        }

        return PreparedShift(
            shift = shift,
            timelineStart = timelineStart(shift, timeline),
            slices = slices,
        )
    }

    /**
     * Unassigned Shifts do not participate in Employee Weekly/Seventh-Day
     * accumulation. Daily classification is isolated per interval piece and
     * Holiday can still overlay included time.
     *
     * Los Shifts sin Employee no participan en acumulación Weekly/Seventh-Day.
     * Daily se clasifica aisladamente por pieza y Holiday puede aplicar.
     */
    private fun processUnassignedItem(
        item: WorkItem,
        builder: ResultBuilder,
    ) {
        val dailyResult = dailyOvertimeClassifier.classify(
            shift = item.shift,
            intervals = listOf(item.interval),
            accumulatedSecondsBeforeShift = 0L,
        )
        val holidayResult = holidayClassifier.classify(
            shift = item.shift,
            inputResult = dailyResult,
        )
        builder.segments += holidayResult.segments
    }

    private fun addEligibleInterval(
        accumulator: ShiftHoursWorkedProjectedAccumulator,
        interval: ShiftHoursAccumulationInterval,
    ) {
        if (!interval.overtimeEligible) return
        accumulator.add(
            basis = interval.basis,
            seconds = interval.durationSeconds,
        )
    }

    private fun timelineStart(
        shift: ShiftHoursCalculationInput,
        timeline: ShiftHoursCalculationTimeline,
    ): Instant? =
        when (timeline) {
            ShiftHoursCalculationTimeline.SCHEDULED -> shift.scheduledStartUtc
            ShiftHoursCalculationTimeline.PAYROLL -> shift.payrollClockInUtc
            ShiftHoursCalculationTimeline.BILLING -> shift.billingClockInUtc
        }

    private data class PreparedShift(
        val shift: ShiftHoursCalculationInput,
        val timelineStart: Instant?,
        val slices: List<com.modules.schedule.shift.hours_calculation.timeline.ShiftHoursCalculationSlice>,
    )

    private data class WorkItem(
        val shift: ShiftHoursCalculationInput,
        val calculationDayStartUtc: Instant,
        val operationalWeekStartUtc: Instant,
        val interval: ShiftHoursAccumulationInterval,
    )

    private data class DailyAccumulatorKey(
        val employeeId: UUID,
        val timeline: ShiftHoursCalculationTimeline,
        val calculationDayStartUtc: Instant,
    )

    private data class WeeklyAccumulatorKey(
        val employeeId: UUID,
        val timeline: ShiftHoursCalculationTimeline,
        val operationalWeekStartUtc: Instant,
    )

    private class ResultBuilder(
        private val shift: ShiftHoursCalculationInput,
    ) {
        val segments = mutableListOf<ShiftHoursSegment>()
        private val daily = linkedMapOf<Instant, MutableSnapshot>()
        private val weekly = linkedMapOf<Instant, MutableSnapshot>()

        fun captureDailyBefore(day: Instant, snapshot: ShiftHoursAccumulationSnapshot) {
            daily.getOrPut(day) { MutableSnapshot(snapshot, snapshot) }
        }

        fun captureDailyAfter(day: Instant, snapshot: ShiftHoursAccumulationSnapshot) {
            daily.getValue(day).after = snapshot
        }

        fun captureWeeklyBefore(week: Instant, snapshot: ShiftHoursAccumulationSnapshot) {
            weekly.getOrPut(week) { MutableSnapshot(snapshot, snapshot) }
        }

        fun captureWeeklyAfter(week: Instant, snapshot: ShiftHoursAccumulationSnapshot) {
            weekly.getValue(week).after = snapshot
        }

        fun build(): ShiftHoursCalculationResult {
            val dailySnapshots = daily.map { (day, state) ->
                ShiftHoursDailyAccumulationSnapshot(
                    calculationDayStartUtc = day,
                    before = state.before,
                    after = state.after,
                )
            }
            val weeklySnapshots = weekly.map { (week, state) ->
                ShiftHoursWeeklyAccumulationSnapshot(
                    operationalWeekStartUtc = week,
                    before = state.before,
                    after = state.after,
                )
            }

            return ShiftHoursCalculationResult(
                shiftId = shift.shiftId,
                segments = mergeAdjacent(segments.sortedBy { it.start }),
                dailyAccumulations = dailySnapshots,
                weeklyAccumulations = weeklySnapshots,
                dailyAccumulationBefore =
                    if (dailySnapshots.size == 1) dailySnapshots.single().before
                    else ShiftHoursAccumulationSnapshot.EMPTY,
                dailyAccumulationAfter =
                    if (dailySnapshots.size == 1) dailySnapshots.single().after
                    else ShiftHoursAccumulationSnapshot.EMPTY,
                weeklyAccumulationBefore =
                    if (weeklySnapshots.size == 1) weeklySnapshots.single().before
                    else ShiftHoursAccumulationSnapshot.EMPTY,
                weeklyAccumulationAfter =
                    if (weeklySnapshots.size == 1) weeklySnapshots.single().after
                    else ShiftHoursAccumulationSnapshot.EMPTY,
            )
        }

        private fun mergeAdjacent(input: List<ShiftHoursSegment>): List<ShiftHoursSegment> {
            if (input.isEmpty()) return input
            val output = mutableListOf<ShiftHoursSegment>()
            input.forEach { current ->
                val previous = output.lastOrNull()
                if (
                    previous != null && previous.end == current.start &&
                    previous.type == current.type &&
                    previous.classifications == current.classifications &&
                    previous.basis == current.basis &&
                    previous.overtimeEligible == current.overtimeEligible
                ) {
                    output[output.lastIndex] = previous.copy(end = current.end)
                } else output += current
            }
            return output
        }
    }

    private data class MutableSnapshot(
        val before: ShiftHoursAccumulationSnapshot,
        var after: ShiftHoursAccumulationSnapshot,
    )
}
