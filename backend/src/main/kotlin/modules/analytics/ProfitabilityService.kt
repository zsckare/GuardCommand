package com.modules.analytics

import com.common.ValidationException
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

class ProfitabilityService(
    private val repository:
    ProfitabilityRepository,
) {
    suspend fun report(
        companyId: UUID,
        fromRaw: String?,
        toRaw: String?,
        clientRaw: String?,
        locationRaw: String?,
    ): ProfitabilityResponse {
        val from =
            fromRaw.date("from")
        val to =
            toRaw.date("to")

        if (to.isBefore(from)) {
            throw ValidationException(
                message =
                    "to cannot be before from.",
            )
        }

        val client =
            clientRaw
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.uuid("clientId")

        val location =
            locationRaw
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.uuid("locationId")

        val current =
            repository.report(
                companyId,
                from,
                to,
                client,
                location,
            )

        val dayCount =
            ChronoUnit.DAYS
                .between(
                    from,
                    to,
                ) + 1L

        val previousTo =
            from.minusDays(1)

        val previousFrom =
            previousTo.minusDays(
                dayCount - 1L,
            )

        val previous =
            repository.report(
                companyId,
                previousFrom,
                previousTo,
                client,
                location,
            )

        val currentRevenue =
            current.revenue
                .toBigDecimal()

        val currentLabor =
            current.laborCost
                .toBigDecimal()

        val currentProfit =
            current.grossProfit
                .toBigDecimal()

        val previousRevenue =
            previous.revenue
                .toBigDecimal()

        val previousLabor =
            previous.laborCost
                .toBigDecimal()

        val previousProfit =
            previous.grossProfit
                .toBigDecimal()

        val marginDelta =
            current.grossMarginPercent
                .toBigDecimal()
                .subtract(
                    previous.grossMarginPercent
                        .toBigDecimal(),
                )
                .setScale(
                    2,
                    RoundingMode.HALF_UP,
                )

        return current.copy(
            comparison =
                ProfitabilityComparisonResponse(
                    from =
                        previousFrom.toString(),
                    to =
                        previousTo.toString(),
                    revenue =
                        previous.revenue,
                    laborCost =
                        previous.laborCost,
                    grossProfit =
                        previous.grossProfit,
                    grossMarginPercent =
                        previous.grossMarginPercent,
                    revenueChangePercent =
                        percentChange(
                            currentRevenue,
                            previousRevenue,
                        ),
                    laborCostChangePercent =
                        percentChange(
                            currentLabor,
                            previousLabor,
                        ),
                    grossProfitChangePercent =
                        percentChange(
                            currentProfit,
                            previousProfit,
                        ),
                    marginPointChange =
                        marginDelta.toPlainString(),
                ),
        )
    }
}

private fun percentChange(
    current: BigDecimal,
    previous: BigDecimal,
): String? {
    if (
        previous.compareTo(
            BigDecimal.ZERO,
        ) == 0
    ) {
        return null
    }

    return current
        .subtract(previous)
        .multiply(
            BigDecimal("100"),
        )
        .divide(
            previous.abs(),
            2,
            RoundingMode.HALF_UP,
        )
        .toPlainString()
}

private fun String?.date(
    field: String,
): LocalDate =
    try {
        LocalDate.parse(
            this ?: "",
        )
    } catch (_: Exception) {
        throw ValidationException(
            message =
                "$field must use YYYY-MM-DD format.",
        )
    }

private fun String.uuid(
    field: String,
): UUID =
    try {
        UUID.fromString(this)
    } catch (_: Exception) {
        throw ValidationException(
            message =
                "$field must be a valid UUID.",
        )
    }
