package com.modules.schedule.breaktype

import com.common.ValidationException
import java.util.UUID

class BreakTypeService(
    private val repository:
    BreakTypeRepository,
) {

    suspend fun findAll(
        companyId: UUID,
    ): List<BreakType> =
        repository.findAll(
            companyId
        )

    suspend fun findById(
        companyId: UUID,
        id: UUID,
    ): BreakType =
        repository.findById(
            companyId =
                companyId,

            id =
                id,
        )
            ?: throw ValidationException(
                message =
                    "Break type not found.",

                details =
                    mapOf(
                        "breakTypeId" to
                                "not_found"
                    ),
            )

    suspend fun create(
        companyId: UUID,
        request:
        CreateBreakTypeRequest,
    ): BreakType {

        val code =
            normalizeCode(
                request.code
            )

        val name =
            normalizeName(
                request.name
            )

        val payrollTreatment =
            parseTreatment(
                request.payrollTreatment,
                "payrollTreatment",
            )

        val billingTreatment =
            parseTreatment(
                request.billingTreatment,
                "billingTreatment",
            )

        validateDuration(
            request.defaultDurationMinutes
        )

        val existing =
            repository.findByCode(
                companyId =
                    companyId,

                code =
                    code,
            )

        if (existing != null) {
            throw ValidationException(
                message =
                    "A break type with this code already exists.",

                details =
                    mapOf(
                        "code" to
                                "already_exists"
                    ),
            )
        }

        return repository.create(
            companyId =
                companyId,

            code =
                code,

            name =
                name,

            payrollTreatment =
                payrollTreatment,

            billingTreatment =
                billingTreatment,

            defaultDurationMinutes =
                request.defaultDurationMinutes,
        )
    }

    suspend fun update(
        companyId: UUID,
        id: UUID,
        request:
        UpdateBreakTypeRequest,
    ): BreakType {

        /*
         * Verify ownership and existence.
         */
        findById(
            companyId =
                companyId,

            id =
                id,
        )

        val code =
            normalizeCode(
                request.code
            )

        val name =
            normalizeName(
                request.name
            )

        val payrollTreatment =
            parseTreatment(
                request.payrollTreatment,
                "payrollTreatment",
            )

        val billingTreatment =
            parseTreatment(
                request.billingTreatment,
                "billingTreatment",
            )

        val status =
            parseStatus(
                request.status
            )

        validateDuration(
            request.defaultDurationMinutes
        )

        val existingCode =
            repository.findByCode(
                companyId =
                    companyId,

                code =
                    code,
            )

        if (
            existingCode != null &&
            existingCode.id != id
        ) {
            throw ValidationException(
                message =
                    "A break type with this code already exists.",

                details =
                    mapOf(
                        "code" to
                                "already_exists"
                    ),
            )
        }

        return repository.update(
            companyId =
                companyId,

            id =
                id,

            code =
                code,

            name =
                name,

            payrollTreatment =
                payrollTreatment,

            billingTreatment =
                billingTreatment,

            defaultDurationMinutes =
                request.defaultDurationMinutes,

            status =
                status,
        )
            ?: throw ValidationException(
                message =
                    "Break type not found.",

                details =
                    mapOf(
                        "breakTypeId" to
                                "not_found"
                    ),
            )
    }

    private fun normalizeCode(
        value: String,
    ): String {

        val code =
            value
                .trim()
                .uppercase()

        if (code.isBlank()) {
            throw ValidationException(
                message =
                    "Break type code is required.",

                details =
                    mapOf(
                        "code" to
                                "required"
                    ),
            )
        }

        if (code.length > 50) {
            throw ValidationException(
                message =
                    "Break type code is too long.",

                details =
                    mapOf(
                        "code" to
                                "max_length"
                    ),
            )
        }

        return code
    }

    private fun normalizeName(
        value: String,
    ): String {

        val name =
            value.trim()

        if (name.isBlank()) {
            throw ValidationException(
                message =
                    "Break type name is required.",

                details =
                    mapOf(
                        "name" to
                                "required"
                    ),
            )
        }

        if (name.length > 100) {
            throw ValidationException(
                message =
                    "Break type name is too long.",

                details =
                    mapOf(
                        "name" to
                                "max_length"
                    ),
            )
        }

        return name
    }

    private fun validateDuration(
        value: Int?,
    ) {
        if (
            value != null &&
            value <= 0
        ) {
            throw ValidationException(
                message =
                    "Default duration must be greater than zero.",

                details =
                    mapOf(
                        "defaultDurationMinutes" to
                                "must_be_positive"
                    ),
            )
        }
    }

    private fun parseTreatment(
        value: String,
        field: String,
    ): BreakTreatment =
        try {
            BreakTreatment.valueOf(
                value
                    .trim()
                    .uppercase()
            )
        } catch (
            _: IllegalArgumentException
        ) {
            throw ValidationException(
                message =
                    "Invalid break treatment.",

                details =
                    mapOf(
                        field to
                                "expected_NONE_BASE_or_WORK"
                    ),
            )
        }

    private fun parseStatus(
        value: String,
    ): BreakTypeStatus =
        try {
            BreakTypeStatus.valueOf(
                value
                    .trim()
                    .uppercase()
            )
        } catch (
            _: IllegalArgumentException
        ) {
            throw ValidationException(
                message =
                    "Invalid break type status.",

                details =
                    mapOf(
                        "status" to
                                "expected_ACTIVE_or_INACTIVE"
                    ),
            )
        }
}