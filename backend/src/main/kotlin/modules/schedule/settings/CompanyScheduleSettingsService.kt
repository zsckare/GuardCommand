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
         * Validate attendance grace periods before
         * attempting to persist the settings.
         *
         * Clock In:
         * 0 means no grace period.
         * Maximum allowed value is 120 minutes.
         *
         * Clock Out:
         * 0 means no grace period.
         * Maximum allowed value is 240 minutes.
         */
        validateClockInGraceMinutes(
            request.clockInGraceMinutes
        )

        validateClockOutGraceMinutes(
            request.clockOutGraceMinutes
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

                clockInGraceMinutes =
                    request.clockInGraceMinutes,

                clockOutGraceMinutes =
                    request.clockOutGraceMinutes,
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

    /*
     * Validates the allowed Clock In grace period.
     *
     * Keeping this validation in the service prevents
     * invalid values from reaching the database and
     * gives API callers a meaningful error message.
     */
    private fun validateClockInGraceMinutes(
        value: Int,
    ) {
        require(
            value in 0..120
        ) {
            "Clock In grace period must be between 0 and 120 minutes."
        }
    }

    /*
     * Validates the allowed Clock Out grace period.
     *
     * Clock Out allows a larger range because legitimate
     * overtime after the scheduled end can be more common.
     */
    private fun validateClockOutGraceMinutes(
        value: Int,
    ) {
        require(
            value in 0..240
        ) {
            "Clock Out grace period must be between 0 and 240 minutes."
        }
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

            clockInGraceMinutes =
                clockInGraceMinutes,

            clockOutGraceMinutes =
                clockOutGraceMinutes,
        )
}