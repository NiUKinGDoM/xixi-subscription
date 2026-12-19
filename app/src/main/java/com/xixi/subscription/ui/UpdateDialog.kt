package com.xixi.subscription.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.subscription.data.ApkDownloader
import com.xixi.subscription.data.Updater
import com.xixi.subscription.ui.theme.AccentIndigo
import com.xixi.subscription.ui.theme.C
import com.xixi.subscription.ui.theme.DangerRed
import com.xixi.subscription.ui.theme.Ink

/**
 * ★检查更新结果弹窗 —— 1:1 照搬「徒步小记」UpdateAvailableDialog。
 *
 * 下载状态住在 ApkDownloader 单例里：关掉弹窗也继续下，再打开还能看到进度。
 * 更新内容优先用 App 内置日志（Changelog），离线也能显示；只有内置没有才回退 release.body。
 */
@Composable
fun UpdateAvailableDialog(
    release: Updater.Release,
    onStart: () -> Unit,
    onDismiss: () -> Unit,
) {
    val st by ApkDownloader.state.collectAsState()
    val ctx = LocalContext.current

    GlassOverlay(onDismiss = onDismiss, bottomClose = false) {
        MaterialTheme {
            Column(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.NewReleases, null, tint = Ink, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (release.isBeta) "测试版 ${release.tag}" else "新版本 ${release.tag}",
                        fontSize = 16.sp, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (release.isBeta) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            Modifier.clip(RoundedCornerShape(6.dp))
                                .background(C.amber500.copy(alpha = 0.18f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("测试版", fontSize = 10.sp, color = Color(0xFFB45309),
                                fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("下载完成后按系统提示安装", fontSize = 12.sp, lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)

                // 内置日志优先（离线也能显示），没有才回退 GitHub body
                val builtin = Changelog.versions.firstOrNull {
                    it.version.equals(release.tag, ignoreCase = true) ||
                        it.version.equals("v" + release.tag.removePrefix("v"), ignoreCase = true)
                }?.let { v ->
                    buildString {
                        if (v.added.isNotEmpty()) {
                            appendLine("新增"); v.added.forEach { appendLine("＋ $it") }
                        }
                        if (v.fixed.isNotEmpty()) {
                            appendLine("修复"); v.fixed.forEach { appendLine("＋ $it") }
                        }
                        if (v.optimized.isNotEmpty()) {
                            appendLine("优化"); v.optimized.forEach { appendLine("＋ $it") }
                        }
                    }
                }
                val bodyText = (builtin?.takeIf { it.isNotBlank() } ?: release.body).trim()
                if (bodyText.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Column(
                        Modifier.fillMaxWidth().heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState())
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.05f))
                            .padding(10.dp)
                    ) {
                        Text(bodyText.take(800), fontSize = 11.sp, lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // 下载进度
                val downloading = st as? ApkDownloader.State.Downloading
                if (downloading != null) {
                    Spacer(Modifier.height(12.dp))
                    val fraction = if (downloading.total > 0)
                        (downloading.done.toFloat() / downloading.total).coerceIn(0f, 1f) else 0f
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))) {
                        if (fraction > 0f) {
                            Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(AccentIndigo))
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        if (downloading.total > 0)
                            "正在下载 ${(downloading.done * 100 / downloading.total).toInt()}% · " +
                                "${"%.1f".format(downloading.done / 1048576f)}/${"%.1f".format(downloading.total / 1048576f)} MB"
                        else "正在下载 ${"%.1f".format(downloading.done / 1048576f)} MB",
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                (st as? ApkDownloader.State.Failed)?.let { f ->
                    Spacer(Modifier.height(8.dp))
                    Text(f.reason, fontSize = 11.5.sp, color = DangerRed)
                    Spacer(Modifier.height(6.dp))
                    Text("改用浏览器下载", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold,
                        color = AccentIndigo,
                        modifier = Modifier.clip(RoundedCornerShape(50))
                            .background(AccentIndigo.copy(alpha = 0.10f))
                            .safeClickable { Updater.openDownload(ctx, release.apkUrl) }
                            .padding(horizontal = 10.dp, vertical = 5.dp))
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(9.dp)) {
                    Box(Modifier.weight(1f)) { GlassButton("稍后再说", onClick = onDismiss) }
                    Box(Modifier.weight(1f)) {
                        val busy = downloading != null || st is ApkDownloader.State.Installing
                        val label = when {
                            downloading != null -> "下载中…"
                            st is ApkDownloader.State.Installing -> "正在安装…"
                            st is ApkDownloader.State.Failed -> "重试"
                            else -> "立即更新"
                        }
                        GlassButton(label, onClick = onStart, primary = !busy, enabled = !busy)
                    }
                }
            }
        }
    }
}
