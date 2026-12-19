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
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.xixi.subscription.ui.liquid.LiquidBackdropHost
import com.xixi.subscription.ui.liquid.LiquidGlass
import com.xixi.subscription.ui.liquid.LocalContentBackdrop
import com.xixi.subscription.ui.liquid.LocalLiquidBackdrop
import com.xixi.subscription.ui.liquid.liquidGlassSurface
import com.xixi.subscription.ui.theme.SubnookTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 无设备自测：在 JVM 上真跑一遍液态玻璃完整结构（组合/测量/绘制三阶段）。
 * 任何阶段抛异常 = 真机白屏/闪退。两层文字可见 = 内容层没被玻璃吞掉。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = TestApp::class)
class LiquidGlassSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun backdropHost_drawsContent_andDoesNotCrash() {
        composeRule.setContent {
            SubnookTheme {
                val backdrop = rememberLayerBackdrop()
                CompositionLocalProvider(
                    LocalContentBackdrop provides backdrop,
                    LocalLiquidBackdrop provides backdrop,
                ) {
                    Box(Modifier.fillMaxSize()) {
                        LiquidBackdropHost(state = backdrop, modifier = Modifier.fillMaxSize()) {
                            Column(Modifier.fillMaxSize().background(Color.White)) {
                                Text("内容层文字")
                            }
                        }
                        // 浮层是 host 的兄弟（正确结构）：采样内容层
                        Box(
                            Modifier.align(Alignment.BottomCenter)
                                .liquidGlassSurface(backdrop = backdrop, corner = 26, refract = 11f)
                                .padding(20.dp)
                        ) { Text("底栏文字") }
                    }
                }
            }
        }
        composeRule.onNodeWithText("内容层文字").assertIsDisplayed()
        composeRule.onNodeWithText("底栏文字").assertIsDisplayed()
    }

    @Test
    fun glassSurface_worksWithoutBackdrop() {
        composeRule.setContent {
            SubnookTheme {
                Box(
                    Modifier.fillMaxSize()
                        .liquidGlassSurface(backdrop = null, corner = 24)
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
        // 完整底栏（跟手拖拽 + 按压回弹 + 悬浮添加钮 + 文字标签）在 JVM 上组合/绘制不崩
        composeRule.setContent {
            SubnookTheme {
                val backdrop = rememberLayerBackdrop()
                CompositionLocalProvider(LocalContentBackdrop provides backdrop) {
                    Box(Modifier.fillMaxSize()) {
                        LiquidBackdropHost(state = backdrop, modifier = Modifier.fillMaxSize()) {
                            Box(Modifier.fillMaxSize().background(Color.White))
                        }
                        val ico = androidx.compose.ui.graphics.vector.ImageVector.Builder(
                            name = "test", defaultWidth = 24.dp, defaultHeight = 24.dp,
                            viewportWidth = 24f, viewportHeight = 24f
                        ).build()
                        com.xixi.subscription.ui.components.FloatingNavBar(
                            items = listOf(
                                com.xixi.subscription.ui.components.NavItem("home", "订阅", ico, ico),
                                com.xixi.subscription.ui.components.NavItem("calendar", "日历", ico, ico),
                                com.xixi.subscription.ui.components.NavItem("settings", "设置", ico, ico),
                            ),
                            current = "home",
                            onSelect = {},
                            onAdd = {},
                        )
                    }
                }
            }
        }
        // 可见层 + 镜像层各有一份 ⇒ 至少 1 个节点即证明底栏画出来了（没崩）
        assert(composeRule.onAllNodesWithText("订阅", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    /**
     * ★云端备份闪退回归测试：模拟"云端备份设置"弹窗（GlassOverlay + 玻璃输入框 + 玻璃按钮 +
     * Material3 语义色），在 SubnookTheme 下组合/绘制不崩。这个组合正是用户点"云端备份"时弹出的界面。
     */
    @Test
    fun cloudBackupAccountDialog_composesAndDoesNotCrash() {
        composeRule.setContent {
            SubnookTheme(com.xixi.subscription.data.ThemeMode.DARK) {
                val backdrop = rememberLayerBackdrop()
                CompositionLocalProvider(
                    LocalContentBackdrop provides backdrop,
                    LocalLiquidBackdrop provides backdrop,
                ) {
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
        }
        // 弹窗标题能被找到 = 组合/绘制成功（没崩）
        assert(composeRule.onAllNodesWithText("WebDAV 账号", substring = true).fetchSemanticsNodes().isNotEmpty())
    }
}
