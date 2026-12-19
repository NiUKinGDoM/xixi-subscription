package com.xixi.subscription.data

import android.content.Context

/** 极简 SharedPreferences 封装（供液态玻璃开关使用） */
object Prefs {
    private const val NAME = "xixi_subscription_prefs"
    fun setBool(ctx: Context, key: String, value: Boolean) {
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit().putBoolean(key, value).apply()
    }
    fun getBool(ctx: Context, key: String, def: Boolean = false): Boolean =
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).getBoolean(key, def)
}
