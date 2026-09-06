package com.modules.analytics

import kotlinx.serialization.Serializable

@Serializable
data class ProfitabilityRowResponse(
    val clientId: String,
    val clientName: String,
    val locationId: String,
    val locationName: String,
    val siteId: String?,
    val siteName: String?,
    val revenue: String,
    val additionalItemsRevenue: String,
    val laborCost: String,
    val regularCost: String,
    val overtimeCost: String,
    val doubleTimeCost: String,
    val grossProfit: String,
    val grossMarginPercent: String,
    val hoursBilled: String,
    val hoursPaid: String,
)

@Serializable
data class ProfitabilityComparisonResponse(
    val from: String,
    val to: String,
    val revenue: String,
    val laborCost: String,
    val grossProfit: String,
    val grossMarginPercent: String,
    val revenueChangePercent: String?,
    val laborCostChangePercent: String?,
    val grossProfitChangePercent: String?,
    val marginPointChange: String,
)

@Serializable
data class ProfitabilityResponse(
    val from: String,
    val to: String,
    val revenue: String,
    val additionalItemsRevenue: String,
    val laborCost: String,
    val unallocatedSalaryCost: String,
    val regularCost: String,
    val overtimeCost: String,
    val doubleTimeCost: String,
    val grossProfit: String,
    val grossMarginPercent: String,
    val hoursBilled: String,
    val hoursPaid: String,
    val rows: List<ProfitabilityRowResponse>,
    val comparison: ProfitabilityComparisonResponse? = null,
)
