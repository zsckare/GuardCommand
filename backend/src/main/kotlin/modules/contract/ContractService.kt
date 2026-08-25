package com.modules.contract

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.modules.branch.BranchScopeService
import com.modules.client.ClientRepository
import com.modules.payroll.holiday.HolidayRepository
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID

class ContractService(
    private val repository: ContractRepository,
    private val clientRepository: ClientRepository,
    private val holidayRepository: HolidayRepository,
    private val branchScopeService: BranchScopeService,
) {

    suspend fun create(
        companyId: UUID,
        employeeId: UUID,
        request: CreateContractRequest,
    ): ContractResponse {

        val clientId =
            request.clientId
                .toUUIDOrThrow(
                    "clientId"
                )

        val client =
            clientRepository
                .findByIdAndCompany(
                    id = clientId,
                    companyId = companyId,
                )
                ?: throw clientNotFound()

        requireClientAccess(
            companyId = companyId,
            employeeId = employeeId,
            branchId = client.branchId,
        )

        /*
         * A client can only have one
         * base contract.
         */
        if (
            repository.findByClientAndCompany(
                clientId = clientId,
                companyId = companyId,
            ) != null
        ) {
            throw ConflictException(
                code =
                    "CLIENT_CONTRACT_ALREADY_EXISTS",
                message =
                    "This client already has a contract.",
            )
        }

        val contractNumber =
            request.contractNumber
                .trim()

        if (contractNumber.isBlank()) {
            throw ValidationException(
                message =
                    "Contract number is required.",
            )
        }

        if (
            repository.findByContractNumber(
                companyId = companyId,
                contractNumber =
                    contractNumber,
            ) != null
        ) {
            throw ConflictException(
                code =
                    "CONTRACT_NUMBER_ALREADY_EXISTS",
                message =
                    "A contract with this number already exists.",
            )
        }

        val name =
            request.name.trim()

        if (name.isBlank()) {
            throw ValidationException(
                message =
                    "Contract name is required.",
            )
        }

        val frequency =
            parseInvoiceFrequency(
                request
                    .invoiceGenerationFrequency
            )

        val mode =
            parseInvoiceMode(
                request
                    .invoiceGenerationMode
            )

        val overtimeMultiplier =
            parseMultiplier(
                value =
                    request.overtimeMultiplier,
                field =
                    "overtimeMultiplier",
            )

        val doubleTimeMultiplier =
            parseMultiplier(
                value =
                    request.doubleTimeMultiplier,
                field =
                    "doubleTimeMultiplier",
            )

        val effectiveDate =
            parseOptionalDate(
                request.effectiveDate
            )

        val holidays =
            validateHolidays(
                companyId = companyId,
                requests =
                    request.holidays,
            )

        val contract =
            repository.createContract(
                companyId = companyId,
                clientId = clientId,
                contractNumber =
                    contractNumber,
                name = name,
            )

        val version =
            repository.createVersion(
                companyId = companyId,
                contractId = contract.id,
                version = 1,

                invoiceGenerationFrequency =
                    frequency,

                invoiceGenerationMode =
                    mode,

                allowEarlyCheckIn =
                    request.allowEarlyCheckIn,

                overtimeMultiplier =
                    overtimeMultiplier,

                doubleTimeMultiplier =
                    doubleTimeMultiplier,

                effectiveDate =
                    effectiveDate,
            )

        repository.replaceHolidays(
            companyId = companyId,
            contractVersionId =
                version.id,
            holidays = holidays,
        )

        val draftHolidays =
            repository
                .findHolidayDetailsByVersion(
                    contractVersionId =
                        version.id,
                    companyId =
                        companyId,
                )

        /*
         * First version starts as DRAFT.
         */
        return ContractResponse(
            id =
                contract.id.toString(),

            companyId =
                contract.companyId
                    .toString(),

            clientId =
                contract.clientId
                    .toString(),

            contractNumber =
                contract.contractNumber,

            name =
                contract.name,

            activeVersion =
                null,

            draftVersion =
                version.toResponse(
                    draftHolidays
                ),
        )
    }

    suspend fun findByClient(
        companyId: UUID,
        employeeId: UUID,
        clientId: UUID,
    ): ContractResponse {

        val client =
            clientRepository
                .findByIdAndCompany(
                    id = clientId,
                    companyId = companyId,
                )
                ?: throw clientNotFound()

        requireClientAccess(
            companyId = companyId,
            employeeId = employeeId,
            branchId = client.branchId,
        )

        val contract =
            repository
                .findByClientAndCompany(
                    clientId = clientId,
                    companyId = companyId,
                )
                ?: throw NotFoundException(
                    code =
                        "CONTRACT_NOT_FOUND",
                    message =
                        "The requested client does not have a contract.",
                )

        return buildContractResponse(
            contract = contract,
            companyId = companyId,
        )
    }

    suspend fun findById(
        companyId: UUID,
        employeeId: UUID,
        contractId: UUID,
    ): ContractResponse {

        val contract =
            repository
                .findContractByIdAndCompany(
                    id = contractId,
                    companyId = companyId,
                )
                ?: throw contractNotFound()

        requireContractAccess(
            companyId = companyId,
            employeeId = employeeId,
            contract = contract,
        )

        return buildContractResponse(
            contract = contract,
            companyId = companyId,
        )
    }

    suspend fun findVersions(
        companyId: UUID,
        employeeId: UUID,
        contractId: UUID,
    ): List<ContractVersionResponse> {

        val contract =
            repository
                .findContractByIdAndCompany(
                    id = contractId,
                    companyId = companyId,
                )
                ?: throw contractNotFound()

        requireContractAccess(
            companyId = companyId,
            employeeId = employeeId,
            contract = contract,
        )

        return repository
            .findVersions(
                contractId = contractId,
                companyId = companyId,
            )
            .map { version ->
                val holidays =
                    repository
                        .findHolidayDetailsByVersion(
                            contractVersionId =
                                version.id,
                            companyId =
                                companyId,
                        )

                version.toResponse(
                    holidays
                )
            }
    }

    suspend fun findVersion(
        companyId: UUID,
        employeeId: UUID,
        versionId: UUID,
    ): ContractVersionResponse {

        val version =
            repository
                .findVersionByIdAndCompany(
                    id = versionId,
                    companyId = companyId,
                )
                ?: throw versionNotFound()

        requireVersionAccess(
            companyId = companyId,
            employeeId = employeeId,
            contractId = version.contractId,
        )

        val holidays =
            repository
                .findHolidayDetailsByVersion(
                    contractVersionId =
                        version.id,
                    companyId =
                        companyId,
                )

        return version.toResponse(
            holidays
        )
    }

    suspend fun createRevision(
        companyId: UUID,
        employeeId: UUID,
        contractId: UUID,
        request: CreateContractVersionRequest,
    ): ContractVersionResponse {

        val contract =
            repository
                .findContractByIdAndCompany(
                    id = contractId,
                    companyId = companyId,
                )
                ?: throw contractNotFound()

        requireContractAccess(
            companyId = companyId,
            employeeId = employeeId,
            contract = contract,
        )

        val versions =
            repository.findVersions(
                contractId = contractId,
                companyId = companyId,
            )

        /*
         * Only one editable draft can exist
         * for a contract at a time.
         */
        if (
            versions.any {
                it.status ==
                        ContractVersionStatus.DRAFT
            }
        ) {
            throw ConflictException(
                code =
                    "CONTRACT_DRAFT_ALREADY_EXISTS",
                message =
                    "This contract already has a draft version.",
            )
        }

        /*
         * A revision must be based on the
         * currently active contract.
         */
        val activeVersion =
            repository.findActiveVersion(
                contractId = contractId,
                companyId = companyId,
            )
                ?: throw ConflictException(
                    code =
                        "CONTRACT_HAS_NO_ACTIVE_VERSION",
                    message =
                        "The contract must have an active version before creating a revision.",
                )

        val activeHolidays =
            repository.findHolidaysByVersion(
                contractVersionId =
                    activeVersion.id,
                companyId =
                    companyId,
            )

        val nextVersion =
            repository.findNextVersionNumber(
                contractId = contractId,
                companyId = companyId,
            )

        /*
         * If an effective date is provided
         * for the revision, use it.
         *
         * Otherwise preserve the existing
         * effective date.
         */
        val effectiveDate =
            request.effectiveDate
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.let {
                    parseDate(it)
                }
                ?: activeVersion.effectiveDate

        /*
         * Copy all settings from the
         * currently active version.
         */
        val draft =
            repository.createVersion(
                companyId = companyId,
                contractId = contractId,
                version = nextVersion,

                invoiceGenerationFrequency =
                    activeVersion
                        .invoiceGenerationFrequency,

                invoiceGenerationMode =
                    activeVersion
                        .invoiceGenerationMode,

                allowEarlyCheckIn =
                    activeVersion
                        .allowEarlyCheckIn,

                overtimeMultiplier =
                    activeVersion
                        .overtimeMultiplier,

                doubleTimeMultiplier =
                    activeVersion
                        .doubleTimeMultiplier,

                effectiveDate =
                    effectiveDate,
            )

        repository.replaceHolidays(
            companyId = companyId,
            contractVersionId =
                draft.id,

            holidays =
                activeHolidays.map {
                    it.holidayId to
                            it.rateType
                },
        )

        val draftHolidays =
            repository
                .findHolidayDetailsByVersion(
                    contractVersionId =
                        draft.id,
                    companyId =
                        companyId,
                )

        return draft.toResponse(
            draftHolidays
        )
    }

    suspend fun updateDraft(
        companyId: UUID,
        employeeId: UUID,
        versionId: UUID,
        request: UpdateContractVersionRequest,
    ): ContractVersionResponse {

        val current =
            repository
                .findVersionByIdAndCompany(
                    id = versionId,
                    companyId = companyId,
                )
                ?: throw versionNotFound()

        requireVersionAccess(
            companyId = companyId,
            employeeId = employeeId,
            contractId = current.contractId,
        )

        if (
            current.status !=
            ContractVersionStatus.DRAFT
        ) {
            throw ValidationException(
                message =
                    "Only draft contract versions can be edited.",
            )
        }

        if (
            request.invoiceGenerationFrequency == null &&
            request.invoiceGenerationMode == null &&
            request.allowEarlyCheckIn == null &&
            request.overtimeMultiplier == null &&
            request.doubleTimeMultiplier == null &&
            request.effectiveDate == null &&
            request.holidays == null
        ) {
            throw ValidationException(
                message =
                    "At least one field must be provided.",
            )
        }

        val frequency =
            request
                .invoiceGenerationFrequency
                ?.let {
                    parseInvoiceFrequency(it)
                }

        val mode =
            request
                .invoiceGenerationMode
                ?.let {
                    parseInvoiceMode(it)
                }

        val overtimeMultiplier =
            request
                .overtimeMultiplier
                ?.let {
                    parseMultiplier(
                        value = it,
                        field =
                            "overtimeMultiplier",
                    )
                }

        val doubleTimeMultiplier =
            request
                .doubleTimeMultiplier
                ?.let {
                    parseMultiplier(
                        value = it,
                        field =
                            "doubleTimeMultiplier",
                    )
                }

        val effectiveDate =
            request.effectiveDate
                ?.let {
                    parseDate(it)
                }

        val updated =
            repository.updateVersion(
                id = versionId,
                companyId = companyId,

                invoiceGenerationFrequency =
                    frequency,

                invoiceGenerationMode =
                    mode,

                allowEarlyCheckIn =
                    request.allowEarlyCheckIn,

                overtimeMultiplier =
                    overtimeMultiplier,

                doubleTimeMultiplier =
                    doubleTimeMultiplier,

                effectiveDate =
                    effectiveDate,
            )
                ?: throw ValidationException(
                    message =
                        "Only draft contract versions can be edited.",
                )

        if (
            request.holidays != null
        ) {
            val holidays =
                validateHolidays(
                    companyId =
                        companyId,
                    requests =
                        request.holidays,
                )

            repository.replaceHolidays(
                companyId =
                    companyId,
                contractVersionId =
                    versionId,
                holidays =
                    holidays,
            )
        }

        val contractHolidays =
            repository
                .findHolidayDetailsByVersion(
                    contractVersionId =
                        versionId,
                    companyId =
                        companyId,
                )

        return updated.toResponse(
            contractHolidays
        )
    }

    suspend fun activateVersion(
        companyId: UUID,
        employeeId: UUID,
        versionId: UUID,
    ): ContractVersionResponse {

        val version =
            repository
                .findVersionByIdAndCompany(
                    id = versionId,
                    companyId = companyId,
                )
                ?: throw versionNotFound()

        requireVersionAccess(
            companyId = companyId,
            employeeId = employeeId,
            contractId = version.contractId,
        )

        if (
            version.status !=
            ContractVersionStatus.DRAFT
        ) {
            throw ValidationException(
                message =
                    "Only draft contract versions can be activated.",
            )
        }

        val activated =
            repository
                .activateVersionReplacingCurrent(
                    contractId =
                        version.contractId,
                    versionId =
                        version.id,
                    companyId =
                        companyId,
                )
                ?: throw ValidationException(
                    message =
                        "Contract version could not be activated.",
                )

        val holidays =
            repository
                .findHolidayDetailsByVersion(
                    contractVersionId =
                        activated.id,
                    companyId =
                        companyId,
                )

        return activated.toResponse(
            holidays
        )
    }

    private suspend fun buildContractResponse(
        contract: Contract,
        companyId: UUID,
    ): ContractResponse {

        val activeVersion =
            repository.findActiveVersion(
                contractId = contract.id,
                companyId = companyId,
            )

        val draftVersion =
            repository.findDraftVersion(
                contractId = contract.id,
                companyId = companyId,
            )

        val activeResponse =
            activeVersion?.let { version ->

                val holidays =
                    repository
                        .findHolidayDetailsByVersion(
                            contractVersionId =
                                version.id,
                            companyId =
                                companyId,
                        )

                version.toResponse(
                    holidays
                )
            }

        val draftResponse =
            draftVersion?.let { version ->

                val holidays =
                    repository
                        .findHolidayDetailsByVersion(
                            contractVersionId =
                                version.id,
                            companyId =
                                companyId,
                        )

                version.toResponse(
                    holidays
                )
            }

        return ContractResponse(
            id =
                contract.id.toString(),

            companyId =
                contract.companyId
                    .toString(),

            clientId =
                contract.clientId
                    .toString(),

            contractNumber =
                contract.contractNumber,

            name =
                contract.name,

            activeVersion =
                activeResponse,

            draftVersion =
                draftResponse,
        )
    }

    /*
     * Contract Branch Scope
     *
     * Contract inherits its Branch from:
     *
     * Contract
     *   -> Client
     *   -> Client.branchId
     */
    private suspend fun requireClientAccess(
        companyId: UUID,
        employeeId: UUID,
        branchId: UUID?,
    ) {

        if (branchId == null) {
            throw clientNotFound()
        }

        val hasAccess =
            branchScopeService
                .hasAccess(
                    companyId = companyId,
                    employeeId = employeeId,
                    branchId = branchId,
                )

        if (!hasAccess) {
            /*
             * Do not disclose that a Client
             * outside the current Branch
             * Scope exists.
             */
            throw clientNotFound()
        }
    }

    private suspend fun requireContractAccess(
        companyId: UUID,
        employeeId: UUID,
        contract: Contract,
    ) {

        val client =
            clientRepository
                .findByIdAndCompany(
                    id = contract.clientId,
                    companyId = companyId,
                )
                ?: throw contractNotFound()

        val branchId =
            client.branchId
                ?: throw contractNotFound()

        val hasAccess =
            branchScopeService
                .hasAccess(
                    companyId = companyId,
                    employeeId = employeeId,
                    branchId = branchId,
                )

        if (!hasAccess) {
            /*
             * Return CONTRACT_NOT_FOUND rather
             * than exposing a Contract from
             * another Branch.
             */
            throw contractNotFound()
        }
    }

    private suspend fun requireVersionAccess(
        companyId: UUID,
        employeeId: UUID,
        contractId: UUID,
    ) {

        val contract =
            repository
                .findContractByIdAndCompany(
                    id = contractId,
                    companyId = companyId,
                )
                ?: throw versionNotFound()

        val client =
            clientRepository
                .findByIdAndCompany(
                    id = contract.clientId,
                    companyId = companyId,
                )
                ?: throw versionNotFound()

        val branchId =
            client.branchId
                ?: throw versionNotFound()

        val hasAccess =
            branchScopeService
                .hasAccess(
                    companyId = companyId,
                    employeeId = employeeId,
                    branchId = branchId,
                )

        if (!hasAccess) {
            /*
             * Versions outside the user's
             * Branch Scope remain undisclosed.
             */
            throw versionNotFound()
        }
    }

    private suspend fun validateHolidays(
        companyId: UUID,
        requests:
        List<ContractHolidayRequest>,
    ): List<
            Pair<
                    UUID,
                    ContractHolidayRateType
                    >
            > {

        val seen =
            mutableSetOf<UUID>()

        return requests.map { request ->

            val holidayId =
                request.holidayId
                    .toUUIDOrThrow(
                        "holidayId"
                    )

            if (!seen.add(holidayId)) {
                throw ValidationException(
                    message =
                        "The same holiday cannot be added more than once.",
                )
            }

            val holiday =
                holidayRepository
                    .findByIdAndCompany(
                        id = holidayId,
                        companyId =
                            companyId,
                    )
                    ?: throw NotFoundException(
                        code =
                            "HOLIDAY_NOT_FOUND",
                        message =
                            "The requested holiday does not exist.",
                    )

            if (!holiday.active) {
                throw ValidationException(
                    message =
                        "Inactive holidays cannot be assigned to a contract.",
                )
            }

            val rateType =
                parseHolidayRateType(
                    request.rateType
                )

            holidayId to rateType
        }
    }

    private fun parseInvoiceFrequency(
        value: String,
    ): InvoiceGenerationFrequency =
        try {
            InvoiceGenerationFrequency.valueOf(
                value
                    .trim()
                    .uppercase()
            )
        } catch (
            _: IllegalArgumentException
        ) {
            throw ValidationException(
                message =
                    "Invalid invoice generation frequency.",
                details = mapOf(
                    "invoiceGenerationFrequency" to
                            "invalid_value"
                ),
            )
        }

    private fun parseInvoiceMode(
        value: String,
    ): InvoiceGenerationMode =
        try {
            InvoiceGenerationMode.valueOf(
                value
                    .trim()
                    .uppercase()
            )
        } catch (
            _: IllegalArgumentException
        ) {
            throw ValidationException(
                message =
                    "Invalid invoice generation mode.",
                details = mapOf(
                    "invoiceGenerationMode" to
                            "invalid_value"
                ),
            )
        }

    private fun parseHolidayRateType(
        value: String,
    ): ContractHolidayRateType =
        try {
            ContractHolidayRateType.valueOf(
                value
                    .trim()
                    .uppercase()
            )
        } catch (
            _: IllegalArgumentException
        ) {
            throw ValidationException(
                message =
                    "Invalid holiday rate type.",
                details = mapOf(
                    "rateType" to
                            "invalid_value"
                ),
            )
        }

    private fun parseMultiplier(
        value: String,
        field: String,
    ): BigDecimal {

        val multiplier =
            try {
                value
                    .trim()
                    .toBigDecimal()
            } catch (
                _: NumberFormatException
            ) {
                throw ValidationException(
                    message =
                        "$field must be a valid number.",
                )
            }

        if (
            multiplier <
            BigDecimal.ONE
        ) {
            throw ValidationException(
                message =
                    "$field must be at least 1.",
                details = mapOf(
                    field to
                            "invalid_value"
                ),
            )
        }

        return multiplier
    }

    private fun parseOptionalDate(
        value: String?,
    ): LocalDate? =
        value
            ?.takeIf {
                it.isNotBlank()
            }
            ?.let {
                parseDate(it)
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
                    "Date must use YYYY-MM-DD format.",
            )
        }

    private fun String.toUUIDOrThrow(
        field: String,
    ): UUID =
        try {
            UUID.fromString(this)
        } catch (
            _: IllegalArgumentException
        ) {
            throw ValidationException(
                message =
                    "$field must be a valid UUID.",
            )
        }

    private fun clientNotFound() =
        NotFoundException(
            code =
                "CLIENT_NOT_FOUND",
            message =
                "The requested client does not exist.",
        )

    private fun contractNotFound() =
        NotFoundException(
            code =
                "CONTRACT_NOT_FOUND",
            message =
                "The requested contract does not exist.",
        )

    private fun versionNotFound() =
        NotFoundException(
            code =
                "CONTRACT_VERSION_NOT_FOUND",
            message =
                "The requested contract version does not exist.",
        )
}