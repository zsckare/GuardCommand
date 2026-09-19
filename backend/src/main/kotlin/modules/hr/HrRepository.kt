package com.modules.hr

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.sql.Connection
import java.time.LocalDate
import java.util.UUID

class HrRepository {
    private fun c(): Connection = TransactionManager.current().connection.connection as Connection
    suspend fun contacts(companyId: UUID, employeeId: UUID) = dbQuery {
        c().prepareStatement("SELECT * FROM hr_emergency_contacts WHERE company_id=? AND employee_id=? ORDER BY is_primary DESC,name")
            .use { s ->
                s.setObject(1, companyId); s.setObject(2, employeeId); s.executeQuery().use { r ->
                buildList {
                    while (r.next()) add(
                        EmergencyContactResponse(
                            r.getObject(
                                "id",
                                UUID::class.java
                            ).toString(),
                            employeeId.toString(),
                            r.getString("name"),
                            r.getString("relationship"),
                            r.getString("phone"),
                            r.getString("alternate_phone"),
                            r.getString("email"),
                            r.getBoolean("is_primary"),
                            r.getString("notes"),
                            r.getObject("created_at").toString()
                        )
                    )
                }
            }
            }
    }

    suspend fun addContact(companyId: UUID, employeeId: UUID, actor: UUID, r: SaveEmergencyContactRequest) = dbQuery {
        val id = UUID.randomUUID();
        val x =
            c(); if (r.isPrimary) x.prepareStatement("UPDATE hr_emergency_contacts SET is_primary=FALSE WHERE company_id=? AND employee_id=?")
        .use {
            it.setObject(1, companyId); it.setObject(
            2,
            employeeId
        ); it.executeUpdate()
        }; x.prepareStatement("INSERT INTO hr_emergency_contacts(id,company_id,employee_id,name,relationship,phone,alternate_phone,email,is_primary,notes,created_by_employee_id) VALUES(?,?,?,?,?,?,?,?,?,?,?)")
        .use {
            it.setObject(1, id); it.setObject(2, companyId); it.setObject(3, employeeId); it.setString(
            4,
            r.name
        ); it.setString(5, r.relationship); it.setString(6, r.phone); it.setString(
            7,
            r.alternatePhone
        ); it.setString(8, r.email); it.setBoolean(9, r.isPrimary); it.setString(10, r.notes); it.setObject(
            11,
            actor
        ); it.executeUpdate()
        }; id.toString()
    }

    suspend fun deleteContact(companyId: UUID, id: UUID) = dbQuery {
        c().prepareStatement("DELETE FROM hr_emergency_contacts WHERE company_id=? AND id=?")
            .use { it.setObject(1, companyId); it.setObject(2, id); it.executeUpdate() > 0 }
    }

    suspend fun addDocument(
        companyId: UUID,
        employeeId: UUID,
        actor: UUID,
        category: String,
        title: String,
        description: String?,
        issued: LocalDate?,
        signed: LocalDate?,
        expires: LocalDate?,
        key: String,
        file: String,
        content: String?
    ) = dbQuery {
        val id =
            UUID.randomUUID(); c().prepareStatement("INSERT INTO hr_employee_documents(id,company_id,employee_id,category,title,description,issued_date,signed_date,expiration_date,storage_key,original_file_name,content_type,created_by_employee_id) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)")
        .use {
            it.setObject(1, id); it.setObject(2, companyId); it.setObject(3, employeeId); it.setString(
            4,
            category
        ); it.setString(5, title); it.setString(6, description); it.setObject(7, issued); it.setObject(
            8,
            signed
        ); it.setObject(9, expires); it.setString(10, key); it.setString(11, file); it.setString(
            12,
            content
        ); it.setObject(13, actor); it.executeUpdate()
        }; id
    }

    suspend fun documents(companyId: UUID, employeeId: UUID) = dbQuery {
        c().prepareStatement("SELECT d.*,concat(e.first_name,' ',e.last_name) creator FROM hr_employee_documents d LEFT JOIN employees e ON e.id=d.created_by_employee_id WHERE d.company_id=? AND d.employee_id=? ORDER BY d.created_at DESC")
            .use { s ->
                s.setObject(1, companyId); s.setObject(2, employeeId); s.executeQuery().use { r ->
                buildList {
                    while (r.next()) add(
                        HrDocumentResponse(
                            r.getObject("id", UUID::class.java).toString(),
                            employeeId.toString(),
                            r.getString("category"),
                            r.getString("title"),
                            r.getString("description"),
                            r.getObject("issued_date")?.toString(),
                            r.getObject("signed_date")?.toString(),
                            r.getObject("expiration_date")?.toString(),
                            r.getString("original_file_name"),
                            r.getString("content_type"),
                            r.getBoolean("archived"),
                            r.getString("creator"),
                            r.getObject("created_at").toString()
                        )
                    )
                }
            }
            }
    }

    suspend fun documentFile(companyId: UUID, id: UUID) = dbQuery {
        c().prepareStatement("SELECT storage_key,original_file_name,content_type FROM hr_employee_documents WHERE company_id=? AND id=?")
            .use { s ->
                s.setObject(1, companyId); s.setObject(2, id); s.executeQuery().use { r ->
                if (r.next()) Triple(
                    r.getString(1),
                    r.getString(2),
                    r.getString(3) ?: "application/octet-stream"
                ) else null
            }
            }
    }

    suspend fun archiveDocument(companyId: UUID, id: UUID) = dbQuery {
        c().prepareStatement("UPDATE hr_employee_documents SET archived=TRUE,updated_at=NOW() WHERE company_id=? AND id=?")
            .use { it.setObject(1, companyId); it.setObject(2, id); it.executeUpdate() > 0 }
    }

    suspend fun history(companyId: UUID, employeeId: UUID) = dbQuery {
        c().prepareStatement("SELECT h.*,concat(e.first_name,' ',e.last_name) creator FROM hr_employment_history h LEFT JOIN employees e ON e.id=h.created_by_employee_id WHERE h.company_id=? AND h.employee_id=? ORDER BY effective_date DESC,created_at DESC")
            .use { s ->
                s.setObject(1, companyId); s.setObject(2, employeeId); s.executeQuery().use { r ->
                buildList {
                    while (r.next()) add(
                        EmploymentHistoryResponse(
                            r.getObject(
                                "id",
                                UUID::class.java
                            ).toString(),
                            employeeId.toString(),
                            r.getString("event_type"),
                            r.getObject("effective_date").toString(),
                            r.getString("previous_value"),
                            r.getString("new_value"),
                            r.getString("reason"),
                            r.getString("notes"),
                            r.getString("creator"),
                            r.getObject("created_at").toString()
                        )
                    )
                }
            }
            }
    }

    suspend fun addHistory(companyId: UUID, employeeId: UUID, actor: UUID, r: CreateEmploymentHistoryRequest) =
        dbQuery {
            val id =
                UUID.randomUUID(); c().prepareStatement("INSERT INTO hr_employment_history(id,company_id,employee_id,event_type,effective_date,previous_value,new_value,reason,notes,created_by_employee_id) VALUES(?,?,?,?,?,?,?,?,?,?)")
            .use {
                it.setObject(1, id); it.setObject(2, companyId); it.setObject(3, employeeId); it.setString(
                4,
                r.eventType
            ); it.setObject(5, LocalDate.parse(r.effectiveDate)); it.setString(6, r.previousValue); it.setString(
                7,
                r.newValue
            ); it.setString(8, r.reason); it.setString(9, r.notes); it.setObject(10, actor); it.executeUpdate()
            }; id.toString()
        }

    suspend fun notes(companyId: UUID, employeeId: UUID) = dbQuery {
        c().prepareStatement("SELECT n.*,concat(e.first_name,' ',e.last_name) creator FROM hr_employee_notes n LEFT JOIN employees e ON e.id=n.created_by_employee_id WHERE n.company_id=? AND n.employee_id=? ORDER BY n.created_at DESC")
            .use { s ->
                s.setObject(1, companyId); s.setObject(2, employeeId); s.executeQuery().use { r ->
                buildList {
                    while (r.next()) add(
                        HrNoteResponse(
                            r.getObject("id", UUID::class.java).toString(),
                            employeeId.toString(),
                            r.getString("category"),
                            r.getString("note"),
                            r.getString("creator"),
                            r.getObject("created_at").toString(),
                            r.getObject("updated_at").toString()
                        )
                    )
                }
            }
            }
    }

    suspend fun addNote(companyId: UUID, employeeId: UUID, actor: UUID, r: CreateHrNoteRequest) = dbQuery {
        val id =
            UUID.randomUUID(); c().prepareStatement("INSERT INTO hr_employee_notes(id,company_id,employee_id,category,note,created_by_employee_id) VALUES(?,?,?,?,?,?)")
        .use {
            it.setObject(1, id); it.setObject(2, companyId); it.setObject(3, employeeId); it.setString(
            4,
            r.category
        ); it.setString(5, r.note); it.setObject(6, actor); it.executeUpdate()
        }; id.toString()
    }

    suspend fun actions(companyId: UUID, employeeId: UUID) = dbQuery {
        c().prepareStatement("SELECT a.*,concat(e.first_name,' ',e.last_name) creator FROM hr_corrective_actions a LEFT JOIN employees e ON e.id=a.created_by_employee_id WHERE a.company_id=? AND a.employee_id=? ORDER BY action_date DESC")
            .use { s ->
                s.setObject(1, companyId); s.setObject(2, employeeId); s.executeQuery().use { r ->
                buildList {
                    while (r.next()) add(
                        CorrectiveActionResponse(
                            r.getObject(
                                "id",
                                UUID::class.java
                            ).toString(),
                            employeeId.toString(),
                            r.getString("action_type"),
                            r.getObject("incident_date")?.toString(),
                            r.getObject("action_date").toString(),
                            r.getString("status"),
                            r.getString("description"),
                            r.getString("corrective_plan"),
                            r.getBoolean("acknowledged"),
                            r.getObject("acknowledged_date")?.toString(),
                            r.getString("storage_key") != null,
                            r.getString("original_file_name"),
                            r.getString("creator"),
                            r.getObject("created_at").toString()
                        )
                    )
                }
            }
            }
    }

    suspend fun addAction(companyId: UUID, employeeId: UUID, actor: UUID, r: CreateCorrectiveActionRequest) = dbQuery {
        val id =
            UUID.randomUUID(); c().prepareStatement("INSERT INTO hr_corrective_actions(id,company_id,employee_id,action_type,incident_date,action_date,description,corrective_plan,created_by_employee_id) VALUES(?,?,?,?,?,?,?,?,?)")
        .use {
            it.setObject(1, id); it.setObject(2, companyId); it.setObject(3, employeeId); it.setString(
            4,
            r.actionType
        ); it.setObject(5, r.incidentDate?.let(LocalDate::parse)); it.setObject(
            6,
            LocalDate.parse(r.actionDate)
        ); it.setString(7, r.description); it.setString(8, r.correctivePlan); it.setObject(9, actor); it.executeUpdate()
        }; id.toString()
    }

    suspend fun updateAction(companyId: UUID, id: UUID, r: UpdateCorrectiveActionRequest) = dbQuery {
        c().prepareStatement("UPDATE hr_corrective_actions SET status=?,acknowledged=?,acknowledged_date=?,description=?,corrective_plan=?,updated_at=NOW() WHERE company_id=? AND id=?")
            .use {
                it.setString(1, r.status); it.setBoolean(2, r.acknowledged); it.setObject(
                3,
                r.acknowledgedDate?.let(LocalDate::parse)
            ); it.setString(4, r.description); it.setString(5, r.correctivePlan); it.setObject(
                6,
                companyId
            ); it.setObject(7, id); it.executeUpdate() > 0
            }
    }

    suspend fun dashboard(companyId: UUID) = dbQuery {
        val q =
            """SELECT (SELECT count(*) FROM employees WHERE company_id=? AND is_deleted=FALSE AND status='ACTIVE'),(SELECT count(*) FROM employees WHERE company_id=? AND hire_date>=CURRENT_DATE-30),(SELECT count(*) FROM employees WHERE company_id=? AND termination_date>=CURRENT_DATE-30),(SELECT count(*) FROM hr_employee_documents WHERE company_id=? AND archived=FALSE AND expiration_date BETWEEN CURRENT_DATE AND CURRENT_DATE+30),(SELECT count(*) FROM hr_employee_documents WHERE company_id=? AND archived=FALSE AND expiration_date<CURRENT_DATE),(SELECT count(*) FROM compliance_employee_credentials WHERE company_id=? AND status='ACTIVE' AND expiration_date BETWEEN CURRENT_DATE AND CURRENT_DATE+30),(SELECT count(*) FROM compliance_employee_credentials WHERE company_id=? AND status='ACTIVE' AND expiration_date<CURRENT_DATE),(SELECT count(*) FROM training_employee_assignments WHERE company_id=? AND status IN('ASSIGNED','IN_PROGRESS') AND due_date<CURRENT_DATE),(SELECT count(*) FROM training_employee_assignments WHERE company_id=? AND status='COMPLETED' AND expiration_date BETWEEN CURRENT_DATE AND CURRENT_DATE+30),(SELECT count(*) FROM hr_corrective_actions WHERE company_id=? AND status<>'CLOSED')"""; c().prepareStatement(
        q
    ).use { s ->
        for (i in 1..10) s.setObject(i, companyId); s.executeQuery().use { r ->
        r.next(); HrDashboardResponse(
        r.getInt(1),
        r.getInt(2),
        r.getInt(3),
        r.getInt(4),
        r.getInt(5),
        r.getInt(6),
        r.getInt(7),
        r.getInt(8),
        r.getInt(9),
        r.getInt(10)
    )
    }
    }
    }

    suspend fun timeline(companyId: UUID, employeeId: UUID) = dbQuery {
        val sql =
            """SELECT id::text,effective_date::text d,'EMPLOYMENT' t,event_type title,COALESCE(reason,new_value) detail FROM hr_employment_history WHERE company_id=? AND employee_id=? UNION ALL SELECT id::text,created_at::date::text,'NOTE','HR Note',category FROM hr_employee_notes WHERE company_id=? AND employee_id=? UNION ALL SELECT id::text,action_date::text,'CORRECTIVE_ACTION',action_type,description FROM hr_corrective_actions WHERE company_id=? AND employee_id=? UNION ALL SELECT id::text,created_at::date::text,'DOCUMENT',title,category FROM hr_employee_documents WHERE company_id=? AND employee_id=? ORDER BY d DESC LIMIT 200"""; c().prepareStatement(
        sql
    ).use { s ->
        var i = 1; repeat(4) { s.setObject(i++, companyId); s.setObject(i++, employeeId) }; s.executeQuery().use { r ->
        buildList {
            while (r.next()) add(
                TimelineItemResponse(
                    r.getString(1),
                    r.getString(2),
                    r.getString(3),
                    r.getString(4),
                    r.getString(5)
                )
            )
        }
    }
    }
    }
}
