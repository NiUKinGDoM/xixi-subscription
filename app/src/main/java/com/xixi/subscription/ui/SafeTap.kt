package com.xixi.subscription.ui


import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role

/**
 * ★点击兜底 + 震动反馈（从「待办清单」移植，精简版）
 * - 所有 onClick 统一走 run()：handler 抛异常不再杀进程，弹 Toast 提示
 * - tap()：点击轻震（默认开，失败吞掉）
 * - safeClickable：indication=null（无涟漪方块）、remember interactionSource（避免事件分发崩溃）
 */
object SafeTap {
    @Volatile
    var appContext: Context? = null

    /**
     * ★★待办同款（指南 3.4）：`view?.context ?: appContext ?: return`；
     *   读 Prefs.KEY_HAPTIC（默认 true，设置页「震动反馈」开关写同一个键）；
     *   任何异常吞掉 —— 震动失败绝不影响点击本身。
     */
    fun tap(view: android.view.View?) {
        try {
            val ctx = view?.context ?: appContext ?: return
            if (!com.xixi.subscription.data.Prefs.getBool(ctx, com.xixi.subscription.data.Prefs.KEY_HAPTIC, true)) return
            view?.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
        } catch (t: Throwable) {
        }
    }

    fun run(tag: String = "点击", block: () -> Unit) {
        try {
            block()
        } catch (t: Throwable) {
            Log.e("SafeTap", "$tag 异常（已拦截）", t)
            try {
                val msg = (t.message ?: t.javaClass.simpleName).take(60)
                Toast.makeText(appContext, "操作出错了：$msg", Toast.LENGTH_LONG).show()
            } catch (ignored: Throwable) {
            }
        }
    }
}

/** clickable 的安全版本：无涟漪方块、震动反馈、异常兜底 */
fun Modifier.safeClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit
): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val view = LocalView.current
    this.clickable(
        interactionSource = src,
        indication = null,
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = role
    ) {
        SafeTap.tap(view)
        SafeTap.run { onClick() }
    }
}
