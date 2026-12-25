package com.adesk.app.feature.netscan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.adesk.app.di.AppGraph
import com.adesk.app.feature.netscan.data.NetScanRepositoryImpl
import com.adesk.app.feature.netscan.domain.NetScanRepository
import com.adesk.app.shared.domain.model.ScanProgress
import com.adesk.app.shared.domain.model.ScanRequest
import com.adesk.app.shared.domain.usecase.NetworkScanParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NetScanViewModel(private val repo: NetScanRepository) : ViewModel() {
    private val _ui = MutableStateFlow(NetScanUiState())
    val ui: StateFlow<NetScanUiState> = _ui
    private var scanJob: Job? = null

    init {
        val network = repo.detectNetwork()
        _ui.update {
            it.copy(
                detectedNetwork = network,
                target = network?.cidr.orEmpty()
            )
        }
    }

    fun editTarget(v: String) = _ui.update { it.copy(target = v, error = null) }
    fun editPorts(v: String) = _ui.update { it.copy(ports = v, error = null) }
    fun editTimeout(v: String) = _ui.update { it.copy(timeoutMs = v.filter(Char::isDigit).take(4), error = null) }
    fun setAllowPublic(v: Boolean) = _ui.update { it.copy(allowPublic = v, error = null) }
    fun setResolveNames(v: Boolean) = _ui.update { it.copy(resolveNames = v) }

    fun start() {
        if (_ui.value.isScanning) return
        val state = _ui.value
        val timeout = state.timeoutMs.toLongOrNull() ?: 250L
        val request = ScanRequest(
            targetSpec = state.target.trim().ifBlank { null },
            portSpec = state.ports.trim().ifBlank { null },
            timeoutMs = timeout,
            allowPublic = state.allowPublic,
            resolveNames = state.resolveNames
        )
        val parsed = try {
            NetworkScanParser.parse(request, state.detectedNetwork)
        } catch (e: IllegalArgumentException) {
            _ui.update { it.copy(error = e.message ?: "Некорректные параметры сканирования") }
            return
        }
        _ui.update {
            it.copy(
                isScanning = true,
                error = null,
                showResults = true,
                hosts = emptyList(),
                progress = ScanProgress(total = parsed.totalProbes),
                scannedTargets = parsed.targets.size,
                scannedPorts = parsed.ports.size,
                elapsedMs = 0
            )
        }
        val progress = MutableStateFlow(ScanProgress(total = parsed.totalProbes))
        scanJob = viewModelScope.launch {
            val collector = launch {
                progress.collect { p ->
                    _ui.update { it.copy(progress = p, hosts = NetScanUiMapper.groupHosts(p.found)) }
                }
            }
            val started = System.currentTimeMillis()
            try {
                val results = repo.scan(request, progress)
                _ui.update {
                    it.copy(
                        isScanning = false,
                        hosts = NetScanUiMapper.groupHosts(results),
                        progress = it.progress.copy(done = parsed.totalProbes, finished = true),
                        elapsedMs = System.currentTimeMillis() - started
                    )
                }
            } catch (e: CancellationException) {
                _ui.update { it.copy(isScanning = false) }
                throw e
            } catch (e: Exception) {
                _ui.update { it.copy(isScanning = false, error = e.message ?: "Ошибка сканирования") }
            } finally {
                collector.cancel()
            }
        }
    }

    fun stop() {
        scanJob?.cancel()
        scanJob = null
        _ui.update { it.copy(isScanning = false) }
    }

    fun resultText(): String = NetScanUiMapper.formatText(_ui.value.hosts)

    override fun onCleared() {
        scanJob?.cancel()
        super.onCleared()
    }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                NetScanViewModel(NetScanRepositoryImpl(AppGraph.container.networkScanner))
            }
        }
    }
}
