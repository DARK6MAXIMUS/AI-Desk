package com.adesk.app.feature.netscan.data

import com.adesk.app.feature.netscan.domain.NetScanRepository
import com.adesk.app.shared.data.network.NetworkScanner
import com.adesk.app.shared.domain.model.LocalNetworkInfo
import com.adesk.app.shared.domain.model.ScanProgress
import com.adesk.app.shared.domain.model.ScanRequest
import com.adesk.app.shared.domain.model.ScanResult
import kotlinx.coroutines.flow.MutableStateFlow

class NetScanRepositoryImpl(private val scanner: NetworkScanner) : NetScanRepository {
    override fun detectNetwork(): LocalNetworkInfo? = scanner.detectLocalNetwork()

    override suspend fun scan(
        request: ScanRequest,
        progress: MutableStateFlow<ScanProgress>
    ): List<ScanResult> = scanner.scan(request, progress)
}
