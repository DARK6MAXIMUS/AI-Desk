package com.adesk.app.domain

import com.adesk.app.core.datastore.AppSettings
import com.adesk.app.core.datastore.AppTheme
import com.adesk.app.feature.archive.ArchiveUiMapper
import com.adesk.app.feature.chat.ChatUiMapper
import com.adesk.app.feature.chatinfo.ChatInfoUiMapper
import com.adesk.app.feature.home.HomeUiMapper
import com.adesk.app.feature.prompts.PromptsUiMapper
import com.adesk.app.feature.providers.ProvidersUiMapper
import com.adesk.app.feature.settings.SettingsUiMapper
import com.adesk.app.feature.themes.ThemesUiMapper
import com.adesk.app.feature.update.UpdateUiMapper
import com.adesk.app.shared.data.remote.dto.ChatMessageDto
import com.adesk.app.shared.data.remote.dto.ChatResponseDto
import com.adesk.app.shared.data.remote.dto.ChoiceDto
import com.adesk.app.shared.data.remote.dto.UsageDto
import com.adesk.app.shared.data.remote.dto.toDomain
import com.adesk.app.shared.data.update.UpdateState
import com.adesk.app.shared.domain.model.ChatEntity
import com.adesk.app.shared.domain.model.PromptEntity
import com.adesk.app.shared.domain.model.ProviderEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UiMapperTest {

    @Test
    fun chatMapperBuildsReadableCaption() {
        assertTrue(ChatUiMapper.modelCaption(true, "gpt-4o").contains("gpt-4o"))
        assertTrue(ChatUiMapper.modelCaption(false, null).contains("недоступен"))
        assertEquals("Не удалось получить ответ", ChatUiMapper.sendErrorMessage(null))
    }

    @Test
    fun homeAndArchiveMappersBuildMessages() {
        assertEquals("Активных чатов: 2", HomeUiMapper.chatCountLabel(2))
        assertEquals("Чат восстановлен", ArchiveUiMapper.restoredMessage(null))
    }

    @Test
    fun promptsAndProvidersMappers() {
        assertEquals("Инструкция сохранена", PromptsUiMapper.savedMessage())
        val provider = ProviderEntity(id = 7, name = "OpenAI", baseUrl = "https://api.example.com/v1")
        val ui = ProvidersUiMapper.toUi(provider, listOf("gpt-4o"), hasKey = true)
        assertEquals(7L, ui.id)
        assertEquals("OpenAI", ui.name)
        assertTrue(ui.hasKey)
    }

    @Test
    fun settingsAndThemesMappers() {
        val settings = AppSettings(theme = AppTheme.SAGE)
        val ui = SettingsUiMapper.toUi(settings, totalTokens = 123, message = "ok")
        assertEquals(AppTheme.SAGE, ui.settings.theme)
        assertEquals(123L, ui.totalTokens)
        assertEquals("ok", ui.message)
        assertEquals(AppTheme.SAGE, ThemesUiMapper.toUi(settings).theme)
        assertEquals("Удалено просроченных чатов: 3", SettingsUiMapper.cleanupMessage(3))
    }

    @Test
    fun updateMapperWrapsState() {
        val state = UpdateState(checking = true)
        assertTrue(UpdateUiMapper.toUi(state).state.checking)
    }

    @Test
    fun chatInfoMapperFillsAllFields() {
        val chat = ChatEntity(
            id = 1,
            title = "Чат",
            providerId = 2,
            model = "gpt-4o",
            tokensTotal = 50,
            createdAt = 1000
        )
        val provider = ProviderEntity(id = 2, name = "OpenAI", baseUrl = "https://api.example.com/v1")
        val prompt = PromptEntity(id = 3, title = "Коротко", body = "Отвечай кратко")
        val ui = ChatInfoUiMapper.stateFrom(chat, provider, prompt, 2 to 5)
        assertEquals("OpenAI", ui.providerName)
        assertEquals("Коротко", ui.promptTitle)
        assertEquals("gpt-4o", ui.model)
        assertEquals(50L, ui.tokensTotal)
        assertEquals(2, ui.userCount)
        assertEquals(5, ui.assistantCount)
    }

    @Test
    fun aiMapperConvertsDtosToDomainModels() {
        val dto = ChatResponseDto(
            model = "gpt-4o",
            choices = listOf(ChoiceDto(message = ChatMessageDto("assistant", "Привет"))),
            usage = UsageDto(promptTokens = 3, completionTokens = 4, totalTokens = 7)
        )
        val domain = dto.toDomain()
        assertEquals("gpt-4o", domain.model)
        assertEquals("Привет", domain.content)
        assertEquals(7, domain.usage?.totalTokens)
    }
}
