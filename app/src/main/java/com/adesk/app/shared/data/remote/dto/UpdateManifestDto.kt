package com.adesk.app.shared.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class UpdateManifestDto(
    val versionName: String = "",
    val versionCode: Int = 0,
    val apkUrl: String = "",
    val releaseNotes: String = "",
    val publishedAt: String = "",
    val sha256: String = ""
)
