package com.xixi.subscription.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.xixi.subscription.ui.GlassTextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.subscription.ui.components.AppAlertDialog
import com.xixi.subscription.ui.theme.AccentIndigo
import com.xixi.subscription.ui.theme.Ink
import com.xixi.subscription.ui.theme.InkSecondary
import com.xixi.subscription.ui.theme.LocalIsDark

/** 内置更新日志（不依赖网络），四段式版本号，从第一版起。 */
data class VersionNote(
    val version: String,
    val date: String,
    val added: List<String> = emptyList(),
    val fixed: List<String> = emptyList(),
    val optimized: List<String> = emptyList(),
)

object Changelog {
    val versions = listOf(
        VersionNote("v1.0.2.1", "2027-01-01",
            optimized = listOf("资产清单图标放大至 64dp，卡片内边距与网格间距收紧，视觉更紧凑")),
        VersionNote("v1.0.2.0", "2027-01-01",
            added = listOf("图标全量换为官方原版最新版（394 个预设）：相机品牌（佳能/尼康/富士/徕卡/GoPro/大疆/影石/松下/奥林巴斯/适马/宾得）、充电宝品牌（酷泰科/安克/倍思/贝尔金/品胜）、楼房与地产（龙湖/保利/碧桂园/华润置地/融创）、手机与平板品牌（iPhone/iPad/荣耀/OPPO/vivo/iQOO/realme/三星等）、国内常用 App（京东/拼多多/饿了么/美团/滴滴/飞书/钉钉/DeepSeek/豆包等）、15 个通用物件图标",
                           "底栏顺序调整为「订阅 / 日历 / 资产 / 设置」"),
            optimized = listOf("弹窗打开不再整页高斯模糊与白膜冲淡，背景清晰、弹窗卡片独立玻璃膜保证可读性；设计图标去重，移除重复项")),
        VersionNote("v1.0.1.10", "2027-01-01",
            added = listOf("底栏新增「资产」页：总估值、分类分布、两列方形资产卡，支持图标/估值/币种/购入价/分类/备注",
                           "新增 34 个通用物件图标（房子/电脑/平板/手机/汽车/黄金/手表等，GitHub MaterialDesign）+ 55 个国内常用品牌/App 图标（京东/拼多多/饿了么/滴滴/飞书/招商银行/DeepSeek/豆包等，GitHub Iconify），订阅与资产通用",
                           "资产纳入 JSON 导入导出、WebDAV 云端备份、自动备份与本地备份（备份格式 v3，兼容旧备份）")),
        VersionNote("v1.0.1.9", "2027-01-01",
            added = listOf("试用期管理：新增订阅可选免费试用与结束日，列表显示「试用中·剩X天」，结束前 3 天和 1 天强提醒「取消还是转付费」，通知按钮直接选，转付费自动变普通订阅",
                           "预退订：详情加「到期不续」开关，列表显示「已预退订」，到期前提醒去平台关自动续费，到期后自动归档不删记录",
                           "涨价记录：每次确认付款记金额进历史，比上期涨了弹「XX从15涨到18」，统计页加涨价榜",
                           "闲置检测：每项显示年花费，一年未标记使用过的在统计页提示清理，详情可标记「今天用过」",
                           "月预算：设置里填月预算，本月支出超了首页变红提醒"),
            optimized = listOf("移除旧 Kyant0/backdrop 玻璃库与旧实现，全局玻璃只留 Miuix 管线（弹窗小控件用纯 Compose 静态玻璃自绘）",
                               "正式包签名缺失直接报错停止打包，不再静默退回 debug 签名")),
        VersionNote("v1.0.1.8", "2026-12-28",
            added = listOf("底栏全面更新为待办 v1.0.5.7 同款 iOS 26 液态玻璃悬浮胶囊（Miuix 渲染管线，严格照移植指南）",
                           "设置页新增「震动反馈」开关：控制点按与底栏长按/过格轻震"),
            optimized = listOf("长按胶囊 1.39 倍真鼓出 + 透镜折射亮边 + 图标放大；拖动跟手速度拉伸、过格震动、松手弹簧吸附",
                               "设置开关改为待办同款玻璃滑块：拖动拉伸形变、松手弹簧吸附")),
        VersionNote("v1.0.1.7", "2026-12-21",
            added = listOf("新增西材精铸 XPC 品牌图标（官方蓝底 + XPC logo）",
                           "新增常用应用图标：微信/支付宝/淘宝/抖音/快手/小红书/百度/速卖通，官方品牌色"),
            fixed = listOf("图标选择弹窗搜索品牌调不出输入法：Popup 改 focusable + 输入框换玻璃输入框，软键盘可正常弹出")),
        VersionNote("v1.0.1.6", "2026-12-21",
            added = listOf("启动自动检查更新：1:1 照搬徒步小记，延迟 1.5 秒查 GitHub，发现新版本自动弹窗",
                           "自动检查克制策略：已是最新 / 离线 / 失败全静默，不打扰启动",
                           "本地自动备份：每天一份私有 JSON，保留最近 7 份，数据全在本机多一道保险"),
            fixed = listOf("更新弹窗按钮尺寸：GlassButton 补 fillMaxWidth，两按钮并排时撑满对齐")),
        VersionNote("v1.0.1.5", "2026-12-21",
            added = listOf("图标大更新：新增 30 个品牌图标（华为/小米/三星/苹果/OPPO/vivo/荣耀/一加/诺基亚等手机厂商 + 大疆/尼康/NVIDIA/英特尔/AMD 数码品牌 + 补充运营商）",
                           "品牌图标采用官方主色 + 白色 logo（浅色底自动换深色 logo），自适应缩放与现有图标库大小观感统一"),
            optimized = listOf("预设总数 264 → 294，新增「数码产品」分类")),
        VersionNote("v1.0.1.4", "2026-12-20",
            fixed = listOf("小白条优化不见了：Theme 主题切换时重复 enableEdgeToEdge(auto) 把对比度遮罩画回来，改用 light/dark 样式根治",
                           "支出统计页底部留白翻倍：Scaffold 已消费 navigationBars 又叠加 Spacer，去掉重复",
                           "MainActivity 首帧用 light/dark 样式，避免启动瞬间小白条灰底闪烁"),
            optimized = listOf("启用 R8 混淆 + 资源压缩，安装包体积 26MB → 13MB",
                               "保留 Room/Serialization/Receiver 与崩溃行号，混淆后功能与排障不受影响")),
        VersionNote("v1.0.1.3", "2026-12-20",
            fixed = listOf("云端备份/恢复/检查更新在主线程跑网络导致卡死无响应（真正的闪退根因）",
                           "所有 WebDAV 网络调用与检查更新切到 IO 线程")),
        VersionNote("v1.0.1.2", "2026-12-20",
            fixed = listOf("应用内更新缺少 REQUEST_INSTALL_PACKAGES 权限导致无法安装",
                           "清除照搬徒步小记遗留的官网 version.json 死代码（指向别的 App）"),
            optimized = listOf("六项体检脚本改为跑全部单元测试 + 修正四段式版本算法")),
        VersionNote("v1.0.1.1", "2026-12-20",
            added = listOf("线上更新检测：照搬徒步小记 Updater，一个版本一个 Release",
                           "应用内下载更新：gh-proxy.com / gh.xmly.dev 国内镜像 + 官方直链兜底 + 断点续传"),
            fixed = listOf("更新包签名证书指纹校验，防止被替换"),
            optimized = listOf("离线时检查更新不再报失败，中性提示")),
        VersionNote("v1.0.1.0", "2026-12-20",
            added = listOf("小米等机型小白条适配：显式透明状态栏/导航栏 + 关闭对比度强制"),
            fixed = listOf("所有弹窗按钮固定底部、不再需要滑动才显示全（内容区单独滚动）",
                           "云端备份弹窗闪退：带输入框的弹窗改用标准 Dialog + 玻璃卡片，避开 Popup 输入法兼容问题",
                           "字色：删掉弹窗里硬编码纯黑白 LocalContentColor，Theme 用语义色 onSurface 兜底"),
            optimized = listOf("六项体检 13 项全绿", "崩溃自诊断：异常退出后重启显示崩溃原因摘要")),
        VersionNote("v1.0.0.10", "2026-12-20",
            added = listOf("六项例行体检脚本（tools/six_checks.py），参照徒步小记六项定义"),
            fixed = listOf("深色模式字色根治：弹窗 Popup 窗口重新提供 LocalIsDark（之前丢失导致 Ink/AccentIndigo 判断错）+ MaterialTheme + LocalContentColor",
                           "浅色模式字色：3 处误用 outline 边框色当文字色的换算金额，改成可读的 onSurfaceVariant",
                           "弹窗按钮尺寸对齐徒步小记：玻璃按钮 44dp 高、15sp 字",
                           "云端备份弹窗闪退：输入框换成玻璃输入框，Popup 内主题兜底"),
            optimized = listOf("六项体检全绿：设计统一/底层清理/流畅度/文档/测试/字号协调")),
        VersionNote("v1.0.0.9", "2026-12-20",
            added = listOf("弹窗体系 1:1 完整照搬徒步小记 GlassOverlay（同窗口 Popup + 真液态玻璃 + 背景模糊）"),
            fixed = listOf("所有弹窗按钮换成玻璃按钮（之前还是原生 TextButton —— 弹窗看着没改的真凶）",
                           "图片裁剪弹窗、排序菜单改玻璃；去掉所有弹窗阴影",
                           "日期选择器换成玻璃月历（GlassDateTimePicker），不再弹原生日历",
                           "深色字色：删掉多余的 LocalContentColor 硬编码，1:1 照搬徒步小记 Theme"),
            optimized = listOf("弹窗统一弹窗栈 + 入场/退场动画 + 返回键关闭（徒步小记同款）")),
        VersionNote("v1.0.0.8", "2026-12-20",
            added = listOf("Toast 照搬徒步小记：底部胶囊 + 成功绿/失败红/信息灰语义色 + 自动消失"),
            fixed = listOf("深色模式字色：全局文字色随主题显式切换，不再黑字黑底",
                           "界面整体换回徒步小记风格：宋体衬线 + 0.02em 字距"),
            optimized = listOf("弹窗照搬徒步小记：薄膜 + 透明白框 + 打开时背景模糊，玻璃质感明显",
                               "删除预测式返回动画")),
        VersionNote("v1.0.0.7", "2026-12-20",
            added = listOf("所有弹窗统一液态玻璃：对话框、底部上滑、图标裁剪、排序菜单、设置页弹窗"),
            fixed = listOf("深色模式字体颜色错乱：LocalTextStyle 移入 MaterialTheme 内部",
                           "长按订阅卡片后面的方块：去掉拖动时的方形阴影"),
            optimized = listOf("删除原生 Material 外观：Switch/Button/Tab 换成玻璃开关/按钮/分段控件",
                               "底栏参数与待办 app 完全统一（含 VelocityTracker 精确测速）")),
        VersionNote("v1.0.0.6", "2026-12-20",
            fixed = listOf("支出统计页/编辑页/预设页/添加弹层的不透明背景改半透明，极光透出不再有方块")),
        VersionNote("v1.0.0.5", "2026-12-20",
            added = listOf("全部弹窗改为液态玻璃：对话框、底部上滑弹窗、图标裁剪、设置页所有弹窗",
                           "更新日志格式照搬待办：默认展开最新一版，历史折叠可点开"),
            fixed = listOf("深浅色模式：弹窗改用语义色，自动跟随主题"),
            optimized = listOf("底栏参数与待办 app 完全统一：按压鼓起 39%、速度形变、VelocityTracker 精确测速")),
        VersionNote("v1.0.0.4", "2026-12-20",
            added = listOf("设置页新增「更新日志」，完整记录每次改动"),
            fixed = listOf("全站点击去掉默认涟漪（玻璃上的方块），统一震动反馈 + 异常兜底",
                           "关于页去掉原作者信息，改为 XiXi 署名；移除指向不存在仓库的入口"),
            optimized = listOf("添加订阅入口统一到底栏悬浮玻璃钮，只在订阅页显示；移除订阅页顶部「+」")),
        VersionNote("v1.0.0.3", "2026-12-20",
            added = listOf("底栏补齐待办同款交互：跟手拖拽切页、按压鼓起回弹、悬浮添加钮、图标文字标签",
                           "整页左右滑动切 tab（与日历页左右滑切月共存，互不干扰）"),
            fixed = listOf("按着底栏出现方块：图标格换用无涟漪点击，按压放大幅度收敛到 12%")),
        VersionNote("v1.0.0.2", "2026-12-20",
            fixed = listOf("底栏方块：胶囊折射位移收敛（depth 关、位移 3.5dp），不再把页面内容拽进玻璃",
                           "订阅页方块：背景改底层 Canvas 绘制，页面内容透明，卡片去大阴影改淡边")),
        VersionNote("v1.0.0.1", "2026-12-20",
            added = listOf("基于 Subnook 全量重建：订阅/分期/余额/多币种/账单日历/统计/WebDAV 备份/桌面小组件",
                           "视觉统一待办 app：系统黑体、靛蓝主题、液态玻璃底栏、流动极光背景"),
            fixed = listOf("启动闪退：底栏玻璃从采样宿主内部移到外部兄弟节点，消除自采样递归",
                           "新增崩溃日志与连续崩溃自动降级，保证不会卡在闪退循环")),
    )
}

/** 完整更新日志弹窗：照搬待办 app 格式 —— 默认只展开最新一版，历史折叠可点开，按新增/修复/优化分组。 */
@Composable
fun ChangelogDialog(onDismiss: () -> Unit) {
    var expanded by remember { mutableStateOf(setOf(0)) }
    val cs = MaterialTheme.colorScheme
    val dark = LocalIsDark.current
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("更新日志", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("XiXiの订阅管家 · 手机版", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Spacer(Modifier.weight(1f))
                    Text("${Changelog.versions.size} 个版本", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                }
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    Changelog.versions.forEachIndexed { vi, v ->
                        val open = vi in expanded
                        val nItems = v.added.size + v.fixed.size + v.optimized.size
                        Column(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (dark) Color.White.copy(alpha = 0.06f) else Color(0xFFF1F4FB))
                                .safeClickable { expanded = if (open) expanded - vi else expanded + vi }
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(v.version, color = AccentIndigo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (vi == 0) {
                                    Spacer(Modifier.width(6.dp))
                                    Text("最新", color = AccentIndigo, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clip(RoundedCornerShape(6.dp))
                                            .background(AccentIndigo.copy(alpha = 0.12f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp))
                                }
                                Spacer(Modifier.weight(1f))
                                if (!open) Text("$nItems 项", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                Spacer(Modifier.width(4.dp))
                                Text(v.date, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            }
                            if (open) {
                                Spacer(Modifier.height(8.dp))
                                if (v.added.isNotEmpty()) {
                                    Text("新增", color = AccentIndigo, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    v.added.forEach { Text("＋ $it", color = Ink, fontSize = 11.sp, lineHeight = 17.sp) }
                                }
                                if (v.fixed.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("修复", color = AccentIndigo, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    v.fixed.forEach { Text("＋ $it", color = InkSecondary, fontSize = 11.sp, lineHeight = 17.sp) }
                                }
                                if (v.optimized.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("优化", color = AccentIndigo, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    v.optimized.forEach { Text("＋ $it", color = InkSecondary, fontSize = 11.sp, lineHeight = 17.sp) }
                                }
                            }
                        }
                        if (vi != Changelog.versions.lastIndex) Spacer(Modifier.height(10.dp))
                    }
                }
            }
        },
        confirmButton = { GlassTextButton(onClick = onDismiss) { Text("关闭") } },
    )
}
