package com.xixi.subscription

import android.app.Application
import android.content.Context
import com.xixi.subscription.data.AppDatabase
import com.xixi.subscription.data.BackupManager
import com.xixi.subscription.data.RatesRepository
import com.xixi.subscription.data.SettingsRepository
import com.xixi.subscription.domain.RenewalProcessor
import com.xixi.subscription.notify.Notifier
import com.xixi.subscription.notify.Scheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.debounce

class App : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val db by lazy { AppDatabase.build(this) }
    val dao get() = db.dao()
    val settings by lazy { SettingsRepository(this) }
    val rates by lazy { RatesRepository(this) }
    val notifier by lazy { Notifier(this) }
    val processor by lazy { RenewalProcessor(dao, settings, notifier) }
    val backup by lazy { BackupManager(this) }
    val webDav by lazy { com.xixi.subscription.data.WebDavSettingsRepository(this) }
    val cloud by lazy { com.xixi.subscription.data.CloudBackup(this) }

    override fun onCreate() {
        super.onCreate()
        com.xixi.subscription.data.CrashGuard.install(this)
        com.xixi.subscription.ui.liquid.LiquidGlass.init(this)
        notifier.createChannels()
        // ★涨价 / 试用决定结果在前台弹玻璃提示（后台同时发通知）
        processor.onPriceUp = { msg -> com.xixi.subscription.ui.AppToast.show(msg, "warning") }
        Scheduler.schedulePeriodicWork(this)
        appScope.launch {
            Scheduler.runAll(this@App)
            rates.refreshIfStale()
        }
        // 自动云端备份（用户开启后才有）：确保周期任务还在
        appScope.launch {
            if (webDav.get().let { it.autoBackup && it.configured }) com.xixi.subscription.data.CloudBackup.schedule(this@App, true)
        }
        // 订阅 / 设置 / 汇率任何变化都同步到桌面小组件
        appScope.launch {
            @OptIn(kotlinx.coroutines.FlowPreview::class)
            kotlinx.coroutines.flow.combine(dao.observeAll(), settings.flow, rates.table) { a, b, c -> Triple(a, b, c) }
                .debounce(400L)
                .collect { com.xixi.subscription.widget.Widgets.refresh(this@App) }
        }
    }

    companion object {
        fun get(context: Context): App = context.applicationContext as App
    }
}
