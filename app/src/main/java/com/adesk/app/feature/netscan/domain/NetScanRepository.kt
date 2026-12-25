package com.adesk.app.feature.netscan.domain

import com.adesk.app.shared.domain.model.LocalNetworkInfo
import com.adesk.app.shared.domain.model.ScanProgress
import com.adesk.app.shared.domain.model.ScanRequest
import com.adesk.app.shared.domain.model.ScanResult
import kotlinx.coroutines.flow.MutableStateFlow

interface NetScanRepository {
    fun detectNetwork(): LocalNetworkInfo?
    suspend fun scan(request: ScanRequest, progress: MutableStateFlow<ScanProgress>): List<ScanResult>
}
