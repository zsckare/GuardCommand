package com.modules.clientportal

import com.database.dbQuery
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.math.BigDecimal
import java.sql.Connection
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

data class ClientPortalAuthRecord(
    val id: UUID,
    val companyId: UUID,
    val clientId: UUID,
    val name: String,
    val email: String,
    val passwordHash: String,
    val status: String,
    val clientName: String,
    val clientStatus: String,
    val permissions: List<String>,
)

data class ClientPortalSessionRecord(
    val id: UUID,
    val userId: UUID,
    val expiresAt: OffsetDateTime,
    val revokedAt: OffsetDateTime?,
)

data class ClientPortalFileRecord(
    val fileName: String,
    val mimeType: String,
    val storageKey: String,
)

class ClientPortalRepository {
    suspend fun findLogin(
        tenantCode: String,
        email: String,
    ): ClientPortalAuthRecord? = dbQuery {
        val connection = currentConnection()

        connection.prepareStatement(
            """
            SELECT
                u.id,
                u.company_id,
                u.client_id,
                u.name,
                u.email,
                u.password_hash,
                u.status,
                c.name AS client_name,
                c.status AS client_status
            FROM client_portal_users u
            JOIN companies co
              ON co.id = u.company_id
            JOIN clients c
              ON c.id = u.client_id
             AND c.company_id = u.company_id
            WHERE UPPER(co.tenant_code) = UPPER(?)
              AND LOWER(u.email) = LOWER(?)
            LIMIT 1
            """.trimIndent(),
        ).use { statement ->
            statement.setString(1, tenantCode)
            statement.setString(2, email)

            statement.executeQuery().use { result ->
                if (!result.next()) {
                    return@dbQuery null
                }

                val id =
                    result.getObject(
                        "id",
                        UUID::class.java,
                    )

                ClientPortalAuthRecord(
                    id = id,
                    companyId =
                        result.getObject(
                            "company_id",
                            UUID::class.java,
                        ),
                    clientId =
                        result.getObject(
                            "client_id",
                            UUID::class.java,
                        ),
                    name =
                        result.getString("name"),
                    email =
                        result.getString("email"),
                    passwordHash =
                        result.getString(
                            "password_hash",
                        ),
                    status =
                        result.getString("status"),
                    clientName =
                        result.getString(
                            "client_name",
                        ),
                    clientStatus =
                        result.getString(
                            "client_status",
                        ),
                    permissions =
                        findPermissions(
                            connection,
                            id,
                        ),
                )
            }
        }
    }

    suspend fun findUser(
        portalUserId: UUID,
    ): ClientPortalAuthRecord? = dbQuery {
        val connection = currentConnection()

        connection.prepareStatement(
            """
            SELECT
                u.id,
                u.company_id,
                u.client_id,
                u.name,
                u.email,
                u.password_hash,
                u.status,
                c.name AS client_name,
                c.status AS client_status
            FROM client_portal_users u
            JOIN clients c
              ON c.id = u.client_id
             AND c.company_id = u.company_id
            WHERE u.id = ?
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                portalUserId,
            )

            statement.executeQuery().use { result ->
                if (!result.next()) {
                    return@dbQuery null
                }

                ClientPortalAuthRecord(
                    id =
                        result.getObject(
                            "id",
                            UUID::class.java,
                        ),
                    companyId =
                        result.getObject(
                            "company_id",
                            UUID::class.java,
                        ),
                    clientId =
                        result.getObject(
                            "client_id",
                            UUID::class.java,
                        ),
                    name =
                        result.getString("name"),
                    email =
                        result.getString("email"),
                    passwordHash =
                        result.getString(
                            "password_hash",
                        ),
                    status =
                        result.getString("status"),
                    clientName =
                        result.getString(
                            "client_name",
                        ),
                    clientStatus =
                        result.getString(
                            "client_status",
                        ),
                    permissions =
                        findPermissions(
                            connection,
                            portalUserId,
                        ),
                )
            }
        }
    }

    suspend fun createSession(
        userId: UUID,
        expiresAt: OffsetDateTime,
        ipAddress: String?,
        userAgent: String?,
    ): UUID = dbQuery {
        val id =
            UUID.randomUUID()

        currentConnection().prepareStatement(
            """
            INSERT INTO client_portal_sessions (
                id,
                user_id,
                expires_at,
                ip_address,
                user_agent
            )
            VALUES (?, ?, ?, ?, ?)
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, id)
            statement.setObject(2, userId)
            statement.setObject(3, expiresAt)
            statement.setString(
                4,
                ipAddress?.take(100),
            )
            statement.setString(
                5,
                userAgent?.take(500),
            )
            statement.executeUpdate()
        }

        id
    }

    suspend fun findSession(
        sessionId: UUID,
    ): ClientPortalSessionRecord? = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT id, user_id, expires_at, revoked_at
            FROM client_portal_sessions
            WHERE id = ?
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                sessionId,
            )

            statement.executeQuery().use { result ->
                if (!result.next()) {
                    null
                } else {
                    ClientPortalSessionRecord(
                        id =
                            result.getObject(
                                "id",
                                UUID::class.java,
                            ),
                        userId =
                            result.getObject(
                                "user_id",
                                UUID::class.java,
                            ),
                        expiresAt =
                            result.getObject(
                                "expires_at",
                                OffsetDateTime::class.java,
                            ),
                        revokedAt =
                            result.getObject(
                                "revoked_at",
                                OffsetDateTime::class.java,
                            ),
                    )
                }
            }
        }
    }

    suspend fun touchSession(
        sessionId: UUID,
    ) = dbQuery {
        currentConnection().prepareStatement(
            """
            UPDATE client_portal_sessions
            SET last_used_at = NOW()
            WHERE id = ?
              AND revoked_at IS NULL
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                sessionId,
            )
            statement.executeUpdate()
        }
    }

    suspend fun revokeSession(
        sessionId: UUID,
    ) = dbQuery {
        currentConnection().prepareStatement(
            """
            UPDATE client_portal_sessions
            SET revoked_at = NOW()
            WHERE id = ?
              AND revoked_at IS NULL
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                sessionId,
            )
            statement.executeUpdate()
        }
    }

    suspend fun markLogin(
        userId: UUID,
    ) = dbQuery {
        currentConnection().prepareStatement(
            """
            UPDATE client_portal_users
            SET last_login_at = NOW(),
                updated_at = NOW()
            WHERE id = ?
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                userId,
            )
            statement.executeUpdate()
        }
    }

    suspend fun listUsers(
        companyId: UUID,
        clientId: UUID,
    ): List<ClientPortalUserResponse> = dbQuery {
        val connection = currentConnection()

        connection.prepareStatement(
            """
            SELECT
                id,
                client_id,
                name,
                email,
                status,
                last_login_at,
                created_at
            FROM client_portal_users
            WHERE company_id = ?
              AND client_id = ?
            ORDER BY name, email
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.setObject(
                2,
                clientId,
            )

            statement.executeQuery().use { result ->
                buildList {
                    while (
                        result.next()
                    ) {
                        val id =
                            result.getObject(
                                "id",
                                UUID::class.java,
                            )

                        add(
                            ClientPortalUserResponse(
                                id =
                                    id.toString(),
                                clientId =
                                    result.getObject(
                                        "client_id",
                                        UUID::class.java,
                                    ).toString(),
                                name =
                                    result.getString(
                                        "name",
                                    ),
                                email =
                                    result.getString(
                                        "email",
                                    ),
                                status =
                                    result.getString(
                                        "status",
                                    ),
                                permissions =
                                    findPermissions(
                                        connection,
                                        id,
                                    ),
                                lastLoginAt =
                                    result.getObject(
                                        "last_login_at",
                                        OffsetDateTime::class.java,
                                    )?.toInstant()
                                        ?.toString(),
                                createdAt =
                                    result.getObject(
                                        "created_at",
                                        OffsetDateTime::class.java,
                                    ).toInstant()
                                        .toString(),
                            ),
                        )
                    }
                }
            }
        }
    }

    suspend fun createUser(
        companyId: UUID,
        clientId: UUID,
        employeeId: UUID,
        name: String,
        email: String,
        passwordHash: String,
        permissions: List<String>,
    ): ClientPortalUserResponse = dbQuery {
        val connection =
            currentConnection()

        requireClient(
            connection,
            companyId,
            clientId,
        )

        val id =
            UUID.randomUUID()

        connection.prepareStatement(
            """
            INSERT INTO client_portal_users (
                id,
                company_id,
                client_id,
                name,
                email,
                password_hash,
                created_by_employee_id
            )
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, id)
            statement.setObject(
                2,
                companyId,
            )
            statement.setObject(
                3,
                clientId,
            )
            statement.setString(
                4,
                name,
            )
            statement.setString(
                5,
                email,
            )
            statement.setString(
                6,
                passwordHash,
            )
            statement.setObject(
                7,
                employeeId,
            )
            statement.executeUpdate()
        }

        replacePermissions(
            connection,
            id,
            permissions,
        )

        findUserResponse(
            connection,
            companyId,
            clientId,
            id,
        )!!
    }

    suspend fun updateUser(
        companyId: UUID,
        clientId: UUID,
        userId: UUID,
        name: String?,
        status: String?,
        passwordHash: String?,
        permissions: List<String>?,
    ): ClientPortalUserResponse? = dbQuery {
        val connection =
            currentConnection()

        connection.prepareStatement(
            """
            UPDATE client_portal_users
            SET
                name = COALESCE(?, name),
                status = COALESCE(?, status),
                password_hash = COALESCE(?, password_hash),
                updated_at = NOW()
            WHERE company_id = ?
              AND client_id = ?
              AND id = ?
            """.trimIndent(),
        ).use { statement ->
            statement.setString(
                1,
                name,
            )
            statement.setString(
                2,
                status,
            )
            statement.setString(
                3,
                passwordHash,
            )
            statement.setObject(
                4,
                companyId,
            )
            statement.setObject(
                5,
                clientId,
            )
            statement.setObject(
                6,
                userId,
            )

            if (
                statement.executeUpdate() ==
                0
            ) {
                return@dbQuery null
            }
        }

        if (permissions != null) {
            replacePermissions(
                connection,
                userId,
                permissions,
            )
        }

        if (
            status == "DISABLED" ||
            passwordHash != null
        ) {
            connection.prepareStatement(
                """
                UPDATE client_portal_sessions
                SET revoked_at = NOW()
                WHERE user_id = ?
                  AND revoked_at IS NULL
                """.trimIndent(),
            ).use { statement ->
                statement.setObject(
                    1,
                    userId,
                )
                statement.executeUpdate()
            }
        }

        findUserResponse(
            connection,
            companyId,
            clientId,
            userId,
        )
    }

    suspend fun dashboard(
        companyId: UUID,
        clientId: UUID,
    ): ClientPortalDashboardResponse = dbQuery {
        val connection =
            currentConnection()

        val clientName =
            scalarString(
                connection,
                """
                SELECT name
                FROM clients
                WHERE company_id = ?
                  AND id = ?
                """,
                companyId,
                clientId,
            ) ?: "Client"

        val guardsOnDuty =
            scalarInt(
                connection,
                """
                SELECT COUNT(DISTINCT s.employee_id)
                FROM shifts s
                JOIN locations l
                  ON l.id = s.location_id
                WHERE s.company_id = ?
                  AND s.client_id = ?
                  AND s.publication_status = 'PUBLISHED'
                  AND s.lifecycle_status = 'ACTIVE'
                  AND s.employee_id IS NOT NULL
                  AND s.employee_clockin_utc IS NOT NULL
                  AND s.employee_clockout_utc IS NULL
                  AND s.start_local_datetime <=
                      (NOW() AT TIME ZONE COALESCE(NULLIF(l.timezone, ''), 'UTC'))
                  AND s.end_local_datetime >
                      (NOW() AT TIME ZONE COALESCE(NULLIF(l.timezone, ''), 'UTC'))
                """,
                companyId,
                clientId,
            )

        val activeLocations =
            scalarInt(
                connection,
                """
                SELECT COUNT(*)
                FROM locations
                WHERE company_id = ?
                  AND client_id = ?
                  AND status = 'ACTIVE'
                """,
                companyId,
                clientId,
            )

        val upcomingShifts =
            scalarInt(
                connection,
                """
                SELECT COUNT(*)
                FROM shifts s
                JOIN locations l
                  ON l.id = s.location_id
                WHERE s.company_id = ?
                  AND s.client_id = ?
                  AND s.publication_status = 'PUBLISHED'
                  AND s.lifecycle_status = 'ACTIVE'
                  AND s.start_local_datetime >
                      (NOW() AT TIME ZONE COALESCE(NULLIF(l.timezone, ''), 'UTC'))
                  AND s.start_local_datetime <=
                      (NOW() AT TIME ZONE COALESCE(NULLIF(l.timezone, ''), 'UTC')) +
                      INTERVAL '7 days'
                """,
                companyId,
                clientId,
            )

        val recentDar =
            scalarInt(
                connection,
                """
                SELECT COUNT(*)
                FROM dar_entries d
                JOIN shifts s
                  ON s.id = d.shift_id
                WHERE d.company_id = ?
                  AND s.client_id = ?
                  AND d.occurred_at >= NOW() - INTERVAL '7 days'
                """,
                companyId,
                clientId,
            )

        val recentIncidents =
            scalarInt(
                connection,
                """
                SELECT COUNT(*)
                FROM incident_reports i
                JOIN shifts s
                  ON s.id = i.shift_id
                WHERE i.company_id = ?
                  AND s.client_id = ?
                  AND i.status = 'SUBMITTED'
                  AND i.occurred_at >= NOW() - INTERVAL '30 days'
                """,
                companyId,
                clientId,
            )

        val invoiceMetrics =
            connection.prepareStatement(
                """
                SELECT
                    COUNT(*) AS open_count,
                    COALESCE(
                        SUM(
                            GREATEST(
                                i.total -
                                COALESCE(p.paid, 0) -
                                COALESCE(c.credited, 0),
                                0
                            )
                        ),
                        0
                    ) AS balance
                FROM invoices i
                LEFT JOIN (
                    SELECT invoice_id, SUM(amount) AS paid
                    FROM invoice_payments
                    WHERE company_id = ?
                    GROUP BY invoice_id
                ) p
                  ON p.invoice_id = i.id
                LEFT JOIN (
                    SELECT invoice_id, SUM(total) AS credited
                    FROM credit_memos
                    WHERE company_id = ?
                      AND status = 'FINALIZED'
                    GROUP BY invoice_id
                ) c
                  ON c.invoice_id = i.id
                WHERE i.company_id = ?
                  AND i.client_id = ?
                  AND i.status = 'FINALIZED'
                  AND (
                    i.total -
                    COALESCE(p.paid, 0) -
                    COALESCE(c.credited, 0)
                  ) > 0
                """.trimIndent(),
            ).use { statement ->
                statement.setObject(
                    1,
                    companyId,
                )
                statement.setObject(
                    2,
                    companyId,
                )
                statement.setObject(
                    3,
                    companyId,
                )
                statement.setObject(
                    4,
                    clientId,
                )

                statement.executeQuery().use { result ->
                    result.next()

                    result.getInt(
                        "open_count",
                    ) to
                            result.getBigDecimal(
                                "balance",
                            )
                }
            }

        ClientPortalDashboardResponse(
            clientName =
                clientName,
            guardsOnDuty =
                guardsOnDuty,
            activeLocations =
                activeLocations,
            upcomingShifts =
                upcomingShifts,
            recentDarEntries =
                recentDar,
            recentIncidents =
                recentIncidents,
            openInvoices =
                invoiceMetrics.first,
            outstandingBalance =
                invoiceMetrics.second
                    .money(),
        )
    }

    suspend fun schedule(
        companyId: UUID,
        clientId: UUID,
        from: LocalDate,
        to: LocalDate,
    ): List<ClientPortalScheduleShiftResponse> = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT
                s.id,
                s.location_id,
                l.name AS location_name,
                s.site_id,
                si.name AS site_name,
                s.start_local_datetime,
                s.end_local_datetime,
                CASE
                    WHEN e.id IS NULL THEN NULL
                    ELSE CONCAT(
                        e.first_name,
                        ' ',
                        LEFT(e.last_name, 1),
                        '.'
                    )
                END AS officer_name,
                CASE
                    WHEN s.employee_clockin_utc IS NOT NULL
                     AND s.employee_clockout_utc IS NULL
                        THEN 'ON_DUTY'
                    WHEN s.employee_id IS NULL
                        THEN 'OPEN'
                    ELSE 'SCHEDULED'
                END AS portal_status
            FROM shifts s
            JOIN locations l
              ON l.id = s.location_id
            LEFT JOIN sites si
              ON si.id = s.site_id
            LEFT JOIN employees e
              ON e.id = s.employee_id
            WHERE s.company_id = ?
              AND s.client_id = ?
              AND s.publication_status = 'PUBLISHED'
              AND s.lifecycle_status = 'ACTIVE'
              AND s.start_local_datetime::date BETWEEN ? AND ?
            ORDER BY s.start_local_datetime
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.setObject(
                2,
                clientId,
            )
            statement.setObject(
                3,
                from,
            )
            statement.setObject(
                4,
                to,
            )

            statement.executeQuery().use { result ->
                buildList {
                    while (
                        result.next()
                    ) {
                        add(
                            ClientPortalScheduleShiftResponse(
                                id =
                                    result.getObject(
                                        "id",
                                        UUID::class.java,
                                    ).toString(),
                                locationId =
                                    result.getObject(
                                        "location_id",
                                        UUID::class.java,
                                    ).toString(),
                                locationName =
                                    result.getString(
                                        "location_name",
                                    ),
                                siteId =
                                    result.getObject(
                                        "site_id",
                                        UUID::class.java,
                                    )?.toString(),
                                siteName =
                                    result.getString(
                                        "site_name",
                                    ),
                                startLocalDateTime =
                                    result.getObject(
                                        "start_local_datetime",
                                        LocalDateTime::class.java,
                                    ).toString(),
                                endLocalDateTime =
                                    result.getObject(
                                        "end_local_datetime",
                                        LocalDateTime::class.java,
                                    ).toString(),
                                officerDisplayName =
                                    result.getString(
                                        "officer_name",
                                    ),
                                status =
                                    result.getString(
                                        "portal_status",
                                    ),
                            ),
                        )
                    }
                }
            }
        }
    }

    suspend fun live(
        companyId: UUID,
        clientId: UUID,
    ): List<ClientPortalLiveShiftResponse> = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT
                s.id,
                l.name AS location_name,
                si.name AS site_name,
                CASE
                    WHEN e.id IS NULL THEN NULL
                    ELSE CONCAT(
                        e.first_name,
                        ' ',
                        LEFT(e.last_name, 1),
                        '.'
                    )
                END AS officer_name,
                s.start_local_datetime,
                s.end_local_datetime,
                s.employee_clockin_utc,
                CASE
                    WHEN s.employee_clockin_utc IS NOT NULL
                     AND s.employee_clockout_utc IS NULL
                        THEN 'ON_DUTY'
                    WHEN s.employee_id IS NULL
                        THEN 'UNCOVERED'
                    ELSE 'EXPECTED'
                END AS portal_status
            FROM shifts s
            JOIN locations l
              ON l.id = s.location_id
            LEFT JOIN sites si
              ON si.id = s.site_id
            LEFT JOIN employees e
              ON e.id = s.employee_id
            WHERE s.company_id = ?
              AND s.client_id = ?
              AND s.publication_status = 'PUBLISHED'
              AND s.lifecycle_status = 'ACTIVE'
              AND s.start_local_datetime <=
                  (NOW() AT TIME ZONE COALESCE(NULLIF(l.timezone, ''), 'UTC'))
              AND s.end_local_datetime >
                  (NOW() AT TIME ZONE COALESCE(NULLIF(l.timezone, ''), 'UTC'))
            ORDER BY l.name, s.start_local_datetime
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.setObject(
                2,
                clientId,
            )

            statement.executeQuery().use { result ->
                buildList {
                    while (
                        result.next()
                    ) {
                        add(
                            ClientPortalLiveShiftResponse(
                                id =
                                    result.getObject(
                                        "id",
                                        UUID::class.java,
                                    ).toString(),
                                locationName =
                                    result.getString(
                                        "location_name",
                                    ),
                                siteName =
                                    result.getString(
                                        "site_name",
                                    ),
                                officerDisplayName =
                                    result.getString(
                                        "officer_name",
                                    ),
                                startLocalDateTime =
                                    result.getObject(
                                        "start_local_datetime",
                                        LocalDateTime::class.java,
                                    ).toString(),
                                endLocalDateTime =
                                    result.getObject(
                                        "end_local_datetime",
                                        LocalDateTime::class.java,
                                    ).toString(),
                                clockedInAt =
                                    result.getObject(
                                        "employee_clockin_utc",
                                        OffsetDateTime::class.java,
                                    )?.toInstant()
                                        ?.toString(),
                                status =
                                    result.getString(
                                        "portal_status",
                                    ),
                            ),
                        )
                    }
                }
            }
        }
    }

    suspend fun dar(
        companyId: UUID,
        clientId: UUID,
        from: LocalDate,
        to: LocalDate,
    ): List<ClientPortalDarResponse> = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT
                d.id,
                d.shift_id,
                l.name AS location_name,
                si.name AS site_name,
                CONCAT(
                    e.first_name,
                    ' ',
                    LEFT(e.last_name, 1),
                    '.'
                ) AS officer_name,
                d.activity_type,
                d.priority,
                d.occurred_at,
                d.notes,
                (
                    SELECT COUNT(*)
                    FROM dar_entry_attachments a
                    WHERE a.dar_entry_id = d.id
                ) AS attachment_count
            FROM dar_entries d
            JOIN shifts s
              ON s.id = d.shift_id
            JOIN locations l
              ON l.id = s.location_id
            LEFT JOIN sites si
              ON si.id = s.site_id
            JOIN employees e
              ON e.id = d.employee_id
            WHERE d.company_id = ?
              AND s.client_id = ?
              AND (d.occurred_at AT TIME ZONE COALESCE(NULLIF(l.timezone, ''), 'UTC'))::date
                    BETWEEN ? AND ?
            ORDER BY d.occurred_at DESC
            LIMIT 500
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.setObject(
                2,
                clientId,
            )
            statement.setObject(
                3,
                from,
            )
            statement.setObject(
                4,
                to,
            )

            statement.executeQuery().use { result ->
                buildList {
                    while (
                        result.next()
                    ) {
                        add(
                            ClientPortalDarResponse(
                                id =
                                    result.getObject(
                                        "id",
                                        UUID::class.java,
                                    ).toString(),
                                shiftId =
                                    result.getObject(
                                        "shift_id",
                                        UUID::class.java,
                                    ).toString(),
                                locationName =
                                    result.getString(
                                        "location_name",
                                    ),
                                siteName =
                                    result.getString(
                                        "site_name",
                                    ),
                                officerDisplayName =
                                    result.getString(
                                        "officer_name",
                                    ),
                                activityType =
                                    result.getString(
                                        "activity_type",
                                    ),
                                priority =
                                    result.getString(
                                        "priority",
                                    ),
                                occurredAt =
                                    result.getObject(
                                        "occurred_at",
                                        OffsetDateTime::class.java,
                                    ).toInstant()
                                        .toString(),
                                notes =
                                    result.getString(
                                        "notes",
                                    ),
                                attachmentCount =
                                    result.getInt(
                                        "attachment_count",
                                    ),
                            ),
                        )
                    }
                }
            }
        }
    }

    suspend fun incidents(
        companyId: UUID,
        clientId: UUID,
        from: LocalDate,
        to: LocalDate,
    ): List<ClientPortalIncidentResponse> = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT
                i.id,
                i.shift_id,
                l.name AS location_name,
                si.name AS site_name,
                CONCAT(
                    e.first_name,
                    ' ',
                    LEFT(e.last_name, 1),
                    '.'
                ) AS officer_name,
                i.incident_type,
                i.severity,
                i.status,
                i.occurred_at,
                i.location_details,
                i.description,
                i.action_taken,
                (
                    SELECT COUNT(*)
                    FROM incident_report_attachments a
                    WHERE a.incident_report_id = i.id
                ) AS attachment_count
            FROM incident_reports i
            JOIN shifts s
              ON s.id = i.shift_id
            JOIN locations l
              ON l.id = s.location_id
            LEFT JOIN sites si
              ON si.id = s.site_id
            JOIN employees e
              ON e.id = i.employee_id
            WHERE i.company_id = ?
              AND s.client_id = ?
              AND i.status = 'SUBMITTED'
              AND (i.occurred_at AT TIME ZONE COALESCE(NULLIF(l.timezone, ''), 'UTC'))::date
                    BETWEEN ? AND ?
            ORDER BY i.occurred_at DESC
            LIMIT 500
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.setObject(
                2,
                clientId,
            )
            statement.setObject(
                3,
                from,
            )
            statement.setObject(
                4,
                to,
            )

            statement.executeQuery().use { result ->
                buildList {
                    while (
                        result.next()
                    ) {
                        add(
                            ClientPortalIncidentResponse(
                                id =
                                    result.getObject(
                                        "id",
                                        UUID::class.java,
                                    ).toString(),
                                shiftId =
                                    result.getObject(
                                        "shift_id",
                                        UUID::class.java,
                                    ).toString(),
                                locationName =
                                    result.getString(
                                        "location_name",
                                    ),
                                siteName =
                                    result.getString(
                                        "site_name",
                                    ),
                                officerDisplayName =
                                    result.getString(
                                        "officer_name",
                                    ),
                                incidentType =
                                    result.getString(
                                        "incident_type",
                                    ),
                                severity =
                                    result.getString(
                                        "severity",
                                    ),
                                status =
                                    result.getString(
                                        "status",
                                    ),
                                occurredAt =
                                    result.getObject(
                                        "occurred_at",
                                        OffsetDateTime::class.java,
                                    ).toInstant()
                                        .toString(),
                                locationDetails =
                                    result.getString(
                                        "location_details",
                                    ),
                                description =
                                    result.getString(
                                        "description",
                                    ),
                                actionTaken =
                                    result.getString(
                                        "action_taken",
                                    ),
                                attachmentCount =
                                    result.getInt(
                                        "attachment_count",
                                    ),
                            ),
                        )
                    }
                }
            }
        }
    }

    suspend fun patrols(
        companyId: UUID,
        clientId: UUID,
        from: LocalDate,
        to: LocalDate,
    ): List<ClientPortalPatrolResponse> = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT
                p.id,
                p.shift_id,
                l.name AS location_name,
                si.name AS site_name,
                p.name,
                p.status,
                p.scheduled_at,
                p.started_at,
                p.completed_at,
                COUNT(cp.id) AS checkpoint_count,
                COUNT(cp.id) FILTER (
                    WHERE cp.status = 'COMPLETED'
                ) AS completed_checkpoint_count
            FROM shift_patrols p
            JOIN shifts s
              ON s.id = p.shift_id
            JOIN locations l
              ON l.id = s.location_id
            LEFT JOIN sites si
              ON si.id = s.site_id
            LEFT JOIN shift_patrol_checkpoints cp
              ON cp.shift_patrol_id = p.id
            WHERE p.company_id = ?
              AND s.client_id = ?
              AND s.start_local_datetime::date BETWEEN ? AND ?
            GROUP BY
                p.id,
                p.shift_id,
                l.name,
                si.name,
                p.name,
                p.status,
                p.scheduled_at,
                p.started_at,
                p.completed_at
            ORDER BY
                COALESCE(
                    p.scheduled_at,
                    p.started_at,
                    p.completed_at
                ) DESC NULLS LAST
            LIMIT 500
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.setObject(
                2,
                clientId,
            )
            statement.setObject(
                3,
                from,
            )
            statement.setObject(
                4,
                to,
            )

            statement.executeQuery().use { result ->
                buildList {
                    while (
                        result.next()
                    ) {
                        add(
                            ClientPortalPatrolResponse(
                                id =
                                    result.getObject(
                                        "id",
                                        UUID::class.java,
                                    ).toString(),
                                shiftId =
                                    result.getObject(
                                        "shift_id",
                                        UUID::class.java,
                                    ).toString(),
                                locationName =
                                    result.getString(
                                        "location_name",
                                    ),
                                siteName =
                                    result.getString(
                                        "site_name",
                                    ),
                                name =
                                    result.getString(
                                        "name",
                                    ),
                                status =
                                    result.getString(
                                        "status",
                                    ),
                                scheduledAt =
                                    result.getObject(
                                        "scheduled_at",
                                        OffsetDateTime::class.java,
                                    )?.toInstant()
                                        ?.toString(),
                                startedAt =
                                    result.getObject(
                                        "started_at",
                                        OffsetDateTime::class.java,
                                    )?.toInstant()
                                        ?.toString(),
                                completedAt =
                                    result.getObject(
                                        "completed_at",
                                        OffsetDateTime::class.java,
                                    )?.toInstant()
                                        ?.toString(),
                                checkpointCount =
                                    result.getInt(
                                        "checkpoint_count",
                                    ),
                                completedCheckpointCount =
                                    result.getInt(
                                        "completed_checkpoint_count",
                                    ),
                            ),
                        )
                    }
                }
            }
        }
    }

    suspend fun darAttachments(
        companyId: UUID,
        clientId: UUID,
        entryId: UUID,
    ): List<ClientPortalAttachmentResponse> = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT
                a.id,
                a.original_file_name,
                a.mime_type,
                a.file_size_bytes,
                a.created_at
            FROM dar_entry_attachments a
            JOIN dar_entries d
              ON d.id = a.dar_entry_id
            JOIN shifts s
              ON s.id = d.shift_id
            WHERE a.company_id = ?
              AND s.client_id = ?
              AND d.id = ?
            ORDER BY a.created_at
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, clientId)
            statement.setObject(3, entryId)

            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            ClientPortalAttachmentResponse(
                                id =
                                    result.getObject(
                                        "id",
                                        UUID::class.java,
                                    ).toString(),
                                originalFileName =
                                    result.getString(
                                        "original_file_name",
                                    ),
                                mimeType =
                                    result.getString(
                                        "mime_type",
                                    ),
                                fileSizeBytes =
                                    result.getLong(
                                        "file_size_bytes",
                                    ),
                                createdAt =
                                    result.getObject(
                                        "created_at",
                                        OffsetDateTime::class.java,
                                    ).toInstant()
                                        .toString(),
                            ),
                        )
                    }
                }
            }
        }
    }

    suspend fun findDarAttachmentFile(
        companyId: UUID,
        clientId: UUID,
        entryId: UUID,
        attachmentId: UUID,
    ): ClientPortalFileRecord? = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT
                a.original_file_name,
                a.mime_type,
                a.storage_key
            FROM dar_entry_attachments a
            JOIN dar_entries d
              ON d.id = a.dar_entry_id
            JOIN shifts s
              ON s.id = d.shift_id
            WHERE a.company_id = ?
              AND s.client_id = ?
              AND d.id = ?
              AND a.id = ?
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, clientId)
            statement.setObject(3, entryId)
            statement.setObject(4, attachmentId)

            statement.executeQuery().use { result ->
                if (!result.next()) {
                    null
                } else {
                    ClientPortalFileRecord(
                        fileName =
                            result.getString(
                                "original_file_name",
                            ),
                        mimeType =
                            result.getString(
                                "mime_type",
                            ),
                        storageKey =
                            result.getString(
                                "storage_key",
                            ),
                    )
                }
            }
        }
    }

    suspend fun incidentAttachments(
        companyId: UUID,
        clientId: UUID,
        reportId: UUID,
    ): List<ClientPortalAttachmentResponse> = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT
                a.id,
                a.original_file_name,
                a.mime_type,
                a.file_size_bytes,
                a.created_at
            FROM incident_report_attachments a
            JOIN incident_reports i
              ON i.id = a.incident_report_id
            JOIN shifts s
              ON s.id = i.shift_id
            WHERE a.company_id = ?
              AND s.client_id = ?
              AND i.id = ?
              AND i.status = 'SUBMITTED'
            ORDER BY a.created_at
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, clientId)
            statement.setObject(3, reportId)

            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            ClientPortalAttachmentResponse(
                                id =
                                    result.getObject(
                                        "id",
                                        UUID::class.java,
                                    ).toString(),
                                originalFileName =
                                    result.getString(
                                        "original_file_name",
                                    ),
                                mimeType =
                                    result.getString(
                                        "mime_type",
                                    ),
                                fileSizeBytes =
                                    result.getLong(
                                        "file_size_bytes",
                                    ),
                                createdAt =
                                    result.getObject(
                                        "created_at",
                                        OffsetDateTime::class.java,
                                    ).toInstant()
                                        .toString(),
                            ),
                        )
                    }
                }
            }
        }
    }

    suspend fun findIncidentAttachmentFile(
        companyId: UUID,
        clientId: UUID,
        reportId: UUID,
        attachmentId: UUID,
    ): ClientPortalFileRecord? = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT
                a.original_file_name,
                a.mime_type,
                a.storage_key
            FROM incident_report_attachments a
            JOIN incident_reports i
              ON i.id = a.incident_report_id
            JOIN shifts s
              ON s.id = i.shift_id
            WHERE a.company_id = ?
              AND s.client_id = ?
              AND i.id = ?
              AND i.status = 'SUBMITTED'
              AND a.id = ?
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, companyId)
            statement.setObject(2, clientId)
            statement.setObject(3, reportId)
            statement.setObject(4, attachmentId)

            statement.executeQuery().use { result ->
                if (!result.next()) {
                    null
                } else {
                    ClientPortalFileRecord(
                        fileName =
                            result.getString(
                                "original_file_name",
                            ),
                        mimeType =
                            result.getString(
                                "mime_type",
                            ),
                        storageKey =
                            result.getString(
                                "storage_key",
                            ),
                    )
                }
            }
        }
    }

    suspend fun patrolDetail(
        companyId: UUID,
        clientId: UUID,
        patrolId: UUID,
    ): ClientPortalPatrolDetailResponse? = dbQuery {
        val connection =
            currentConnection()

        val patrol =
            connection.prepareStatement(
                """
                SELECT
                    p.id,
                    p.shift_id,
                    l.name AS location_name,
                    si.name AS site_name,
                    p.name,
                    p.status,
                    p.scheduled_at,
                    p.started_at,
                    p.completed_at,
                    COUNT(cp.id) AS checkpoint_count,
                    COUNT(cp.id) FILTER (
                        WHERE cp.status = 'COMPLETED'
                    ) AS completed_checkpoint_count
                FROM shift_patrols p
                JOIN shifts s
                  ON s.id = p.shift_id
                JOIN locations l
                  ON l.id = s.location_id
                LEFT JOIN sites si
                  ON si.id = s.site_id
                LEFT JOIN shift_patrol_checkpoints cp
                  ON cp.shift_patrol_id = p.id
                WHERE p.company_id = ?
                  AND s.client_id = ?
                  AND p.id = ?
                GROUP BY
                    p.id,
                    p.shift_id,
                    l.name,
                    si.name,
                    p.name,
                    p.status,
                    p.scheduled_at,
                    p.started_at,
                    p.completed_at
                """.trimIndent(),
            ).use { statement ->
                statement.setObject(1, companyId)
                statement.setObject(2, clientId)
                statement.setObject(3, patrolId)

                statement.executeQuery().use { result ->
                    if (!result.next()) {
                        null
                    } else {
                        ClientPortalPatrolResponse(
                            id =
                                result.getObject(
                                    "id",
                                    UUID::class.java,
                                ).toString(),
                            shiftId =
                                result.getObject(
                                    "shift_id",
                                    UUID::class.java,
                                ).toString(),
                            locationName =
                                result.getString(
                                    "location_name",
                                ),
                            siteName =
                                result.getString(
                                    "site_name",
                                ),
                            name =
                                result.getString(
                                    "name",
                                ),
                            status =
                                result.getString(
                                    "status",
                                ),
                            scheduledAt =
                                result.getObject(
                                    "scheduled_at",
                                    OffsetDateTime::class.java,
                                )?.toInstant()
                                    ?.toString(),
                            startedAt =
                                result.getObject(
                                    "started_at",
                                    OffsetDateTime::class.java,
                                )?.toInstant()
                                    ?.toString(),
                            completedAt =
                                result.getObject(
                                    "completed_at",
                                    OffsetDateTime::class.java,
                                )?.toInstant()
                                    ?.toString(),
                            checkpointCount =
                                result.getInt(
                                    "checkpoint_count",
                                ),
                            completedCheckpointCount =
                                result.getInt(
                                    "completed_checkpoint_count",
                                ),
                        )
                    }
                }
            } ?: return@dbQuery null

        val checkpoints =
            connection.prepareStatement(
                """
                SELECT
                    id,
                    name,
                    status,
                    required,
                    completed_at,
                    completion_note
                FROM shift_patrol_checkpoints
                WHERE company_id = ?
                  AND shift_patrol_id = ?
                ORDER BY sort_order, id
                """.trimIndent(),
            ).use { statement ->
                statement.setObject(1, companyId)
                statement.setObject(2, patrolId)

                statement.executeQuery().use { result ->
                    buildList {
                        while (result.next()) {
                            add(
                                ClientPortalPatrolCheckpointResponse(
                                    id =
                                        result.getObject(
                                            "id",
                                            UUID::class.java,
                                        ).toString(),
                                    name =
                                        result.getString(
                                            "name",
                                        ),
                                    status =
                                        result.getString(
                                            "status",
                                        ),
                                    required =
                                        result.getBoolean(
                                            "required",
                                        ),
                                    completedAt =
                                        result.getObject(
                                            "completed_at",
                                            OffsetDateTime::class.java,
                                        )?.toInstant()
                                            ?.toString(),
                                    completionNote =
                                        result.getString(
                                            "completion_note",
                                        ),
                                ),
                            )
                        }
                    }
                }
            }

        ClientPortalPatrolDetailResponse(
            patrol = patrol,
            checkpoints =
                checkpoints,
        )
    }

    suspend fun postOrders(
        companyId: UUID,
        clientId: UUID,
    ): List<ClientPortalPostOrderResponse> = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT
                po.id,
                l.name AS location_name,
                po.title,
                pov.id AS version_id,
                pov.version_number,
                pov.original_file_name,
                pov.mime_type,
                pov.published_at
            FROM post_orders po
            JOIN locations l
              ON l.id = po.location_id
            JOIN post_order_versions pov
              ON pov.id = po.current_version_id
             AND pov.post_order_id = po.id
            WHERE po.company_id = ?
              AND po.client_id = ?
              AND po.status = 'ACTIVE'
            ORDER BY l.name, po.title
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.setObject(
                2,
                clientId,
            )

            statement.executeQuery().use { result ->
                buildList {
                    while (
                        result.next()
                    ) {
                        add(
                            ClientPortalPostOrderResponse(
                                id =
                                    result.getObject(
                                        "id",
                                        UUID::class.java,
                                    ).toString(),
                                locationName =
                                    result.getString(
                                        "location_name",
                                    ),
                                title =
                                    result.getString(
                                        "title",
                                    ),
                                versionId =
                                    result.getObject(
                                        "version_id",
                                        UUID::class.java,
                                    ).toString(),
                                versionNumber =
                                    result.getInt(
                                        "version_number",
                                    ),
                                originalFileName =
                                    result.getString(
                                        "original_file_name",
                                    ),
                                mimeType =
                                    result.getString(
                                        "mime_type",
                                    ),
                                publishedAt =
                                    result.getObject(
                                        "published_at",
                                        OffsetDateTime::class.java,
                                    ).toInstant()
                                        .toString(),
                            ),
                        )
                    }
                }
            }
        }
    }

    suspend fun findPostOrderFile(
        companyId: UUID,
        clientId: UUID,
        postOrderId: UUID,
        versionId: UUID,
    ): ClientPortalFileRecord? = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT
                pov.original_file_name,
                pov.mime_type,
                pov.storage_key
            FROM post_orders po
            JOIN post_order_versions pov
              ON pov.post_order_id = po.id
            WHERE po.company_id = ?
              AND po.client_id = ?
              AND po.id = ?
              AND pov.id = ?
              AND po.status = 'ACTIVE'
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.setObject(
                2,
                clientId,
            )
            statement.setObject(
                3,
                postOrderId,
            )
            statement.setObject(
                4,
                versionId,
            )

            statement.executeQuery().use { result ->
                if (!result.next()) {
                    null
                } else {
                    ClientPortalFileRecord(
                        fileName =
                            result.getString(
                                "original_file_name",
                            ),
                        mimeType =
                            result.getString(
                                "mime_type",
                            ),
                        storageKey =
                            result.getString(
                                "storage_key",
                            ),
                    )
                }
            }
        }
    }

    suspend fun invoices(
        companyId: UUID,
        clientId: UUID,
    ): List<ClientPortalInvoiceResponse> = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT
                i.id,
                COALESCE(i.invoice_number, 'DRAFT') AS invoice_number,
                i.period_from,
                i.period_to,
                i.invoice_date,
                i.due_date,
                i.total,
                COALESCE(p.paid, 0) AS paid,
                COALESCE(c.credited, 0) AS credited
            FROM invoices i
            LEFT JOIN (
                SELECT invoice_id, SUM(amount) AS paid
                FROM invoice_payments
                WHERE company_id = ?
                GROUP BY invoice_id
            ) p
              ON p.invoice_id = i.id
            LEFT JOIN (
                SELECT invoice_id, SUM(total) AS credited
                FROM credit_memos
                WHERE company_id = ?
                  AND status = 'FINALIZED'
                GROUP BY invoice_id
            ) c
              ON c.invoice_id = i.id
            WHERE i.company_id = ?
              AND i.client_id = ?
              AND i.status = 'FINALIZED'
            ORDER BY i.invoice_date DESC, i.created_at DESC
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.setObject(
                2,
                companyId,
            )
            statement.setObject(
                3,
                companyId,
            )
            statement.setObject(
                4,
                clientId,
            )

            statement.executeQuery().use { result ->
                buildList {
                    while (
                        result.next()
                    ) {
                        val total =
                            result.getBigDecimal(
                                "total",
                            )
                        val paid =
                            result.getBigDecimal(
                                "paid",
                            )
                        val credits =
                            result.getBigDecimal(
                                "credited",
                            )

                        val balance =
                            total.subtract(
                                paid,
                            ).subtract(
                                credits,
                            ).max(
                                BigDecimal.ZERO,
                            )

                        add(
                            ClientPortalInvoiceResponse(
                                id =
                                    result.getObject(
                                        "id",
                                        UUID::class.java,
                                    ).toString(),
                                invoiceNumber =
                                    result.getString(
                                        "invoice_number",
                                    ),
                                periodFrom =
                                    result.getObject(
                                        "period_from",
                                        LocalDate::class.java,
                                    ).toString(),
                                periodTo =
                                    result.getObject(
                                        "period_to",
                                        LocalDate::class.java,
                                    ).toString(),
                                invoiceDate =
                                    result.getObject(
                                        "invoice_date",
                                        LocalDate::class.java,
                                    ).toString(),
                                dueDate =
                                    result.getObject(
                                        "due_date",
                                        LocalDate::class.java,
                                    )?.toString(),
                                total =
                                    total.money(),
                                paid =
                                    paid.money(),
                                credits =
                                    credits.money(),
                                balance =
                                    balance.money(),
                                paymentStatus =
                                    when {
                                        balance.compareTo(
                                            BigDecimal.ZERO,
                                        ) == 0 ->
                                            "PAID"

                                        paid >
                                                BigDecimal.ZERO ||
                                                credits >
                                                BigDecimal.ZERO ->
                                            "PARTIAL"

                                        else ->
                                            "OPEN"
                                    },
                            ),
                        )
                    }
                }
            }
        }
    }

    suspend fun ownsInvoice(
        companyId: UUID,
        clientId: UUID,
        invoiceId: UUID,
    ): Boolean = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT 1
            FROM invoices
            WHERE company_id = ?
              AND client_id = ?
              AND id = ?
              AND status = 'FINALIZED'
            LIMIT 1
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.setObject(
                2,
                clientId,
            )
            statement.setObject(
                3,
                invoiceId,
            )
            statement.executeQuery()
                .use {
                    it.next()
                }
        }
    }

    suspend fun documents(
        companyId: UUID,
        clientId: UUID,
    ): List<ClientPortalDocumentResponse> = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT
                id,
                title,
                description,
                category,
                original_file_name,
                mime_type,
                file_size_bytes,
                created_at
            FROM client_portal_documents
            WHERE company_id = ?
              AND client_id = ?
              AND active = TRUE
            ORDER BY created_at DESC
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.setObject(
                2,
                clientId,
            )

            statement.executeQuery().use { result ->
                buildList {
                    while (
                        result.next()
                    ) {
                        add(
                            ClientPortalDocumentResponse(
                                id =
                                    result.getObject(
                                        "id",
                                        UUID::class.java,
                                    ).toString(),
                                title =
                                    result.getString(
                                        "title",
                                    ),
                                description =
                                    result.getString(
                                        "description",
                                    ),
                                category =
                                    result.getString(
                                        "category",
                                    ),
                                originalFileName =
                                    result.getString(
                                        "original_file_name",
                                    ),
                                mimeType =
                                    result.getString(
                                        "mime_type",
                                    ),
                                fileSizeBytes =
                                    result.getLong(
                                        "file_size_bytes",
                                    ),
                                createdAt =
                                    result.getObject(
                                        "created_at",
                                        OffsetDateTime::class.java,
                                    ).toInstant()
                                        .toString(),
                            ),
                        )
                    }
                }
            }
        }
    }

    suspend fun findDocumentFile(
        companyId: UUID,
        clientId: UUID,
        documentId: UUID,
    ): ClientPortalFileRecord? = dbQuery {
        currentConnection().prepareStatement(
            """
            SELECT
                original_file_name,
                mime_type,
                storage_key
            FROM client_portal_documents
            WHERE company_id = ?
              AND client_id = ?
              AND id = ?
              AND active = TRUE
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.setObject(
                2,
                clientId,
            )
            statement.setObject(
                3,
                documentId,
            )

            statement.executeQuery().use { result ->
                if (!result.next()) {
                    null
                } else {
                    ClientPortalFileRecord(
                        fileName =
                            result.getString(
                                "original_file_name",
                            ),
                        mimeType =
                            result.getString(
                                "mime_type",
                            ),
                        storageKey =
                            result.getString(
                                "storage_key",
                            ),
                    )
                }
            }
        }
    }

    suspend fun createDocument(
        companyId: UUID,
        clientId: UUID,
        employeeId: UUID,
        title: String,
        description: String?,
        category: String,
        originalFileName: String,
        storageKey: String,
        mimeType: String,
        size: Long,
    ): ClientPortalDocumentResponse = dbQuery {
        val connection =
            currentConnection()

        requireClient(
            connection,
            companyId,
            clientId,
        )

        val id =
            UUID.randomUUID()

        connection.prepareStatement(
            """
            INSERT INTO client_portal_documents (
                id,
                company_id,
                client_id,
                title,
                description,
                category,
                original_file_name,
                storage_key,
                mime_type,
                file_size_bytes,
                created_by_employee_id
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, id)
            statement.setObject(
                2,
                companyId,
            )
            statement.setObject(
                3,
                clientId,
            )
            statement.setString(
                4,
                title,
            )
            statement.setString(
                5,
                description,
            )
            statement.setString(
                6,
                category,
            )
            statement.setString(
                7,
                originalFileName,
            )
            statement.setString(
                8,
                storageKey,
            )
            statement.setString(
                9,
                mimeType,
            )
            statement.setLong(
                10,
                size,
            )
            statement.setObject(
                11,
                employeeId,
            )
            statement.executeUpdate()
        }

        ClientPortalDocumentResponse(
            id =
                id.toString(),
            title =
                title,
            description =
                description,
            category =
                category,
            originalFileName =
                originalFileName,
            mimeType =
                mimeType,
            fileSizeBytes =
                size,
            createdAt =
                OffsetDateTime.now(
                    ZoneOffset.UTC,
                ).toInstant()
                    .toString(),
        )
    }

    suspend fun archiveDocument(
        companyId: UUID,
        clientId: UUID,
        documentId: UUID,
    ): ClientPortalFileRecord? = dbQuery {
        val connection =
            currentConnection()

        val file =
            connection.prepareStatement(
                """
                SELECT
                    original_file_name,
                    mime_type,
                    storage_key
                FROM client_portal_documents
                WHERE company_id = ?
                  AND client_id = ?
                  AND id = ?
                  AND active = TRUE
                """.trimIndent(),
            ).use { statement ->
                statement.setObject(
                    1,
                    companyId,
                )
                statement.setObject(
                    2,
                    clientId,
                )
                statement.setObject(
                    3,
                    documentId,
                )

                statement.executeQuery().use { result ->
                    if (!result.next()) {
                        null
                    } else {
                        ClientPortalFileRecord(
                            fileName =
                                result.getString(
                                    "original_file_name",
                                ),
                            mimeType =
                                result.getString(
                                    "mime_type",
                                ),
                            storageKey =
                                result.getString(
                                    "storage_key",
                                ),
                        )
                    }
                }
            } ?: return@dbQuery null

        connection.prepareStatement(
            """
            UPDATE client_portal_documents
            SET active = FALSE,
                updated_at = NOW()
            WHERE company_id = ?
              AND client_id = ?
              AND id = ?
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.setObject(
                2,
                clientId,
            )
            statement.setObject(
                3,
                documentId,
            )
            statement.executeUpdate()
        }

        file
    }

    private fun findPermissions(
        connection: Connection,
        userId: UUID,
    ): List<String> =
        connection.prepareStatement(
            """
            SELECT permission
            FROM client_portal_user_permissions
            WHERE user_id = ?
            ORDER BY permission
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                userId,
            )

            statement.executeQuery().use { result ->
                buildList {
                    while (
                        result.next()
                    ) {
                        add(
                            result.getString(
                                "permission",
                            ),
                        )
                    }
                }
            }
        }

    private fun replacePermissions(
        connection: Connection,
        userId: UUID,
        permissions: List<String>,
    ) {
        connection.prepareStatement(
            """
            DELETE FROM client_portal_user_permissions
            WHERE user_id = ?
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                userId,
            )
            statement.executeUpdate()
        }

        connection.prepareStatement(
            """
            INSERT INTO client_portal_user_permissions (
                user_id,
                permission
            )
            VALUES (?, ?)
            ON CONFLICT DO NOTHING
            """.trimIndent(),
        ).use { statement ->
            permissions.forEach {
                    permission ->
                statement.setObject(
                    1,
                    userId,
                )
                statement.setString(
                    2,
                    permission,
                )
                statement.addBatch()
            }

            statement.executeBatch()
        }
    }

    private fun findUserResponse(
        connection: Connection,
        companyId: UUID,
        clientId: UUID,
        userId: UUID,
    ): ClientPortalUserResponse? =
        connection.prepareStatement(
            """
            SELECT
                id,
                client_id,
                name,
                email,
                status,
                last_login_at,
                created_at
            FROM client_portal_users
            WHERE company_id = ?
              AND client_id = ?
              AND id = ?
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.setObject(
                2,
                clientId,
            )
            statement.setObject(
                3,
                userId,
            )

            statement.executeQuery().use { result ->
                if (!result.next()) {
                    null
                } else {
                    ClientPortalUserResponse(
                        id =
                            result.getObject(
                                "id",
                                UUID::class.java,
                            ).toString(),
                        clientId =
                            result.getObject(
                                "client_id",
                                UUID::class.java,
                            ).toString(),
                        name =
                            result.getString(
                                "name",
                            ),
                        email =
                            result.getString(
                                "email",
                            ),
                        status =
                            result.getString(
                                "status",
                            ),
                        permissions =
                            findPermissions(
                                connection,
                                userId,
                            ),
                        lastLoginAt =
                            result.getObject(
                                "last_login_at",
                                OffsetDateTime::class.java,
                            )?.toInstant()
                                ?.toString(),
                        createdAt =
                            result.getObject(
                                "created_at",
                                OffsetDateTime::class.java,
                            ).toInstant()
                                .toString(),
                    )
                }
            }
        }

    private fun requireClient(
        connection: Connection,
        companyId: UUID,
        clientId: UUID,
    ) {
        val exists =
            connection.prepareStatement(
                """
                SELECT 1
                FROM clients
                WHERE company_id = ?
                  AND id = ?
                """.trimIndent(),
            ).use { statement ->
                statement.setObject(
                    1,
                    companyId,
                )
                statement.setObject(
                    2,
                    clientId,
                )
                statement.executeQuery()
                    .use {
                        it.next()
                    }
            }

        require(exists) {
            "Client not found."
        }
    }

    private fun scalarInt(
        connection: Connection,
        sql: String,
        companyId: UUID,
        clientId: UUID,
    ): Int =
        connection.prepareStatement(
            sql,
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.setObject(
                2,
                clientId,
            )
            statement.executeQuery()
                .use { result ->
                    result.next()
                    result.getInt(1)
                }
        }

    private fun scalarString(
        connection: Connection,
        sql: String,
        companyId: UUID,
        clientId: UUID,
    ): String? =
        connection.prepareStatement(
            sql,
        ).use { statement ->
            statement.setObject(
                1,
                companyId,
            )
            statement.setObject(
                2,
                clientId,
            )
            statement.executeQuery()
                .use { result ->
                    if (
                        result.next()
                    ) {
                        result.getString(
                            1,
                        )
                    } else {
                        null
                    }
                }
        }

    private fun currentConnection(): Connection =
        TransactionManager.current()
            .connection
            .connection as Connection
}

private fun BigDecimal.money(): String =
    setScale(
        2,
        java.math.RoundingMode.HALF_UP,
    ).toPlainString()
