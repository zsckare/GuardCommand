package com.modules.training

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.math.BigDecimal
import java.sql.Connection
import java.sql.ResultSet
import java.time.LocalDate
import java.util.UUID

class TrainingRepository {
    suspend fun listCourses(companyId: UUID): List<TrainingCourseResponse> = dbQuery {
        currentConnection().prepareStatement("SELECT * FROM training_courses WHERE company_id=? ORDER BY active DESC, name")
            .use { s ->
                s.setObject(1, companyId); s.executeQuery()
                .use { r -> buildList { while (r.next()) add(r.toCourse()) } }
            }
    }

    suspend fun createCourse(
        companyId: UUID,
        code: String,
        name: String,
        description: String?,
        validityDays: Int?,
        warningDays: Int
    ): TrainingCourseResponse = dbQuery {
        val c = currentConnection();
        val id =
            UUID.randomUUID(); c.prepareStatement("INSERT INTO training_courses(id,company_id,code,name,description,validity_days,warning_days_before_expiration) VALUES(?,?,?,?,?,?,?)")
        .use { s ->
            s.setObject(1, id); s.setObject(2, companyId); s.setString(3, code); s.setString(
            4,
            name
        ); s.setString(5, description); if (validityDays == null) s.setNull(
            6,
            java.sql.Types.INTEGER
        ) else s.setInt(6, validityDays); s.setInt(7, warningDays); s.executeUpdate()
        }; findCourse(c, companyId, id)!!
    }

    suspend fun listEmployeeTraining(companyId: UUID, employeeId: UUID): List<EmployeeTrainingResponse> = dbQuery {
        currentConnection().prepareStatement(assignmentSql("WHERE a.company_id=? AND a.employee_id=? ORDER BY c.name, a.assigned_date DESC"))
            .use { s ->
                s.setObject(1, companyId); s.setObject(2, employeeId); s.executeQuery()
                .use { r -> buildList { while (r.next()) add(r.toAssignment()) } }
            }
    }

    suspend fun assign(
        companyId: UUID,
        actor: UUID,
        employeeId: UUID,
        courseId: UUID,
        assignedDate: LocalDate,
        dueDate: LocalDate?,
        provider: String?,
        notes: String?
    ): EmployeeTrainingResponse = dbQuery {
        val c = currentConnection(); require(
        findCourse(
            c,
            companyId,
            courseId
        ) != null
    ) { "Training Course not found." };
        val id =
            UUID.randomUUID(); c.prepareStatement("INSERT INTO training_employee_assignments(id,company_id,employee_id,course_id,assigned_date,due_date,provider,notes,created_by_employee_id) VALUES(?,?,?,?,?,?,?,?,?)")
        .use { s ->
            s.setObject(1, id); s.setObject(2, companyId); s.setObject(3, employeeId); s.setObject(
            4,
            courseId
        ); s.setObject(5, assignedDate); s.setObject(6, dueDate); s.setString(7, provider); s.setString(
            8,
            notes
        ); s.setObject(9, actor); s.executeUpdate()
        }; findAssignment(c, companyId, id)!!
    }

    suspend fun updateAssignment(
        companyId: UUID,
        id: UUID,
        status: String,
        started: LocalDate?,
        completed: LocalDate?,
        expiration: LocalDate?,
        score: BigDecimal?,
        provider: String?,
        notes: String?
    ): EmployeeTrainingResponse? = dbQuery {
        val c =
            currentConnection(); c.prepareStatement("UPDATE training_employee_assignments SET status=?,started_date=?,completed_date=?,expiration_date=?,score=?,provider=?,notes=?,updated_at=NOW() WHERE company_id=? AND id=?")
        .use { s ->
            s.setString(1, status); s.setObject(2, started); s.setObject(3, completed); s.setObject(
            4,
            expiration
        ); s.setBigDecimal(5, score); s.setString(6, provider); s.setString(7, notes); s.setObject(
            8,
            companyId
        ); s.setObject(9, id); if (s.executeUpdate() == 0) return@dbQuery null
        }; findAssignment(c, companyId, id)
    }

    suspend fun listRequirements(companyId: UUID): List<TrainingRequirementResponse> = dbQuery {
        currentConnection().prepareStatement(requirementSql("WHERE r.company_id=? ORDER BY c.name")).use { s ->
            s.setObject(1, companyId); s.executeQuery()
            .use { rs -> buildList { while (rs.next()) add(rs.toRequirement()) } }
        }
    }

    suspend fun createRequirement(
        companyId: UUID,
        actor: UUID,
        courseId: UUID,
        locationId: UUID?,
        siteId: UUID?,
        level: String
    ): TrainingRequirementResponse = dbQuery {
        val c = currentConnection();
        val id =
            UUID.randomUUID(); c.prepareStatement("INSERT INTO training_assignment_requirements(id,company_id,course_id,location_id,site_id,requirement_level,created_by_employee_id) VALUES(?,?,?,?,?,?,?)")
        .use { s ->
            s.setObject(1, id); s.setObject(2, companyId); s.setObject(3, courseId); s.setObject(
            4,
            locationId
        ); s.setObject(5, siteId); s.setString(6, level); s.setObject(7, actor); s.executeUpdate()
        }; c.prepareStatement(requirementSql("WHERE r.company_id=? AND r.id=?")).use { s ->
        s.setObject(1, companyId); s.setObject(2, id); s.executeQuery().use { rs -> rs.next(); rs.toRequirement() }
    }
    }

    suspend fun missingRequiredTraining(
        companyId: UUID,
        employeeId: UUID,
        locationId: UUID,
        siteId: UUID?,
        shiftDate: LocalDate
    ): List<MissingTrainingReason> = dbQuery {
        val c = currentConnection();
        val scope =
            if (siteId != null) "(r.site_id=? OR (r.site_id IS NULL AND r.location_id=?))" else "(r.site_id IS NULL AND r.location_id=?)"
        val sql =
            """SELECT c.id,c.name FROM training_assignment_requirements r JOIN training_courses c ON c.id=r.course_id AND c.company_id=r.company_id WHERE r.company_id=? AND r.requirement_level='REQUIRED' AND c.active=TRUE AND $scope AND NOT EXISTS (SELECT 1 FROM training_employee_assignments a WHERE a.company_id=r.company_id AND a.employee_id=? AND a.course_id=r.course_id AND a.status IN ('COMPLETED','WAIVED') AND (a.expiration_date IS NULL OR a.expiration_date>=?)) ORDER BY c.name"""
        c.prepareStatement(sql).use { s ->
            var i = 1; s.setObject(i++, companyId); if (siteId != null) {
            s.setObject(i++, siteId); s.setObject(i++, locationId)
        } else {
            s.setObject(i++, locationId)
        }; s.setObject(i++, employeeId); s.setObject(i, shiftDate); s.executeQuery().use { r ->
            buildList {
                while (r.next()) add(
                    MissingTrainingReason(
                        r.getObject(1, UUID::class.java).toString(), r.getString(2), "TRAINING_REQUIRED"
                    )
                )
            }
        }
        }
    }

    suspend fun dashboard(companyId: UUID): TrainingDashboardResponse = dbQuery {
        val c = currentConnection();
        val counts =
            c.prepareStatement("""SELECT COUNT(*) FILTER (WHERE status IN ('ASSIGNED','IN_PROGRESS')), COUNT(*) FILTER (WHERE status IN ('ASSIGNED','IN_PROGRESS') AND due_date<CURRENT_DATE), COUNT(*) FILTER (WHERE status='COMPLETED' AND expiration_date BETWEEN CURRENT_DATE AND CURRENT_DATE+30), COUNT(*) FILTER (WHERE status='COMPLETED' AND expiration_date<CURRENT_DATE) FROM training_employee_assignments WHERE company_id=?""")
                .use { s ->
                    s.setObject(1, companyId); s.executeQuery()
                    .use { r -> r.next(); listOf(r.getInt(1), r.getInt(2), r.getInt(3), r.getInt(4)) }
                }
        val issues =
            c.prepareStatement("""SELECT a.employee_id, CONCAT(e.first_name,' ',e.last_name), c.id,c.name, CASE WHEN a.status IN ('ASSIGNED','IN_PROGRESS') AND a.due_date<CURRENT_DATE THEN 'OVERDUE' WHEN a.status='COMPLETED' AND a.expiration_date<CURRENT_DATE THEN 'EXPIRED' ELSE 'EXPIRING' END, a.due_date,a.expiration_date FROM training_employee_assignments a JOIN employees e ON e.id=a.employee_id JOIN training_courses c ON c.id=a.course_id WHERE a.company_id=? AND ((a.status IN ('ASSIGNED','IN_PROGRESS') AND a.due_date<CURRENT_DATE) OR (a.status='COMPLETED' AND a.expiration_date<=CURRENT_DATE+30)) ORDER BY COALESCE(a.due_date,a.expiration_date) LIMIT 100""")
                .use { s ->
                    s.setObject(1, companyId); s.executeQuery().use { r ->
                    buildList {
                        while (r.next()) add(
                            TrainingIssueResponse(
                                r.getObject(1, UUID::class.java).toString(),
                                r.getString(2),
                                r.getObject(3, UUID::class.java).toString(),
                                r.getString(4),
                                r.getString(5),
                                r.getObject(6, LocalDate::class.java)?.toString(),
                                r.getObject(7, LocalDate::class.java)?.toString()
                            )
                        )
                    }
                }
                }
        TrainingDashboardResponse(counts[0], counts[1], counts[2], counts[3], issues)
    }

    suspend fun findDocument(companyId: UUID, id: UUID): TrainingDocumentRecord? = dbQuery {
        currentConnection().prepareStatement("SELECT id,storage_key,original_file_name,content_type FROM training_employee_assignments WHERE company_id=? AND id=?")
            .use { s ->
                s.setObject(1, companyId); s.setObject(2, id); s.executeQuery().use { r ->
                if (!r.next()) null else TrainingDocumentRecord(
                    id,
                    r.getString(2),
                    r.getString(3),
                    r.getString(4)
                )
            }
            }
    }

    suspend fun attachDocument(
        companyId: UUID,
        id: UUID,
        key: String,
        name: String,
        type: String
    ): EmployeeTrainingResponse? = dbQuery {
        val c =
            currentConnection(); c.prepareStatement("UPDATE training_employee_assignments SET storage_key=?,original_file_name=?,content_type=?,updated_at=NOW() WHERE company_id=? AND id=?")
        .use { s ->
            s.setString(1, key); s.setString(2, name); s.setString(3, type); s.setObject(
            4,
            companyId
        ); s.setObject(5, id); if (s.executeUpdate() == 0) return@dbQuery null
        }; findAssignment(c, companyId, id)
    }

    suspend fun clearDocument(companyId: UUID, id: UUID): EmployeeTrainingResponse? = dbQuery {
        val c =
            currentConnection(); c.prepareStatement("UPDATE training_employee_assignments SET storage_key=NULL,original_file_name=NULL,content_type=NULL,updated_at=NOW() WHERE company_id=? AND id=?")
        .use { s ->
            s.setObject(1, companyId); s.setObject(
            2,
            id
        ); if (s.executeUpdate() == 0) return@dbQuery null
        }; findAssignment(c, companyId, id)
    }

    private fun currentConnection() = TransactionManager.current().connection.connection as Connection
    private fun findCourse(c: Connection, companyId: UUID, id: UUID) =
        c.prepareStatement("SELECT * FROM training_courses WHERE company_id=? AND id=?").use { s ->
            s.setObject(1, companyId); s.setObject(2, id); s.executeQuery()
            .use { r -> if (r.next()) r.toCourse() else null }
        }

    private fun findAssignment(c: Connection, companyId: UUID, id: UUID) =
        c.prepareStatement(assignmentSql("WHERE a.company_id=? AND a.id=?")).use { s ->
            s.setObject(1, companyId); s.setObject(2, id); s.executeQuery()
            .use { r -> if (r.next()) r.toAssignment() else null }
        }

    private fun assignmentSql(where: String) =
        """SELECT a.*,c.code course_code,c.name course_name FROM training_employee_assignments a JOIN training_courses c ON c.id=a.course_id AND c.company_id=a.company_id $where"""

    private fun requirementSql(where: String) =
        """SELECT r.*,c.code course_code,c.name course_name FROM training_assignment_requirements r JOIN training_courses c ON c.id=r.course_id AND c.company_id=r.company_id $where"""

    private fun ResultSet.toCourse() = TrainingCourseResponse(
        getObject("id", UUID::class.java).toString(),
        getString("code"),
        getString("name"),
        getString("description"),
        getObject("validity_days") as Int?,
        getInt("warning_days_before_expiration"),
        getBoolean("active")
    )

    private fun ResultSet.toAssignment(): EmployeeTrainingResponse {
        val status = getString("status");
        val exp = getObject("expiration_date", LocalDate::class.java);
        val due = getObject("due_date", LocalDate::class.java);
        val effective = when {
            status == "COMPLETED" && exp != null && exp.isBefore(LocalDate.now()) -> "EXPIRED"; status in setOf(
                "ASSIGNED",
                "IN_PROGRESS"
            ) && due != null && due.isBefore(LocalDate.now()) -> "OVERDUE"; else -> status
        }; return EmployeeTrainingResponse(
            getObject("id", UUID::class.java).toString(),
            getObject("employee_id", UUID::class.java).toString(),
            getObject("course_id", UUID::class.java).toString(),
            getString("course_code"),
            getString("course_name"),
            getObject("assigned_date", LocalDate::class.java).toString(),
            due?.toString(),
            getObject("started_date", LocalDate::class.java)?.toString(),
            getObject("completed_date", LocalDate::class.java)?.toString(),
            exp?.toString(),
            status,
            effective,
            getBigDecimal("score")?.stripTrailingZeros()?.toPlainString(),
            getString("provider"),
            getString("notes"),
            getString("original_file_name"),
            getString("content_type"),
            !getString("storage_key").isNullOrBlank()
        )
    }

    private fun ResultSet.toRequirement() = TrainingRequirementResponse(
        getObject("id", UUID::class.java).toString(),
        getObject("course_id", UUID::class.java).toString(),
        getString("course_code"),
        getString("course_name"),
        getObject("location_id", UUID::class.java)?.toString(),
        getObject("site_id", UUID::class.java)?.toString(),
        getString("requirement_level")
    )
}
