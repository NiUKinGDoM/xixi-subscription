package com.xixi.subscription.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.subscription.ui.GlassOverlay
import com.xixi.subscription.ui.LocalOverlayClose
import com.xixi.subscription.ui.theme.LocalIsDark

/**
 * ★全 App 统一玻璃弹窗 —— 1:1 包装「徒步小记」GlassOverlay（同窗口 Popup + 真液态玻璃 + 背景模糊）。
 *
 * 签名与旧 AppAlertDialog 完全一致，所有调用点零改动。
 * GlassOverlay 内部负责：弹窗栈、入场/退场动画、背景模糊计数、返回键、点空白关闭、顶部高光。
 */
@Composable
fun AppAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val t = MaterialTheme.typography
    val screenH = LocalConfiguration.current.screenHeightDp.dp
    // ★弹窗在独立 Popup 窗口渲染会丢 MaterialTheme/LocalContentColor ⇒ 在窗口内重包 MaterialTheme，
    //   由它提供正确的 LocalContentColor(=onSurface)，字色自动随主题且保留层次（不手动硬编码颜色）。
    // 有自己的按钮行 ⇒ 不让 GlassOverlay 再挂底部「关闭」，避免两个同义按钮
    GlassOverlay(onDismiss = onDismissRequest, bottomClose = false) {
        androidx.compose.material3.MaterialTheme(colorScheme = cs, typography = t) {
            Column(Modifier.fillMaxWidth().heightIn(max = screenH * 0.72f)) {
                // ① 内容区：可滚动、占满剩余高度 —— 长内容不会把按钮挤出屏幕
                Column(
                    Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())
                ) {
                    if (icon != null) {
                        Box { icon() }
                        Spacer(Modifier.height(8.dp))
                    }
                    if (title != null) {
                        ProvideTextStyle(
                            t.titleMedium.copy(
                                fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Black,
                                color = cs.onSurface,
                            )
                        ) { Box { title() } }
                        Spacer(Modifier.height(8.dp))
                    }
                    if (text != null) {
                        ProvideTextStyle(t.bodyMedium.copy(lineHeight = 21.sp, color = cs.onSurfaceVariant)) {
                            Box { text() }
                        }
                    }
                }
                // ② 按钮行：固定底部，不参与滚动 —— 任何情况下都完整可见
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (dismissButton != null) {
                        Box { dismissButton() }
                        Spacer(Modifier.width(8.dp))
                    }
                    Box { confirmButton() }
                }
            }
        }
    }
}

/**
 * ★底部上滑面板 —— 同样走 GlassOverlay（同窗口真玻璃）。
 * 保留上滑面板的"贴底"观感：内容加顶部拖拽条，其余玻璃/背景模糊/动画全部由 GlassOverlay 提供。
 */
@Composable
fun GlassBottomSheet(
    onDismissRequest: () -> Unit,
    inputCapable: Boolean = false,
    content: @Composable () -> Unit,
) {
    GlassOverlay(onDismiss = onDismissRequest, bottomClose = false, inputCapable = inputCapable) {
        Column(Modifier.fillMaxWidth()) {
            content()
        }
    }
}
