package com.xixi.subscription

import android.app.Application

/**
 * 测试专用 Application：跳过真实 App.onCreate 里的 WorkManager/通知/汇率初始化
 * （Robolectric 不跑 ContentProvider，WorkManager 无法自动初始化）。
 * 玻璃冒烟测试只关心 Compose 绘制，不需要那些后台服务。
 */
class TestApp : Application()
