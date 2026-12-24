package com.adesk.app.core.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.core.design.theme.LocalAppSettings

@Composable
fun MarkdownContent(
    text: String,
    textColor: Color,
    query: String,
    markColor: Color,
    selecting: Boolean,
    streaming: Boolean = false,
    modifier: Modifier = Modifier
) {
    val blocks = remember(text) { MarkdownCache.blocks(text) }
    val scale = LocalAppSettings.current.chatTextScale.coerceIn(0.8f, 1.5f)
    val bodyStyle = MaterialTheme.typography.bodyLarge.scaled(scale)
    val colors = MdColors(
        text = textColor,
        secondary = MaterialTheme.colorScheme.onSurfaceVariant,
        primary = MaterialTheme.colorScheme.primary,
        codeBackground = MaterialTheme.colorScheme.surfaceVariant,
        surface = MaterialTheme.colorScheme.surfaceVariant,
        outline = MaterialTheme.colorScheme.outline,
        error = MaterialTheme.colorScheme.error,
        isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceXs)) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val headingStyle = when (block.level) {
                        1 -> MaterialTheme.typography.headlineSmall
                        2 -> MaterialTheme.typography.titleLarge
                        3 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                    }.scaled(scale)
                    InlineBlock(
                        text = block.text,
                        style = headingStyle,
                        color = textColor,
                        query = query,
                        markColor = markColor,
                        colors = colors,
                        selecting = selecting,
                        modifier = Modifier.padding(top = DesignTokens.spaceS)
                    )
                }
                is MdBlock.Paragraph -> InlineBlock(
                    text = block.text,
                    style = bodyStyle,
                    color = textColor,
                    query = query,
                    markColor = markColor,
                    colors = colors,
                    selecting = selecting
                )
                is MdBlock.ListItem -> ListRow(
                    block = block,
                    style = bodyStyle,
                    textColor = textColor,
                    query = query,
                    markColor = markColor,
                    colors = colors,
                    selecting = selecting
                )
                is MdBlock.Quote -> QuoteBlock(
                    block = block,
                    style = bodyStyle,
                    textColor = textColor,
                    query = query,
                    markColor = markColor,
                    colors = colors,
                    scale = scale,
                    selecting = selecting
                )
                is MdBlock.Code -> CodeBlock(block.language, block.code, highlight = !streaming)
                is MdBlock.Footnote -> FootnoteBlock(
                    block = block,
                    style = MaterialTheme.typography.bodyMedium.scaled(scale),
                    query = query,
                    markColor = markColor,
                    colors = colors,
                    selecting = selecting
                )
                MdBlock.Divider -> HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                    modifier = Modifier.padding(vertical = DesignTokens.spaceXs)
                )
            }
        }
    }
}

@Composable
private fun InlineBlock(
    text: String,
    style: TextStyle,
    color: Color,
    query: String,
    markColor: Color,
    colors: MdColors,
    selecting: Boolean,
    modifier: Modifier = Modifier
) {
    val annotated = remember(text, color, query, markColor, colors) {
        buildInlineMarkdown(text, color, query, markColor, colors)
    }
    if (selecting) {
        SelectionContainer {
            Text(text = annotated, style = style, color = color, modifier = modifier)
        }
    } else {
        Text(text = annotated, style = style, color = color, modifier = modifier)
    }
}

@Composable
private fun ListRow(
    block: MdBlock.ListItem,
    style: TextStyle,
    textColor: Color,
    query: String,
    markColor: Color,
    colors: MdColors,
    selecting: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (block.indent * 16).dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = block.marker,
            style = style,
            color = if (block.isTask) colors.primary else colors.secondary,
            modifier = Modifier.widthIn(min = 22.dp)
        )
        Spacer(Modifier.width(DesignTokens.spaceXs))
        InlineBlock(
            text = block.text,
            style = style,
            color = textColor,
            query = query,
            markColor = markColor,
            colors = colors,
            selecting = selecting,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuoteBlock(
    block: MdBlock.Quote,
    style: TextStyle,
    textColor: Color,
    query: String,
    markColor: Color,
    colors: MdColors,
    scale: Float,
    selecting: Boolean
) {
    val accent = when (block.callout) {
        CalloutType.TIP -> colors.tip
        CalloutType.WARNING -> colors.warning
        CalloutType.DANGER -> colors.error
        CalloutType.IMPORTANT -> colors.primary
        CalloutType.NOTE -> colors.primary
        CalloutType.QUOTE -> colors.secondary
        null -> colors.outline
    }
    Surface(
        color = accent.copy(alpha = 0.10f),
        shape = RoundedCornerShape(DesignTokens.radiusS),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = DesignTokens.spaceM, vertical = DesignTokens.spaceS),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceXs)
            ) {
                if (block.title != null) {
                    Text(
                        text = block.title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = MaterialTheme.typography.labelLarge.fontSize * scale
                        ),
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                val quoteColor = if (block.callout == null) colors.secondary else textColor
                block.lines.forEach { line ->
                    if (line.isNotBlank()) {
                        InlineBlock(
                            text = line,
                            style = style.copy(
                                fontStyle = if (block.callout == null) FontStyle.Italic else FontStyle.Normal
                            ),
                            color = quoteColor,
                            query = query,
                            markColor = markColor,
                            colors = colors,
                            selecting = selecting
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FootnoteBlock(
    block: MdBlock.Footnote,
    style: TextStyle,
    query: String,
    markColor: Color,
    colors: MdColors,
    selecting: Boolean
) {
    Surface(
        color = colors.primary.copy(alpha = 0.07f),
        shape = RoundedCornerShape(DesignTokens.radiusS),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(DesignTokens.spaceM)) {
            Text(
                text = "[${block.id}]",
                style = style,
                color = colors.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.widthIn(min = 30.dp)
            )
            InlineBlock(
                text = block.text,
                style = style,
                color = colors.secondary,
                query = query,
                markColor = markColor,
                colors = colors,
                selecting = selecting,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private fun TextStyle.scaled(scale: Float): TextStyle = copy(
    fontSize = fontSize * scale,
    lineHeight = lineHeight * scale
)
