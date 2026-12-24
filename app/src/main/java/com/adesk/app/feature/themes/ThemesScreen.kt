package com.adesk.app.feature.themes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.App
import com.adesk.app.core.datastore.AppTheme
import com.adesk.app.core.design.component.rememberSmoothFlingBehavior
import com.adesk.app.core.design.component.screenContentPadding
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.core.design.theme.ThemeSwatch
import com.adesk.app.core.design.theme.themeSwatch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemesScreen(onBack: () -> Unit) {
    val vm: ThemesViewModel = viewModel(factory = ThemesViewModel.factory())
    val ui by vm.ui.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val baseThemes = AppTheme.values().filter { !it.premium }
    val premiumThemes = AppTheme.values().filter { it.premium }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Темы") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            state = androidx.compose.foundation.lazy.rememberLazyListState(),
            flingBehavior = rememberSmoothFlingBehavior(),
            contentPadding = screenContentPadding(),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceM),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            item {
                Text(
                    "Спокойные темы без ярких цветов. Выбор применяется сразу ко всему приложению.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                SectionTitle("Базовые")
            }
            items(baseThemes, key = { "base_${it.id}" }) { theme ->
                ThemeCard(
                    theme = theme,
                    selected = ui.theme == theme,
                    swatch = themeSwatch(theme, systemDark),
                    onSelect = { vm.onEvent(ThemesEvent.SelectTheme(theme)) }
                )
            }
            item {
                Spacer(Modifier.height(DesignTokens.spaceS))
                SectionTitle("Премиальные")
            }
            items(premiumThemes, key = { "premium_${it.id}" }) { theme ->
                ThemeCard(
                    theme = theme,
                    selected = ui.theme == theme,
                    swatch = themeSwatch(theme, systemDark),
                    onSelect = { vm.onEvent(ThemesEvent.SelectTheme(theme)) }
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = DesignTokens.spaceS)
    )
}

@Composable
private fun ThemeCard(
    theme: AppTheme,
    selected: Boolean,
    swatch: ThemeSwatch,
    onSelect: () -> Unit
) {
    Card(
        onClick = onSelect,
        shape = RoundedCornerShape(DesignTokens.radiusM),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 5.dp else 2.dp),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(DesignTokens.spaceL)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = selected, onClick = null)
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(theme.title, style = MaterialTheme.typography.titleMedium)
                        if (theme.premium) {
                            Spacer(Modifier.width(DesignTokens.spaceS))
                            Text(
                                "Премиум",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        theme.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(DesignTokens.spaceS))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(DesignTokens.radiusS))
                    .background(swatch.background)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(DesignTokens.spaceS),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)
                ) {
                    Box(
                        Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(swatch.surface)
                    )
                    Box(
                        Modifier
                            .height(20.dp)
                            .width(84.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(swatch.primary)
                    )
                    Box(
                        Modifier
                            .height(14.dp)
                            .width(52.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(swatch.surface.copy(alpha = 0.85f))
                    )
                }
            }
        }
    }
}
