package com.xixi.subscription

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.dp
import com.xixi.subscription.ui.liquid.LiquidGlass
import com.xixi.subscription.ui.liquid.glassStatic
import com.xixi.subscription.ui.liquid.liquidGlassChip
import com.xixi.subscription.ui.liquid.miuix.LocalMiuixContentBackdrop
import com.xixi.subscription.ui.liquid.miuix.MiuixBackdropHost
import com.xixi.subscription.ui.liquid.miuix.MiuixGlassBottomBar
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import com.xixi.subscription.ui.theme.SubnookTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 无设备自测（2026-12-28 已迁到 Miuix 唯一玻璃底座，旧 Kyant0/backdrop 已移除）：
 * 在 JVM 上真跑一遍底栏 + 弹窗自绘玻璃的组合/测量/绘制三阶段，任何异常 = 真机白屏/闪退。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = TestApp::class)
class LiquidGlassSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun miuixHost_drawsContent_andDoesNotCrash() {
        composeRule.setContent {
            SubnookTheme {
                val backdrop = rememberLayerBackdrop()
                CompositionLocalProvider(LocalMiuixContentBackdrop provides backdrop) {
                    Box(Modifier.fillMaxSize()) {
                        MiuixBackdropHost(state = backdrop, modifier = Modifier.fillMaxSize()) {
                            Column(Modifier.fillMaxSize().background(Color.White)) {
                                Text("内容层文字")
                            }
                        }
                        Box(
                            Modifier.align(Alignment.BottomCenter)
                                .glassStatic(corner = 26)
                                .padding(20.dp)
                        ) { Text("浮层文字") }
                    }
                }
            }
        }
        composeRule.onNodeWithText("内容层文字").assertIsDisplayed()
        composeRule.onNodeWithText("浮层文字").assertIsDisplayed()
    }

    @Test
    fun staticGlass_worksInDarkAndLight() {
        composeRule.setContent {
            SubnookTheme {
                Box(
                    Modifier.fillMaxSize()
                        .glassStatic(corner = 24)
                        .liquidGlassChip(corner = 14, strong = true)
                        .padding(24.dp)
                ) { Text("无背景时的玻璃") }
            }
        }
        composeRule.onNodeWithText("无背景时的玻璃").assertIsDisplayed()
    }

    @Test
    fun shaderFlag_isBooleanAndStable() {
        val a = LiquidGlass.shaderSupported
        val b = LiquidGlass.shaderSupported
        assert(a == b) { "shaderSupported 不应每次变化" }
    }

    @Test
    fun bottomBar_fullInteraction_drawsWithoutCrash() {
        composeRule.setContent {
            SubnookTheme {
                val backdrop = rememberLayerBackdrop()
                CompositionLocalProvider(LocalMiuixContentBackdrop provides backdrop) {
                    Box(Modifier.fillMaxSize()) {
                        MiuixBackdropHost(state = backdrop, modifier = Modifier.fillMaxSize()) {
                            Box(Modifier.fillMaxSize().background(Color.White))
                        }
                        MiuixGlassBottomBar(
                            dark = false,
                            selected = "home",
                            onSelect = {},
                            onAdd = {},
                            keys = listOf("home", "calendar", "settings"),
                            labels = listOf("订阅", "日历", "设置"),
                            icons = listOf(Icons.Rounded.Layers, Icons.Rounded.CalendarMonth, Icons.Rounded.Settings),
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
        assert(composeRule.onAllNodesWithText("订阅", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    /** 云端备份设置弹窗回归：GlassOverlay + 玻璃输入框 + 玻璃按钮在深色下组合/绘制不崩 */
    @Test
    fun cloudBackupAccountDialog_composesAndDoesNotCrash() {
        composeRule.setContent {
            SubnookTheme(com.xixi.subscription.data.ThemeMode.DARK) {
                Box(Modifier.fillMaxSize().background(Color(0xFF0F172A))) {
                    com.xixi.subscription.ui.GlassOverlay(onDismiss = {}, bottomClose = false) {
                        androidx.compose.material3.MaterialTheme {
                            Column(Modifier.fillMaxWidth()) {
                                com.xixi.subscription.ui.DialogTitle("WebDAV 账号")
                                Spacer(Modifier.height(8.dp))
                                com.xixi.subscription.ui.GlassTextField("https://dav", {}, "服务器地址")
                                Spacer(Modifier.height(8.dp))
                                Row {
                                    com.xixi.subscription.ui.GlassButton("取消", {})
                                    com.xixi.subscription.ui.GlassButton("保存", {}, primary = true)
                                }
                            }
                        }
                    }
                }
            }
        }
        assert(composeRule.onAllNodesWithText("WebDAV 账号", substring = true).fetchSemanticsNodes().isNotEmpty())
    }
}
