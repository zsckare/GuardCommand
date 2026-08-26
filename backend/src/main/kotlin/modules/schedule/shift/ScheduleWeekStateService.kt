package com.modules.schedule.week

import com.modules.schedule.settings.CompanyScheduleSettingsRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class ScheduleWeekStateService(
    private val repository:
    ScheduleWeekStateRepository,

    private val scheduleSettingsRepository:
    CompanyScheduleSettingsRepository,

    private val weekResolver:
    OperationalWeekResolver,
) {

    suspend fun resolveWeekStart(
        companyId: UUID,
        localDateTime: LocalDateTime,
    ): LocalDate {

        val settings =
            scheduleSettingsRepository
                .findByCompany(
                    companyId
                )
                ?: error(
                    "Schedule settings are missing for company $companyId"
                )

        return weekResolver
            .resolveWeekStart(
                localDateTime =
                    localDateTime,

                weekStartDay =
                    settings.weekStartDay,

                weekStartTime =
                    settings.weekStartTime,
            )
    }

    suspend fun isPublished(
        companyId: UUID,
        branchId: UUID,
        localDateTime: LocalDateTime,
    ): Boolean {

        val weekStart =
            resolveWeekStart(
                companyId =
                    companyId,

                localDateTime =
                    localDateTime,
            )

        return repository
            .isPublished(
                companyId =
                    companyId,

                branchId =
                    branchId,

                weekStart =
                    weekStart,
            )
    }
}