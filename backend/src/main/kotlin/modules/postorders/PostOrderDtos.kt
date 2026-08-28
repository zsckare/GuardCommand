package com.modules.postorders

import kotlinx.serialization.Serializable

@Serializable
data class PostOrderVersionResponse(
    val id: String,
    val versionNumber: Int,
    val originalFileName: String,
    val fileSizeBytes: Long,
    val mimeType: String,
    val notes: String?,
    val createdByEmployeeId: String,
    val createdAt: String,
    val publishedAt: String,
)

@Serializable
data class PostOrderResponse(
    val id: String,
    val clientId: String,
    val locationId: String,
    val title: String,
    val status: String,
    val currentVersionId: String?,
    val versions: List<PostOrderVersionResponse>,
    val createdAt: String,
    val updatedAt: String,
)

fun PostOrderWithVersions.toResponse() =
    PostOrderResponse(
        id =
            postOrder.id.toString(),
        clientId =
            postOrder.clientId.toString(),
        locationId =
            postOrder.locationId.toString(),
        title =
            postOrder.title,
        status =
            postOrder.status.name,
        currentVersionId =
            postOrder.currentVersionId
                ?.toString(),
        versions =
            versions.map {
                it.toResponse()
            },
        createdAt =
            postOrder.createdAt.toString(),
        updatedAt =
            postOrder.updatedAt.toString(),
    )

fun PostOrderVersion.toResponse() =
    PostOrderVersionResponse(
        id = id.toString(),
        versionNumber = versionNumber,
        originalFileName = originalFileName,
        fileSizeBytes = fileSizeBytes,
        mimeType = mimeType,
        notes = notes,
        createdByEmployeeId =
            createdByEmployeeId.toString(),
        createdAt = createdAt.toString(),
        publishedAt = publishedAt.toString(),
    )
