package com.xixi.subscription.ui.liquid.miuix

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop

/** Miuix（prism_ui / FlSpeak 同源）内容层采样源，供玻璃底栏折射整页内容 */
val LocalMiuixContentBackdrop = compositionLocalOf<LayerBackdrop?> { null }

@Composable
fun MiuixBackdropHost(
    state: LayerBackdrop,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier.layerBackdrop(state)) {
        // ★与旧 LiquidBackdropHost 一致：标记子树位于内容层，弹窗据此走独立 Popup 窗口，
        //   否则弹窗画在主窗口内会被弹窗打开时的背景模糊一起糊掉。
        CompositionLocalProvider(com.xixi.subscription.ui.liquid.LocalInContentLayer provides true) {
            content()
        }
    }
}
