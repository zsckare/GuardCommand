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
 * has been sent. Persistence runs in the Application CoroutineScope and audit
 * failures never alter the already-completed business response.
 *
 * Auditor global de mutaciones HTTP.
 *
 * Cada POST/PUT/PATCH/DELETE autenticado se registra después de enviar la
 * respuesta. La persistencia corre en el CoroutineScope de Application y los
 * fallos de auditoría nunca alteran la respuesta de negocio ya completada.
 */
val GlobalAuditPlugin =
    createApplicationPlugin(
        name = "GlobalAuditPlugin",
        createConfiguration = ::GlobalAuditPluginConfiguration,
    ) {
        val auditService = pluginConfig.service

        on(ResponseSent) { call ->
            val method = call.request.httpMethod

            if (method !in auditableMethods) {
                return@on
            }

            val path = call.request.path()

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

            /*
             * Capture all request values before launching the coroutine.
             *
             * Capturamos todos los valores antes de lanzar la coroutine para
             * no depender del estado de call después de enviar la respuesta.
             */
            val requestId = call.callId
            val ipAddress = clientIp(call.request.headers)
            val userAgent = call.request.headers["User-Agent"]
            val source =
                if (path.startsWith("/api/v1/mobile/")) {
                    "MOBILE"
                } else {
                    "ADMIN_WEB_OR_API"
                }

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
                            if (status in 200..399) {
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
                    application.log.error(
                        "Unable to persist audit event requestId=$requestId path=$path",
                        cause,
                    )
                }
            }
        }
    }

private val auditableMethods =
    setOf(
        HttpMethod.Post,
        HttpMethod.Put,
        HttpMethod.Patch,
        HttpMethod.Delete,
    )

private data class AuditClassification(
    val actionCode: String,
    val entityType: String,
    val entityId: UUID?,
)

private fun shouldSkip(
    path: String,
): Boolean =
    path.startsWith("/api/v1/auth/") ||
            path.startsWith("/api/v1/me/notifications") ||
            path.startsWith("/api/v1/mobile/me/notifications") ||
            path.startsWith("/api/v1/audit-log")

/**
 * Converts a request path into stable audit semantics.
 *
 * For nested resources, the last relevant resource wins. The target entity ID
 * is the last UUID in the path, except for CREATE operations where a UUID in
 * the URL belongs to the parent resource and therefore must not be stored as
 * the newly-created entity ID.
 *
 * Convierte la ruta en semántica estable de auditoría.
 *
 * En recursos anidados gana el último recurso relevante. El entity ID objetivo
 * es el último UUID de la ruta, excepto en CREATE, donde un UUID presente
 * pertenece al recurso padre y no al registro recién creado.
 */
private fun classifyRequest(
    method: HttpMethod,
    path: String,
): AuditClassification {
    val segments =
        path
            .trim('/')
            .split('/')
            .filter { it.isNotBlank() }

    val normalizedSegments =
        segments.map { it.lowercase() }

    val normalizedPath =
        "/" + normalizedSegments.joinToString("/")

    val terminalAction =
        normalizedSegments.lastOrNull()

    val action =
        when (terminalAction) {
            "approve" -> "APPROVE"
            "deny" -> "DENY"
            "cancel" -> "CANCEL"
            "activate" -> "ACTIVATE"
            "deactivate" -> "DEACTIVATE"
            "publish" -> "PUBLISH"
            "confirm" -> "CONFIRM"
            "clock-in" -> "CLOCK_IN"
            "clock-out" -> "CLOCK_OUT"
            "start" -> "START"
            "complete" -> "COMPLETE"
            "skip" -> "SKIP"
            "acknowledge" -> "ACKNOWLEDGE"
            "assign" -> "ASSIGN"
            "unassign" -> "UNASSIGN"
            else ->
                when (method) {
                    HttpMethod.Post ->
                        if (isCollectionPost(normalizedSegments)) {
                            "CREATE"
                        } else {
                            "ACTION"
                        }

                    HttpMethod.Delete -> "DELETE"
                    HttpMethod.Put,
                    HttpMethod.Patch -> "UPDATE"

                    else -> "ACTION"
                }
        }

    val entityType =
        resolveEntityType(
            normalizedPath = normalizedPath,
            segments = normalizedSegments,
        )

    val entityId =
        if (action == "CREATE") {
            null
        } else {
            segments
                .asReversed()
                .asSequence()
                .mapNotNull {
                    runCatching {
                        UUID.fromString(it)
                    }.getOrNull()
                }
                .firstOrNull()
        }

    return AuditClassification(
        actionCode = action,
        entityType = entityType,
        entityId = entityId,
    )
}

/**
 * Determines whether POST targets a collection resource rather than an action.
 *
 * Determina si POST apunta a una colección y no a una acción.
 */
private fun isCollectionPost(
    segments: List<String>,
): Boolean {
    val last = segments.lastOrNull() ?: return false
    return last in resourceSegments
}

/**
 * Resolves the logical business entity represented by the route.
 *
 * Route families with stronger semantics are handled first. Generic nested
 * CRUD resources then use the last recognized resource segment so
 * /clients/{clientId}/locations/{locationId} resolves to LOCATION.
 *
 * Resuelve la entidad lógica representada por la ruta.
 *
 * Primero se resuelven familias de rutas con semántica fuerte. Después, los
 * CRUD anidados usan el último segmento reconocido, de modo que
 * /clients/{clientId}/locations/{locationId} se resuelva como LOCATION.
 */
private fun resolveEntityType(
    normalizedPath: String,
    segments: List<String>,
): String {
    when {
        normalizedPath.contains("/time-off") ->
            return "TIME_OFF"

        normalizedPath.contains("/operations/coverage") ->
            return "COVERAGE"

        normalizedPath.contains("/schedule/shifts") ->
            return "SHIFT"

        normalizedPath.contains("/shift-series") ->
            return "SHIFT_SERIES"

        normalizedPath.contains("/schedule/week") ->
            return "SCHEDULE_WEEK"

        normalizedPath.contains("/payroll/holidays") ->
            return "HOLIDAY"

        normalizedPath.contains("/payroll/overtime") ->
            return "OVERTIME_SETTINGS"
    }

    val resource =
        segments
            .asReversed()
            .firstOrNull {
                it in entityTypeByResource
            }

    if (resource != null) {
        return entityTypeByResource.getValue(resource)
    }

    return segments
        .dropWhile {
            it == "api" ||
                    it == "v1" ||
                    it == "mobile" ||
                    it == "me"
        }
        .firstOrNull()
        ?.replace('-', '_')
        ?.uppercase()
        ?: "UNKNOWN"
}

private val entityTypeByResource =
    mapOf(
        "attendance" to "ATTENDANCE",
        "employees" to "EMPLOYEE",
        "roles" to "ROLE",
        "companies" to "COMPANY",
        "branches" to "BRANCH",
        "clients" to "CLIENT",
        "locations" to "LOCATION",
        "sites" to "SITE",
        "contracts" to "CONTRACT",
        "patrol" to "PATROL",
        "patrols" to "PATROL",
        "tasks" to "TASK",
        "post-orders" to "POST_ORDER",
        "incidents" to "INCIDENT",
        "dar" to "DAR",
        "availability" to "AVAILABILITY",
    )

private val resourceSegments =
    entityTypeByResource.keys +
            setOf(
                "time-off",
                "coverage",
                "shifts",
                "shift-series",
                "week",
                "holidays",
                "overtime",
            )

private fun clientIp(
    headers: Headers,
): String? =
    headers["X-Forwarded-For"]
        ?.substringBefore(',')
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: headers["X-Real-IP"]
