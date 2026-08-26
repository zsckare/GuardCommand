package com.modules.schedule.week

import com.modules.schedule.settings.ScheduleWeekDay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

class OperationalWeekResolver {

    fun resolveWeekStart(
        localDateTime: LocalDateTime,
        weekStartDay: ScheduleWeekDay,
        weekStartTime: LocalTime,
    ): LocalDate {

        val targetDay =
            weekStartDay.toDayOfWeek()

        val currentDate =
            localDateTime.toLocalDate()

        val candidateDate =
            currentDate.with(
                TemporalAdjusters
                    .previousOrSame(
                        targetDay
                    )
            )

        val candidateStart =
            LocalDateTime.of(
                candidateDate,
                weekStartTime,
            )

        /*
         * Example:
         *
         * Week starts Monday at 06:00.
         *
         * Monday 05:30 still belongs
         * to the previous operational week.
         */
        return if (
            localDateTime.isBefore(
                candidateStart
            )
        ) {
            candidateDate.minusWeeks(
                1
            )
        } else {
            candidateDate
        }
    }

    private fun ScheduleWeekDay
            .toDayOfWeek():
            DayOfWeek =
        when (this) {
            ScheduleWeekDay.MONDAY ->
                DayOfWeek.MONDAY

            ScheduleWeekDay.TUESDAY ->
                DayOfWeek.TUESDAY

            ScheduleWeekDay.WEDNESDAY ->
                DayOfWeek.WEDNESDAY

            ScheduleWeekDay.THURSDAY ->
                DayOfWeek.THURSDAY

            ScheduleWeekDay.FRIDAY ->
                DayOfWeek.FRIDAY

            ScheduleWeekDay.SATURDAY ->
                DayOfWeek.SATURDAY

            ScheduleWeekDay.SUNDAY ->
                DayOfWeek.SUNDAY
        }
}