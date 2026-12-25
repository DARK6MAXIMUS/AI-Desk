package com.adesk.app.feature.netscan

import androidx.compose.runtime.Immutable
import com.adesk.app.shared.domain.model.LocalNetworkInfo
import com.adesk.app.shared.domain.model.ScanProgress

@Immutable
data class HostScanUi(
    val ip: String,
    val hostname: String?,
    val ports: List<PortScanUi>
)

@Immutable
data class PortScanUi(
    val port: Int,
    val service: String
)

@Immutable
data class NetScanUiState(
    val target: String = "",
    val ports: String = "",
    val timeoutMs: String = "250",
    val allowPublic: Boolean = false,
    val resolveNames: Boolean = false,
    val detectedNetwork: LocalNetworkInfo? = null,
    val isScanning: Boolean = false,
    val progress: ScanProgress = ScanProgress(),
    val hosts: List<HostScanUi> = emptyList(),
    val scannedTargets: Int = 0,
    val scannedPorts: Int = 0,
    val elapsedMs: Long = 0,
    val showResults: Boolean = false,
    val error: String? = null
)
