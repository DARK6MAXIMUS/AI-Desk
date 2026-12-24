package com.adesk.app.feature.themes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.adesk.app.feature.themes.data.ThemesRepositoryImpl
import com.adesk.app.feature.themes.domain.ThemesRepository
import com.adesk.app.di.AppGraph
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ThemesViewModel(private val repo: ThemesRepository) : ViewModel() {

    val ui: StateFlow<ThemesUiState> = repo.settings
        .map { ThemesUiMapper.toUi(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemesUiState())

    fun onEvent(event: ThemesEvent) {
        when (event) {
            is ThemesEvent.SelectTheme -> viewModelScope.launch {
                repo.setTheme(event.theme)
            }
        }
    }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer { ThemesViewModel(ThemesRepositoryImpl(AppGraph.container.settingsDataStore)) }
        }
    }
}
