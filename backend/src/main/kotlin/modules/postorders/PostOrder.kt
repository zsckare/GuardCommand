package com.modules.postorders

import java.time.Instant
import java.util.UUID

enum class PostOrderStatus {
    ACTIVE,
    ARCHIVED,
}

data class PostOrder(
    val id: UUID,
    val companyId: UUID,
    val clientId: UUID,
    val locationId: UUID,
    val title: String,
    val status: PostOrderStatus,
    val currentVersionId: UUID?,
    val createdByEmployeeId: UUID,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class PostOrderVersion(
    val id: UUID,
    val postOrderId: UUID,
    val versionNumber: Int,
    val originalFileName: String,
    val storageKey: String,
    val fileSizeBytes: Long,
    val mimeType: String,
    val notes: String?,
    val createdByEmployeeId: UUID,
    val createdAt: Instant,
    val publishedAt: Instant,
)

data class PostOrderWithVersions(
    val postOrder: PostOrder,
    val versions: List<PostOrderVersion>,
)
