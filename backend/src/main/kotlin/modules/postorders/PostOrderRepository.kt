package com.modules.postorders

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class PostOrderRepository {

    suspend fun createWithInitialVersion(
        id: UUID,
        versionId: UUID,
        companyId: UUID,
        clientId: UUID,
        locationId: UUID,
        title: String,
        originalFileName: String,
        storageKey: String,
        fileSizeBytes: Long,
        mimeType: String,
        notes: String?,
        employeeId: UUID,
    ): PostOrderWithVersions =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC
                )

            PostOrdersTable.insert {
                it[PostOrdersTable.id] =
                    id
                it[PostOrdersTable.companyId] =
                    companyId
                it[PostOrdersTable.clientId] =
                    clientId
                it[PostOrdersTable.locationId] =
                    locationId
                it[PostOrdersTable.title] =
                    title
                it[PostOrdersTable.status] =
                    PostOrderStatus.ACTIVE.name
                it[PostOrdersTable.currentVersionId] =
                    null
                it[PostOrdersTable.createdByEmployeeId] =
                    employeeId
                it[PostOrdersTable.createdAt] =
                    now
                it[PostOrdersTable.updatedAt] =
                    now
            }

            PostOrderVersionsTable.insert {
                it[PostOrderVersionsTable.id] =
                    versionId
                it[PostOrderVersionsTable.postOrderId] =
                    id
                it[PostOrderVersionsTable.versionNumber] =
                    1
                it[PostOrderVersionsTable.originalFileName] =
                    originalFileName
                it[PostOrderVersionsTable.storageKey] =
                    storageKey
                it[PostOrderVersionsTable.fileSizeBytes] =
                    fileSizeBytes
                it[PostOrderVersionsTable.mimeType] =
                    mimeType
                it[PostOrderVersionsTable.notes] =
                    notes
                it[PostOrderVersionsTable.createdByEmployeeId] =
                    employeeId
                it[PostOrderVersionsTable.createdAt] =
                    now
                it[PostOrderVersionsTable.publishedAt] =
                    now
            }

            PostOrdersTable.update(
                where = {
                    PostOrdersTable.id eq id
                }
            ) {
                it[PostOrdersTable.currentVersionId] =
                    versionId
                it[PostOrdersTable.updatedAt] =
                    now
            }

            PostOrderWithVersions(
                postOrder =
                    findByIdInTransaction(id)!!,
                versions =
                    findVersionsInTransaction(id),
            )
        }

    suspend fun addVersion(
        postOrderId: UUID,
        versionId: UUID,
        versionNumber: Int,
        originalFileName: String,
        storageKey: String,
        fileSizeBytes: Long,
        mimeType: String,
        notes: String?,
        employeeId: UUID,
    ): PostOrderWithVersions =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC
                )

            PostOrderVersionsTable.insert {
                it[PostOrderVersionsTable.id] =
                    versionId
                it[PostOrderVersionsTable.postOrderId] =
                    postOrderId
                it[PostOrderVersionsTable.versionNumber] =
                    versionNumber
                it[PostOrderVersionsTable.originalFileName] =
                    originalFileName
                it[PostOrderVersionsTable.storageKey] =
                    storageKey
                it[PostOrderVersionsTable.fileSizeBytes] =
                    fileSizeBytes
                it[PostOrderVersionsTable.mimeType] =
                    mimeType
                it[PostOrderVersionsTable.notes] =
                    notes
                it[PostOrderVersionsTable.createdByEmployeeId] =
                    employeeId
                it[PostOrderVersionsTable.createdAt] =
                    now
                it[PostOrderVersionsTable.publishedAt] =
                    now
            }

            PostOrdersTable.update(
                where = {
                    PostOrdersTable.id eq postOrderId
                }
            ) {
                it[PostOrdersTable.currentVersionId] =
                    versionId
                it[PostOrdersTable.updatedAt] =
                    now
            }

            PostOrderWithVersions(
                postOrder =
                    findByIdInTransaction(postOrderId)!!,
                versions =
                    findVersionsInTransaction(postOrderId),
            )
        }

    suspend fun findAllByClient(
        companyId: UUID,
        clientId: UUID,
    ): List<PostOrderWithVersions> =
        dbQuery {
            PostOrdersTable
                .selectAll()
                .where {
                    (
                            PostOrdersTable.companyId eq
                                    companyId
                            ) and
                            (
                                    PostOrdersTable.clientId eq
                                            clientId
                                    )
                }
                .orderBy(
                    PostOrdersTable.updatedAt to
                            SortOrder.DESC
                )
                .map {
                    val postOrder =
                        it.toPostOrder()

                    PostOrderWithVersions(
                        postOrder =
                            postOrder,
                        versions =
                            findVersionsInTransaction(
                                postOrder.id
                            ),
                    )
                }
        }

    /**
     * Current ACTIVE Post Orders for one Location.
     *
     * Mobile only needs the current immutable version, but the repository
     * returns the normal domain wrapper so other surfaces can reuse it.
     */
    suspend fun findActiveByLocation(
        companyId: UUID,
        locationId: UUID,
    ): List<PostOrderWithVersions> =
        dbQuery {
            PostOrdersTable
                .selectAll()
                .where {
                    (
                            PostOrdersTable.companyId eq
                                    companyId
                            ) and
                            (
                                    PostOrdersTable.locationId eq
                                            locationId
                                    ) and
                            (
                                    PostOrdersTable.status eq
                                            PostOrderStatus.ACTIVE.name
                                    )
                }
                .orderBy(
                    PostOrdersTable.title to
                            SortOrder.ASC
                )
                .mapNotNull {
                    val postOrder =
                        it.toPostOrder()

                    val currentVersionId =
                        postOrder.currentVersionId
                            ?: return@mapNotNull null

                    val currentVersion =
                        PostOrderVersionsTable
                            .selectAll()
                            .where {
                                (
                                        PostOrderVersionsTable.postOrderId eq
                                                postOrder.id
                                        ) and
                                        (
                                                PostOrderVersionsTable.id eq
                                                        currentVersionId
                                                )
                            }
                            .singleOrNull()
                            ?.toPostOrderVersion()
                            ?: return@mapNotNull null

                    PostOrderWithVersions(
                        postOrder =
                            postOrder,
                        versions =
                            listOf(
                                currentVersion
                            ),
                    )
                }
        }

    suspend fun findById(
        companyId: UUID,
        id: UUID,
    ): PostOrder? =
        dbQuery {
            PostOrdersTable
                .selectAll()
                .where {
                    (
                            PostOrdersTable.companyId eq
                                    companyId
                            ) and
                            (
                                    PostOrdersTable.id eq
                                            id
                                    )
                }
                .singleOrNull()
                ?.toPostOrder()
        }

    suspend fun findVersion(
        companyId: UUID,
        postOrderId: UUID,
        versionId: UUID,
    ): PostOrderVersion? =
        dbQuery {
            /*
             * First verify tenant ownership through the parent Post Order.
             * We intentionally avoid an Exposed innerJoin here because these
             * tables use explicit UUID columns instead of Exposed references.
             */
            val ownsPostOrder =
                PostOrdersTable
                    .selectAll()
                    .where {
                        (
                                PostOrdersTable.companyId eq
                                        companyId
                                ) and
                                (
                                        PostOrdersTable.id eq
                                                postOrderId
                                        )
                    }
                    .limit(1)
                    .any()

            if (!ownsPostOrder) {
                return@dbQuery null
            }

            PostOrderVersionsTable
                .selectAll()
                .where {
                    (
                            PostOrderVersionsTable.postOrderId eq
                                    postOrderId
                            ) and
                            (
                                    PostOrderVersionsTable.id eq
                                            versionId
                                    )
                }
                .singleOrNull()
                ?.toPostOrderVersion()
        }

    suspend fun nextVersionNumber(
        postOrderId: UUID,
    ): Int =
        dbQuery {
            val current =
                PostOrderVersionsTable
                    .selectAll()
                    .where {
                        PostOrderVersionsTable.postOrderId eq
                                postOrderId
                    }
                    .orderBy(
                        PostOrderVersionsTable.versionNumber to
                                SortOrder.DESC
                    )
                    .limit(1)
                    .singleOrNull()
                    ?.get(
                        PostOrderVersionsTable.versionNumber
                    )

            (current ?: 0) + 1
        }

    private fun findByIdInTransaction(
        id: UUID,
    ): PostOrder? =
        PostOrdersTable
            .selectAll()
            .where {
                PostOrdersTable.id eq id
            }
            .singleOrNull()
            ?.toPostOrder()

    private fun findVersionsInTransaction(
        postOrderId: UUID,
    ): List<PostOrderVersion> =
        PostOrderVersionsTable
            .selectAll()
            .where {
                PostOrderVersionsTable.postOrderId eq
                        postOrderId
            }
            .orderBy(
                PostOrderVersionsTable.versionNumber to
                        SortOrder.DESC
            )
            .map {
                it.toPostOrderVersion()
            }

    private fun ResultRow.toPostOrder() =
        PostOrder(
            id =
                this[PostOrdersTable.id],
            companyId =
                this[PostOrdersTable.companyId],
            clientId =
                this[PostOrdersTable.clientId],
            locationId =
                this[PostOrdersTable.locationId],
            title =
                this[PostOrdersTable.title],
            status =
                PostOrderStatus.valueOf(
                    this[PostOrdersTable.status]
                ),
            currentVersionId =
                this[PostOrdersTable.currentVersionId],
            createdByEmployeeId =
                this[
                    PostOrdersTable.createdByEmployeeId
                ],
            createdAt =
                this[
                    PostOrdersTable.createdAt
                ].toInstant(),
            updatedAt =
                this[
                    PostOrdersTable.updatedAt
                ].toInstant(),
        )

    private fun ResultRow.toPostOrderVersion() =
        PostOrderVersion(
            id =
                this[PostOrderVersionsTable.id],
            postOrderId =
                this[
                    PostOrderVersionsTable.postOrderId
                ],
            versionNumber =
                this[
                    PostOrderVersionsTable.versionNumber
                ],
            originalFileName =
                this[
                    PostOrderVersionsTable.originalFileName
                ],
            storageKey =
                this[
                    PostOrderVersionsTable.storageKey
                ],
            fileSizeBytes =
                this[
                    PostOrderVersionsTable.fileSizeBytes
                ],
            mimeType =
                this[
                    PostOrderVersionsTable.mimeType
                ],
            notes =
                this[
                    PostOrderVersionsTable.notes
                ],
            createdByEmployeeId =
                this[
                    PostOrderVersionsTable.createdByEmployeeId
                ],
            createdAt =
                this[
                    PostOrderVersionsTable.createdAt
                ].toInstant(),
            publishedAt =
                this[
                    PostOrderVersionsTable.publishedAt
                ].toInstant(),
        )
}
