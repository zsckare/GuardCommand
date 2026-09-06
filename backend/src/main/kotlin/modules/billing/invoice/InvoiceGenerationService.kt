package com.modules.billing.invoice

import com.modules.client.ClientRepository
import com.modules.billing.settings.CompanyBillingSettingsRepository
import com.modules.billing.settings.CompanyBillingSettingsSnapshot
import com.modules.contract.InvoiceGenerationFrequency
import com.modules.contract.InvoiceGenerationMode
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

/**
 * Generates Draft invoices from persisted BILLING Shift Hours.
 *
 * Generation flow:
 *
 * 1. Create Invoice Run (GENERATING).
 * 2. Read eligible active Contract Versions.
 * 3. Build and validate every Draft invoice in memory.
 * 4. Persist the complete batch atomically.
 * 5. Mark exactly the consumed Shift Hours periods as processed in the same
 *    transaction.
 * 6. Complete the Invoice Run.
 */
class InvoiceGenerationService(
    private val generationRepository:
    InvoiceGenerationRepository =
        InvoiceGenerationRepository(),

    private val scopeRepository:
    InvoiceGenerationScopeRepository =
        InvoiceGenerationScopeRepository(),

    private val writerRepository:
    InvoiceGenerationWriterRepository =
        InvoiceGenerationWriterRepository(),

    private val invoiceRunRepository:
    InvoiceRunRepository =
        InvoiceRunRepository(),

    private val clientRepository:
    ClientRepository =
        ClientRepository(),

    private val billingSettingsRepository:
    CompanyBillingSettingsRepository =
        CompanyBillingSettingsRepository(),
) {

    /**
     * Read-only preflight for Invoice Generation.
     *
     * This intentionally uses the same generation repository and Contract
     * frequency selection as the real generator, but does not create an
     * Invoice Run or mark any Shift Hours period as processed.
     */
    suspend fun readiness(
        companyId: UUID,
        frequency: InvoiceGenerationFrequency,
        periodFrom: LocalDate,
        periodTo: LocalDate,
    ): BillingReadinessResponse {
        require(!periodTo.isBefore(periodFrom)) {
            "periodTo cannot be before periodFrom."
        }

        val clients =
            generationRepository
                .findEligibleClients(
                    companyId = companyId,
                    frequency = frequency,
                )

        val issues =
            mutableListOf<
                    BillingReadinessIssueResponse
                    >()

        var billableShiftCount = 0
        var additionalItemCount = 0

        clients.forEach { eligible ->
            val shifts =
                generationRepository
                    .findBillableShifts(
                        companyId = companyId,
                        clientId =
                            eligible.clientId,
                        periodFrom = periodFrom,
                        periodTo = periodTo,
                    )

            val additionalItems =
                generationRepository
                    .findAdditionalItems(
                        companyId = companyId,
                        contractVersionId =
                            eligible.contractVersionId,
                    )

            billableShiftCount +=
                shifts.size

            additionalItemCount +=
                additionalItems.size

            shifts.forEach { shift ->
                val location =
                    shift.location

                if (
                    location.billRate ==
                    null
                ) {
                    issues +=
                        BillingReadinessIssueResponse(
                            code = "MISSING_BILL_RATE",
                            severity = "BLOCKING",
                            message =
                                "${location.locationName} has billable labor but no Bill Rate.",
                            clientId =
                                eligible.clientId.toString(),
                            clientName =
                                eligible.clientName,
                            locationId =
                                location.locationId.toString(),
                            locationName =
                                location.locationName,
                            shiftId =
                                shift.shiftId.toString(),
                        )
                }

                if (
                    shift.billingClockInUtc ==
                    null ||
                    shift.billingClockOutUtc ==
                    null
                ) {
                    issues +=
                        BillingReadinessIssueResponse(
                            code = "BILLING_CLOCK_FALLBACK",
                            severity = "WARNING",
                            message =
                                "${location.locationName} Shift ${shift.shiftDate} has incomplete Billing clock timestamps. Persisted BILLING period boundaries will be used.",
                            clientId =
                                eligible.clientId.toString(),
                            clientName =
                                eligible.clientName,
                            locationId =
                                location.locationId.toString(),
                            locationName =
                                location.locationName,
                            shiftId =
                                shift.shiftId.toString(),
                        )
                }

                val totalHours =
                    shift.regularHours +
                            shift.overtimeHours +
                            shift.doubleTimeHours +
                            shift.holidayHours

                if (
                    totalHours >
                    BigDecimal("16")
                ) {
                    issues +=
                        BillingReadinessIssueResponse(
                            code = "UNUSUALLY_LONG_BILLABLE_SHIFT",
                            severity = "WARNING",
                            message =
                                "${location.locationName} has ${totalHours.setScale(2, java.math.RoundingMode.HALF_UP)} billable hours on ${shift.shiftDate}.",
                            clientId =
                                eligible.clientId.toString(),
                            clientName =
                                eligible.clientName,
                            locationId =
                                location.locationId.toString(),
                            locationName =
                                location.locationName,
                            shiftId =
                                shift.shiftId.toString(),
                        )
                }
            }

            additionalItems
                .filter {
                    it.quantity < 0 ||
                            it.unitPrice <
                            BigDecimal.ZERO
                }
                .forEach { item ->
                    issues +=
                        BillingReadinessIssueResponse(
                            code = "INVALID_ADDITIONAL_ITEM",
                            severity = "BLOCKING",
                            message =
                                "${item.itemName} has an invalid quantity or unit price.",
                            clientId =
                                eligible.clientId.toString(),
                            clientName =
                                eligible.clientName,
                            locationId =
                                item.locationId.toString(),
                            locationName =
                                item.locationName,
                        )
                }
        }

        if (
            clients.isEmpty()
        ) {
            issues +=
                BillingReadinessIssueResponse(
                    code = "NO_ELIGIBLE_CONTRACTS",
                    severity = "BLOCKING",
                    message =
                        "No active Contract Version matches the selected Invoice frequency.",
                )
        } else if (
            billableShiftCount == 0 &&
            additionalItemCount == 0
        ) {
            issues +=
                BillingReadinessIssueResponse(
                    code = "NO_BILLABLE_INPUT",
                    severity = "BLOCKING",
                    message =
                        "No unprocessed BILLING hours or Contract Additional Items are available for this period.",
                )
        }

        val uniqueIssues =
            issues.distinctBy {
                listOf(
                    it.code,
                    it.clientId,
                    it.locationId,
                    it.shiftId,
                    it.message,
                )
            }

        return BillingReadinessResponse(
            frequency =
                frequency.name,
            periodFrom =
                periodFrom.toString(),
            periodTo =
                periodTo.toString(),
            ready =
                uniqueIssues.none {
                    it.severity ==
                            "BLOCKING"
                },
            eligibleClients =
                clients.size,
            billableShifts =
                billableShiftCount,
            additionalItems =
                additionalItemCount,
            blockingIssues =
                uniqueIssues.count {
                    it.severity ==
                            "BLOCKING"
                },
            warnings =
                uniqueIssues.count {
                    it.severity ==
                            "WARNING"
                },
            issues =
                uniqueIssues,
        )
    }

    suspend fun generate(
        companyId: UUID,
        createdByEmployeeId: UUID,
        frequency: InvoiceGenerationFrequency,
        periodFrom: LocalDate,
        periodTo: LocalDate,
        invoiceDate: LocalDate = periodTo,
    ): InvoiceGenerationResult {
        require(!periodTo.isBefore(periodFrom)) {
            "periodTo cannot be before periodFrom."
        }

        val billingSettings =
            billingSettingsRepository.getOrCreate(companyId)

        val run =
            invoiceRunRepository.create(
                companyId = companyId,
                periodFrom = periodFrom,
                periodTo = periodTo,
                createdByEmployeeId =
                    createdByEmployeeId,
            )

        return try {
            val clients =
                generationRepository
                    .findEligibleClients(
                        companyId = companyId,
                        frequency = frequency,
                    )

            val plannedInvoices =
                buildList {
                    clients.forEach { eligible ->
                        addAll(
                            planClientInvoices(
                                companyId = companyId,
                                invoiceRunId = run.id,
                                eligible = eligible,
                                periodFrom = periodFrom,
                                periodTo = periodTo,
                                invoiceDate = invoiceDate,
                                billingSettings = billingSettings,
                            )
                        )
                    }
                }

            validatePeriodUniqueness(
                plannedInvoices
            )

            val invoiceIds =
                writerRepository
                    .persistDrafts(
                        plannedInvoices
                    )

            val subtotal =
                plannedInvoices
                    .sumOf { it.subtotal }
                    .money()

            val tax =
                plannedInvoices
                    .sumOf {
                        it.salesTaxTotal
                    }
                    .money()

            val total =
                plannedInvoices
                    .sumOf { it.total }
                    .money()

            invoiceRunRepository.complete(
                id = run.id,
                companyId = companyId,
                generatedInvoiceCount =
                    invoiceIds.size,
                subtotal = subtotal,
                salesTaxTotal = tax,
                total = total,
            )

            InvoiceGenerationResult(
                invoiceRunId = run.id,
                generatedInvoiceIds =
                    invoiceIds,
                generatedInvoiceCount =
                    invoiceIds.size,
                subtotal = subtotal,
                salesTaxTotal = tax,
                total = total,
            )
        } catch (error: Throwable) {
            invoiceRunRepository.fail(
                id = run.id,
                companyId = companyId,
                failureMessage = error.message ?: error::class.simpleName,
            )

            throw error
        }
    }

    private suspend fun planClientInvoices(
        companyId: UUID,
        invoiceRunId: UUID,
        eligible: InvoiceGenerationClient,
        periodFrom: LocalDate,
        periodTo: LocalDate,
        invoiceDate: LocalDate,
        billingSettings: CompanyBillingSettingsSnapshot,
    ): List<PlannedInvoice> {
        val client =
            clientRepository
                .findByIdAndCompany(
                    id = eligible.clientId,
                    companyId = companyId,
                )
                ?: error(
                    "Client ${eligible.clientId} was not found."
                )

        val shifts =
            generationRepository
                .findBillableShifts(
                    companyId = companyId,
                    clientId = eligible.clientId,
                    periodFrom = periodFrom,
                    periodTo = periodTo,
                )

        val additionalItems =
            generationRepository
                .findAdditionalItems(
                    companyId = companyId,
                    contractVersionId =
                        eligible.contractVersionId,
                )

        if (
            shifts.isEmpty() &&
            additionalItems.isEmpty()
        ) {
            return emptyList()
        }

        validateBillRates(
            shifts = shifts,
            additionalItems =
                additionalItems,
        )

        return when (
            eligible.invoiceGenerationMode
        ) {
            InvoiceGenerationMode
                .COMBINED_BY_CLIENT ->
                listOf(
                    planCombinedInvoice(
                        companyId = companyId,
                        invoiceRunId =
                            invoiceRunId,
                        eligible = eligible,
                        billingName =
                            client.name,
                        billingAddressLine1 =
                            client.address,
                        billingAddressLine2 =
                            client.aptSuite,
                        periodFrom = periodFrom,
                        periodTo = periodTo,
                        invoiceDate = invoiceDate,
                        shifts = shifts,
                        additionalItems =
                            additionalItems,
                        billingSettings = billingSettings,
                    )
                )

            InvoiceGenerationMode
                .SINGLE_SITE ->
                planSingleSiteInvoices(
                    companyId = companyId,
                    invoiceRunId =
                        invoiceRunId,
                    eligible = eligible,
                    billingName =
                        client.name,
                    billingAddressLine1 =
                        client.address,
                    billingAddressLine2 =
                        client.aptSuite,
                    periodFrom = periodFrom,
                    periodTo = periodTo,
                    invoiceDate = invoiceDate,
                    shifts = shifts,
                    additionalItems =
                        additionalItems,
                    billingSettings = billingSettings,
                )
        }
    }

    /**
     * COMBINED produces one invoice for the Client.
     *
     * Shift blocks remain Site-specific for traceability. Additional Items are
     * stored once in a Location-only block (siteId = null), preventing them
     * from being duplicated across Sites.
     */
    private suspend fun planCombinedInvoice(
        companyId: UUID,
        invoiceRunId: UUID,
        eligible: InvoiceGenerationClient,
        billingName: String,
        billingAddressLine1: String?,
        billingAddressLine2: String?,
        periodFrom: LocalDate,
        periodTo: LocalDate,
        invoiceDate: LocalDate,
        shifts: List<InvoiceGenerationShift>,
        additionalItems:
        List<InvoiceGenerationAdditionalItem>,
        billingSettings: CompanyBillingSettingsSnapshot,
    ): PlannedInvoice {
        val invoiceId =
            UUID.randomUUID()

        val itemLocationIds =
            additionalItems
                .map { it.locationId }
                .toSet()

        val locationSnapshots =
            scopeRepository.findLocations(
                companyId = companyId,
                clientId = eligible.clientId,
                locationIds = itemLocationIds,
            )
                .associateBy { it.locationId }

        val shiftBlocks =
            shifts
                .groupBy {
                    SiteKey(
                        locationId =
                            it.location.locationId,
                        siteId =
                            it.location.siteId,
                    )
                }
                .entries
                .sortedWith(
                    compareBy(
                        { it.value.first().location.locationName },
                        { it.value.first().location.siteName ?: "" },
                    )
                )
                .mapIndexed { index, entry ->
                    val source =
                        entry.value.first().location

                    buildLocationBlock(
                        source = source,
                        siteId = source.siteId,
                        siteName = source.siteName,
                        shifts = entry.value,
                        additionalItems = emptyList(),
                        eligible = eligible,
                        sortOrder = index,
                    )
                }

        val itemBlocks =
            additionalItems
                .groupBy { it.locationId }
                .entries
                .sortedBy {
                    it.value
                        .first()
                        .locationName
                }
                .mapIndexed { index, entry ->
                    val locationId =
                        entry.key

                    val source =
                        locationSnapshots[locationId]
                            ?: shifts
                                .firstOrNull {
                                    it.location.locationId ==
                                            locationId
                                }
                                ?.location
                            ?: error(
                                "Location $locationId could not be loaded for invoice generation."
                            )

                    buildLocationBlock(
                        source = source,
                        siteId = null,
                        siteName = null,
                        shifts = emptyList(),
                        additionalItems =
                            entry.value,
                        eligible = eligible,
                        sortOrder =
                            shiftBlocks.size + index,
                    )
                }

        return PlannedInvoice(
            id = invoiceId,
            companyId = companyId,
            invoiceRunId =
                invoiceRunId,
            clientId = eligible.clientId,
            contractId =
                eligible.contractId,
            contractVersionId =
                eligible.contractVersionId,
            periodFrom = periodFrom,
            periodTo = periodTo,
            invoiceDate = invoiceDate,
            dueDate = invoiceDate.plusDays(billingSettings.defaultDueDays.toLong()),
            billingName = billingName,
            billingAddressLine1 =
                billingAddressLine1,
            billingAddressLine2 =
                billingAddressLine2,
            billingCity = null,
            billingState = null,
            billingPostalCode = null,
            billingCountry = null,
            sellerName = billingSettings.legalName,
            sellerAddressLine1 = billingSettings.addressLine1,
            sellerAddressLine2 = billingSettings.addressLine2,
            sellerCity = billingSettings.city,
            sellerState = billingSettings.state,
            sellerPostalCode = billingSettings.postalCode,
            sellerCountry = billingSettings.country,
            sellerPhone = billingSettings.phone,
            sellerBillingEmail = billingSettings.billingEmail,
            sellerLogoStorageKey = billingSettings.logoStorageKey,
            sellerLogoFileName = billingSettings.logoFileName,
            sellerLogoMimeType = billingSettings.logoMimeType,
            invoiceFooter = billingSettings.invoiceFooter,
            paymentInstructions = billingSettings.paymentInstructions,
            locations =
                mergeCombinedLocationBlocks(
                    shiftBlocks = shiftBlocks,
                    itemBlocks = itemBlocks,
                ),
        )
    }

    /**
     * SINGLE_SITE produces one invoice per Site.
     *
     * Location Additional Items are inherited into every active Site invoice.
     */
    private suspend fun planSingleSiteInvoices(
        companyId: UUID,
        invoiceRunId: UUID,
        eligible: InvoiceGenerationClient,
        billingName: String,
        billingAddressLine1: String?,
        billingAddressLine2: String?,
        periodFrom: LocalDate,
        periodTo: LocalDate,
        invoiceDate: LocalDate,
        shifts: List<InvoiceGenerationShift>,
        additionalItems:
        List<InvoiceGenerationAdditionalItem>,
        billingSettings: CompanyBillingSettingsSnapshot,
    ): List<PlannedInvoice> {
        val itemLocationIds =
            additionalItems
                .map { it.locationId }
                .toSet()

        val activeSites =
            scopeRepository
                .findActiveSitesForLocations(
                    companyId = companyId,
                    clientId =
                        eligible.clientId,
                    locationIds =
                        itemLocationIds,
                )

        val sitesFromShifts =
            shifts
                .map { it.location }

        val scopes =
            (activeSites + sitesFromShifts)
                .distinctBy {
                    SiteKey(
                        locationId =
                            it.locationId,
                        siteId =
                            it.siteId,
                    )
                }
                .sortedWith(
                    compareBy(
                        { it.locationName },
                        { it.siteName ?: "" },
                    )
                )

        return scopes.mapNotNull { scope ->
            val scopedShifts =
                shifts.filter {
                    it.location.locationId ==
                            scope.locationId &&
                            it.location.siteId ==
                            scope.siteId
                }

            val inheritedItems =
                additionalItems.filter {
                    it.locationId ==
                            scope.locationId
                }

            if (
                scopedShifts.isEmpty() &&
                inheritedItems.isEmpty()
            ) {
                return@mapNotNull null
            }

            val block =
                buildLocationBlock(
                    source = scope,
                    siteId = scope.siteId,
                    siteName =
                        scope.siteName,
                    shifts =
                        scopedShifts,
                    additionalItems =
                        inheritedItems,
                    eligible = eligible,
                    sortOrder = 0,
                )

            PlannedInvoice(
                id = UUID.randomUUID(),
                companyId = companyId,
                invoiceRunId =
                    invoiceRunId,
                clientId =
                    eligible.clientId,
                contractId =
                    eligible.contractId,
                contractVersionId =
                    eligible.contractVersionId,
                periodFrom = periodFrom,
                periodTo = periodTo,
                invoiceDate = invoiceDate,
                dueDate = invoiceDate.plusDays(billingSettings.defaultDueDays.toLong()),
                billingName =
                    billingName,
                billingAddressLine1 =
                    billingAddressLine1,
                billingAddressLine2 =
                    billingAddressLine2,
                billingCity = null,
                billingState = null,
                billingPostalCode = null,
                billingCountry = null,
                sellerName = billingSettings.legalName,
                sellerAddressLine1 = billingSettings.addressLine1,
                sellerAddressLine2 = billingSettings.addressLine2,
                sellerCity = billingSettings.city,
                sellerState = billingSettings.state,
                sellerPostalCode = billingSettings.postalCode,
                sellerCountry = billingSettings.country,
                sellerPhone = billingSettings.phone,
                sellerBillingEmail = billingSettings.billingEmail,
                sellerLogoStorageKey = billingSettings.logoStorageKey,
                sellerLogoFileName = billingSettings.logoFileName,
                sellerLogoMimeType = billingSettings.logoMimeType,
                invoiceFooter = billingSettings.invoiceFooter,
                paymentInstructions = billingSettings.paymentInstructions,
                locations =
                    listOf(block),
            )
        }
    }

    private fun buildLocationBlock(
        source:
        InvoiceGenerationLocationSite,
        siteId: UUID?,
        siteName: String?,
        shifts:
        List<InvoiceGenerationShift>,
        additionalItems:
        List<InvoiceGenerationAdditionalItem>,
        eligible: InvoiceGenerationClient,
        sortOrder: Int,
    ): PlannedInvoiceLocation {
        val plannedShifts =
            shifts.map {
                planShift(
                    source = it,
                    eligible = eligible,
                )
            }

        val plannedItems =
            additionalItems.map {
                PlannedInvoiceAdditionalItem(
                    id = UUID.randomUUID(),
                    contractAdditionalItemId =
                        it.contractAdditionalItemId,
                    description =
                        it.itemName,
                    quantity =
                        it.quantity.toBigDecimal(),
                    unitPrice =
                        it.unitPrice,
                )
            }

        return PlannedInvoiceLocation(
            id = UUID.randomUUID(),
            locationId =
                source.locationId,
            locationName =
                source.locationName,
            siteId = siteId,
            siteName = siteName,
            addressLine1 =
                source.addressLine1,
            addressLine2 =
                source.addressLine2,
            city = source.city,
            state = source.state,
            postalCode =
                source.postalCode,
            country = source.country,
            purchaseOrderNumber =
                source.purchaseOrderNumber,
            salesTaxRate =
                source.salesTaxRate,
            shifts = plannedShifts,
            additionalItems =
                plannedItems,
            sortOrder = sortOrder,
        )
    }

    private fun planShift(
        source: InvoiceGenerationShift,
        eligible: InvoiceGenerationClient,
    ): PlannedInvoiceShift {
        val baseRate =
            requireNotNull(
                source.location.billRate
            ) {
                "Location ${source.location.locationName} (${source.location.locationId}) has no bill rate."
            }

        val regularLine =
            laborLine(
                type =
                    InvoiceLineType.REGULAR,
                description =
                    "Regular Hours",
                hours =
                    source.regularHours,
                unitPrice =
                    baseRate,
                sortOrder = 0,
            )

        val overtimeLine =
            laborLine(
                type =
                    InvoiceLineType.OVERTIME,
                description =
                    "Overtime Hours",
                hours =
                    source.overtimeHours,
                unitPrice =
                    baseRate.multiply(
                        eligible
                            .overtimeMultiplier
                    ),
                sortOrder = 1,
            )

        val doubleLine =
            laborLine(
                type =
                    InvoiceLineType.DOUBLE_TIME,
                description =
                    "Double Time Hours",
                hours =
                    source.doubleTimeHours,
                unitPrice =
                    baseRate.multiply(
                        eligible
                            .doubleTimeMultiplier
                    ),
                sortOrder = 2,
            )

        val lines =
            listOfNotNull(
                regularLine,
                overtimeLine,
                doubleLine,
            )

        val startUtc =
            source.billingClockInUtc
                ?: source.periods
                    .minOf { it.startUtc }

        val endUtc =
            source.billingClockOutUtc
                ?: source.periods
                    .maxOf { it.endUtc }

        return PlannedInvoiceShift(
            id = UUID.randomUUID(),
            shiftId = source.shiftId,
            employeeId =
                source.employeeId,
            employeeName =
                source.employeeName,
            shiftDate =
                source.shiftDate,
            shiftStartUtc =
                startUtc,
            shiftEndUtc =
                endUtc,
            regularHours =
                source.regularHours,
            overtimeHours =
                source.overtimeHours,
            doubleTimeHours =
                source.doubleTimeHours,
            holidayHours =
                source.holidayHours,
            baseBillRate =
                baseRate,
            overtimeMultiplier =
                eligible.overtimeMultiplier,
            doubleTimeMultiplier =
                eligible.doubleTimeMultiplier,
            holidayMultiplier =
                BigDecimal.ONE,
            lines = lines,
            periodIds =
                source.periodIds,
        )
    }

    private fun laborLine(
        type: InvoiceLineType,
        description: String,
        hours: BigDecimal,
        unitPrice: BigDecimal,
        sortOrder: Int,
    ): PlannedInvoiceLine? {
        if (hours <= BigDecimal.ZERO) {
            return null
        }

        val roundedPrice =
            unitPrice.setScale(
                4,
                java.math.RoundingMode.HALF_UP,
            )

        return PlannedInvoiceLine(
            id = UUID.randomUUID(),
            type = type,
            description = description,
            quantity = hours,
            unitPrice = roundedPrice,
            amount =
                hours
                    .multiply(roundedPrice)
                    .money(),
            sortOrder = sortOrder,
        )
    }

    /**
     * Combined mode may already have a siteId = null Shift block for legacy
     * Location-only shifts. If so, reuse that block for Location Additional
     * Items instead of creating a second location-only block, because the DB
     * unique index allows only one (invoice_id, location_id) where site_id NULL.
     */
    private fun mergeCombinedLocationBlocks(
        shiftBlocks:
        List<PlannedInvoiceLocation>,
        itemBlocks:
        List<PlannedInvoiceLocation>,
    ): List<PlannedInvoiceLocation> {
        val output =
            shiftBlocks.toMutableList()

        itemBlocks.forEach { itemBlock ->
            val existingIndex =
                output.indexOfFirst {
                    it.locationId ==
                            itemBlock.locationId &&
                            it.siteId == null
                }

            if (existingIndex >= 0) {
                val existing =
                    output[existingIndex]

                output[existingIndex] =
                    existing.copy(
                        additionalItems =
                            existing.additionalItems +
                                    itemBlock.additionalItems
                    )
            } else {
                output += itemBlock
            }
        }

        return output
            .sortedWith(
                compareBy(
                    { it.locationName },
                    { it.siteName ?: "" },
                )
            )
            .mapIndexed { index, block ->
                block.copy(
                    sortOrder = index
                )
            }
    }

    private fun validateBillRates(
        shifts:
        List<InvoiceGenerationShift>,
        additionalItems:
        List<InvoiceGenerationAdditionalItem>,
    ) {
        shifts
            .map { it.location }
            .distinctBy { it.locationId }
            .forEach { location ->
                requireNotNull(
                    location.billRate
                ) {
                    "Location ${location.locationName} (${location.locationId}) has no bill rate."
                }
            }

        // Additional-item-only Locations do not require billRate because there
        // are no labor lines to price.
        additionalItems.forEach {
            require(
                it.quantity >= 0
            ) {
                "Additional Item ${it.itemName} has invalid quantity."
            }

            require(
                it.unitPrice >=
                        BigDecimal.ZERO
            ) {
                "Additional Item ${it.itemName} has invalid unit price."
            }
        }
    }

    private fun validatePeriodUniqueness(
        invoices: List<PlannedInvoice>,
    ) {
        val allPeriods =
            invoices.flatMap {
                it.consumedPeriodIds
            }

        val duplicated =
            allPeriods
                .groupingBy { it }
                .eachCount()
                .filterValues {
                    it > 1
                }
                .keys

        check(duplicated.isEmpty()) {
            "The generation plan would consume the same Shift Hours period more than once: $duplicated"
        }
    }

    private data class SiteKey(
        val locationId: UUID,
        val siteId: UUID?,
    )
}
