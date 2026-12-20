package com.xixi.subscription.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.xixi.subscription.R
import androidx.compose.ui.unit.sp
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.platform.LocalDensity

/**
 * ★主题层 —— 与「XiXiの徒步小记」1:1 统一（2026-12-20 用户定：整体界面照搬徒步小记，
 * 只有底栏用待办 app 的液态玻璃）。宋体衬线 + 靛蓝 + 黑白文字分层 + 0.02em 字距。
 * 保留 subnook 对外符号（ExtraColors/LocalExtra/SubnookTheme/OverdueRed/SoonOrange/TabularNums）
 * 与 liquid 依赖（LocalIsDark/DangerRed/Ink*）。
 */
val LocalIsDark = staticCompositionLocalOf { false }

/** 徒步小记同款：宋体衬线（内嵌 Noto Serif SC），与徒步小记同一份字库 */
val AppSerif = FontFamily(
    Font(R.font.app_serif_regular, FontWeight.Normal),
    Font(R.font.app_serif_regular, FontWeight.Medium),
    Font(R.font.app_serif_bold, FontWeight.SemiBold),
    Font(R.font.app_serif_bold, FontWeight.Bold)
)

/** 宋体 0.02em 字距（呼吸感）；兼容旧引用名 AppSans */
val AppSans = AppSerif
private val AppLetterSpacing = 0.02.em

val Indigo = Color(0xFF4F46E5)

private val LightScheme = lightColorScheme(
    primary = Indigo,
    onPrimary = Color.White,
    primaryContainer = Color.Black.copy(alpha = 0.06f),
    onPrimaryContainer = Color.Black,
    secondary = Color(0xFF64748B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEEF0F6),
    onSecondaryContainer = Color(0xFF1F2937),
    tertiary = Color(0xFF4338CA),
    background = Color(0xFFF7F9FC),
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color.Black.copy(alpha = 0.78f),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFBFDFF),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE9ECF3),
    surfaceContainerHighest = Color(0xFFE2E8F0),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE8ECF3),
    error = Color(0xFFDC2626),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFA5B4FC),
    onPrimary = Color.Black,
    primaryContainer = Color.White.copy(alpha = 0.10f),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF1E293B),
    secondaryContainer = Color(0xFF22252D),
    onSecondaryContainer = Color(0xFFE5E7EB),
    tertiary = Color(0xFF818CF8),
    background = Color(0xFF0F172A),
    onBackground = Color.White,
    surface = Color(0xFF162032),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color.White.copy(alpha = 0.84f),
    surfaceContainerLowest = Color(0xFF111827),
    surfaceContainerLow = Color(0xFF151E2E),
    surfaceContainer = Color(0xFF1A2334),
    surfaceContainerHigh = Color(0xFF222D40),
    surfaceContainerHighest = Color(0xFF2A3549),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF263043),
    error = Color(0xFFF87171),
)

/** 待办同款字号档位 + 无衬线字体（letterSpacing=0） */
private val AppTypography = Typography(
    headlineSmall = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    labelSmall = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
).let { t ->
    fun TextStyle.sans() = copy(fontFamily = AppSans, letterSpacing = AppLetterSpacing)
    t.copy(
        displayLarge = t.displayLarge.sans(),
        displayMedium = t.displayMedium.sans(),
        displaySmall = t.displaySmall.sans(),
        headlineLarge = t.headlineLarge.sans(),
        headlineMedium = t.headlineMedium.sans(),
        headlineSmall = t.headlineSmall.sans(),
        titleLarge = t.titleLarge.sans(),
        titleMedium = t.titleMedium.sans(),
        titleSmall = t.titleSmall.sans(),
        bodyLarge = t.bodyLarge.sans(),
        bodyMedium = t.bodyMedium.sans(),
        bodySmall = t.bodySmall.sans(),
        labelLarge = t.labelLarge.sans(),
        labelMedium = t.labelMedium.sans(),
        labelSmall = t.labelSmall.sans(),
    )
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(Radii.INPUT.dp),
    small = RoundedCornerShape(Radii.BUTTON.dp),
    medium = RoundedCornerShape(Radii.SUB.dp),
    large = RoundedCornerShape(Radii.CARD.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Immutable
data class ExtraColors(
    val heroBrush: Brush,
    val accentBrush: Brush,
    val cardShadow: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val dark: Boolean,
)

val LocalExtra = staticCompositionLocalOf {
    ExtraColors(
        Brush.linearGradient(listOf(Color.Black, Color.Black)),
        Brush.linearGradient(listOf(Color.Black, Color.Black)),
        Color.Black, Color.Green, Color.Yellow, Color.Red, false
    )
}

val OverdueRed = Color(0xFFDC2626)
val SoonOrange = Color(0xFFF59E0B)
/** 危险色（liquid 组件引用） */
val DangerRed = Color(0xFFDC2626)

/** 数字等宽，金额对齐更整齐 */
val TabularNums = TextStyle(fontFeatureSettings = "tnum")

val AccentIndigo: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDark.current) Color(0xFFA5B4FC) else Indigo

val Ink: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDark.current) Color.White else Color.Black
val InkSecondary: Color
    @Composable @ReadOnlyComposable
    get() = Ink.copy(alpha = if (LocalIsDark.current) 0.70f else 0.62f)
val InkMuted: Color
    @Composable @ReadOnlyComposable
    get() = Ink.copy(alpha = if (LocalIsDark.current) 0.48f else 0.40f)

/** 待办同款全局字号缩放：系统放大封顶 1.0，避免撑破布局 */
@Composable
private fun AppTextScale(content: @Composable () -> Unit) {
    val d = LocalDensity.current
    val scale = d.fontScale.coerceAtMost(1f).coerceAtLeast(0.85f)
    if (kotlin.math.abs(scale - d.fontScale) < 0.001f) {
        content()
    } else {
        CompositionLocalProvider(
            LocalDensity provides Density(density = d.density, fontScale = scale),
            content = content
        )
    }
}

@Composable
fun SubnookTheme(mode: com.xixi.subscription.data.ThemeMode = com.xixi.subscription.data.ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        com.xixi.subscription.data.ThemeMode.SYSTEM -> isSystemInDarkTheme()
        com.xixi.subscription.data.ThemeMode.LIGHT -> false
        com.xixi.subscription.data.ThemeMode.DARK -> true
    }
    val activity = androidx.compose.ui.platform.LocalContext.current as? androidx.activity.ComponentActivity
    androidx.compose.runtime.LaunchedEffect(dark) {
        // ★★小白条适配（根因修复，2026-12-20）：
        //   enableEdgeToEdge 在 API29+ 内部按 SystemBarStyle.nightMode 决定
        //   setNavigationBarContrastEnforced：nightMode==0 ⇒ true（画灰底遮罩），非 0 ⇒ false。
        //   SystemBarStyle.auto() 的 nightMode 恒为 0 ⇒ 主题切换时把 MainActivity 里手动关掉的
        //   对比度强制又打开，小白条上出现灰方块 —— 这就是"小白条优化不见了"的真正原因。
        //   改用 dark()(nightMode=2)/light()(nightMode=1)：库自身即关闭遮罩，且图标随主题反色。
        //   末尾再显式兜底一次，兼容个别国产 ROM。
        val bars = if (dark) {
            androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            androidx.activity.SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        }
        activity?.enableEdgeToEdge(bars, bars)
        try {
            activity?.window?.navigationBarColor = android.graphics.Color.TRANSPARENT
            activity?.window?.statusBarColor = android.graphics.Color.TRANSPARENT
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                activity?.window?.isNavigationBarContrastEnforced = false
            }
        } catch (t: Throwable) { /* 个别机型不支持，忽略 */ }
    }
    val extra = if (dark) {
        ExtraColors(
            heroBrush = Brush.linearGradient(listOf(Color(0xFF312E81), Color(0xFF1E293B), Color(0xFF4338CA))),
            accentBrush = Brush.linearGradient(listOf(Color(0xFF818CF8), Color(0xFFA5B4FC))),
            cardShadow = Color.Transparent,
            success = Color(0xFF6EE7A8), warning = Color(0xFFFBBF24), danger = Color(0xFFFF6B6F), dark = true,
        )
    } else {
        ExtraColors(
            heroBrush = Brush.linearGradient(listOf(Color(0xFF4338CA), Color(0xFF4F46E5), Color(0xFF667EEA))),
            accentBrush = Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF6366F1))),
            cardShadow = Color(0xFF1E1B4B).copy(alpha = 0.10f),
            success = Color(0xFF10B981), warning = Color(0xFFF59E0B), danger = Color(0xFFDC2626), dark = false,
        )
    }
    CompositionLocalProvider(
        LocalIsDark provides dark,
        LocalExtra provides extra,
    ) {
        // ★1:1 照搬徒步小记 HikingTheme：LocalTextStyle 放 MaterialTheme 外面，只设字体族+字距，
        //   不设 color（color 保持 Unspecified ⇒ 由 MaterialTheme 的 onSurface 决定 ⇒ 深浅色字色正确）。
        //   ★绝不设 LocalContentColor —— 那会把所有次要文字强制成纯白/纯黑，丢失层次且深色下出错。
        CompositionLocalProvider(
            LocalTextStyle provides TextStyle(fontFamily = AppSans, letterSpacing = AppLetterSpacing),
        ) {
            MaterialTheme(
                colorScheme = if (dark) DarkScheme else LightScheme,
                typography = AppTypography,
                shapes = AppShapes,
            ) {
                // ★裸 Text 兜底：显式提供语义色 onSurface（浅黑/深白），随主题自动切换。
                //   这里用 colorScheme 的语义色，不硬编码纯黑白 —— 保证层次且深色正确。
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                ) {
                    AppTextScale(content)
                }
            }
        }
    }
}
