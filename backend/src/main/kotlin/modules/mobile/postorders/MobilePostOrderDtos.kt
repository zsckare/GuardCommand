package com.modules.mobile.postorders

import kotlinx.serialization.Serializable

@Serializable
data class MobilePostOrderResponse(
    val id: String,
    val title: String,
    val versionId: String,
    val versionNumber: Int,
    val originalFileName: String,
    val fileSizeBytes: Long,
    val publishedAt: String,
    val notes: String?,
    val acknowledgedAt: String?,
) {
    val acknowledged:
            Boolean
        get() =
            acknowledgedAt != null
}
