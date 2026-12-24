package com.adesk.app.feature.providers

import com.adesk.app.shared.domain.model.ProviderEntity

internal object ProvidersUiMapper {
    fun toUi(provider: ProviderEntity, models: List<String>, hasKey: Boolean): ProviderUi =
        ProviderUi(
            id = provider.id,
            name = provider.name,
            baseUrl = provider.baseUrl,
            models = models,
            hasKey = hasKey
        )
}
