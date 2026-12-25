package com.adesk.app.feature.netscan

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.core.design.component.AppTopBar
import com.adesk.app.core.design.component.BackIconButton
import com.adesk.app.core.design.component.LocalAppMessenger
import com.adesk.app.core.design.component.pressPhysics
import com.adesk.app.core.design.component.rememberSmoothFlingBehavior
import com.adesk.app.core.design.component.screenContentPadding
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.shared.domain.usecase.NetworkScanParser

@Composable
fun NetScanScreen(onBack: () -> Unit) {
    val vm: NetScanViewModel = viewModel(factory = NetScanViewModel.factory())
    val ui by vm.ui.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val messenger = LocalAppMessenger.current

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = {
            AppTopBar(
                title = "Сканер сети",
                subtitle = "TCP-порт-скан локальной сети, права приложения",
                navigationIcon = { BackIconButton(onBack) },
                actions = {
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(vm.resultText()))
                            messenger("Результат скопирован")
                        },
                        enabled = ui.hosts.isNotEmpty()
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Скопировать результат")
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(padding),
            contentPadding = screenContentPadding(),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceM),
            flingBehavior = rememberSmoothFlingBehavior()
        ) {
            item(key = "form") {
                NetScanForm(ui = ui, vm = vm)
            }
            if (ui.error != null) {
                item(key = "error") {
                    Text(ui.error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (ui.showResults) {
                item(key = "progress") {
                    NetScanProgressCard(ui = ui, vm = vm)
                }
                if (ui.hosts.isNotEmpty()) {
                    items(ui.hosts, key = { it.ip }, contentType = { "host" }) { host ->
                        HostCard(host, Modifier.animateItem())
                    }
                } else if (!ui.isScanning && ui.progress.finished) {
                    item(key = "empty") {
                        Text(
                            "Открытых портов не найдено. Устройства без открытых TCP-портов не отображаются.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item(key = "info") {
                Text(
                    "Сканер открывает TCP-соединения с правами приложения. ICMP ping и ARP без root недоступны, " +
                        "поэтому MAC-адреса и устройства без открытых портов не определяются. Публичные адреса — " +
                        "только с явным разрешением. По умолчанию проверяются порты: " +
                        NetworkScanParser.DEFAULT_PORTS.joinToString(", ") + ".",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun NetScanForm(ui: NetScanUiState, vm: NetScanViewModel) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(DesignTokens.radiusM)
    ) {
        Column(Modifier.fillMaxWidth().padding(DesignTokens.spaceL), verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)) {
            OutlinedTextField(
                value = ui.target,
                onValueChange = vm::editTarget,
                label = { Text("Адрес, CIDR или диапазон") },
                placeholder = { Text("192.168.1.0/24") },
                supportingText = {
                    val detected = ui.detectedNetwork?.let { "Своя сеть: ${it.cidr} (${it.interfaceName}). " }.orEmpty()
                    Text(detected + "Пусто — своя сеть. Можно: 192.168.1.10, 192.168.1.1-254, 192.168.1.0/24.")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = ui.ports,
                onValueChange = vm::editPorts,
                label = { Text("Порты") },
                placeholder = { Text("пусто — быстрый набор") },
                supportingText = { Text("Например: 22,80,443 или 1-1024. Максимум 2048 портов.") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = ui.timeoutMs,
                onValueChange = vm::editTimeout,
                label = { Text("Таймаут соединения, мс") },
                supportingText = { Text("От 100 до 5000 мс. Меньше — быстрее, но можно пропустить медленное устройство.") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            SwitchRow(
                title = "Разрешить публичные адреса",
                subtitle = "Опасно: сканируйте только свою сеть или адреса, на которые есть разрешение.",
                checked = ui.allowPublic,
                onCheckedChange = vm::setAllowPublic
            )
            SwitchRow(
                title = "Определять имена устройств",
                subtitle = "Медленнее: для найденных хостов запрашивается DNS-имя.",
                checked = ui.resolveNames,
                onCheckedChange = vm::setResolveNames
            )
            Row(horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceS), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = vm::start,
                    enabled = !ui.isScanning,
                    modifier = Modifier.weight(1f)
                ) { Text("Сканировать") }
                if (ui.isScanning) {
                    OutlinedButton(onClick = vm::stop, modifier = Modifier.weight(1f)) { Text("Остановить") }
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(DesignTokens.spaceS))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun NetScanProgressCard(ui: NetScanUiState, vm: NetScanViewModel) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(DesignTokens.radiusM)
    ) {
        Column(Modifier.fillMaxWidth().padding(DesignTokens.spaceL), verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)) {
            val total = ui.progress.total.coerceAtLeast(1)
            val ratio = (ui.progress.done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when {
                        ui.isScanning -> "Сканирование…"
                        ui.progress.finished -> "Готово"
                        else -> "Остановлено"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${(ratio * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth())
            Text(
                NetScanUiMapper.progressText(ui.progress.done, ui.progress.total, ui.progress.found.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!ui.isScanning && ui.elapsedMs > 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Адресов: ${ui.scannedTargets}, портов: ${ui.scannedPorts}, время: ${ui.elapsedMs} мс",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = vm::start) { Text("Повторить") }
                }
            }
        }
    }
}

@Composable
private fun HostCard(host: HostScanUi, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Card(
        modifier = modifier.fillMaxWidth().pressPhysics(interaction),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(DesignTokens.radiusM)
    ) {
        Column(Modifier.fillMaxWidth().padding(DesignTokens.spaceL)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    host.ip,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (!host.hostname.isNullOrBlank()) {
                    Text(
                        host.hostname,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(140.dp)
                    )
                }
            }
            Spacer(Modifier.height(DesignTokens.spaceXs))
            host.ports.forEach { item ->
                Text(
                    "${item.port} — ${item.service}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}
