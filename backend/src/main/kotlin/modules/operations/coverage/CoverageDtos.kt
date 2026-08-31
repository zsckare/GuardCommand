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