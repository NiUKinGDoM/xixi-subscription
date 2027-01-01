package com.xixi.subscription.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.subscription.ui.theme.C
import com.xixi.subscription.ui.theme.DangerRed
import com.xixi.subscription.ui.theme.LocalIsDark
import kotlinx.coroutines.delay

/**
 * ★轻提示 toast —— 1:1 照搬「徒步小记」：底部胶囊 + 语义色（成功绿/失败红/信息灰）
 * + 自动消失（1.2~1.6s）+ 点击即关，不铺遮罩、不拦事件。深色各有一套配色，字色显式指定。
 */
object AppToast {
    var message by mutableStateOf<String?>(null)
    var kind by mutableStateOf("success")

    fun show(text: String, type: String? = null) {
        if (text.isBlank()) return
        message = text
        kind = type ?: when {
            text.startsWith("❌") || text.contains("失败") || text.contains("出错") ||
                text.contains("不对") || text.contains("无法") || text.contains("没给权限") -> "error"
            text.startsWith("✅") || text.contains("已") || text.contains("成功") -> "success"
            else -> "info"
        }
    }
}

@Composable
fun AppToastHost() {
    val isDark = LocalIsDark.current
    val msg = AppToast.message
    LaunchedEffect(msg) {
        if (msg != null) {
            delay(if (AppToast.kind == "info") 1600L else 1200L)
            AppToast.message = null
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = msg != null,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 }
        ) {
            val text = msg ?: ""
            val bg = when (AppToast.kind) {
                "warning" -> if (isDark) Color(0xFF4A3410).copy(alpha = 0.46f) else Color(0xFFFFF3CD).copy(alpha = 0.46f)
                "error" -> if (isDark) C.dangerBgDark.copy(alpha = 0.40f) else Color(0xFFFEE2E2).copy(alpha = 0.40f)
                "success" -> if (isDark) Color(0xFF0A3C28).copy(alpha = 0.40f) else Color(0xFFDCFCE7).copy(alpha = 0.40f)
                else -> if (isDark) Color(0xFF283244).copy(alpha = 0.40f) else C.slate200.copy(alpha = 0.40f)
            }
            val stroke = when (AppToast.kind) {
                "warning" -> (if (isDark) Color(0xFFFBBF24) else Color(0xFFF59E0B)).copy(alpha = 0.60f)
            "error" -> (if (isDark) C.red400 else DangerRed).copy(alpha = 0.55f)
                "success" -> (if (isDark) Color(0xFF4ADE80) else C.green500).copy(alpha = 0.55f)
                else -> (if (isDark) C.slate400 else C.slate500).copy(alpha = 0.55f)
            }
            val ink = when (AppToast.kind) {
                "warning" -> if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E)
            "error" -> if (isDark) C.red200 else C.red700
                "success" -> if (isDark) Color(0xFFBBF7D0) else Color(0xFF166534)
                else -> if (isDark) C.slate200 else C.slate700
            }
            val iconTint = when (AppToast.kind) {
                "error" -> ink
                "success" -> ink
                else -> if (isDark) C.slate400 else C.slate500
            }
            val icon = when (AppToast.kind) {
                "warning" -> Icons.Filled.Info
                "error" -> Icons.Filled.Error
                "success" -> Icons.Filled.CheckCircle
                else -> Icons.Filled.Info
            }
            val shape = RoundedCornerShape(12.dp)
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 140.dp, start = 24.dp, end = 24.dp)
                    .widthIn(max = 360.dp)
                    .shadow(10.dp, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.14f), spotColor = Color.Black.copy(alpha = 0.14f))
                    .clip(shape)
                    .background(bg)
                    .border(1.dp, stroke, shape)
                    .safeClickable { AppToast.message = null }
                    .padding(horizontal = 18.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(icon, null, tint = iconTint, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 3, color = ink)
            }
        }
    }
}
