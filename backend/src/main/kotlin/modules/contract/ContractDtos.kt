package com.modules.contract

import kotlinx.serialization.Serializable
import java.math.BigDecimal

@Serializable
data class CreateContractRequest(
    val clientId: String,
    val contractNumber: String,
    val name: String,

    val invoiceGenerationFrequency: String,
    val invoiceGenerationMode: String,

    val allowEarlyCheckIn: Boolean = false,

    val overtimeMultiplier: String = "1.00",
    val doubleTimeMultiplier: String = "1.00",

    val effectiveDate: String? = null,

    val holidays: List<ContractHolidayRequest> = emptyList(),

    val additionalItems: List<ContractAdditionalItemRequest> = emptyList(),
)

@Serializable
data class CreateContractVersionRequest(
    val effectiveDate: String? = null,
)

@Serializable
data class UpdateContractVersionRequest(
    val invoiceGenerationFrequency: String? = null,
    val invoiceGenerationMode: String? = null,

    val allowEarlyCheckIn: Boolean? = null,

    val overtimeMultiplier: String? = null,
    val doubleTimeMultiplier: String? = null,

    val effectiveDate: String? = null,

    val holidays: List<ContractHolidayRequest>? = null,

    val additionalItems: List<ContractAdditionalItemRequest>? = null,
)

@Serializable
data class ContractHolidayRequest(
    val holidayId: String,
    val rateType: String = "HOLIDAY",
)

@Serializable
data class ContractHolidayResponse(
    val id: String,
    val holidayId: String,

    val holidayName: String,
    val holidayDate: String,

    val rateType: String,
)


@Serializable
data class ContractAdditionalItemRequest(
    val locationId: String,
    val additionalItemId: String,
    val quantity: Int,
    val unitPrice: String,
)

@Serializable
data class ContractAdditionalItemResponse(
    val id: String,
    val locationId: String?,
    val locationName: String?,
    val additionalItemId: String,
    val itemName: String,
    val itemDescription: String?,
    val quantity: Int,
    val unitPrice: String,
    val lineTotal: String,
)

@Serializable
data class ContractVersionResponse(
    val id: String,
    val contractId: String,

    val version: Int,
    val status: String,

    val invoiceGenerationFrequency: String,
    val invoiceGenerationMode: String,

    val allowEarlyCheckIn: Boolean,

    val overtimeMultiplier: String,
    val doubleTimeMultiplier: String,

    val effectiveDate: String?,

    val holidays: List<ContractHolidayResponse>,

    val additionalItems: List<ContractAdditionalItemResponse>,
)

@Serializable
data class ContractResponse(
    val id: String,
    val companyId: String,
    val clientId: String,

    val contractNumber: String,
    val name: String,

    val activeVersion: ContractVersionResponse?,
    val draftVersion: ContractVersionResponse?,
)

fun ContractHolidayDetail.toResponse():
        ContractHolidayResponse =
    ContractHolidayResponse(
        id =
            contractHoliday.id.toString(),

        holidayId =
            contractHoliday.holidayId.toString(),

        holidayName =
            holidayName,

        holidayDate =
            holidayDate.toString(),

        rateType =
            contractHoliday.rateType.name,
    )

fun ContractVersion.toResponse(
    holidays: List<ContractHolidayDetail>,
    additionalItems: List<ContractAdditionalItem>,
): ContractVersionResponse =
    ContractVersionResponse(
        id = id.toString(),
        contractId = contractId.toString(),

        version = version,
        status = status.name,

        invoiceGenerationFrequency =
            invoiceGenerationFrequency.name,

        invoiceGenerationMode =
            invoiceGenerationMode.name,

        allowEarlyCheckIn =
            allowEarlyCheckIn,

        overtimeMultiplier =
            overtimeMultiplier.toPlainString(),

        doubleTimeMultiplier =
            doubleTimeMultiplier.toPlainString(),

        effectiveDate =
            effectiveDate?.toString(),

        holidays =
            holidays.map {
                it.toResponse()
            },

        additionalItems =
            additionalItems.map { item ->
                ContractAdditionalItemResponse(
                    id = item.id.toString(),
                    locationId = item.locationId?.toString(),
                    locationName = item.locationName,
                    additionalItemId = item.additionalItemId.toString(),
                    itemName = item.itemName,
                    itemDescription = item.itemDescription,
                    quantity = item.quantity,
                    unitPrice = item.unitPrice.toPlainString(),
                    lineTotal = item.unitPrice
                        .multiply(BigDecimal(item.quantity))
                        .toPlainString(),
                )
            },
    )