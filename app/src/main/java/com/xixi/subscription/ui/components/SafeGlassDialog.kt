package com.xixi.subscription.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.xixi.subscription.ui.theme.LocalIsDark

/**
 * ★安全玻璃弹窗 —— 用于「带输入框 / 需软键盘」的弹窗（WebDAV 账号、云端恢复）。
 *
 * 为什么不用 GlassOverlay：GlassOverlay 画在独立 Popup 窗口（focusable=false），
 * 输入框聚焦弹软键盘时，Popup 与输入法窗口交互在部分机型（小米等）会崩。
 * 这里用标准 Dialog（独立窗口、可聚焦、输入法兼容），视觉仍是玻璃卡片：
 * 圆角 20 + 薄膜 + 透明白框 + 顶部边光，不用 backdrop/shadow（避免灰板/OOM/白条）。
 */
@Composable
fun SafeGlassDialog(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val dark = LocalIsDark.current
    val cs = MaterialTheme.colorScheme
    val screenH = LocalConfiguration.current.screenHeightDp.dp
    val shape = RoundedCornerShape(20.dp)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = true),
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
            MaterialTheme(colorScheme = cs, typography = MaterialTheme.typography) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = screenH * 0.80f)
                        .clip(shape)
                        .background(if (dark) Color(0xFF1B2740).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.95f))
                        .border(1.dp, if (dark) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.55f), shape)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) { content() }
            }
        }
    }
}
