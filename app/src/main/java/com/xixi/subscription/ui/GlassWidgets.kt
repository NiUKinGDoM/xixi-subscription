package com.xixi.subscription.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.subscription.ui.liquid.liquidGlassChip
import com.xixi.subscription.ui.theme.AccentIndigo
import com.xixi.subscription.ui.theme.C
import com.xixi.subscription.ui.theme.Ink
import com.xixi.subscription.ui.theme.InkSecondary
import com.xixi.subscription.ui.theme.LocalIsDark
import com.xixi.subscription.ui.theme.Radii

/** ★弹窗标题：18sp / 900 / 深墨（深 #F3F4F6），对齐徒步小记 DialogTitle */
@Composable
fun DialogTitle(text: String, icon: ImageVector? = null) {
    val isDark = LocalIsDark.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(icon, null, tint = if (isDark) C.indigo300 else C.indigo600, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(text, fontSize = 18.sp, fontWeight = FontWeight.Black, color = if (isDark) C.gray100 else C.slate900)
    }
}

/** ★弹窗正文：14sp / 行高 21 / #1F2937（深 #D1D5DB），对齐徒步小记 DialogMessage */
@Composable
fun DialogMessage(text: String, modifier: Modifier = Modifier) {
    val isDark = LocalIsDark.current
    Text(text, modifier = modifier, fontSize = 14.sp, lineHeight = 21.sp,
        color = if (isDark) Color(0xFFD1D5DB) else C.gray800)
}

/** ★弹窗底部关闭条（GlassOverlay 自动渲染），液态玻璃 chip，全站收口统一 */
@Composable
fun DialogCloseBar(onDismiss: () -> Unit, text: String = "关闭") {
    Box(
        modifier = Modifier.fillMaxWidth()
            .liquidGlassChip(corner = Radii.BUTTON, flat = true)
            .safeClickable(onClick = onDismiss)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 15.sp, color = Ink, fontWeight = FontWeight.SemiBold)
    }
}

/** ★玻璃按钮（确认/取消）—— 液态玻璃 chip，主次靠 strong，不靠染色 */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    danger: Boolean = false,
    positive: Boolean = false,
    enabled: Boolean = true,
    primary: Boolean = false,
) {
    Box(
        modifier = modifier
            .liquidGlassChip(
                corner = Radii.BUTTON,
                strong = strong || primary,
                danger = danger,
                positive = positive,
                enabled = enabled,
            )
            .safeClickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 11.dp)
            // ★★修复：按钮撑满 Box(weight(1f)) 分配宽度（与徒步小记 GlassButton 一致）。
            //   之前缺这行，检测更新弹窗等「两按钮并排」处按钮只按文字宽度、偏小不对齐。
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            fontSize = 15.sp,
            fontWeight = if (strong) FontWeight.Bold else FontWeight.SemiBold,
            color = when {
                danger -> if (LocalIsDark.current) C.red200 else C.red700
                positive -> if (LocalIsDark.current) Color(0xFFBBF7D0) else Color(0xFF15803D)
                else -> Ink
            }
        )
    }
}

/**
 * ★标准确认框 —— 徒步小记 GlassConfirm 同款，走同窗口 GlassOverlay（真液态玻璃）。
 * 主次按钮用 liquidGlassChip，取消用 LocalOverlayClose 走退场动画。
 */
@Composable
fun GlassConfirm(
    title: String,
    message: String,
    confirmText: String = "确定",
    cancelText: String = "取消",
    danger: Boolean = false,
    positive: Boolean = false,
    singleButton: Boolean = false,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    GlassOverlay(bottomClose = false, onDismiss = onCancel) {
        val closeOverlay = LocalOverlayClose.current
        Column(Modifier.fillMaxWidth()) {
            DialogTitle(title)
            Spacer(Modifier.height(8.dp))
            DialogMessage(message)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                if (!singleButton) {
                    Box(Modifier.weight(1f)) { GlassButton(cancelText, onClick = closeOverlay) }
                }
                Box(Modifier.weight(1f)) {
                    GlassButton(
                        confirmText,
                        strong = !singleButton && !danger && !positive,
                        danger = danger,
                        positive = positive,
                        onClick = onConfirm,
                    )
                }
            }
        }
    }
}

/**
 * ★Material3 TextButton 的玻璃替身 —— 签名兼容，调用点把 `TextButton` 换成 `GlassTextButton` 即可。
 * 内部用 liquidGlassChip 玻璃底 + 无涟漪点击，content 里的 Text 自带颜色（含 error 红字）。
 */
@Composable
fun GlassTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    // ★默认文字样式 15sp/SemiBold + 主题字色；content 里显式写了 color/fontSize 的照旧覆盖
    androidx.compose.material3.ProvideTextStyle(
        androidx.compose.material3.MaterialTheme.typography.labelLarge.copy(
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = Ink,
        )
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = modifier
                .liquidGlassChip(corner = Radii.BUTTON, enabled = enabled)
                .safeClickable(enabled = enabled, onClick = onClick)
                // ★尺寸对齐徒步小记 GlassButton：vertical 11dp（按钮高度 ~44dp），横向再给 padding
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content,
        )
    }
}

/** ★字段小标题（徒步小记同款） */
@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    androidx.compose.material3.Text(
        text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 2.dp, bottom = 1.dp)
    )
}

/** ★玻璃输入框（徒步小记同款 BasicTextField，替代 Material3 OutlinedTextField，弹窗内更稳） */
@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    password: Boolean = false,
    numeric: Boolean = false,
) {
    val isDark = LocalIsDark.current
    val bg = if (isDark) Color(0xFF1A2436).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.90f)
    val line = if (isDark) Color.White.copy(alpha = 0.10f) else C.slate200
    Box(
        modifier = modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(Radii.INPUT.dp))
            .background(bg)
            .border(1.dp, line, androidx.compose.foundation.shape.RoundedCornerShape(Radii.INPUT.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        androidx.compose.foundation.text.BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                fontSize = 14.sp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onBackground,
            ),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(AccentIndigo),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = if (numeric) androidx.compose.ui.text.input.KeyboardType.Number
                else androidx.compose.ui.text.input.KeyboardType.Text,
            ),
            visualTransformation = if (password) androidx.compose.ui.text.input.PasswordVisualTransformation()
            else androidx.compose.ui.text.input.VisualTransformation.None,
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(placeholder, fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f))
                }
                inner()
            },
        )
    }
}
