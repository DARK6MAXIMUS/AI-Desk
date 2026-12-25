package com.adesk.app.feature.home.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.feature.home.HomeUiMapper

@Composable
internal fun HomeSearchPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    chatsCount: Int
) {
    Column(Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Поиск по названию и сообщениям") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = if (query.isNotBlank()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Очистить поиск")
                    }
                }
            } else {
                null
            },
            singleLine = true,
            shape = RoundedCornerShape(DesignTokens.radiusM),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DesignTokens.spaceL, vertical = DesignTokens.spaceS)
        )
        if (chatsCount > 0) {
            Text(
                HomeUiMapper.chatCountLabel(chatsCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = DesignTokens.spaceL, vertical = DesignTokens.spaceXs)
            )
        }
    }
}
