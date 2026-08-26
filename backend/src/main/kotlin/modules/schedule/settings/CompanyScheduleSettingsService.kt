package com.modules.schedule.settings

import com.modules.company.CompanyRepository
import java.time.LocalTime
import java.time.format.DateTimeParseException
import java.util.UUID

class CompanyScheduleSettingsService(
    private val repository:
    CompanyScheduleSettingsRepository,

    private val companyRepository:
    CompanyRepository,
) {

    suspend fun getSettings(
        companyId: UUID,
    ): CompanyScheduleSettingsResponse {

        ensureCompanyExists(
            companyId
        )

        val settings =
            repository
                .findByCompany(
                    companyId
                )
                ?: repository
                    .create(
                        companyId
                    )

        return settings.toResponse()
    }

    suspend fun updateSettings(
        companyId: UUID,
        request: UpdateCompanyScheduleSettingsRequest,
    ): CompanyScheduleSettingsResponse {

        ensureCompanyExists(
            companyId
        )

        val weekStartDay =
            parseWeekStartDay(
                request.weekStartDay
            )

        val weekStartTime =
            parseWeekStartTime(
                request.weekStartTime
            )

        /*
         * Make sure the settings row exists.
         *
         * Normally it will already exist because
         * Company provisioning creates it.
         */
        if (
            repository.findByCompany(
                companyId
            ) == null
        ) {
            repository.create(
                companyId
            )
        }

        val updated =
            repository.update(
                companyId =
                    companyId,

                weekStartDay =
                    weekStartDay,

                weekStartTime =
                    weekStartTime,

                payrollSplitDay =
                    request.payrollSplitDay,

                billingSplitDay =
                    request.billingSplitDay,
                useMilitaryTime =
                    request.useMilitaryTime,
            )
                ?: throw IllegalStateException(
                    "Unable to update company schedule settings."
                )

        return updated.toResponse()
    }

    private suspend fun ensureCompanyExists(
        companyId: UUID,
    ) {
        val company =
            companyRepository
                .findById(
                    companyId
                )

        requireNotNull(
            company
        ) {
            "Company not found."
        }
    }

    private fun parseWeekStartDay(
        value: String,
    ): ScheduleWeekDay =
        try {
            ScheduleWeekDay.valueOf(
                value
                    .trim()
                    .uppercase()
            )
        } catch (
            exception: IllegalArgumentException
        ) {
            throw IllegalArgumentException(
                "Invalid week start day. " +
                        "Expected MONDAY, TUESDAY, WEDNESDAY, " +
                        "THURSDAY, FRIDAY, SATURDAY, or SUNDAY."
            )
        }

    private fun parseWeekStartTime(
        value: String,
    ): LocalTime =
        try {
            LocalTime.parse(
                value.trim()
            )
        } catch (
            exception: DateTimeParseException
        ) {
            throw IllegalArgumentException(
                "Invalid week start time. " +
                        "Expected HH:mm or HH:mm:ss."
            )
        }

    private fun CompanyScheduleSettings
            .toResponse():
            CompanyScheduleSettingsResponse =
        CompanyScheduleSettingsResponse(
            id =
                id.toString(),

            companyId =
                companyId.toString(),

            weekStartDay =
                weekStartDay.name,

            weekStartTime =
                weekStartTime.toString(),

            payrollSplitDay =
                payrollSplitDay,

            billingSplitDay =
                billingSplitDay,
            useMilitaryTime =
                useMilitaryTime,
        )
}