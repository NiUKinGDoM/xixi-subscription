package com.xixi.subscription.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

/**
 * ★设计令牌（XiXi 风格，与「XiXiの徒步小记」统一）
 *
 * 从徒步小记 1:1 搬来的设计语言：圆角分档、字号分档、语义色、
 * 高频色板。所有新组件只从这里取值，不再写裸数字。
 */

// 圆角档位：CARD(20) / SUB(16) / BUTTON(12) / INPUT(10) / PILL(6) / TICK(4)
object Radii {
    const val CARD = 20
    const val SUB = 16
    const val BUTTON = 12
    const val INPUT = 10
    const val PILL = 6
    const val TICK = 4
}

// 字号档位（9 档）
object Type {
    val HERO = 22.sp
    val TITLE = 19.sp
    val H2 = 16.sp
    val H3 = 15.sp
    val BODY = 14.sp
    val LABEL = 13.sp
    val CAPTION = 12.sp
    val TINY = 11.sp
    val MICRO = 10.sp
}

/** 高频色板（Tailwind 命名，徒步小记同款） */
object C {
    val dangerBgDark = Color(0xFF460F14)
    val amber400 = Color(0xFFFBBF24)
    val amber500 = Color(0xFFF59E0B)
    val amber600 = Color(0xFFD97706)
    val blue500 = Color(0xFF3B82F6)
    val blue600 = Color(0xFF2563EB)
    val brandIndigo = Color(0xFF667EEA)
    val emerald300 = Color(0xFF6EE7A8)
    val emerald500 = Color(0xFF10B981)
    val gray100 = Color(0xFFF3F4F6)
    val gray800 = Color(0xFF1F2937)
    val green500 = Color(0xFF22C55E)
    val green700 = Color(0xFF15803D)
    val indigo300 = Color(0xFFA5B4FC)
    val indigo400 = Color(0xFF818CF8)
    val indigo500 = Color(0xFF6366F1)
    val indigo600 = Color(0xFF4F46E5)
    val indigo700 = Color(0xFF4338CA)
    val indigoLight = Color(0xFF94B4FF)
    val red200 = Color(0xFFFECACA)
    val red300 = Color(0xFFFCA5A5)
    val red400 = Color(0xFFF87171)
    val red500 = Color(0xFFEF4444)
    val red700 = Color(0xFFB91C1C)
    val sky500 = Color(0xFF0EA5E9)
    val slate100 = Color(0xFFF1F5F9)
    val slate200 = Color(0xFFE2E8F0)
    val slate300 = Color(0xFFCBD5E1)
    val slate400 = Color(0xFF94A3B8)
    val slate500 = Color(0xFF64748B)
    val slate700 = Color(0xFF334155)
    val slate800 = Color(0xFF1E293B)
    val slate900 = Color(0xFF0F172A)
    val slateText = Color(0xFF52606F)
    val slateTextDark = Color(0xFFA3B1C6)
    val teal400 = Color(0xFF2DD4BF)
}

/** 弹窗宽度档位 */
object DialogSize {
    const val SM = 0.80f
    const val MD = 0.88f
    const val LG = 0.92f
    const val MAX_HEIGHT = 0.80f
}
