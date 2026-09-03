package com.modules.audit

import io.ktor.http.Headers
import io.ktor.http.HttpMethod
import io.ktor.server.application.createApplicationPlugin
import io.ktor.server.application.hooks.ResponseSent
import io.ktor.server.application.log
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import io.ktor.server.plugins.callid.callId
import io.ktor.server.request.httpMethod
import io.ktor.server.request.path
import kotlinx.coroutines.launch
import java.util.UUID

class GlobalAuditPluginConfiguration {
    lateinit var service: AuditService
}

/**
 * Global HTTP mutation auditor.
 *
 * Every authenticated POST/PUT/PATCH/DELETE is captured after the response
 * has been sent.
 *
 * Audit persistence runs in the application's coroutine scope so it never
 * blocks the response and so suspend repository/service operations can be
 * executed correctly.
 *
 * Audit failures are isolated from the business operation: an unavailable
 * audit sink must never turn a successful GuardCommand operation into a
 * failure.
 *
 * Auditor global de mutaciones HTTP.
 *
 * Cada POST/PUT/PATCH/DELETE autenticado se registra después de enviar la
 * respuesta.
 *
 * La persistencia de auditoría se ejecuta dentro del CoroutineScope de la
 * aplicación para no bloquear la respuesta y permitir correctamente las
 * operaciones suspend del repository/service.
 *
 * Los fallos de auditoría quedan aislados de la operación de negocio.
 */
val GlobalAuditPlugin =
    createApplicationPlugin(
        name = "GlobalAuditPlugin",
        createConfiguration = ::GlobalAuditPluginConfiguration,
    ) {
        val auditService =
            pluginConfig.service

        on(ResponseSent) { call ->

            val method =
                call.request.httpMethod

            if (method !in auditableMethods) {
                return@on
            }

            val path =
                call.request.path()

            if (shouldSkip(path)) {
                return@on
            }

            val principal =
                call.principal<JWTPrincipal>()
                    ?: return@on

            val employeeId =
                principal.payload.subject
                    ?.let {
                        runCatching {
                            UUID.fromString(it)
                        }.getOrNull()
                    }
                    ?: return@on

            val companyId =
                principal.payload
                    .getClaim("companyId")
                    .asString()
                    ?.let {
                        runCatching {
                            UUID.fromString(it)
                        }.getOrNull()
                    }
                    ?: return@on

            val sessionId =
                principal.payload
                    .getClaim("sessionId")
                    .asString()
                    ?.let {
                        runCatching {
                            UUID.fromString(it)
                        }.getOrNull()
                    }

            val status =
                call.response.status()?.value
                    ?: 200

            val classification =
                classifyRequest(
                    method = method,
                    path = path,
                )

            /**
             * Capture all request values before launching the coroutine.
             *
             * The response has already been sent, therefore we avoid retaining
             * or reading mutable request/call state from the asynchronous job.
             *
             * Capturamos todos los valores necesarios antes de lanzar la
             * coroutine.
             *
             * La respuesta ya fue enviada, por lo que evitamos leer estado
             * mutable de call/request desde el trabajo asíncrono.
             */
            val requestId =
                call.callId

            val ipAddress =
                clientIp(
                    call.request.headers,
                )

            val userAgent =
                call.request.headers["User-Agent"]

            val source =
                if (
                    path.startsWith(
                        "/api/v1/mobile/",
                    )
                ) {
                    "MOBILE"
                } else {
                    "ADMIN_WEB_OR_API"
                }

            /**
             * AuditService.append is suspend, therefore persistence must run
             * from a coroutine.
             *
             * Using the Application CoroutineScope also means the audit work
             * follows the lifecycle of the Ktor application.
             *
             * AuditService.append es suspend, por lo tanto la persistencia
             * debe ejecutarse desde una coroutine.
             *
             * Usar el CoroutineScope de Application también hace que el
             * trabajo de auditoría siga el ciclo de vida de Ktor.
             */
            application.launch {

                try {
                    auditService.append(
                        companyId = companyId,
                        actorEmployeeId = employeeId,
                        actorSessionId = sessionId,
                        actionCode = classification.actionCode,
                        entityType = classification.entityType,
                        entityId = classification.entityId,
                        outcome =
                            if (
                                status in 200..399
                            ) {
                                AuditOutcome.SUCCESS
                            } else {
                                AuditOutcome.FAILURE
                            },
                        requestMethod = method.value,
                        requestPath = path,
                        requestId = requestId,
                        responseStatus = status,
                        ipAddress = ipAddress,
                        userAgent = userAgent,
                        metadata =
                            mapOf(
                                "source" to source,
                            ),
                    )
                } catch (cause: Exception) {
                    /**
                     * Audit failures are intentionally isolated.
                     *
                     * The business request has already completed and must not
                     * be converted into an error because audit persistence
                     * failed.
                     *
                     * Los errores de auditoría están aislados
                     * intencionalmente.
                     *
                     * La operación de negocio ya terminó y nunca debe
                     * convertirse en error porque falló la persistencia del
                     * Audit Log.
                     */
                    application.log.error(
                        "Unable to persist audit event " +
                                "requestId=$requestId " +
                                "path=$path",
                        cause,
                    )
                }
            }
        }
    }

/**
 * HTTP methods that represent state-changing operations.
 *
 * Métodos HTTP que representan operaciones que cambian estado.
 */
private val auditableMethods =
    setOf(
        HttpMethod.Post,
        HttpMethod.Put,
        HttpMethod.Patch,
        HttpMethod.Delete,
    )

/**
 * Result of converting an HTTP mutation into a normalized audit event.
 *
 * Resultado de convertir una mutación HTTP en un evento normalizado
 * de auditoría.
 */
private data class AuditClassification(
    val actionCode: String,
    val entityType: String,
    val entityId: UUID?,
)

/**
 * Endpoints that should not produce audit entries.
 *
 * Notification read operations are intentionally excluded because they would
 * create large amounts of low-value audit noise.
 *
 * The Audit Log itself is also excluded to prevent recursive audit activity.
 *
 * Endpoints que no deben producir registros de auditoría.
 *
 * Marcar notificaciones como leídas se excluye intencionalmente porque
 * produciría grandes cantidades de ruido con poco valor.
 *
 * El propio Audit Log también se excluye para evitar actividad recursiva.
 */
private fun shouldSkip(
    path: String,
): Boolean =
    path.startsWith(
        "/api/v1/auth/",
    ) ||
            path.startsWith(
                "/api/v1/me/notifications",
            ) ||
            path.startsWith(
                "/api/v1/mobile/me/notifications",
            ) ||
            path.startsWith(
                "/api/v1/audit-log",
            )

/**
 * Classifies an HTTP mutation into an action and entity type.
 *
 * Clasifica una mutación HTTP en una acción y tipo de entidad.
 */
private fun classifyRequest(
    method: HttpMethod,
    path: String,
): AuditClassification {

    val segments =
        path
            .trim('/')
            .split('/')
            .filter {
                it.isNotBlank()
            }

    /**
     * Use the first UUID found in the URL as the primary entity identifier.
     *
     * This works with the current GuardCommand API conventions where entity
     * identifiers are UUID path segments.
     *
     * Utilizamos el primer UUID encontrado en la URL como identificador
     * principal de la entidad.
     *
     * Esto funciona con las convenciones actuales de GuardCommand donde los
     * IDs de entidades son segmentos UUID en la ruta.
     */
    val entityId =
        segments
            .asSequence()
            .mapNotNull {
                runCatching {
                    UUID.fromString(it)
                }.getOrNull()
            }
            .firstOrNull()

    val normalized =
        path.lowercase()

    val action =
        when {

            normalized.endsWith(
                "/approve",
            ) ->
                "APPROVE"

            normalized.endsWith(
                "/deny",
            ) ->
                "DENY"

            normalized.endsWith(
                "/cancel",
            ) ->
                "CANCEL"

            normalized.endsWith(
                "/activate",
            ) ->
                "ACTIVATE"

            normalized.endsWith(
                "/deactivate",
            ) ->
                "DEACTIVATE"

            normalized.endsWith(
                "/publish",
            ) ->
                "PUBLISH"

            normalized.endsWith(
                "/confirm",
            ) ->
                "CONFIRM"

            normalized.endsWith(
                "/clock-in",
            ) ->
                "CLOCK_IN"

            normalized.endsWith(
                "/clock-out",
            ) ->
                "CLOCK_OUT"

            normalized.endsWith(
                "/start",
            ) ->
                "START"

            normalized.endsWith(
                "/complete",
            ) ->
                "COMPLETE"

            normalized.endsWith(
                "/skip",
            ) ->
                "SKIP"

            normalized.endsWith(
                "/acknowledge",
            ) ->
                "ACKNOWLEDGE"

            normalized.endsWith(
                "/assign",
            ) ->
                "ASSIGN"

            normalized.endsWith(
                "/unassign",
            ) ->
                "UNASSIGN"

            method == HttpMethod.Post &&
                    entityId == null ->
                "CREATE"

            method == HttpMethod.Delete ->
                "DELETE"

            method == HttpMethod.Put ||
                    method == HttpMethod.Patch ->
                "UPDATE"

            else ->
                "ACTION"
        }

    val entityType =
        when {

            normalized.contains(
                "/time-off",
            ) ->
                "TIME_OFF"

            normalized.contains(
                "/schedule/shifts",
            ) ->
                "SHIFT"

            normalized.contains(
                "/shift-series",
            ) ->
                "SHIFT_SERIES"

            normalized.contains(
                "/schedule/week",
            ) ->
                "SCHEDULE_WEEK"

            normalized.contains(
                "/operations/coverage",
            ) ->
                "COVERAGE"

            normalized.contains(
                "/attendance",
            ) ->
                "ATTENDANCE"

            normalized.contains(
                "/employees",
            ) ->
                "EMPLOYEE"

            normalized.contains(
                "/roles",
            ) ->
                "ROLE"

            normalized.contains(
                "/companies",
            ) ->
                "COMPANY"

            normalized.contains(
                "/branches",
            ) ->
                "BRANCH"

            normalized.contains(
                "/clients",
            ) ->
                "CLIENT"

            normalized.contains(
                "/locations",
            ) ->
                "LOCATION"

            normalized.contains(
                "/sites",
            ) ->
                "SITE"

            normalized.contains(
                "/contracts",
            ) ->
                "CONTRACT"

            normalized.contains(
                "/patrol",
            ) ->
                "PATROL"

            normalized.contains(
                "/tasks",
            ) ->
                "TASK"

            normalized.contains(
                "/post-orders",
            ) ->
                "POST_ORDER"

            normalized.contains(
                "/incidents",
            ) ->
                "INCIDENT"

            normalized.contains(
                "/dar",
            ) ->
                "DAR"

            normalized.contains(
                "/payroll/holidays",
            ) ->
                "HOLIDAY"

            normalized.contains(
                "/payroll/overtime",
            ) ->
                "OVERTIME_SETTINGS"

            normalized.contains(
                "/availability",
            ) ->
                "AVAILABILITY"

            else ->
                segments
                    .dropWhile {
                        it == "api" ||
                                it == "v1" ||
                                it == "mobile" ||
                                it == "me"
                    }
                    .firstOrNull()
                    ?.replace(
                        '-',
                        '_',
                    )
                    ?.uppercase()
                    ?: "UNKNOWN"
        }

    return AuditClassification(
        actionCode = action,
        entityType = entityType,
        entityId = entityId,
    )
}

/**
 * Resolves the client IP address while supporting reverse proxies.
 *
 * Resuelve la dirección IP del cliente considerando reverse proxies.
 */
private fun clientIp(
    headers: Headers,
): String? =
    headers["X-Forwarded-For"]
        ?.substringBefore(',')
        ?.trim()
        ?.takeIf {
            it.isNotEmpty()
        }
        ?: headers["X-Real-IP"]