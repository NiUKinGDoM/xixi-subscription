package com.xixi.subscription.ui.liquid

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.xixi.subscription.ui.theme.LocalExtra
import com.xixi.subscription.ui.theme.LocalIsDark
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported

/**
 * ★静态玻璃兼容层（纯 Compose 自绘，零第三方 backdrop 依赖）。
 *
 * 2026-12-28 工程清理：删除 io.github.kyant0:backdrop 及旧 LiquidGlass/LiquidBars/
 * LiquidChip/LiquidStatic 实现，全局玻璃渲染只保留 Miuix 管线（底栏/透镜）。
 * 弹窗内部的小控件（按钮、输入框、chip）继续用这一层半透明白膜 + 高光边框自绘，
 * 视觉与之前一致，且不会触发弹窗离屏 OOM。
 */
object LiquidGlass {
    /** 连续崩溃安全模式开关（CrashGuard 用） */
    @Volatile var forceStatic: Boolean = false

    /** Miuix AGSL 运行时着色器是否可用；API<33 或安全模式自动降级为静态玻璃 */
    val shaderSupported: Boolean
        get() = !forceStatic && isRuntimeShaderSupported()

    val gpuEffectsUsable: Boolean get() = shaderSupported

    /** 保留初始化入口兼容调用点；Miuix 无需额外初始化 */
    fun init(@Suppress("UNUSED_PARAMETER") ctx: android.content.Context) = Unit
}

/** 是否位于页面内容层（弹窗宿主在内容层之外，恒为 false） */
val LocalInContentLayer = compositionLocalOf { false }

/** 弹窗内静态玻璃面板：半透明膜 + 细高光边 */
@Composable
fun Modifier.glassStatic(
    corner: Int = 16,
    flat: Boolean = false,
    veil: Float = 0.22f,
): Modifier {
    val dark = LocalIsDark.current
    val a = veil.coerceIn(0.08f, 0.96f)
    val bg = if (dark) Color(0xFF1B2740).copy(alpha = a) else Color.White.copy(alpha = a)
    val stroke = if (dark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.62f)
    val shape = RoundedCornerShape(corner.dp)
    return this.clip(shape)
        .background(bg, shape)
        .then(if (flat) Modifier else Modifier.border(1.dp, stroke, shape))
}

/** 弹窗内玻璃按钮 / chip：主次靠底色与高光，不靠阴影方块 */
@Composable
fun Modifier.liquidGlassChip(
    corner: Int = 14,
    flat: Boolean = false,
    veil: Float = 0.22f,
    strong: Boolean = false,
    danger: Boolean = false,
    positive: Boolean = false,
    enabled: Boolean = true,
): Modifier {
    val dark = LocalIsDark.current
    val extra = LocalExtra.current
    val shape = RoundedCornerShape(corner.dp)
    val background = when {
        danger -> Brush.verticalGradient(
            listOf(
                if (dark) Color(0xFF7F1D1D).copy(alpha = 0.72f) else Color(0xFFFEE2E2),
                if (dark) Color(0xFF991B1B).copy(alpha = 0.72f) else Color(0xFFFECACA),
            ),
        )
        positive -> Brush.verticalGradient(
            listOf(
                if (dark) Color(0xFF065F46).copy(alpha = 0.72f) else Color(0xFFD1FAE5),
                if (dark) Color(0xFF047857).copy(alpha = 0.72f) else Color(0xFFA7F3D0),
            ),
        )
        strong -> extra.accentBrush
        else -> null
    }
    val a = veil.coerceIn(0.08f, 0.96f)
    val plain = if (dark) Color(0xFF1B2740).copy(alpha = a) else Color.White.copy(alpha = a)
    val border = when {
        danger -> extra.danger.copy(alpha = if (dark) 0.45f else 0.32f)
        positive -> extra.success.copy(alpha = if (dark) 0.45f else 0.32f)
        strong -> Color.White.copy(alpha = 0.22f)
        dark -> Color.White.copy(alpha = 0.22f)
        else -> Color.White.copy(alpha = 0.62f)
    }
    return this.clip(shape)
        .then(if (background != null) Modifier.background(background, shape) else Modifier.background(plain, shape))
        .then(if (flat && !strong && !danger && !positive) Modifier else Modifier.border(1.dp, border, shape))
        .then(if (enabled) Modifier else Modifier.alpha(0.5f))
}
