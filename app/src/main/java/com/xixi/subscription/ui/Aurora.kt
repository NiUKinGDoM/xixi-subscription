package com.xixi.subscription.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xixi.subscription.ui.theme.C
import com.xixi.subscription.ui.theme.LocalIsDark

/**
 * ★页面级背景流光 —— 1:1 搬自「XiXiの徒步小记」的 .aurora-bg。
 * 三颗径向渐变光斑各自以互质周期往返平移/缩放（4.4 / 4.8 / 3.6s），
 * 只动 graphicsLayer 矩阵，零重绘、零重组。深色换靛/玫/青。
 */
@Composable
fun AuroraLayer(modifier: Modifier = Modifier) {
    val dark = LocalIsDark.current
    val c1 = if (dark) C.indigo500.copy(alpha = 0.26f) else Color(0xFF60A5FA).copy(alpha = 0.30f)
    val c2 = if (dark) Color(0xFFBE185D).copy(alpha = 0.24f) else Color(0xFFF472B6).copy(alpha = 0.26f)
    val c3 = if (dark) Color(0xFF0F766E).copy(alpha = 0.22f) else C.teal400.copy(alpha = 0.22f)

    BoxWithConstraints(modifier.fillMaxSize()) {
        val w = maxWidth
        val h = maxHeight
        val t = rememberInfiniteTransition(label = "aurora")
        val p1 by t.animateFloat(0f, 1f, infiniteRepeatable(
            keyframes { durationMillis = 4400; 0.5f at 2200 using LinearEasing }, RepeatMode.Reverse
        ), label = "aurora1")
        val p2 by t.animateFloat(0f, 1f, infiniteRepeatable(
            keyframes { durationMillis = 4800; 0.5f at 2400 using LinearEasing }, RepeatMode.Reverse
        ), label = "aurora2")
        val p3 by t.animateFloat(0f, 1f, infiniteRepeatable(
            keyframes { durationMillis = 3600; 0.5f at 1800 using LinearEasing }, RepeatMode.Reverse
        ), label = "aurora3")

        val d1 = w * 0.95f
        Spot(c1, d1, w * -0.22f, h * -0.10f,
            { seg(p1, 0f, w.value * 0.12f, w.value * -0.09f).dp },
            { seg(p1, 0f, h.value * -0.08f, h.value * 0.10f).dp },
            { seg(p1, 1f, 1.25f, 1.08f) })
        val d2 = w * 1.00f
        Spot(c2, d2, w - d2 + w * 0.18f, h - d2 + h * 0.10f,
            { seg(p2, 0f, w.value * -0.11f, w.value * 0.08f).dp },
            { seg(p2, 0f, h.value * 0.06f, h.value * -0.10f).dp },
            { seg(p2, 1.12f, 0.88f, 1.28f) })
        val d3 = w * 0.80f
        Spot(c3, d3, w * 0.16f, h * -0.06f,
            { seg(p3, 0f, w.value * -0.10f, w.value * 0.12f).dp },
            { seg(p3, 0f, h.value * -0.09f, h.value * 0.06f).dp },
            { seg(p3, 0.95f, 1.22f, 1.05f) })
    }
}

@Composable
private fun Spot(
    color: Color, size: Dp, baseX: Dp, baseY: Dp,
    dx: () -> Dp, dy: () -> Dp, scale: () -> Float
) {
    val brush = remember(color) {
        Brush.radialGradient(colorStops = arrayOf(0f to color, 0.68f to Color.Transparent))
    }
    Box(
        Modifier.offset(x = baseX, y = baseY).size(size)
            .graphicsLayer {
                translationX = dx().toPx()
                translationY = dy().toPx()
                scaleX = scale()
                scaleY = scale()
                alpha = 1f
            }
            .background(brush)
    )
}

private fun seg(p: Float, a: Float, b: Float, c: Float): Float {
    val x = p.coerceIn(0f, 1f)
    return if (x <= 0.5f) {
        val k = smooth(x / 0.5f); a + (b - a) * k
    } else {
        val k = smooth((x - 0.5f) / 0.5f); b + (c - b) * k
    }
}

private fun smooth(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

/**
 * ★全屏背景底色（待办同款 drawTodoBackground）—— 1:1 照搬待办 app。
 *
 * 为什么必须用它、而不是给页面 LazyColumn 设半透明背景：
 *   给内容区设 background 会在滚动时露出一个个矩形色块（用户说的「方块」）；
 *   待办的做法是背景统一画在最底层 Canvas，页面内容区完全透明。
 */
@Composable
fun SubscriptionBackground(modifier: Modifier = Modifier) {
    val dark = LocalIsDark.current
    Canvas(modifier.fillMaxSize()) { drawSubscriptionBackground(dark) }
}

private fun DrawScope.drawSubscriptionBackground(dark: Boolean) {
    drawRect(
        brush = Brush.linearGradient(
            colors = if (dark) listOf(Color(0xFF0B1120), Color(0xFF101A2E), Color(0xFF16203A))
            else listOf(Color(0xFFF8F9FC), Color(0xFFFAFAFC), Color(0xFFF7F8FA)),
            start = Offset(0f, 0f), end = Offset(900f, 1600f)
        )
    )
}
