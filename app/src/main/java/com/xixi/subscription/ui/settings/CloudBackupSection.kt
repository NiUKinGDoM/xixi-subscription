package com.xixi.subscription.ui.settings

import com.xixi.subscription.ui.components.SafeGlassDialog
import com.xixi.subscription.ui.safeClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.xixi.subscription.ui.GlassTextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.xixi.subscription.data.CloudBackup
import com.xixi.subscription.data.RemoteFile
import com.xixi.subscription.data.WebDavClient
import com.xixi.subscription.data.WebDavConfig
import com.xixi.subscription.ui.MainViewModel
import com.xixi.subscription.ui.components.Group
import com.xixi.subscription.ui.components.IconTile
import com.xixi.subscription.ui.theme.LocalExtra
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** 设置页「备份」分组里的云端备份（WebDAV）几行：账号、立即备份、从云端恢复、每天自动备份 */
@Composable
internal fun CloudBackupRows(vm: MainViewModel) {
    val cfg by vm.webDav.collectAsState()
    var accountDlg by remember { mutableStateOf(false) }
    var restoreDlg by remember { mutableStateOf(false) }
    var backingUp by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme

    // 接在「导出 / 导入备份」后面，同一个「备份」分组
    Divider()
    Item(
        Icons.Rounded.Cloud, Color(0xFF0EA5E9), "云端备份（WebDAV）",
        if (cfg.configured) "${cfg.user} · ${host(cfg.url)}" else "未设置",
    ) { accountDlg = true }
    if (cfg.configured) {
        Divider()
        Item(
            Icons.Rounded.CloudUpload, Color(0xFF14B8A6), "立即备份到云端",
            when {
                backingUp -> "正在上传…"
                cfg.lastBackupAt > 0 -> "上次 ${time(cfg.lastBackupAt)}"
                else -> null
            },
        ) {
            if (backingUp) return@Item
            backingUp = true
            vm.cloudBackup { backingUp = false }
        }
        Divider()
        Item(Icons.Rounded.CloudDownload, Color(0xFF3B82F6), "从云端恢复") { restoreDlg = true }
        Divider()
        Row(
            Modifier.fillMaxWidth().safeClickable { vm.setAutoBackup(!cfg.autoBackup) }.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(Icons.Rounded.CloudSync, Color(0xFF8B5CF6))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("每天自动备份", style = MaterialTheme.typography.titleSmall)
                if (cfg.autoBackup && cfg.lastError.isNotBlank()) {
                    Text("上次失败：${cfg.lastError}", style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.danger)
                }
            }
            Spacer(Modifier.width(10.dp))
            com.xixi.subscription.ui.components.GlassSwitch(cfg.autoBackup, { vm.setAutoBackup(it) })
        }
    }

    if (accountDlg) AccountDialog(vm, cfg) { accountDlg = false }
    if (restoreDlg) RestoreDialog(vm) { restoreDlg = false }
}

private fun host(url: String) = WebDavClient.normalize(url)?.host ?: url

private fun time(millis: Long) = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofPattern("M月d日 HH:mm"))

@Composable
private fun AccountDialog(vm: MainViewModel, cfg: WebDavConfig, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf(cfg.url.ifBlank { "" }) }
    var user by remember { mutableStateOf(cfg.user) }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val cs = MaterialTheme.colorScheme
    // ★改用 SafeGlassDialog（标准 Dialog + 玻璃卡片）：带输入框的弹窗在 Popup 窗口里聚焦/软键盘
    //   交互在部分机型会闪退，标准 Dialog 可聚焦、输入法兼容，视觉仍是玻璃。
    SafeGlassDialog(onDismiss = { if (!busy) onDismiss() }) {
        com.xixi.subscription.ui.DialogTitle("WebDAV 账号")
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("服务器地址", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            com.xixi.subscription.ui.GlassTextField(
                url, { url = it.trim(); error = null }, "https://dav.jianguoyun.com/dav/",
                modifier = Modifier.fillMaxWidth(),
            )
            Text("账号", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            com.xixi.subscription.ui.GlassTextField(user, { user = it; error = null }, "邮箱 / 账号", modifier = Modifier.fillMaxWidth())
            Text("密码", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            com.xixi.subscription.ui.GlassTextField(
                password, { password = it; error = null },
                if (cfg.hasPassword) "已保存，不修改可留空" else "密码",
                password = true, modifier = Modifier.fillMaxWidth(),
            )
            if (url.startsWith("http://", true)) {
                Text("http 地址不加密", style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.warning)
            }
            error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error) }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (cfg.configured) {
                GlassTextButton(onClick = { vm.clearWebDav(); onDismiss() }, enabled = !busy) { Text("移除账号", color = cs.error) }
                Spacer(Modifier.width(8.dp))
            }
            GlassTextButton(onClick = onDismiss, enabled = !busy) { Text("取消") }
            Spacer(Modifier.width(8.dp))
            GlassTextButton(
                enabled = !busy && url.isNotBlank() && user.isNotBlank() && (password.isNotEmpty() || cfg.hasPassword),
                onClick = {
                    busy = true; error = null
                    scope.launch {
                        runCatching { vm.saveWebDav(url, user, password.ifEmpty { null }) }
                            .onSuccess { it.onSuccess { onDismiss() }.onFailure { e -> error = e.message ?: e.javaClass.simpleName } }
                            .onFailure { e -> error = e.message ?: e.javaClass.simpleName }
                        busy = false
                    }
                },
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("测试并保存")
            }
        }
    }
}

@Composable
private fun RestoreDialog(vm: MainViewModel, onDismiss: () -> Unit) {
    var files by remember { mutableStateOf<List<RemoteFile>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf<RemoteFile?>(null) }
    val cs = MaterialTheme.colorScheme
    LaunchedEffect(Unit) {
        vm.cloudList().onSuccess { files = it }.onFailure { error = it.message ?: it.javaClass.simpleName }
    }
    SafeGlassDialog(onDismiss = onDismiss) {
        com.xixi.subscription.ui.DialogTitle("从云端恢复")
        Spacer(Modifier.height(12.dp))
        Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
            val list = files
            when {
                error != null -> Text("读取失败：$error", color = cs.error)
                list == null -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("正在读取云端备份…")
                }
                list.isEmpty() -> Text("云端还没有备份。", color = cs.onSurfaceVariant)
                else -> list.forEachIndexed { i, f ->
                    if (i > 0) HorizontalDivider(color = cs.outlineVariant)
                    Column(Modifier.fillMaxWidth().safeClickable { confirm = f }.padding(vertical = 10.dp)) {
                        Text(label(f), style = MaterialTheme.typography.titleSmall)
                        Text(
                            (if (i == 0) "最新 · " else "") + "%.1f KB".format(f.size / 1024.0),
                            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            GlassTextButton(onClick = onDismiss) { Text("关闭") }
        }
    }
    confirm?.let { f ->
        SafeGlassDialog(onDismiss = { confirm = null }) {
            com.xixi.subscription.ui.DialogTitle("恢复这份备份？")
            Spacer(Modifier.height(12.dp))
            Text("${label(f)} 的备份将覆盖当前全部数据，无法撤销。")
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                GlassTextButton(onClick = { confirm = null }) { Text("取消") }
                Spacer(Modifier.width(8.dp))
                GlassTextButton(onClick = { vm.cloudRestore(f.name); confirm = null; onDismiss() }) {
                    Text("覆盖恢复", color = cs.error)
                }
            }
        }
    }
}

/** subnook-backup-20261119-175012.json → 2026年11月19日 17:50 */
private fun label(f: RemoteFile): String {
    val stamp = f.name.removePrefix(WebDavClient.PREFIX).removeSuffix(".json")
    return runCatching {
        LocalDateTime.parse(stamp, DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
            .format(DateTimeFormatter.ofPattern("yyyy年M月d日 HH:mm"))
    }.getOrElse { if (f.modified > 0) time(f.modified) else f.name }
}
