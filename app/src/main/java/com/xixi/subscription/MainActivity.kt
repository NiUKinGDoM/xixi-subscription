package com.xixi.subscription

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.ui.unit.dp
import com.xixi.subscription.ui.components.NavItem
import com.xixi.subscription.ui.components.StatusBarScrim
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.blur
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.xixi.subscription.ui.MainViewModel
import com.xixi.subscription.ui.assets.AssetsScreen
import com.xixi.subscription.ui.assets.AssetEditScreen
import com.xixi.subscription.ui.calendar.CalendarScreen
import com.xixi.subscription.ui.edit.EditScreen
import com.xixi.subscription.ui.edit.PresetPickerScreen
import com.xixi.subscription.ui.home.HomeScreen
import com.xixi.subscription.ui.settings.SettingsScreen
import com.xixi.subscription.ui.theme.SubnookTheme

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    private val openSubId = mutableLongStateOf(-1L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // ★★小白条（手势导航条）适配（2026-12-20 根因修复）：
        //   不用无参 enableEdgeToEdge()——它内部用 SystemBarStyle.auto()(nightMode=0)，
        //   在 API29+ 会 setNavigationBarContrastEnforced(true) 给小白条画灰底方块。
        //   改用 light/dark(nightMode=1/2) ⇒ 库自身就不画遮罩；主题色由 Theme.kt 跟随切换。
        //   小米/OPPO/vivo 等国产 ROM 再显式关一次 + 透明色兜底。
        val initialBars = if (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES) {
            androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            androidx.activity.SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        }
        enableEdgeToEdge(initialBars, initialBars)
        try {
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
        } catch (t: Throwable) { /* 个别机型不支持，忽略 */ }
        // ★★指南 3.4 必做：SafeTap.tap(view) 的实现是 `view?.context ?: appContext ?: return`，
        //   未注入时底栏震动与 SafeTap.run 异常兜底 Toast 会静默失效。注入全局 Context 兜底。
        com.xixi.subscription.ui.SafeTap.appContext = applicationContext
        handleIntent(intent)
        setContent {
            // 界面稳定 3 秒后清零崩溃计数（连续崩溃才会进安全模式）
            val appCtx = androidx.compose.ui.platform.LocalContext.current
            LaunchedEffect(Unit) {
                // ★崩溃自诊断：若上次是崩溃退出，启动后把崩溃原因显示出来（方便一眼看到问题）
                val crash = com.xixi.subscription.data.CrashGuard.readLastCrash(appCtx)
                if (!crash.isNullOrBlank()) {
                    kotlinx.coroutines.delay(800)
                    val reason = crash.lines().firstOrNull { it.contains("Exception") || it.contains("Error") || it.contains("Throwable") }
                        ?: crash.lines().firstOrNull() ?: "未知错误"
                    com.xixi.subscription.ui.AppToast.show("上次异常已记录：$reason", "error")
                }
                kotlinx.coroutines.delay(3000)
                com.xixi.subscription.data.CrashGuard.markStartupOk(appCtx)
            }
            // ★★启动自动检查更新（1:1 照搬徒步小记）：延迟 1.5s 查一次 GitHub，
            //   只在真有新版本时弹窗；已是最新 / 离线 / 失败全部静默（一进 App 就报错最招人烦）。
            //   IO 线程执行，且整个包 try-catch —— 检查更新绝不能影响启动。
            var autoUpdateRelease by remember {
                mutableStateOf<com.xixi.subscription.data.Updater.Release?>(null)
            }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(1500)
                if (!com.xixi.subscription.data.Net.isOnline(appCtx)) return@LaunchedEffect
                val res = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    try {
                        com.xixi.subscription.data.Updater.check(appCtx)
                    } catch (t: Throwable) {
                        null
                    }
                }
                if (res is com.xixi.subscription.data.Updater.Result.Update) {
                    autoUpdateRelease = res.release
                }
            }
            // ★★本地自动备份（1:1 照搬徒步小记 MainActivity:1141）：延迟 8s 让首页先画出来，
            //   每天最多一份私有 JSON，保留最近 7 份 —— 数据全在本机，这是最后一道保险。
            //   整个流程在 IO + try-catch，失败绝不影响使用。
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(8_000)
                try {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        val app = appCtx.applicationContext as? com.xixi.subscription.App
                        if (app != null) {
                            com.xixi.subscription.data.LocalBackup.backupIfDue(appCtx) {
                                com.xixi.subscription.data.BackupCodec.encode(app.backup.snapshot())
                            }
                        }
                    }
                } catch (e: Throwable) {
                    android.util.Log.w("subscription", "本地自动备份跳过", e)
                }
            }
            val settings by vm.state.collectAsState()
            SubnookTheme(settings.settings.theme) {
                // ★液态玻璃采样源（待办同款结构）：
                //   LiquidBackdropHost 只录「背景 + 页面内容」；底栏是它的**兄弟**画在外面，
                //   这样底栏玻璃采样的是内容层，不会采样到自己和底栏 ⇒ 杜绝自采样递归闪退。
                // ★★Miuix 底栏采样源（指南 3.1）：与待办同款 rememberLayerBackdrop，录「背景 + 页面内容」，不含底栏/弹窗
                val miuixContentBackdrop = top.yukonga.miuix.kmp.blur.rememberLayerBackdrop()
                val nav = rememberNavController()
                // ★2027-01-01 修复「弹窗一弹出整个页面就糊掉」：
                //   旧版给整个内容层加 Modifier.blur(16.dp) 来模拟 Web backdrop-filter；
                //   现已换 Miuix 玻璃管线 + 弹窗独立 Popup 窗口，整页模糊只会把内容糊成一片，
                //   且让底栏采样源失真。内容层保持清晰，由弹窗自身的玻璃材质与轻遮罩承担层次。
                androidx.compose.runtime.CompositionLocalProvider(
                    com.xixi.subscription.ui.liquid.miuix.LocalMiuixContentBackdrop provides miuixContentBackdrop,
                ) {
                    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                        // ★唯一采样源：背景 + 页面内容录进 miuix 层（底栏/弹窗是其兄弟节点，不会自采样）
                        com.xixi.subscription.ui.liquid.miuix.MiuixBackdropHost(
                            state = miuixContentBackdrop,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                                com.xixi.subscription.ui.SubscriptionBackground()
                                com.xixi.subscription.ui.AuroraLayer()
                                AppContent(vm, nav, openSubId.longValue) { openSubId.longValue = -1L }
                            }
                        }
                        // 底栏画在 LiquidBackdropHost 之外（兄弟节点），只画在三个主页
                        AppBottomBar(nav)
                        // ★徒步小记同款 Toast：画在最上层，语义色 + 自动消失
                        com.xixi.subscription.ui.AppToastHost()
                        // ★启动自动检查发现的新版本（见上方 LaunchedEffect）
                        autoUpdateRelease?.let { r ->
                            com.xixi.subscription.ui.UpdateAvailableDialog(
                                release = r,
                                onStart = {
                                    com.xixi.subscription.data.ApkDownloader.start(appCtx, r)
                                },
                                onDismiss = { autoUpdateRelease = null },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val id = intent?.getLongExtra(EXTRA_SUB_ID, -1L) ?: -1L
        if (id > 0) openSubId.longValue = id
    }

    companion object {
        const val EXTRA_SUB_ID = "sub_id"
    }
}


private val tabs = listOf(
    NavItem("home", "订阅", Icons.Outlined.Layers, Icons.Rounded.Layers),
    NavItem("calendar", "日历", Icons.Outlined.CalendarMonth, Icons.Rounded.CalendarMonth),
    NavItem("assets", "资产", Icons.Outlined.AccountBalanceWallet, Icons.Rounded.AccountBalanceWallet),
    NavItem("settings", "设置", Icons.Outlined.Settings, Icons.Rounded.Settings),
)

object Routes {
    const val PRESETS = "presets"
    const val STATS = "stats"
    const val ASSETS = "assets"
    fun assetEdit(id: Long = 0) = "asset_edit?id=$id"
    fun edit(id: Long = 0, preset: String? = null, name: String? = null, installment: Boolean = false) =
        "edit?id=$id&preset=${preset ?: ""}&name=${android.net.Uri.encode(name ?: "")}&inst=$installment"
}

/** 内容层：NavHost，画在 LiquidBackdropHost 内部（被玻璃采样） */
@Composable
private fun AppContent(
    vm: MainViewModel,
    nav: NavHostController,
    openSubId: Long,
    consumeOpen: () -> Unit,
) {
    val notifPerm = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) notifPerm.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }
    LaunchedEffect(Unit) { vm.messages.collect { com.xixi.subscription.ui.AppToast.show(it) } }
    LaunchedEffect(openSubId) {
        if (openSubId > 0) {
            nav.navigate(Routes.edit(openSubId))
            consumeOpen()
        }
    }
    LifecycleResumeEffect(Unit) {
        vm.onResume()
        onPauseOrDispose { }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        // ★整页左右滑动切 tab（待办同款交互）：三个主页都响应，子页面不拦截。
        // ★与日历页「左右滑切月」共存：在 Main pass 检查子手势是否已消费事件，
        //   日历格子区域被它的切月手势消费 ⇒ 父层不切 tab；其他区域滑动 ⇒ 切 tab。
        val swipeState by nav.currentBackStackEntryAsState()
        val swipeRoute = swipeState?.destination?.route
        val isMainTab = tabs.any { it.route == swipeRoute }
        val hapticView = androidx.compose.ui.platform.LocalView.current
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxSize().then(
                if (isMainTab) Modifier.pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Main)
                            if (down.changes.none { it.pressed }) continue
                            var totalDrag = 0f
                            var consumedByChild = false
                            var evt = down
                            var lastX = evt.changes.first { it.pressed }.position.x
                            while (evt.changes.any { it.pressed }) {
                                val c = evt.changes.first { it.pressed }
                                if (c.isConsumed) consumedByChild = true
                                else {
                                    totalDrag += c.position.x - lastX
                                    lastX = c.position.x
                                }
                                evt = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Main)
                            }
                            if (!consumedByChild && kotlin.math.abs(totalDrag) > 140f) {
                                val i = tabs.indexOfFirst { it.route == swipeRoute }.coerceAtLeast(0)
                                val ni = (i - if (totalDrag > 0) 1 else -1).coerceIn(0, tabs.lastIndex)
                                if (ni != i) {
                                    nav.switchTab(tabs[ni].route)
                                    hapticView.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                                }
                            }
                        }
                    }
                } else Modifier
            )
        ) {
        // 内容延伸到悬浮导航栏下方，各页面自己留出底部空间
        NavHost(
            nav, startDestination = "home",
            enterTransition = { fadeIn(androidx.compose.animation.core.tween(220)) },
            exitTransition = { fadeOut(androidx.compose.animation.core.tween(180)) },
        ) {
            composable("home") {
                androidx.compose.foundation.layout.Box {
                    HomeScreen(
                        vm,
                        onAddSubscription = { nav.navigate(Routes.PRESETS) },
                        onAddInstallment = { nav.navigate(Routes.edit(installment = true)) },
                        onOpen = { nav.navigate(Routes.edit(it)) },
                        onStats = { nav.navigate(Routes.STATS) },
                    )
                    StatusBarScrim()
                }
            }
            composable(Routes.ASSETS) {
                androidx.compose.foundation.layout.Box {
                    AssetsScreen(
                        vm,
                        onAdd = { nav.navigate(Routes.assetEdit()) },
                        onOpen = { nav.navigate(Routes.assetEdit(it)) },
                    )
                    StatusBarScrim()
                }
            }
            composable(
                "asset_edit?id={id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = 0L }),
            ) { entry ->
                AssetEditScreen(
                    vm = vm,
                    id = entry.arguments?.getLong("id") ?: 0L,
                    onBack = { nav.popBackStack() },
                )
            }
            composable("calendar") {
                androidx.compose.foundation.layout.Box {
                    CalendarScreen(vm, onOpen = { nav.navigate(Routes.edit(it)) })
                    StatusBarScrim()
                }
            }
            composable("settings") {
                androidx.compose.foundation.layout.Box {
                    SettingsScreen(vm)
                    StatusBarScrim()
                }
            }
            composable(Routes.STATS) {
                com.xixi.subscription.ui.stats.StatsScreen(vm, onBack = { nav.popBackStack() }, onOpen = { nav.navigate(Routes.edit(it)) })
            }
            composable(Routes.PRESETS) {
                PresetPickerScreen(
                    onBack = { nav.popBackStack() },
                    onPick = { key, query ->
                        nav.navigate(Routes.edit(0, key, if (key == null) query else null)) { popUpTo(Routes.PRESETS) { inclusive = true } }
                    },
                )
            }
            composable(
                "edit?id={id}&preset={preset}&name={name}&inst={inst}",
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("preset") { type = NavType.StringType; defaultValue = "" },
                    navArgument("name") { type = NavType.StringType; defaultValue = "" },
                    navArgument("inst") { type = NavType.BoolType; defaultValue = false },
                ),
            ) { entry ->
                EditScreen(
                    vm = vm,
                    id = entry.arguments?.getLong("id") ?: 0L,
                    presetKey = entry.arguments?.getString("preset").orEmpty().ifBlank { null },
                    prefillName = entry.arguments?.getString("name").orEmpty(),
                    installment = entry.arguments?.getBoolean("inst") ?: false,
                    onBack = { nav.popBackStack() },
                )
            }
        }
        } // Box（整页滑动手势）
    }
}

/** 底栏层：画在 LiquidBackdropHost 之外（兄弟节点采样内容层），只在三个主页显示 */
@Composable
private fun AppBottomBar(nav: NavHostController) {
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBar = tabs.any { it.route == route }
    androidx.compose.foundation.layout.Box(
        Modifier.fillMaxSize(),
        contentAlignment = androidx.compose.ui.Alignment.BottomCenter,
    ) {
        AnimatedVisibility(showBar, enter = fadeIn(), exit = fadeOut()) {
            // ★★iOS 26 Liquid Glass 悬浮胶囊底栏（待办 v1.0.5.7 定型版，指南 3.2）：
            //   普通视图与任何子视图共用同一个组件实例，只切 keys/labels/icons。
            com.xixi.subscription.ui.liquid.miuix.MiuixGlassBottomBar(
                dark = com.xixi.subscription.ui.theme.LocalIsDark.current,
                selected = route ?: "home",
                onSelect = { nav.switchTab(it) },
                // ★玻璃添加键只在订阅页显示（用户明确要求：日历/设置页不显示）
                onAdd = if (route == "home") ({ nav.navigate(Routes.PRESETS) }) else null,
                keys = tabs.map { it.route },
                labels = tabs.map { it.label },
                icons = tabs.map { it.icon },
                selectedIcons = tabs.map { it.selectedIcon },
            )
        }
    }
}

private fun NavHostController.switchTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
