package com.modules.payroll.holiday

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID

class HolidayService(
    private val repository: HolidayRepository,
) {

    suspend fun create(
        companyId: UUID,
        request: CreateHolidayRequest,
    ): Holiday {

        val name =
            request.name.trim()

        if (name.isBlank()) {
            throw ValidationException(
                message =
                    "Holiday name is required.",
            )
        }

        if (name.length > 150) {
            throw ValidationException(
                message =
                    "Holiday name is too long.",
            )
        }

        val date =
            parseDate(
                request.date
            )

        val currentYear =
            LocalDate.now().year

        if (date.year != currentYear) {
            throw ValidationException(
                message =
                    "Holiday date must be within the current year.",
                details = mapOf(
                    "date" to
                            "invalid_year"
                ),
            )
        }

        if (
            repository.existsByCompanyDateName(
                companyId = companyId,
                date = date,
                name = name,
            )
        ) {
            throw ConflictException(
                code =
                    "HOLIDAY_ALREADY_EXISTS",
                message =
                    "This holiday already exists for the selected date.",
            )
        }

        return repository.create(
            companyId = companyId,
            name = name,
            date = date,
            year = currentYear,
        )
    }

    suspend fun findAllByYear(
        companyId: UUID,
        year: Int,
    ): List<Holiday> {
        validateYear(year)

        return repository
            .findAllByCompanyAndYear(
                companyId = companyId,
                year = year,
            )
    }

    suspend fun findYears(
        companyId: UUID,
    ): List<Int> =
        repository
            .findYearsByCompany(
                companyId
            )

    suspend fun findById(
        companyId: UUID,
        id: UUID,
    ): Holiday =
        repository
            .findByIdAndCompany(
                id = id,
                companyId = companyId,
            )
            ?: throw NotFoundException(
                code =
                    "HOLIDAY_NOT_FOUND",
                message =
                    "The requested holiday does not exist.",
            )

    suspend fun update(
        companyId: UUID,
        id: UUID,
        request: UpdateHolidayRequest,
    ): Holiday {

        val current =
            repository
                .findByIdAndCompany(
                    id = id,
                    companyId = companyId,
                )
                ?: throw NotFoundException(
                    code =
                        "HOLIDAY_NOT_FOUND",
                    message =
                        "The requested holiday does not exist.",
                )

        if (
            request.name == null &&
            request.date == null &&
            request.active == null
        ) {
            throw ValidationException(
                message =
                    "At least one field must be provided.",
            )
        }

        val name =
            request.name
                ?.trim()
                ?.also {
                    if (it.isBlank()) {
                        throw ValidationException(
                            message =
                                "Holiday name cannot be blank.",
                        )
                    }

                    if (it.length > 150) {
                        throw ValidationException(
                            message =
                                "Holiday name is too long.",
                        )
                    }
                }

        val date =
            request.date
                ?.let {
                    parseDate(it)
                }

        val year =
            date?.year

        if (
            date != null &&
            repository.existsByCompanyDateName(
                companyId = companyId,
                date = date,
                name =
                    name ?: current.name,
            )
        ) {
            if (
                date != current.date ||
                (name != null &&
                        name != current.name)
            ) {
                throw ConflictException(
                    code =
                        "HOLIDAY_ALREADY_EXISTS",
                    message =
                        "This holiday already exists for the selected date.",
                )
            }
        }

        return repository.update(
            id = id,
            companyId = companyId,
            name = name,
            date = date,
            year = year,
            active = request.active,
        )
            ?: throw NotFoundException(
                code =
                    "HOLIDAY_NOT_FOUND",
                message =
                    "The requested holiday does not exist.",
            )
    }

    private fun parseDate(
        value: String,
    ): LocalDate =
        try {
            LocalDate.parse(
                value.trim()
            )
        } catch (
            _: DateTimeParseException
        ) {
            throw ValidationException(
                message =
                    "Holiday date must use YYYY-MM-DD format.",
                details = mapOf(
                    "date" to
                            "invalid_format"
                ),
            )
        }

    private fun validateYear(
        year: Int,
    ) {
        if (
            year < 1900 ||
            year > 9999
        ) {
            throw ValidationException(
                message =
                    "Invalid holiday year.",
                details = mapOf(
                    "year" to
                            "invalid_value"
                ),
            )
        }
    }
}