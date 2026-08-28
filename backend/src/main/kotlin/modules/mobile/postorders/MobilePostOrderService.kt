package com.modules.mobile.postorders

import com.common.ConflictException
import com.common.NotFoundException
import com.modules.postorders.PostOrderAcknowledgementRepository
import com.modules.postorders.PostOrderFileStorage
import com.modules.postorders.PostOrderRepository
import com.modules.postorders.PostOrderVersion
import com.modules.schedule.shift.Shift
import com.modules.schedule.shift.ShiftRepository
import java.util.UUID

/**
 * Employee-facing Post Orders.
 *
 * Security rules:
 * - companyId/employeeId come only from JWT.
 * - locationId comes only from the owned Shift.
 * - Post Orders are available only while attendance is actively IN_PROGRESS.
 */
class MobilePostOrderService(
    private val shiftRepository: ShiftRepository,
    private val postOrderRepository: PostOrderRepository,
    private val acknowledgementRepository:
    PostOrderAcknowledgementRepository,
    private val fileStorage: PostOrderFileStorage,
) {

    suspend fun findForShift(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): List<MobilePostOrderResponse> {
        val shift =
            requireActiveOwnedShift(
                companyId =
                    companyId,
                employeeId =
                    employeeId,
                shiftId =
                    shiftId,
            )

        val acknowledgements =
            acknowledgementRepository
                .findForShift(
                    shiftId =
                        shift.id,
                    employeeId =
                        employeeId,
                )
                .associateBy {
                    it.postOrderVersionId
                }

        return postOrderRepository
            .findActiveByLocation(
                companyId =
                    companyId,
                locationId =
                    shift.locationId,
            )
            .mapNotNull {
                val current =
                    it.versions
                        .singleOrNull()
                        ?: return@mapNotNull null

                MobilePostOrderResponse(
                    id =
                        it.postOrder.id.toString(),
                    title =
                        it.postOrder.title,
                    versionId =
                        current.id.toString(),
                    versionNumber =
                        current.versionNumber,
                    originalFileName =
                        current.originalFileName,
                    fileSizeBytes =
                        current.fileSizeBytes,
                    publishedAt =
                        current.publishedAt.toString(),
                    notes =
                        current.notes,
                    acknowledgedAt =
                        acknowledgements[
                            current.id
                        ]
                            ?.acknowledgedAt
                            ?.toString(),
                )
            }
    }

    suspend fun acknowledge(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        versionId: UUID,
    ): MobilePostOrderResponse {
        val shift =
            requireActiveOwnedShift(
                companyId =
                    companyId,
                employeeId =
                    employeeId,
                shiftId =
                    shiftId,
            )

        val matching =
            findCurrentVersionForShift(
                companyId =
                    companyId,
                shift =
                    shift,
                versionId =
                    versionId,
            )

        val acknowledgement =
            acknowledgementRepository
                .acknowledge(
                    postOrderVersionId =
                        matching.version.id,
                    shiftId =
                        shift.id,
                    employeeId =
                        employeeId,
                )

        return MobilePostOrderResponse(
            id =
                matching.postOrderId.toString(),
            title =
                matching.title,
            versionId =
                matching.version.id.toString(),
            versionNumber =
                matching.version.versionNumber,
            originalFileName =
                matching.version.originalFileName,
            fileSizeBytes =
                matching.version.fileSizeBytes,
            publishedAt =
                matching.version.publishedAt.toString(),
            notes =
                matching.version.notes,
            acknowledgedAt =
                acknowledgement
                    .acknowledgedAt
                    .toString(),
        )
    }

    suspend fun readPdf(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        versionId: UUID,
    ): Pair<PostOrderVersion, ByteArray> {
        val shift =
            requireActiveOwnedShift(
                companyId =
                    companyId,
                employeeId =
                    employeeId,
                shiftId =
                    shiftId,
            )

        val matching =
            findCurrentVersionForShift(
                companyId =
                    companyId,
                shift =
                    shift,
                versionId =
                    versionId,
            )

        return matching.version to
                fileStorage.read(
                    matching.version.storageKey
                )
    }

    private suspend fun requireActiveOwnedShift(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): Shift {
        val shift =
            shiftRepository
                .findPublishedByIdAndEmployee(
                    companyId =
                        companyId,
                    employeeId =
                        employeeId,
                    shiftId =
                        shiftId,
                )
                ?: throw NotFoundException(
                    code =
                        "SHIFT_NOT_FOUND",
                    message =
                        "The requested shift does not exist.",
                )

        if (
            shift.lifecycleStatus.name !=
            "IN_PROGRESS" ||
            shift.employeeClockInUtc == null ||
            shift.employeeClockOutUtc != null
        ) {
            throw ConflictException(
                code =
                    "POST_ORDERS_NOT_AVAILABLE",
                message =
                    "Post Orders are available only while you are clocked in.",
            )
        }

        return shift
    }

    private suspend fun findCurrentVersionForShift(
        companyId: UUID,
        shift: Shift,
        versionId: UUID,
    ): CurrentVersionMatch {
        val match =
            postOrderRepository
                .findActiveByLocation(
                    companyId =
                        companyId,
                    locationId =
                        shift.locationId,
                )
                .firstNotNullOfOrNull {
                    val version =
                        it.versions
                            .singleOrNull()

                    if (
                        version?.id ==
                        versionId
                    ) {
                        CurrentVersionMatch(
                            postOrderId =
                                it.postOrder.id,
                            title =
                                it.postOrder.title,
                            version =
                                version,
                        )
                    } else {
                        null
                    }
                }

        return match
            ?: throw NotFoundException(
                code =
                    "POST_ORDER_VERSION_NOT_FOUND",
                message =
                    "This Post Order version is not current for the shift location.",
            )
    }

    private data class CurrentVersionMatch(
        val postOrderId: UUID,
        val title: String,
        val version: PostOrderVersion,
    )
}
