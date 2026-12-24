package com.adesk.app.feature.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.adesk.app.di.AppGraph
import com.adesk.app.feature.update.data.UpdateRepositoryImpl
import com.adesk.app.feature.update.domain.UpdateRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class UpdateViewModel(private val repo: UpdateRepository) : ViewModel() {

    val ui: StateFlow<UpdateUiState> = repo.state
        .map { UpdateUiMapper.toUi(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, UpdateUiState())

    fun onEvent(event: UpdateEvent) {
        when (event) {
            UpdateEvent.Check -> viewModelScope.launch { repo.checkForUpdate() }
            UpdateEvent.Download -> viewModelScope.launch { repo.downloadUpdate() }
        }
    }

    fun install(): Result<Unit> = repo.installDownloaded()

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer { UpdateViewModel(UpdateRepositoryImpl(AppGraph.container.updateRepository)) }
        }
    }
}
