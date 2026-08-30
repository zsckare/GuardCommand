package com.modules.incidents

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

class IncidentReportRepository {

    suspend fun findByShift(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
    ): List<IncidentReportWithAttachments> =
        dbQuery {
            val reports =
                IncidentReportsTable
                    .selectAll()
                    .where {
                        (IncidentReportsTable.companyId eq companyId) and
                                (IncidentReportsTable.shiftId eq shiftId) and
                                (IncidentReportsTable.employeeId eq employeeId)
                    }
                    .orderBy(
                        IncidentReportsTable.occurredAt to
                                SortOrder.DESC,
                    )
                    .map { it.toIncidentReport() }

            if (reports.isEmpty()) {
                return@dbQuery emptyList()
            }

            val attachments =
                IncidentReportAttachmentsTable
                    .selectAll()
                    .where {
                        (IncidentReportAttachmentsTable.companyId eq companyId) and
                                (IncidentReportAttachmentsTable.shiftId eq shiftId)
                    }
                    .orderBy(
                        IncidentReportAttachmentsTable.createdAt to
                                SortOrder.ASC,
                    )
                    .map { it.toIncidentAttachment() }
                    .groupBy { it.incidentReportId }

            reports.map {
                IncidentReportWithAttachments(
                    report = it,
                    attachments =
                        attachments[it.id].orEmpty(),
                )
            }
        }

    suspend fun findReport(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
        reportId: UUID,
    ): IncidentReportWithAttachments? =
        dbQuery {
            val report =
                IncidentReportsTable
                    .selectAll()
                    .where {
                        (IncidentReportsTable.companyId eq companyId) and
                                (IncidentReportsTable.shiftId eq shiftId) and
                                (IncidentReportsTable.employeeId eq employeeId) and
                                (IncidentReportsTable.id eq reportId)
                    }
                    .singleOrNull()
                    ?.toIncidentReport()
                    ?: return@dbQuery null

            IncidentReportWithAttachments(
                report = report,
                attachments =
                    findAttachmentsInTransaction(
                        companyId = companyId,
                        shiftId = shiftId,
                        reportId = reportId,
                    ),
            )
        }

    /**
     * Idempotent DRAFT creation using a client-generated report UUID.
     *
     * The first POST inserts the row. Any retry with the same UUID is ignored by
     * PostgreSQL/Exposed and returns the original report instead of duplicating it.
     */
    suspend fun createDraft(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
        incidentType: IncidentType,
        severity: IncidentSeverity,
        occurredAt: Instant,
        locationDetails: String?,
        personsInvolved: String?,
        description: String,
        actionTaken: String?,
        reportId: UUID = UUID.randomUUID(),
    ): IncidentReportWithAttachments? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            IncidentReportsTable.insertIgnore {
                it[IncidentReportsTable.id] =
                    reportId
                it[IncidentReportsTable.companyId] =
                    companyId
                it[IncidentReportsTable.shiftId] =
                    shiftId
                it[IncidentReportsTable.employeeId] =
                    employeeId
                it[IncidentReportsTable.incidentType] =
                    incidentType.name
                it[IncidentReportsTable.severity] =
                    severity.name
                it[IncidentReportsTable.status] =
                    IncidentReportStatus.DRAFT.name
                it[IncidentReportsTable.occurredAt] =
                    occurredAt.atOffset(
                        ZoneOffset.UTC,
                    )
                it[IncidentReportsTable.locationDetails] =
                    locationDetails
                it[IncidentReportsTable.personsInvolved] =
                    personsInvolved
                it[IncidentReportsTable.description] =
                    description
                it[IncidentReportsTable.actionTaken] =
                    actionTaken
                it[IncidentReportsTable.submittedAt] =
                    null
                it[IncidentReportsTable.createdAt] =
                    now
                it[IncidentReportsTable.updatedAt] =
                    now
            }

            findReportInTransaction(
                companyId = companyId,
                shiftId = shiftId,
                employeeId = employeeId,
                reportId = reportId,
            )
        }

    suspend fun updateDraft(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
        reportId: UUID,
        incidentType: IncidentType,
        severity: IncidentSeverity,
        occurredAt: Instant,
        locationDetails: String?,
        personsInvolved: String?,
        description: String,
        actionTaken: String?,
    ): IncidentReportWithAttachments? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            val updated =
                IncidentReportsTable.update(
                    where = {
                        (IncidentReportsTable.companyId eq companyId) and
                                (IncidentReportsTable.shiftId eq shiftId) and
                                (IncidentReportsTable.employeeId eq employeeId) and
                                (IncidentReportsTable.id eq reportId) and
                                (IncidentReportsTable.status eq
                                        IncidentReportStatus.DRAFT.name)
                    },
                ) {
                    it[IncidentReportsTable.incidentType] =
                        incidentType.name
                    it[IncidentReportsTable.severity] =
                        severity.name
                    it[IncidentReportsTable.occurredAt] =
                        occurredAt
                            .atOffset(
                                ZoneOffset.UTC,
                            )
                    it[IncidentReportsTable.locationDetails] =
                        locationDetails
                    it[IncidentReportsTable.personsInvolved] =
                        personsInvolved
                    it[IncidentReportsTable.description] =
                        description
                    it[IncidentReportsTable.actionTaken] =
                        actionTaken
                    it[IncidentReportsTable.updatedAt] =
                        now
                }

            if (updated == 0) {
                return@dbQuery null
            }

            findReportInTransaction(
                companyId = companyId,
                shiftId = shiftId,
                employeeId = employeeId,
                reportId = reportId,
            )
        }

    suspend fun submitDraft(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
        reportId: UUID,
    ): IncidentReportWithAttachments? =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            val updated =
                IncidentReportsTable.update(
                    where = {
                        (IncidentReportsTable.companyId eq companyId) and
                                (IncidentReportsTable.shiftId eq shiftId) and
                                (IncidentReportsTable.employeeId eq employeeId) and
                                (IncidentReportsTable.id eq reportId) and
                                (IncidentReportsTable.status eq
                                        IncidentReportStatus.DRAFT.name)
                    },
                ) {
                    it[IncidentReportsTable.status] =
                        IncidentReportStatus.SUBMITTED.name
                    it[IncidentReportsTable.submittedAt] =
                        now
                    it[IncidentReportsTable.updatedAt] =
                        now
                }

            if (updated == 0) {
                return@dbQuery null
            }

            findReportInTransaction(
                companyId = companyId,
                shiftId = shiftId,
                employeeId = employeeId,
                reportId = reportId,
            )
        }

    suspend fun countAttachments(
        companyId: UUID,
        shiftId: UUID,
        reportId: UUID,
    ): Long =
        dbQuery {
            IncidentReportAttachmentsTable
                .selectAll()
                .where {
                    (IncidentReportAttachmentsTable.companyId eq companyId) and
                            (IncidentReportAttachmentsTable.shiftId eq shiftId) and
                            (IncidentReportAttachmentsTable.incidentReportId eq
                                    reportId)
                }
                .count()
        }

    suspend fun addAttachment(
        attachmentId: UUID,
        companyId: UUID,
        shiftId: UUID,
        reportId: UUID,
        attachmentType: IncidentAttachmentType,
        originalFileName: String,
        storageKey: String,
        mimeType: String,
        fileSizeBytes: Long,
    ): IncidentAttachment =
        dbQuery {
            val now =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                )

            IncidentReportAttachmentsTable.insert {
                it[IncidentReportAttachmentsTable.id] =
                    attachmentId
                it[IncidentReportAttachmentsTable.companyId] =
                    companyId
                it[IncidentReportAttachmentsTable.shiftId] =
                    shiftId
                it[IncidentReportAttachmentsTable.incidentReportId] =
                    reportId
                it[IncidentReportAttachmentsTable.attachmentType] =
                    attachmentType.name
                it[IncidentReportAttachmentsTable.originalFileName] =
                    originalFileName
                it[IncidentReportAttachmentsTable.storageKey] =
                    storageKey
                it[IncidentReportAttachmentsTable.mimeType] =
                    mimeType
                it[IncidentReportAttachmentsTable.fileSizeBytes] =
                    fileSizeBytes
                it[IncidentReportAttachmentsTable.createdAt] =
                    now
            }

            IncidentAttachment(
                id = attachmentId,
                companyId = companyId,
                shiftId = shiftId,
                incidentReportId = reportId,
                attachmentType = attachmentType,
                originalFileName =
                    originalFileName,
                storageKey = storageKey,
                mimeType = mimeType,
                fileSizeBytes = fileSizeBytes,
                createdAt = now.toInstant(),
            )
        }

    /**
     * Global UUID lookup used only for idempotent mobile attachment creation.
     * Ownership is validated by MobileIncidentReportService before an existing
     * row is returned to the caller.
     */
    suspend fun findAttachmentById(
        attachmentId: UUID,
    ): IncidentAttachment? =
        dbQuery {
            IncidentReportAttachmentsTable
                .selectAll()
                .where {
                    IncidentReportAttachmentsTable.id eq
                            attachmentId
                }
                .singleOrNull()
                ?.toIncidentAttachment()
        }

    suspend fun findAttachment(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
        reportId: UUID,
        attachmentId: UUID,
    ): IncidentAttachment? =
        dbQuery {
            val ownsReport =
                IncidentReportsTable
                    .selectAll()
                    .where {
                        (IncidentReportsTable.companyId eq companyId) and
                                (IncidentReportsTable.shiftId eq shiftId) and
                                (IncidentReportsTable.employeeId eq employeeId) and
                                (IncidentReportsTable.id eq reportId)
                    }
                    .count() > 0

            if (!ownsReport) {
                return@dbQuery null
            }

            IncidentReportAttachmentsTable
                .selectAll()
                .where {
                    (IncidentReportAttachmentsTable.companyId eq companyId) and
                            (IncidentReportAttachmentsTable.shiftId eq shiftId) and
                            (IncidentReportAttachmentsTable.incidentReportId eq reportId) and
                            (IncidentReportAttachmentsTable.id eq attachmentId)
                }
                .singleOrNull()
                ?.toIncidentAttachment()
        }

    suspend fun deleteAttachment(
        companyId: UUID,
        shiftId: UUID,
        reportId: UUID,
        attachmentId: UUID,
    ): Boolean =
        dbQuery {
            IncidentReportAttachmentsTable
                .deleteWhere {
                    (IncidentReportAttachmentsTable.companyId eq companyId) and
                            (IncidentReportAttachmentsTable.shiftId eq shiftId) and
                            (IncidentReportAttachmentsTable.incidentReportId eq reportId) and
                            (IncidentReportAttachmentsTable.id eq attachmentId)
                } > 0
        }

    private fun findReportInTransaction(
        companyId: UUID,
        shiftId: UUID,
        employeeId: UUID,
        reportId: UUID,
    ): IncidentReportWithAttachments? {
        val report =
            IncidentReportsTable
                .selectAll()
                .where {
                    (IncidentReportsTable.companyId eq companyId) and
                            (IncidentReportsTable.shiftId eq shiftId) and
                            (IncidentReportsTable.employeeId eq employeeId) and
                            (IncidentReportsTable.id eq reportId)
                }
                .singleOrNull()
                ?.toIncidentReport()
                ?: return null

        return IncidentReportWithAttachments(
            report = report,
            attachments =
                findAttachmentsInTransaction(
                    companyId = companyId,
                    shiftId = shiftId,
                    reportId = reportId,
                ),
        )
    }

    private fun findAttachmentsInTransaction(
        companyId: UUID,
        shiftId: UUID,
        reportId: UUID,
    ): List<IncidentAttachment> =
        IncidentReportAttachmentsTable
            .selectAll()
            .where {
                (IncidentReportAttachmentsTable.companyId eq companyId) and
                        (IncidentReportAttachmentsTable.shiftId eq shiftId) and
                        (IncidentReportAttachmentsTable.incidentReportId eq
                                reportId)
            }
            .orderBy(
                IncidentReportAttachmentsTable.createdAt to
                        SortOrder.ASC,
            )
            .map { it.toIncidentAttachment() }

    private fun ResultRow.toIncidentReport() =
        IncidentReport(
            id = this[IncidentReportsTable.id],
            companyId =
                this[IncidentReportsTable.companyId],
            shiftId =
                this[IncidentReportsTable.shiftId],
            employeeId =
                this[IncidentReportsTable.employeeId],
            incidentType =
                IncidentType.valueOf(
                    this[
                        IncidentReportsTable.incidentType
                    ]
                ),
            severity =
                IncidentSeverity.valueOf(
                    this[
                        IncidentReportsTable.severity
                    ]
                ),
            status =
                IncidentReportStatus.valueOf(
                    this[
                        IncidentReportsTable.status
                    ]
                ),
            occurredAt =
                this[
                    IncidentReportsTable.occurredAt
                ].toInstant(),
            locationDetails =
                this[
                    IncidentReportsTable.locationDetails
                ],
            personsInvolved =
                this[
                    IncidentReportsTable.personsInvolved
                ],
            description =
                this[
                    IncidentReportsTable.description
                ],
            actionTaken =
                this[
                    IncidentReportsTable.actionTaken
                ],
            submittedAt =
                this[
                    IncidentReportsTable.submittedAt
                ]?.toInstant(),
            createdAt =
                this[
                    IncidentReportsTable.createdAt
                ].toInstant(),
            updatedAt =
                this[
                    IncidentReportsTable.updatedAt
                ].toInstant(),
        )

    private fun ResultRow.toIncidentAttachment() =
        IncidentAttachment(
            id =
                this[
                    IncidentReportAttachmentsTable.id
                ],
            companyId =
                this[
                    IncidentReportAttachmentsTable.companyId
                ],
            shiftId =
                this[
                    IncidentReportAttachmentsTable.shiftId
                ],
            incidentReportId =
                this[
                    IncidentReportAttachmentsTable.incidentReportId
                ],
            attachmentType =
                IncidentAttachmentType.valueOf(
                    this[
                        IncidentReportAttachmentsTable.attachmentType
                    ]
                ),
            originalFileName =
                this[
                    IncidentReportAttachmentsTable.originalFileName
                ],
            storageKey =
                this[
                    IncidentReportAttachmentsTable.storageKey
                ],
            mimeType =
                this[
                    IncidentReportAttachmentsTable.mimeType
                ],
            fileSizeBytes =
                this[
                    IncidentReportAttachmentsTable.fileSizeBytes
                ],
            createdAt =
                this[
                    IncidentReportAttachmentsTable.createdAt
                ].toInstant(),
        )
}
