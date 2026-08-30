package com.modules.dar

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.insertIgnore
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class DarRepository {

    suspend fun findByShift(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
    ): List<DarEntryWithAttachments> =
        dbQuery {
            val entries =
                DarEntriesTable
                    .selectAll()
                    .where {
                        (
                                DarEntriesTable.companyId eq
                                        companyId
                                ) and
                                (
                                        DarEntriesTable.shiftId eq
                                                shiftId
                                        ) and
                                (
                                        DarEntriesTable.employeeId eq
                                                employeeId
                                        )
                    }
                    .orderBy(
                        DarEntriesTable.occurredAt to
                                SortOrder.DESC,
                    )
                    .map {
                        it.toDarEntry()
                    }

            if (entries.isEmpty()) {
                return@dbQuery emptyList()
            }

            val attachments =
                DarEntryAttachmentsTable
                    .selectAll()
                    .where {
                        (
                                DarEntryAttachmentsTable.companyId eq
                                        companyId
                                ) and
                                (
                                        DarEntryAttachmentsTable.shiftId eq
                                                shiftId
                                        )
                    }
                    .orderBy(
                        DarEntryAttachmentsTable.createdAt to
                                SortOrder.ASC,
                    )
                    .map {
                        it.toDarAttachment()
                    }
                    .groupBy {
                        it.darEntryId
                    }

            entries.map {
                DarEntryWithAttachments(
                    entry =
                        it,
                    attachments =
                        attachments[
                            it.id
                        ].orEmpty(),
                )
            }
        }

    suspend fun findEntry(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
        entryId: UUID,
    ): DarEntryWithAttachments? =
        dbQuery {
            val entry =
                DarEntriesTable
                    .selectAll()
                    .where {
                        (
                                DarEntriesTable.companyId eq
                                        companyId
                                ) and
                                (
                                        DarEntriesTable.shiftId eq
                                                shiftId
                                        ) and
                                (
                                        DarEntriesTable.employeeId eq
                                                employeeId
                                        ) and
                                (
                                        DarEntriesTable.id eq
                                                entryId
                                        )
                    }
                    .singleOrNull()
                    ?.toDarEntry()
                    ?: return@dbQuery null

            DarEntryWithAttachments(
                entry =
                    entry,
                attachments =
                    findAttachmentsInTransaction(
                        companyId =
                            companyId,
                        shiftId =
                            shiftId,
                        entryId =
                            entryId,
                    ),
            )
        }

    /**
     * Idempotent create keyed by the resource UUID supplied by Mobile.
     *
     * insertIgnore makes the database primary key authoritative. If a retry
     * arrives after the first request committed but its response was lost, the
     * INSERT becomes a no-op and we return the already-created entry.
     */
    suspend fun create(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
        activityType: DarActivityType,
        priority: DarPriority,
        occurredAt: Instant,
        notes: String,
        entryId: UUID = UUID.randomUUID(),
    ): DarEntryWithAttachments? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            DarEntriesTable.insertIgnore {
                it[DarEntriesTable.id] =
                    entryId
                it[DarEntriesTable.companyId] =
                    companyId
                it[DarEntriesTable.shiftId] =
                    shiftId
                it[DarEntriesTable.employeeId] =
                    employeeId
                it[DarEntriesTable.activityType] =
                    activityType.name
                it[DarEntriesTable.priority] =
                    priority.name
                it[DarEntriesTable.occurredAt] =
                    OffsetDateTime.ofInstant(
                        occurredAt,
                        ZoneOffset.UTC,
                    )
                it[DarEntriesTable.notes] =
                    notes
                it[DarEntriesTable.createdAt] =
                    now
                it[DarEntriesTable.updatedAt] =
                    now
            }

            val entry =
                DarEntriesTable
                    .selectAll()
                    .where {
                        (DarEntriesTable.id eq entryId) and
                                (DarEntriesTable.companyId eq companyId) and
                                (DarEntriesTable.shiftId eq shiftId) and
                                (DarEntriesTable.employeeId eq employeeId)
                    }
                    .singleOrNull()
                    ?.toDarEntry()
                    ?: return@dbQuery null

            DarEntryWithAttachments(
                entry = entry,
                attachments =
                    findAttachmentsInTransaction(
                        companyId = companyId,
                        shiftId = shiftId,
                        entryId = entryId,
                    ),
            )
        }

    suspend fun update(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
        entryId: UUID,
        activityType: DarActivityType,
        priority: DarPriority,
        occurredAt: Instant,
        notes: String,
    ): DarEntryWithAttachments? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            val count =
                DarEntriesTable.update(
                    where = {
                        (
                                DarEntriesTable.companyId eq
                                        companyId
                                ) and
                                (
                                        DarEntriesTable.shiftId eq
                                                shiftId
                                        ) and
                                (
                                        DarEntriesTable.employeeId eq
                                                employeeId
                                        ) and
                                (
                                        DarEntriesTable.id eq
                                                entryId
                                        )
                    }
                ) {
                    it[DarEntriesTable.activityType] =
                        activityType.name
                    it[DarEntriesTable.priority] =
                        priority.name
                    it[DarEntriesTable.occurredAt] =
                        OffsetDateTime.ofInstant(
                            occurredAt,
                            ZoneOffset.UTC,
                        )
                    it[DarEntriesTable.notes] =
                        notes
                    it[DarEntriesTable.updatedAt] =
                        now
                }

            if (count == 0) {
                return@dbQuery null
            }

            val entry =
                DarEntriesTable
                    .selectAll()
                    .where {
                        DarEntriesTable.id eq
                                entryId
                    }
                    .single()
                    .toDarEntry()

            DarEntryWithAttachments(
                entry =
                    entry,
                attachments =
                    findAttachmentsInTransaction(
                        companyId =
                            companyId,
                        shiftId =
                            shiftId,
                        entryId =
                            entryId,
                    ),
            )
        }

    suspend fun countAttachments(
        companyId: UUID,
        shiftId: UUID,
        entryId: UUID,
    ): Int =
        dbQuery {
            DarEntryAttachmentsTable
                .selectAll()
                .where {
                    (
                            DarEntryAttachmentsTable.companyId eq
                                    companyId
                            ) and
                            (
                                    DarEntryAttachmentsTable.shiftId eq
                                            shiftId
                                    ) and
                            (
                                    DarEntryAttachmentsTable.darEntryId eq
                                            entryId
                                    )
                }
                .count()
                .toInt()
        }

    suspend fun addAttachment(
        attachmentId: UUID,
        companyId: UUID,
        shiftId: UUID,
        entryId: UUID,
        attachmentType: DarAttachmentType,
        originalFileName: String,
        storageKey: String,
        mimeType: String,
        fileSizeBytes: Long,
    ): DarAttachment =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            DarEntryAttachmentsTable.insert {
                it[DarEntryAttachmentsTable.id] =
                    attachmentId
                it[DarEntryAttachmentsTable.companyId] =
                    companyId
                it[DarEntryAttachmentsTable.shiftId] =
                    shiftId
                it[DarEntryAttachmentsTable.darEntryId] =
                    entryId
                it[DarEntryAttachmentsTable.attachmentType] =
                    attachmentType.name
                it[DarEntryAttachmentsTable.originalFileName] =
                    originalFileName
                it[DarEntryAttachmentsTable.storageKey] =
                    storageKey
                it[DarEntryAttachmentsTable.mimeType] =
                    mimeType
                it[DarEntryAttachmentsTable.fileSizeBytes] =
                    fileSizeBytes
                it[DarEntryAttachmentsTable.createdAt] =
                    now
            }

            DarEntryAttachmentsTable
                .selectAll()
                .where {
                    DarEntryAttachmentsTable.id eq
                            attachmentId
                }
                .single()
                .toDarAttachment()
        }

    /**
     * Finds an attachment by its globally unique UUID without applying employee
     * ownership filters.
     *
     * MobileDarService uses this only to make client-generated attachment IDs
     * idempotent and to detect the extremely unlikely case where a UUID is
     * already owned by another DAR context.
     */
    suspend fun findAttachmentById(
        attachmentId: UUID,
    ): DarAttachment? =
        dbQuery {
            DarEntryAttachmentsTable
                .selectAll()
                .where {
                    DarEntryAttachmentsTable.id eq
                            attachmentId
                }
                .singleOrNull()
                ?.toDarAttachment()
        }

    suspend fun findAttachment(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
        entryId: UUID,
        attachmentId: UUID,
    ): DarAttachment? =
        dbQuery {
            val ownsEntry =
                DarEntriesTable
                    .selectAll()
                    .where {
                        (
                                DarEntriesTable.companyId eq
                                        companyId
                                ) and
                                (
                                        DarEntriesTable.shiftId eq
                                                shiftId
                                        ) and
                                (
                                        DarEntriesTable.employeeId eq
                                                employeeId
                                        ) and
                                (
                                        DarEntriesTable.id eq
                                                entryId
                                        )
                    }
                    .limit(
                        1,
                    )
                    .singleOrNull() !=
                        null

            if (!ownsEntry) {
                return@dbQuery null
            }

            DarEntryAttachmentsTable
                .selectAll()
                .where {
                    (
                            DarEntryAttachmentsTable.companyId eq
                                    companyId
                            ) and
                            (
                                    DarEntryAttachmentsTable.shiftId eq
                                            shiftId
                                    ) and
                            (
                                    DarEntryAttachmentsTable.darEntryId eq
                                            entryId
                                    ) and
                            (
                                    DarEntryAttachmentsTable.id eq
                                            attachmentId
                                    )
                }
                .singleOrNull()
                ?.toDarAttachment()
        }

    suspend fun deleteAttachment(
        companyId: UUID,
        shiftId: UUID,
        entryId: UUID,
        attachmentId: UUID,
    ): Boolean =
        dbQuery {
            DarEntryAttachmentsTable
                .deleteWhere {
                    (
                            DarEntryAttachmentsTable.companyId eq
                                    companyId
                            ) and
                            (
                                    DarEntryAttachmentsTable.shiftId eq
                                            shiftId
                                    ) and
                            (
                                    DarEntryAttachmentsTable.darEntryId eq
                                            entryId
                                    ) and
                            (
                                    DarEntryAttachmentsTable.id eq
                                            attachmentId
                                    )
                } >
                    0
        }

    private fun findAttachmentsInTransaction(
        companyId: UUID,
        shiftId: UUID,
        entryId: UUID,
    ): List<DarAttachment> =
        DarEntryAttachmentsTable
            .selectAll()
            .where {
                (
                        DarEntryAttachmentsTable.companyId eq
                                companyId
                        ) and
                        (
                                DarEntryAttachmentsTable.shiftId eq
                                        shiftId
                                ) and
                        (
                                DarEntryAttachmentsTable.darEntryId eq
                                        entryId
                                )
            }
            .orderBy(
                DarEntryAttachmentsTable.createdAt to
                        SortOrder.ASC,
            )
            .map {
                it.toDarAttachment()
            }

    private fun ResultRow.toDarEntry() =
        DarEntry(
            id =
                this[
                    DarEntriesTable.id
                ],
            companyId =
                this[
                    DarEntriesTable.companyId
                ],
            shiftId =
                this[
                    DarEntriesTable.shiftId
                ],
            employeeId =
                this[
                    DarEntriesTable.employeeId
                ],
            activityType =
                DarActivityType.valueOf(
                    this[
                        DarEntriesTable.activityType
                    ]
                ),
            priority =
                DarPriority.valueOf(
                    this[
                        DarEntriesTable.priority
                    ]
                ),
            occurredAt =
                this[
                    DarEntriesTable.occurredAt
                ].toInstant(),
            notes =
                this[
                    DarEntriesTable.notes
                ],
            createdAt =
                this[
                    DarEntriesTable.createdAt
                ].toInstant(),
            updatedAt =
                this[
                    DarEntriesTable.updatedAt
                ].toInstant(),
        )

    private fun ResultRow.toDarAttachment() =
        DarAttachment(
            id =
                this[
                    DarEntryAttachmentsTable.id
                ],
            companyId =
                this[
                    DarEntryAttachmentsTable.companyId
                ],
            shiftId =
                this[
                    DarEntryAttachmentsTable.shiftId
                ],
            darEntryId =
                this[
                    DarEntryAttachmentsTable.darEntryId
                ],
            attachmentType =
                DarAttachmentType.valueOf(
                    this[
                        DarEntryAttachmentsTable.attachmentType
                    ]
                ),
            originalFileName =
                this[
                    DarEntryAttachmentsTable.originalFileName
                ],
            storageKey =
                this[
                    DarEntryAttachmentsTable.storageKey
                ],
            mimeType =
                this[
                    DarEntryAttachmentsTable.mimeType
                ],
            fileSizeBytes =
                this[
                    DarEntryAttachmentsTable.fileSizeBytes
                ],
            createdAt =
                this[
                    DarEntryAttachmentsTable.createdAt
                ].toInstant(),
        )
}
