package com.adesk.app.shared.domain.model

data class LocalNetworkInfo(
    val interfaceName: String,
    val ipAddress: String,
    val prefixLength: Int,
    val gateway: String?,
    val cidr: String
)

data class ScanRequest(
    val targetSpec: String? = null,
    val portSpec: String? = null,
    val timeoutMs: Long = 250L,
    val allowPublic: Boolean = false,
    val resolveNames: Boolean = false
)

data class ParsedScan(
    val targets: List<String>,
    val ports: List<Int>,
    val timeoutMs: Long,
    val totalProbes: Int
)

data class ScanResult(
    val ip: String,
    val port: Int,
    val service: String,
    val hostname: String? = null
)

data class ScanProgress(
    val done: Int = 0,
    val total: Int = 0,
    val found: List<ScanResult> = emptyList(),
    val finished: Boolean = false
)
