package com.modules.operations.commandcenter

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.sql.Connection
import java.time.OffsetDateTime
import java.util.UUID

class CommandCenterRepository {
    suspend fun findWorkflowAttention(
        companyId: UUID,
        branchIds: List<UUID>,
    ): List<CommandCenterAttentionItemResponse> = dbQuery {
        if (branchIds.isEmpty()) return@dbQuery emptyList()
        val connection = currentConnection()
        val placeholders = branchIds.joinToString(",") { "?" }
        val items = mutableListOf<CommandCenterAttentionItemResponse>()

        connection.prepareStatement(
            """
            SELECT r.id, r.shift_id, e.id AS employee_id,
                   CONCAT(e.first_name, ' ', e.last_name) AS employee_name,
                   c.name AS client_name, l.name AS location_name, si.name AS site_name,
                   r.requested_at
            FROM open_shift_requests r
            JOIN shifts s ON s.id = r.shift_id
            JOIN employees e ON e.id = r.employee_id
            JOIN clients c ON c.id = s.client_id
            JOIN locations l ON l.id = s.location_id
            LEFT JOIN sites si ON si.id = s.site_id
            WHERE r.company_id = ?
              AND r.status = 'REQUESTED'
              AND s.branch_id IN ($placeholders)
            ORDER BY r.requested_at
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            branchIds.forEachIndexed { index, id -> statement.setObject(index + 2, id) }
            statement.executeQuery().use { result ->
                while (result.next()) {
                    items += CommandCenterAttentionItemResponse(
                        id = result.getObject("id", UUID::class.java).toString(),
                        type = "OPEN_SHIFT_REQUEST",
                        severity = "WARNING",
                        title = "Open Shift request awaiting decision",
                        description = "${result.getString("employee_name")} requested an Open Shift.",
                        shiftId = result.getObject("shift_id", UUID::class.java).toString(),
                        employeeId = result.getObject("employee_id", UUID::class.java).toString(),
                        employeeName = result.getString("employee_name"),
                        clientName = result.getString("client_name"),
                        locationName = result.getString("location_name"),
                        siteName = result.getString("site_name"),
                        occurredAt = result.getObject("requested_at", OffsetDateTime::class.java).toInstant().toString(),
                        actionPath = "/operations/open-shift-requests",
                    )
                }
            }
        }

        connection.prepareStatement(
            """
            SELECT sw.id, sw.shift_id,
                   req.id AS requester_id,
                   CONCAT(req.first_name, ' ', req.last_name) AS requester_name,
                   acc.id AS accepted_id,
                   CONCAT(acc.first_name, ' ', acc.last_name) AS accepted_name,
                   c.name AS client_name, l.name AS location_name, si.name AS site_name,
                   sw.updated_at
            FROM shift_swap_requests sw
            JOIN shifts s ON s.id = sw.shift_id
            JOIN employees req ON req.id = sw.requested_by_employee_id
            LEFT JOIN employees acc ON acc.id = sw.accepted_by_employee_id
            JOIN clients c ON c.id = s.client_id
            JOIN locations l ON l.id = s.location_id
            LEFT JOIN sites si ON si.id = s.site_id
            WHERE sw.company_id = ?
              AND sw.status = 'ACCEPTED'
              AND s.branch_id IN ($placeholders)
            ORDER BY sw.updated_at
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            branchIds.forEachIndexed { index, id -> statement.setObject(index + 2, id) }
            statement.executeQuery().use { result ->
                while (result.next()) {
                    items += CommandCenterAttentionItemResponse(
                        id = result.getObject("id", UUID::class.java).toString(),
                        type = "SHIFT_SWAP",
                        severity = "WARNING",
                        title = "Shift Swap awaiting approval",
                        description = "${result.getString("requester_name")} → ${result.getString("accepted_name") ?: "replacement"}",
                        shiftId = result.getObject("shift_id", UUID::class.java).toString(),
                        employeeId = result.getObject("accepted_id", UUID::class.java)?.toString(),
                        employeeName = result.getString("accepted_name"),
                        clientName = result.getString("client_name"),
                        locationName = result.getString("location_name"),
                        siteName = result.getString("site_name"),
                        occurredAt = result.getObject("updated_at", OffsetDateTime::class.java).toInstant().toString(),
                        actionPath = "/operations/shift-swaps",
                    )
                }
            }
        }

        items
    }

    suspend fun findComplianceRisks(
        companyId: UUID,
        branchIds: List<UUID>,
    ): List<CommandCenterAttentionItemResponse> = dbQuery {
        if (branchIds.isEmpty()) return@dbQuery emptyList()
        val placeholders = branchIds.joinToString(",") { "?" }
        currentConnection().prepareStatement(
            """
            SELECT DISTINCT
                e.id AS employee_id,
                CONCAT(e.first_name, ' ', e.last_name) AS employee_name,
                ct.name AS credential_name,
                ec.expiration_date,
                s.id AS shift_id,
                c.name AS client_name,
                l.name AS location_name,
                si.name AS site_name,
                s.start_local_datetime
            FROM shifts s
            JOIN employees e ON e.id = s.employee_id
            JOIN clients c ON c.id = s.client_id
            JOIN locations l ON l.id = s.location_id
            LEFT JOIN sites si ON si.id = s.site_id
            JOIN compliance_assignment_requirements ar
              ON ar.company_id = s.company_id
             AND ar.requirement_level = 'REQUIRED'
             AND (ar.site_id = s.site_id OR (ar.site_id IS NULL AND ar.location_id = s.location_id))
            JOIN compliance_credential_types ct ON ct.id = ar.credential_type_id
            LEFT JOIN compliance_employee_credentials ec
              ON ec.company_id = s.company_id
             AND ec.employee_id = s.employee_id
             AND ec.credential_type_id = ar.credential_type_id
             AND ec.status = 'ACTIVE'
            WHERE s.company_id = ?
              AND s.branch_id IN ($placeholders)
              AND s.employee_id IS NOT NULL
              AND s.publication_status = 'PUBLISHED'
              AND s.lifecycle_status = 'ACTIVE'
              AND s.start_local_datetime >= (NOW() AT TIME ZONE COALESCE(NULLIF(l.timezone, ''), 'UTC'))
              AND s.start_local_datetime <  (NOW() AT TIME ZONE COALESCE(NULLIF(l.timezone, ''), 'UTC')) + INTERVAL '14 days'
              AND (ec.id IS NULL OR (ct.requires_expiration AND (ec.expiration_date IS NULL OR ec.expiration_date < s.start_local_datetime::date)))
            ORDER BY s.start_local_datetime
            LIMIT 100
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            branchIds.forEachIndexed { index, id -> statement.setObject(index + 2, id) }
            statement.executeQuery().use { result ->
                buildList {
                    var index = 0
                    while (result.next()) {
                        index++
                        val employeeName = result.getString("employee_name")
                        val credential = result.getString("credential_name")
                        add(
                            CommandCenterAttentionItemResponse(
                                id = "compliance-${result.getObject("shift_id", UUID::class.java)}-${result.getObject("employee_id", UUID::class.java)}-$index",
                                type = "COMPLIANCE",
                                severity = "CRITICAL",
                                title = "Compliance blocks upcoming Shift",
                                description = "$employeeName is missing a valid $credential.",
                                shiftId = result.getObject("shift_id", UUID::class.java).toString(),
                                employeeId = result.getObject("employee_id", UUID::class.java).toString(),
                                employeeName = employeeName,
                                clientName = result.getString("client_name"),
                                locationName = result.getString("location_name"),
                                siteName = result.getString("site_name"),
                                occurredAt = result.getObject("start_local_datetime", java.time.LocalDateTime::class.java).toString(),
                                actionPath = "/employees/${result.getObject("employee_id", UUID::class.java)}/credentials",
                            ),
                        )
                    }
                }
            }
        }
    }

    suspend fun findRecentFeed(
        companyId: UUID,
        branchIds: List<UUID>,
    ): List<CommandCenterFeedItemResponse> = dbQuery {
        if (branchIds.isEmpty()) return@dbQuery emptyList()
        val placeholders = branchIds.joinToString(",") { "?" }
        val sql = """
            SELECT * FROM (
                SELECT
                    'incident-' || i.id::text AS id,
                    'INCIDENT' AS type,
                    'Incident submitted' AS title,
                    i.incident_type || ' · ' || i.severity AS description,
                    COALESCE(i.submitted_at, i.occurred_at) AS occurred_at,
                    CONCAT(e.first_name, ' ', e.last_name) AS employee_name,
                    c.name AS client_name,
                    l.name AS location_name,
                    '/operations/shift-activity/' || s.id::text AS action_path
                FROM incident_reports i
                JOIN shifts s ON s.id = i.shift_id
                JOIN employees e ON e.id = i.employee_id
                JOIN clients c ON c.id = s.client_id
                JOIN locations l ON l.id = s.location_id
                WHERE i.company_id = ? AND s.branch_id IN ($placeholders) AND i.status = 'SUBMITTED'
                  AND COALESCE(i.submitted_at, i.occurred_at) >= NOW() - INTERVAL '24 hours'

                UNION ALL

                SELECT
                    'patrol-' || p.id::text,
                    'PATROL',
                    'Patrol completed',
                    p.name,
                    p.completed_at,
                    CONCAT(e.first_name, ' ', e.last_name),
                    c.name,
                    l.name,
                    '/operations/shift-activity/' || s.id::text
                FROM shift_patrols p
                JOIN shifts s ON s.id = p.shift_id
                LEFT JOIN employees e ON e.id = s.employee_id
                JOIN clients c ON c.id = s.client_id
                JOIN locations l ON l.id = s.location_id
                WHERE p.company_id = ? AND s.branch_id IN ($placeholders) AND p.status = 'COMPLETED'
                  AND p.completed_at >= NOW() - INTERVAL '24 hours'

                UNION ALL

                SELECT
                    'clockin-' || s.id::text,
                    'CLOCK_IN',
                    'Employee clocked in',
                    NULL,
                    s.employee_clockin_utc,
                    CONCAT(e.first_name, ' ', e.last_name),
                    c.name,
                    l.name,
                    '/operations/shift-activity/' || s.id::text
                FROM shifts s
                JOIN employees e ON e.id = s.employee_id
                JOIN clients c ON c.id = s.client_id
                JOIN locations l ON l.id = s.location_id
                WHERE s.company_id = ? AND s.branch_id IN ($placeholders)
                  AND s.employee_clockin_utc >= NOW() - INTERVAL '24 hours'
            ) feed
            ORDER BY occurred_at DESC
            LIMIT 75
        """.trimIndent()
        currentConnection().prepareStatement(sql).use { statement ->
            var parameter = 1
            repeat(3) {
                statement.setObject(parameter++, companyId)
                branchIds.forEach { id -> statement.setObject(parameter++, id) }
            }
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(CommandCenterFeedItemResponse(
                            id = result.getString("id"),
                            type = result.getString("type"),
                            title = result.getString("title"),
                            description = result.getString("description"),
                            occurredAt = result.getObject("occurred_at", OffsetDateTime::class.java).toInstant().toString(),
                            employeeName = result.getString("employee_name"),
                            clientName = result.getString("client_name"),
                            locationName = result.getString("location_name"),
                            actionPath = result.getString("action_path"),
                        ))
                    }
                }
            }
        }
    }

    private fun currentConnection(): Connection =
        TransactionManager.current().connection.connection as Connection
}
