package com.modules.analytics

import com.common.ValidationException
import java.time.LocalDate
import java.util.UUID

class ProfitabilityService(private val repository: ProfitabilityRepository) {
    suspend fun report(companyId: UUID, fromRaw: String?, toRaw: String?, clientRaw: String?, locationRaw: String?): ProfitabilityResponse {
        val from = fromRaw.date("from")
        val to = toRaw.date("to")
        if (to.isBefore(from)) throw ValidationException(message = "to cannot be before from.")
        val client = clientRaw?.takeIf { it.isNotBlank() }?.uuid("clientId")
        val location = locationRaw?.takeIf { it.isNotBlank() }?.uuid("locationId")
        return repository.report(companyId, from, to, client, location)
    }
}

private fun String?.date(field: String): LocalDate = try { LocalDate.parse(this ?: "") } catch (_: Exception) { throw ValidationException(message = "$field must use YYYY-MM-DD format.") }
private fun String.uuid(field: String): UUID = try { UUID.fromString(this) } catch (_: Exception) { throw ValidationException(message = "$field must be a valid UUID.") }
