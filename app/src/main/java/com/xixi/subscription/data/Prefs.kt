package com.xixi.subscription.data

import android.content.Context

/** 极简 SharedPreferences 封装（供液态玻璃开关使用） */
object Prefs {
    private const val NAME = "xixi_subscription_prefs"
    /** ★震动反馈开关（指南 3.4：默认 true，设置页「震动反馈」开关写同一个键） */
    const val KEY_HAPTIC = "haptic_on"
    fun setBool(ctx: Context, key: String, value: Boolean) {
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit().putBoolean(key, value).apply()
    }
    fun getBool(ctx: Context, key: String, def: Boolean = false): Boolean =
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).getBoolean(key, def)

    fun setString(ctx: Context, key: String, value: String) {
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit().putString(key, value).apply()
    }
    fun getString(ctx: Context, key: String, def: String = ""): String =
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).getString(key, def) ?: def
}
