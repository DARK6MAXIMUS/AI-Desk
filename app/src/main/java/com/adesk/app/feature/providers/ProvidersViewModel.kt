package com.adesk.app.feature.providers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.adesk.app.di.AppGraph
import com.adesk.app.feature.providers.data.ProvidersRepositoryImpl
import com.adesk.app.feature.providers.domain.ProvidersRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class ProvidersViewModel(private val repo: ProvidersRepository) : ViewModel() {
    val providers: StateFlow<List<ProviderUi>> = repo.observeAll()
        .map { list ->
            list.map { p ->
                ProvidersUiMapper.toUi(p, repo.modelsOf(p), repo.hasKey(p.id))
            }
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _ui = MutableStateFlow(ProvidersUiState())
    val ui: StateFlow<ProvidersUiState> = _ui

    fun openEditor(id: Long?) {
        viewModelScope.launch {
            val existing = id?.let { repo.getById(it) }
            _ui.update {
                it.copy(
                    editor = ProviderEditor(
                        id = existing?.id,
                        name = existing?.name.orEmpty(),
                        baseUrl = existing?.baseUrl.orEmpty(),
                        key = "",
                        error = null
                    )
                )
            }
        }
    }

    fun editName(v: String) = _ui.update { s -> s.copy(editor = s.editor?.copy(name = v, error = null)) }
    fun editUrl(v: String) = _ui.update { s -> s.copy(editor = s.editor?.copy(baseUrl = v, error = null)) }
    fun editKey(v: String) = _ui.update { s -> s.copy(editor = s.editor?.copy(key = v, error = null)) }
    fun toggleKeyVisible() = _ui.update { s -> s.copy(editor = s.editor?.copy(keyVisible = !(s.editor.keyVisible))) }
    fun closeEditor() = _ui.update { it.copy(editor = null) }

    fun saveEditor() {
        val editor = _ui.value.editor ?: return
        viewModelScope.launch {
            val result = if (editor.id == null) {
                repo.add(editor.name, editor.baseUrl, editor.key)
            } else {
                repo.update(editor.id, editor.name, editor.baseUrl, editor.key.ifBlank { null })
            }
            result.fold(
                onSuccess = {
                    _ui.update {
                        it.copy(editor = null, message = if (editor.id == null) "Подключение добавлено" else "Сохранено")
                    }
                },
                onFailure = { e ->
                    _ui.update { it.copy(editor = it.editor?.copy(error = e.message ?: "Ошибка")) }
                }
            )
        }
    }

    fun askDelete(p: ProviderUi) = _ui.update { it.copy(deleteTarget = p) }
    fun cancelDelete() = _ui.update { it.copy(deleteTarget = null) }

    fun confirmDelete() {
        val target = _ui.value.deleteTarget ?: return
        viewModelScope.launch {
            repo.delete(target.id)
            _ui.update { it.copy(deleteTarget = null, message = "Подключение удалено") }
        }
    }

    fun test(id: Long) {
        if (_ui.value.testingId != null) return
        _ui.update { it.copy(testingId = id) }
        viewModelScope.launch {
            val result = repo.testConnection(id)
            _ui.update {
                it.copy(
                    testingId = null,
                    message = result.fold(
                        onSuccess = { n ->
                            if (n > 0) {
                                "Связь есть. Доступно моделей: $n"
                            } else {
                                "Связь есть, но список моделей пуст. Название модели можно ввести вручную при создании чата"
                            }
                        },
                        onFailure = { e -> e.message ?: "Ошибка соединения" }
                    )
                )
            }
        }
    }

    fun testAll() {
        if (_ui.value.testingId != null || _ui.value.testingAll) return
        val list = providers.value
        if (list.isEmpty()) return
        _ui.update { it.copy(testingAll = true, message = "Проверяем сервисы…") }
        viewModelScope.launch {
            val gate = Semaphore(3)
            val results = coroutineScope {
                list.map { provider ->
                    async {
                        gate.withPermit { repo.testConnection(provider.id) }
                    }
                }.awaitAll()
            }
            val ok = results.count { it.isSuccess }
            val failed = results.size - ok
            val models = results.sumOf { it.getOrDefault(0) }
            _ui.update {
                it.copy(
                    testingAll = false,
                    message = "Проверено сервисов: $ok, с ошибкой: $failed, доступно моделей: $models"
                )
            }
        }
    }

    fun clearMessage() = _ui.update { it.copy(message = null) }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer { ProvidersViewModel(ProvidersRepositoryImpl(AppGraph.container.providerRepository)) }
        }
    }
}
