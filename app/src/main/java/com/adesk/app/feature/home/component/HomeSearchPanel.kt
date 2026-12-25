package com.adesk.app.feature.home.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.adesk.app.core.design.component.AppSearchField
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.feature.home.HomeUiMapper

@Composable
internal fun HomeSearchPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    chatsCount: Int,
    notesOnly: Boolean,
    onToggleNotes: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        AppSearchField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = "Поиск по названию и сообщениям",
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DesignTokens.spaceL, vertical = DesignTokens.spaceS)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DesignTokens.spaceL),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)
        ) {
            FilterChip(
                selected = notesOnly,
                onClick = onToggleNotes,
                label = { Text("Только заметки") }
            )
            if (chatsCount > 0) {
                Text(
                    HomeUiMapper.chatCountLabel(chatsCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
