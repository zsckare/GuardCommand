package com.modules.operations.coverage

import kotlinx.serialization.Serializable

/**
 * Request used to explicitly open a Coverage Case for a Shift.
 */
@Serializable
data class OpenCoverageCaseRequest(
    val reason: CoverageReason,
    val notes: String? = null,
)

/**
 * Request used to assign a replacement Employee to an OPEN Coverage Case.
 */
@Serializable
data class AssignCoverageReplacementRequest(
    val replacementEmployeeId: String,
)

/**
 * Public API representation of one Coverage Case.
 *
 * UUID and Instant values are exposed as strings to keep the REST contract
 * simple and avoid custom kotlinx.serialization serializers.
 */
@Serializable
data class CoverageCaseResponse(
    val id: String,

    val companyId: String,
    val branchId: String,
    val shiftId: String,

    val reason: CoverageReason,
    val status: CoverageStatus,

    val originalEmployeeId: String?,
    val replacementEmployeeId: String?,

    val openedAt: String,
    val openedByEmployeeId: String,

    val coveredAt: String?,
    val coveredByEmployeeId: String?,

    val cancelledAt: String?,
    val cancelledByEmployeeId: String?,

    val notes: String?,

    val createdAt: String,
    val updatedAt: String,
)

/**
 * Converts the internal Coverage domain model into its serializable
 * API representation.
 */
fun CoverageCase.toResponse(): CoverageCaseResponse =
    CoverageCaseResponse(
        id =
            id.toString(),

        companyId =
            companyId.toString(),

        branchId =
            branchId.toString(),

        shiftId =
            shiftId.toString(),

        reason =
            reason,

        status =
            status,

        originalEmployeeId =
            originalEmployeeId
                ?.toString(),

        replacementEmployeeId =
            replacementEmployeeId
                ?.toString(),

        openedAt =
            openedAt.toString(),

        openedByEmployeeId =
            openedByEmployeeId.toString(),

        coveredAt =
            coveredAt
                ?.toString(),

        coveredByEmployeeId =
            coveredByEmployeeId
                ?.toString(),

        cancelledAt =
            cancelledAt
                ?.toString(),

        cancelledByEmployeeId =
            cancelledByEmployeeId
                ?.toString(),

        notes =
            notes,

        createdAt =
            createdAt.toString(),

        updatedAt =
            updatedAt.toString(),
    )

@Serializable
data class CoverageBoardItemResponse(
    val id: String?,
    val shiftId: String,
    val reason: CoverageReason,
    val status: CoverageStatus,
    val shiftStartLocalDateTime: String,
    val shiftEndLocalDateTime: String,
    val branchId: String,
    val branchCode: String,
    val branchName: String,
    val clientId: String,
    val clientName: String,
    val locationId: String,
    val locationName: String,
    val locationTimezone: String?,
    val siteId: String?,
    val siteName: String?,
    val originalEmployeeId: String?,
    val originalEmployeeNumber: String?,
    val originalEmployeeFirstName: String?,
    val originalEmployeeLastName: String?,
    val openedAt: String?,
    val notes: String?,
)

/**
 * Converts the Dispatch / Coverage read model into its API representation.
 *
 * Date/time values are returned as ISO strings. Shift times intentionally
 * remain local because Shifts store scheduled time in the Location's local
 * timezone.
 */
fun CoverageBoardItem.toResponse(): CoverageBoardItemResponse =
    CoverageBoardItemResponse(
        id = coverageCaseId?.toString(),
        shiftId = shiftId.toString(),
        reason = reason,
        status = status,

        shiftStartLocalDateTime =
            shiftStartLocalDateTime.toString(),

        shiftEndLocalDateTime =
            shiftEndLocalDateTime.toString(),

        branchId = branchId.toString(),
        branchCode = branchCode,
        branchName = branchName,

        clientId = clientId.toString(),
        clientName = clientName,

        locationId = locationId.toString(),
        locationName = locationName,
        locationTimezone = locationTimezone,

        siteId = siteId?.toString(),
        siteName = siteName,

        originalEmployeeId =
            originalEmployeeId?.toString(),

        originalEmployeeNumber =
            originalEmployeeNumber,

        originalEmployeeFirstName =
            originalEmployeeFirstName,

        originalEmployeeLastName =
            originalEmployeeLastName,

        openedAt = openedAt,
        notes = notes,
    )

/**
 * Public API representation of one Employee considered as a possible
 * replacement for a Coverage Shift.
 *
 * `available` means the Employee can currently be selected based on:
 *
 * - Employee status
 * - Employee Branch Access
 * - schedule overlap
 * - original Employee exclusion
 */
@Serializable
data class CoverageReplacementCandidateResponse(
    val employeeId: String,
    val employeeNumber: String,
    val firstName: String,
    val lastName: String,
    val available: Boolean,
    val projectedWeeklyHours: String? = null,
    val eligibilityReasons: List<com.modules.selfservice.EligibilityReasonResponse> = emptyList(),
    val conflictingShiftId: String? = null,
    val conflictingStartLocalDateTime: String? = null,
    val conflictingEndLocalDateTime: String? = null,
)

/**
 * Assigns an Employee directly to an implicit UNASSIGNED Shift.
 *
 * The backend creates and completes the Coverage Case atomically
 * together with the Shift assignment.
 */
@Serializable
data class AssignUnassignedShiftRequest(
    val replacementEmployeeId: String,
)

@Serializable
data class CoverageHistoryItemResponse(
    val id: String,
    val shiftId: String,

    val reason: CoverageReason,
    val status: CoverageStatus,

    val shiftStartLocalDateTime: String,
    val shiftEndLocalDateTime: String,

    val branchId: String,
    val branchCode: String,
    val branchName: String,

    val clientId: String,
    val clientName: String,

    val locationId: String,
    val locationName: String,
    val locationTimezone: String?,

    val siteId: String?,
    val siteName: String?,

    val originalEmployeeId: String?,
    val originalEmployeeNumber: String?,
    val originalEmployeeFirstName: String?,
    val originalEmployeeLastName: String?,

    val replacementEmployeeId: String?,
    val replacementEmployeeNumber: String?,
    val replacementEmployeeFirstName: String?,
    val replacementEmployeeLastName: String?,

    val openedAt: String,
    val openedByEmployeeId: String,
    val openedByEmployeeNumber: String?,
    val openedByEmployeeFirstName: String?,
    val openedByEmployeeLastName: String?,

    val coveredAt: String?,
    val coveredByEmployeeId: String?,
    val coveredByEmployeeNumber: String?,
    val coveredByEmployeeFirstName: String?,
    val coveredByEmployeeLastName: String?,

    val cancelledAt: String?,
    val cancelledByEmployeeId: String?,
    val cancelledByEmployeeNumber: String?,
    val cancelledByEmployeeFirstName: String?,
    val cancelledByEmployeeLastName: String?,

    val notes: String?,
)
@Serializable
data class CoverageHistoryPageResponse(
    val items: List<CoverageHistoryItemResponse>,
    val page: Int,
    val pageSize: Int,
    val totalItems: Long,
    val totalPages: Int,
)


/**
 * Converts the internal Coverage History read model into its serializable
 * API representation.
 */
fun CoverageHistoryItem.toResponse(): CoverageHistoryItemResponse =
    CoverageHistoryItemResponse(
        id =
            id.toString(),

        shiftId =
            shiftId.toString(),

        reason =
            reason,

        status =
            status,

        shiftStartLocalDateTime =
            shiftStartLocalDateTime.toString(),

        shiftEndLocalDateTime =
            shiftEndLocalDateTime.toString(),

        branchId =
            branchId.toString(),

        branchCode =
            branchCode,

        branchName =
            branchName,

        clientId =
            clientId.toString(),

        clientName =
            clientName,

        locationId =
            locationId.toString(),

        locationName =
            locationName,

        locationTimezone =
            locationTimezone,

        siteId =
            siteId?.toString(),

        siteName =
            siteName,

        originalEmployeeId =
            originalEmployeeId?.toString(),

        originalEmployeeNumber =
            originalEmployeeNumber,

        originalEmployeeFirstName =
            originalEmployeeFirstName,

        originalEmployeeLastName =
            originalEmployeeLastName,

        replacementEmployeeId =
            replacementEmployeeId?.toString(),

        replacementEmployeeNumber =
            replacementEmployeeNumber,

        replacementEmployeeFirstName =
            replacementEmployeeFirstName,

        replacementEmployeeLastName =
            replacementEmployeeLastName,

        openedAt =
            openedAt.toString(),

        openedByEmployeeId =
            openedByEmployeeId.toString(),

        openedByEmployeeNumber =
            openedByEmployeeNumber,

        openedByEmployeeFirstName =
            openedByEmployeeFirstName,

        openedByEmployeeLastName =
            openedByEmployeeLastName,

        coveredAt =
            coveredAt?.toString(),

        coveredByEmployeeId =
            coveredByEmployeeId?.toString(),

        coveredByEmployeeNumber =
            coveredByEmployeeNumber,

        coveredByEmployeeFirstName =
            coveredByEmployeeFirstName,

        coveredByEmployeeLastName =
            coveredByEmployeeLastName,

        cancelledAt =
            cancelledAt?.toString(),

        cancelledByEmployeeId =
            cancelledByEmployeeId?.toString(),

        cancelledByEmployeeNumber =
            cancelledByEmployeeNumber,

        cancelledByEmployeeFirstName =
            cancelledByEmployeeFirstName,

        cancelledByEmployeeLastName =
            cancelledByEmployeeLastName,

        notes =
            notes,
    )

/**
 * Converts a paginated internal Coverage History result into its public
 * API representation.
 */
fun CoverageHistoryPage.toResponse(): CoverageHistoryPageResponse {

    val totalPages =
        if (totalItems == 0L) {
            0
        } else {
            (
                    (totalItems + pageSize - 1L) /
                            pageSize.toLong()
                    ).toInt()
        }

    return CoverageHistoryPageResponse(
        items =
            items.map {
                it.toResponse()
            },

        page =
            page,

        pageSize =
            pageSize,

        totalItems =
            totalItems,

        totalPages =
            totalPages,
    )
}