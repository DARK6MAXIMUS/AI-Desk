package com.adesk.app.core.design.component

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.adesk.app.R
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.core.design.theme.LocalAppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class CodeColors(
    val base: Color,
    val keyword: Color,
    val string: Color,
    val number: Color,
    val comment: Color
)

@Composable
fun CodeBlock(language: String, code: String, highlight: Boolean = true) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val messenger = LocalAppMessenger.current
    val scope = rememberCoroutineScope()
    val errorNoStream = stringResource(R.string.cb_error_no_stream)
    val msgCodeSaved = stringResource(R.string.msg_code_saved_to_file)
    val msgCodeSaveFailed = stringResource(R.string.msg_code_save_failed)
    val msgCodeCopied = stringResource(R.string.msg_code_copied)
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1400)
            copied = false
        }
    }
    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use {
                            it.write(code.toByteArray(Charsets.UTF_8))
                        } ?: error(errorNoStream)
                    }.isSuccess
                }
                messenger(if (ok) msgCodeSaved else msgCodeSaveFailed)
            }
        }
    }
    val colors = CodeColors(
        base = MaterialTheme.colorScheme.onSurface,
        keyword = MaterialTheme.colorScheme.primary,
        string = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFF9CCC65) else Color(0xFF2E7D32),
        number = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFFFFB74D) else Color(0xFFB26A00),
        comment = MaterialTheme.colorScheme.onSurfaceVariant
    )
    val highlighted = remember(code, language, colors, highlight) {
        if (highlight) highlightCode(code, language, colors) else AnnotatedString(code)
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(DesignTokens.radiusS),
        tonalElevation = 1.dp,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = DesignTokens.spaceXs)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DesignTokens.spaceM, vertical = DesignTokens.spaceXs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    language,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(code))
                        copied = true
                        messenger(msgCodeCopied)
                    },
                    modifier = Modifier.size(DesignTokens.iconSizeM)
                ) {
                    Icon(
                        if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                        contentDescription = if (copied) stringResource(R.string.cd_copied) else stringResource(R.string.cd_copy_code),
                        modifier = Modifier.size(18.dp),
                        tint = if (copied) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                IconButton(
                    onClick = {
                        val ext = extFor(language)
                        val base = language.lowercase().filter { it.isLetterOrDigit() }.ifBlank { "code" }
                        saveLauncher.launch("code_${base}_${System.currentTimeMillis()}.$ext")
                    },
                    modifier = Modifier.size(DesignTokens.iconSizeM)
                ) {
                    Icon(
                        Icons.Outlined.Download,
                        contentDescription = stringResource(R.string.cd_download_code),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            val codeStyle = MaterialTheme.typography.bodyMedium.copy(
                fontSize = MaterialTheme.typography.bodyMedium.fontSize * LocalAppSettings.current.chatTextScale.coerceIn(0.8f, 1.5f),
                lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * LocalAppSettings.current.chatTextScale.coerceIn(0.8f, 1.5f)
            )
            SelectionContainer(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState(), flingBehavior = rememberSmoothFlingBehavior())
                    .padding(DesignTokens.spaceM)
            ) {
                Text(
                    text = highlighted,
                    fontFamily = FontFamily.Monospace,
                    style = codeStyle,
                    color = colors.base
                )
            }
        }
    }
}

private fun highlightCode(code: String, language: String, colors: CodeColors): AnnotatedString {
    if (code.length > 30_000) return AnnotatedString(code)
    val lang = language.lowercase()
    val hashComment = lang in setOf("python", "py", "bash", "sh", "shell", "yaml", "yml", "ruby", "rb", "toml")
    val slashComment = lang !in setOf("python", "py", "bash", "sh", "shell", "yaml", "yml", "sql", "xml", "html", "toml")
    val htmlComment = lang in setOf("xml", "html")
    val pattern = buildString {
        append("(?s)/\\*.*?\\*/")
        if (htmlComment) append("|<!--.*?-->")
        if (slashComment) append("|//[^\\n]*")
        if (hashComment) append("|#[^\\n]*")
        append("|\"\"\".*?\"\"\"")
        append("|'(?:\\\\.|[^'\\\\\\n])*'")
        append("|\"(?:\\\\.|[^\"\\\\\\n])*\"")
        append("|`(?:\\\\.|[^`\\\\\\n])*`")
        append("|\\b\\d+(?:\\.\\d+)?\\b")
        append("|[A-Za-z_][A-Za-z0-9_]*")
    }
    val regex = Regex(pattern)
    val keywords = keywordsFor(lang)
    val builder = AnnotatedString.Builder()
    var last = 0
    for (match in regex.findAll(code)) {
        if (match.range.first > last) builder.append(code.substring(last, match.range.first))
        val token = match.value
        val style = when {
            token.startsWith("//") || token.startsWith("#") || token.startsWith("/*") || token.startsWith("<!--") ->
                SpanStyle(color = colors.comment, fontStyle = FontStyle.Italic)

            token.startsWith("\"") || token.startsWith("'") || token.startsWith("`") ->
                SpanStyle(color = colors.string)

            token.firstOrNull()?.isDigit() == true -> SpanStyle(color = colors.number)
            token in keywords -> SpanStyle(color = colors.keyword, fontWeight = FontWeight.SemiBold)
            else -> null
        }
        if (style != null) {
            builder.withStyle(style) { append(token) }
        } else {
            builder.append(token)
        }
        last = match.range.last + 1
    }
    if (last < code.length) builder.append(code.substring(last))
    return builder.toAnnotatedString()
}

private fun keywordsFor(lang: String): Set<String> = when (lang) {
    "kotlin", "kt" -> setOf(
        "fun", "val", "var", "class", "object", "interface", "data", "sealed", "enum", "when", "if", "else",
        "for", "while", "do", "return", "break", "continue", "import", "package", "private", "public",
        "protected", "internal", "override", "open", "abstract", "suspend", "inline", "companion", "is", "as",
        "in", "out", "try", "catch", "finally", "throw", "null", "true", "false", "this", "super", "init", "by",
        "where", "typealias", "const", "lateinit", "operator", "infix", "tailrec", "external", "annotation"
    )
    "java" -> setOf(
        "class", "interface", "enum", "extends", "implements", "public", "private", "protected", "static",
        "final", "void", "int", "long", "boolean", "double", "float", "char", "if", "else", "for", "while",
        "do", "return", "break", "continue", "new", "try", "catch", "finally", "throw", "throws", "import",
        "package", "null", "true", "false", "this", "super", "abstract", "synchronized", "volatile"
    )
    "python", "py" -> setOf(
        "def", "class", "if", "elif", "else", "for", "while", "return", "import", "from", "as", "try", "except",
        "finally", "raise", "with", "lambda", "None", "True", "False", "and", "or", "not", "in", "is", "pass",
        "break", "continue", "global", "nonlocal", "yield", "async", "await"
    )
    "javascript", "js", "typescript", "ts" -> setOf(
        "function", "const", "let", "var", "class", "extends", "return", "if", "else", "for", "while", "do",
        "import", "export", "from", "default", "new", "try", "catch", "finally", "throw", "null", "undefined",
        "true", "false", "this", "async", "await", "type", "interface", "enum", "public", "private", "readonly"
    )
    "json" -> setOf("true", "false", "null")
    "sql" -> setOf(
        "SELECT", "FROM", "WHERE", "INSERT", "INTO", "VALUES", "UPDATE", "SET", "DELETE", "CREATE", "TABLE",
        "JOIN", "LEFT", "RIGHT", "INNER", "ON", "AND", "OR", "NOT", "NULL", "ORDER", "BY", "GROUP", "LIMIT",
        "AS", "DISTINCT", "HAVING", "DROP", "ALTER", "INDEX", "PRIMARY", "KEY", "SELECT", "select", "from",
        "where", "insert", "into", "values", "update", "set", "delete", "create", "table", "join", "on", "and", "or"
    )
    "bash", "sh", "shell" -> setOf(
        "if", "then", "else", "elif", "fi", "for", "while", "do", "done", "case", "esac", "function", "return",
        "export", "echo", "cd", "ls", "grep", "sed", "awk", "cat"
    )
    "c", "cpp", "c++", "csharp", "cs" -> setOf(
        "int", "long", "short", "char", "float", "double", "void", "bool", "struct", "class", "public", "private",
        "protected", "if", "else", "for", "while", "do", "return", "break", "continue", "new", "delete", "try",
        "catch", "throw", "const", "static", "namespace", "using", "true", "false", "null", "nullptr"
    )
    else -> setOf("true", "false", "null")
}

private fun extFor(lang: String): String = when (lang.lowercase()) {
    "kotlin", "kt" -> "kt"
    "java" -> "java"
    "python", "py" -> "py"
    "json" -> "json"
    "xml" -> "xml"
    "html" -> "html"
    "css" -> "css"
    "javascript", "js" -> "js"
    "typescript", "ts" -> "ts"
    "sql" -> "sql"
    "bash", "sh", "shell" -> "sh"
    "yaml", "yml" -> "yml"
    "c", "cpp", "c++" -> "c"
    "csharp", "cs" -> "cs"
    "go" -> "go"
    "rust", "rs" -> "rs"
    else -> "txt"
}
