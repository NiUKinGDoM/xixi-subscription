package com.xixi.subscription.data

import android.content.Context
import java.io.File

/**
 * 崩溃保护（精简版，来自「徒步小记」同款机制）：
 *  1) 全局未捕获异常 → 堆栈写到 filesDir/last_crash.txt（可导出排障）
 *  2) 连续 2 次启动崩溃 → 自动关闭液态玻璃（forceStatic），保证第 3 次能进
 *  3) 正常启动 3 秒后清零计数
 */
object CrashGuard {
    private const val CRASH_FILE = "last_crash.txt"
    private const val BOOT_FILE = "boot_count"

    fun install(ctx: Context) {
        val app = ctx.applicationContext
        com.xixi.subscription.ui.SafeTap.appContext = app
        enterSafeModeIfNeeded(app)
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                val body = buildString {
                    append("时间：").append(java.text.SimpleDateFormat(
                        "yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()
                    ).format(java.util.Date()))
                    append("\n线程：").append(t.name)
                    append("\n\n").append(e.stackTraceToString())
                }
                File(app.filesDir, CRASH_FILE).writeText(body)
            } catch (ignored: Throwable) {
                // 崩溃路径上绝不再抛
            }
            prev?.uncaughtException(t, e)
        }
    }

    /** 连续崩溃 2 次 → 关闭 GPU 玻璃效果 */
    private fun enterSafeModeIfNeeded(ctx: Context) {
        try {
            val f = File(ctx.filesDir, BOOT_FILE)
            val n = try { f.readText().trim().toInt() } catch (e: Throwable) { 0 }
            if (n >= 2) {
                com.xixi.subscription.ui.liquid.LiquidGlass.forceStatic = true
                f.writeText("0")
            } else {
                f.writeText((n + 1).toString())
            }
        } catch (ignored: Throwable) {
        }
    }

    /** 界面稳定后调用：清零计数、退出安全模式 */
    fun markStartupOk(ctx: Context) {
        try {
            File(ctx.filesDir, BOOT_FILE).writeText("0")
            com.xixi.subscription.ui.liquid.LiquidGlass.forceStatic = false
            File(ctx.filesDir, CRASH_FILE).delete()
        } catch (ignored: Throwable) {
        }
    }

    fun readLastCrash(ctx: Context): String? = try {
        File(ctx.filesDir, CRASH_FILE).takeIf { it.exists() }?.readText()
    } catch (e: Throwable) { null }
}
