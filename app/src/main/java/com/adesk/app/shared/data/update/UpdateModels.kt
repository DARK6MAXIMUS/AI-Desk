package com.adesk.app.shared.data.update

import java.io.File

data class UpdateInfo(
    val versionName: String,
    val versionCode: Int,
    val apkUrl: String,
    val releaseNotes: String,
    val publishedAt: String,
    val sha256: String = ""
)

data class UpdateState(
    val checking: Boolean = false,
    val downloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val available: UpdateInfo? = null,
    val downloadedFile: File? = null,
    val error: String? = null,
    val notConfigured: Boolean = false,
    val lastCheckedAt: Long? = null
)
