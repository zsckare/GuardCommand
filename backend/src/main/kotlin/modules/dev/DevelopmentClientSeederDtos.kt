package com.modules.dev

import kotlinx.serialization.Serializable

/**
 * Summary returned after generating a complete development Client dataset.
 */
@Serializable
data class DevelopmentClientSeedResponse(
    val companyId: String,
    val createdByEmployeeId: String,
    val createdClients: Int,
    val createdContracts: Int,
    val createdLocations: Int,
    val createdSites: Int,
    val createdTasks: Int,
    val createdPatrolTemplates: Int,
    val clients: List<DevelopmentSeededClientResponse>,
)

@Serializable
data class DevelopmentSeededClientResponse(
    val id: String,
    val code: String,
    val name: String,
    val branchId: String,
    val contractId: String,
    val locations: List<DevelopmentSeededLocationResponse>,
    val taskCount: Int,
    val patrolTemplateCount: Int,
)

@Serializable
data class DevelopmentSeededLocationResponse(
    val id: String,
    val name: String,
    val siteIds: List<String>,
)
