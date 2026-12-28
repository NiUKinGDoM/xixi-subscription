package com.xixi.subscription.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.zIndex
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.pointerInput
import com.xixi.subscription.ui.SafeTap
import com.xixi.subscription.ui.safeClickable
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.xixi.subscription.ui.liquid.LocalContentBackdrop
import com.xixi.subscription.ui.liquid.liquidGlassSurface
import com.xixi.subscription.ui.theme.LocalExtra
import com.xixi.subscription.ui.theme.LocalIsDark
import com.xixi.subscription.ui.theme.Radii

/** 卡片（待办同款：淡底 + 淡边，零大阴影 —— 避免渐变背景上糊出方块） */
@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Radii.CARD.dp),
    color: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val extra = LocalExtra.current
    // 待办 flatCard 配方：浅色半透明白 + 淡白边；深色深底 + 极淡边。零离屏、零阴影。
    val cardBg = if (color != Color.Unspecified) color
    else if (extra.dark) Color(0xFF1E293B).copy(alpha = 0.82f)
    else Color.White.copy(alpha = 0.78f)
    val cardBorder = if (extra.dark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.55f)
    Column(
        modifier
            .clip(shape)
            .background(cardBg)
            .border(1.dp, cardBorder, shape)
            .then(if (onClick != null) Modifier.safeClickable(onClick = onClick) else Modifier),
        content = content,
    )
}

/** 大标题页头：标题 + 副标题 + 右侧操作 */
@Composable
fun PageHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(2.dp))
            }
            Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        actions()
    }
}

/** 圆形浅色图标按钮 */
@Composable
fun RoundIconButton(icon: ImageVector, contentDescription: String?, onClick: () -> Unit, size: Dp = 42.dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .safeClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface)
    }
}

/** 小标题 + 计数胶囊 */
@Composable
fun SectionHeader(title: String, count: Int? = null, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(start = 4.dp, top = 14.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        if (count != null) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 8.dp, vertical = 1.dp),
            ) {
                Text("$count", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.weight(1f))
        trailing()
    }
}

/** 彩色小胶囊 */
@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier, filled: Boolean = false) {
    Box(
        modifier.clip(CircleShape).background(if (filled) color else color.copy(alpha = 0.13f)).padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Text(
            text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
            color = if (filled) Color.White else color,
        )
    }
}

/** 设置页用的彩色方形图标 */
@Composable
fun IconTile(icon: ImageVector, tint: Color, size: Dp = 36.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(size * 0.56f), tint = tint)
    }
}

/** 分组卡片 + 组标题 */
@Composable
fun Group(title: String?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, bottom = 8.dp, top = 6.dp),
            )
        }
        SoftCard(Modifier.fillMaxWidth(), content = content)
    }
}

/** 状态栏遮罩：内容滚到顶部时不和状态栏图标重叠 */
@Composable
fun StatusBarScrim() {
    // ★待办同款：不再画不透明色块（那个矩形就是「方块」），只留渐变软过渡。
    //   页面内容本身有 statusBarsPadding，scrim 只负责顶部一点点视觉收敛。
    Box(
        Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.background.copy(alpha = 0f),
                    )
                )
            ),
    )
}

data class NavItem(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

/**
 * ★悬浮液态玻璃底部导航 —— 待办 app 同款完整交互（Kyant0/backdrop 真折射）
 *
 * 四层结构（顺序不能动）：
 *   ① 玻璃本体：采样页面，depth 折射，自己不移动
 *   ② 可见图标 + 文字：带按压弹跳、跟手拖拽切页
 *   ③ 镜像层：alpha(0) 录进 tabsBd，图标放大 1.15 供胶囊采样
 *   ④ 选中胶囊：采样 combined(页面 + 底栏 + 镜像)，跟手滑 + 按压鼓起回弹
 * 外加悬浮添加钮（底栏上方右侧，独立玻璃圆钮）。
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FloatingNavBar(
    items: List<NavItem>,
    current: String?,
    onSelect: (String) -> Unit,
    onAdd: (() -> Unit)? = null,
) {
    val dark = LocalIsDark.current
    val bd = LocalContentBackdrop.current
    val density = LocalDensity.current
    val hapticView = androidx.compose.ui.platform.LocalView.current
    val scope = rememberCoroutineScope()

    val pageBd = bd ?: remember { emptyBackdrop() }
    val barBd = rememberLayerBackdrop()
    val tabsBd = rememberLayerBackdrop()
    val pillBd = rememberCombinedBackdrop(pageBd, barBd, tabsBd)

    val selectedIndex = items.indexOfFirst { it.route == current }.coerceAtLeast(0)
    val lastIndex = items.lastIndex
    val barHeight = 64.dp
    val pad = 4.dp

    // 跟手拖拽 / 按压状态
    val indicator = remember { androidx.compose.animation.core.Animatable(selectedIndex.toFloat()) }
    val shapeVel = remember { androidx.compose.animation.core.Animatable(0f) }
    val panelShift = remember { androidx.compose.animation.core.Animatable(0f) }
    var dragJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var dragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableFloatStateOf(0f) }
    var dragOverIdx by remember { mutableIntStateOf(-1) }
    var smoothedVel by remember { mutableFloatStateOf(0f) }
    val velTracker = remember { VelocityTracker() }

    val liveIdx by rememberUpdatedState(selectedIndex)
    val liveLast by rememberUpdatedState(lastIndex)
    LaunchedEffect(selectedIndex) {
        if (!dragging) indicator.animateTo(selectedIndex.toFloat(), spring(0.62f, 420f))
    }

    var pointerDown by remember { mutableStateOf(false) }
    val pressProgress by animateFloatAsState(
        targetValue = if (dragging || pointerDown) 1f else 0f,
        animationSpec = spring(0.38f, 620f), label = "pillPress",
    )

    Box(
        Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 14.dp, end = 14.dp, bottom = 10.dp, top = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        // 悬浮添加钮：浮在底栏上方右侧，独立玻璃圆钮
        if (onAdd != null) {
            Box(
                Modifier.align(Alignment.TopEnd)
                    .offset(y = (-62).dp)
                    .zIndex(2f)
                    .size(52.dp)
                    .liquidGlassSurface(
                        backdrop = bd, corner = 26, refract = 12f, depth = true,
                        frost = if (dark) 0.08f else 0.06f, veilAlpha = if (dark) 0.30f else 0.24f,
                        tint = if (dark) Color(0xFF8FA6DC) else Color(0xFFDCE6FF),
                        tintAlpha = 0.04f, topHighlight = true, showShadow = false,
                        edgeWidth = 0.4f, innerRim = false,
                    )
                    .safeClickable(onClickLabel = "添加订阅") { onAdd() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    androidx.compose.material.icons.Icons.Rounded.Add, "添加订阅",
                    Modifier.size(26.dp),
                    tint = if (dark) Color(0xFFC7D2FE) else Color(0xFF4338CA),
                )
            }
        }

        BoxWithConstraints(Modifier.fillMaxWidth().height(barHeight)) {
            val safeW = if (maxWidth.value.isFinite()) maxWidth else 0.dp
            val tabWDp = ((safeW - pad * 2) / items.size).coerceAtLeast(0.dp)
            val tabW = with(density) { tabWDp.toPx() }.coerceAtLeast(1f)
            val padPx = with(density) { pad.toPx() }
            val pillWDp = tabWDp
            val pillHDp = (barHeight - pad * 2).coerceAtLeast(0.dp)

            val maxPanelShift = with(density) { 4.dp.toPx() }
            val panelFraction = if (safeW.value > 0f) (panelShift.value / (safeW.value * density.density)).coerceIn(-1f, 1f) else 0f
            val panelOffset = maxPanelShift * kotlin.math.sign(panelFraction) *
                androidx.compose.animation.core.EaseOut.transform(kotlin.math.abs(panelFraction))

            // ① 玻璃本体
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer { translationX = panelOffset }
                    .liquidGlassSurface(
                        backdrop = bd, corner = 26, refract = 22f, depth = true,
                        frost = 0f, veilAlpha = 0f,
                        tint = if (dark) Color(0xFF9FB4E8) else Color(0xFFDCE6FF),
                        tintAlpha = 0.015f, topHighlight = false, showShadow = false,
                        edgeWidth = 0f, innerRim = false, vibrancy = true, exported = barBd,
                    )
            )

            // ② 可见图标 + 文字（含跟手拖拽）
            Row(
                Modifier.fillMaxSize().padding(pad)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                pointerDown = e.changes.any { it.pressed }
                            }
                        }
                    }
                    .pointerInput(tabW) {
                        detectDragGestures(
                            onDragStart = {
                                com.xixi.subscription.ui.SafeTap.tap(hapticView)
                                dragPos = indicator.value
                                velTracker.resetTracking(); smoothedVel = 0f
                                dragJob?.cancel()
                                dragJob = scope.launch { shapeVel.snapTo(0f) }
                                dragOverIdx = dragPos.roundToInt().coerceIn(0, liveLast)
                                dragging = true
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                dragPos = (dragPos + amount.x / tabW).coerceIn(0f, liveLast.toFloat())
                                dragJob?.cancel()
                                dragJob = scope.launch {
                                    indicator.snapTo(dragPos)
                                    shapeVel.snapTo(smoothedVel)
                                    panelShift.snapTo(panelShift.value + amount.x)
                                }
                                val newIdx = dragPos.roundToInt().coerceIn(0, liveLast)
                                if (newIdx != dragOverIdx) dragOverIdx = newIdx
                                try {
                                    velTracker.addPosition(change.uptimeMillis, Offset(dragPos, 0f))
                                    val raw = velTracker.calculateVelocity().x / liveLast.coerceAtLeast(1).toFloat()
                                    smoothedVel += (raw - smoothedVel) * 0.30f
                                } catch (t: Throwable) { smoothedVel = 0f }
                            },
                            onDragEnd = {
                                dragging = false
                                dragOverIdx = -1
                                val ni = dragPos.roundToInt().coerceIn(0, liveLast)
                                if (ni != liveIdx) onSelect(items[ni].route)
                                else scope.launch { indicator.animateTo(ni.toFloat(), spring(0.62f, 420f)) }
                                dragJob?.cancel()
                                dragJob = scope.launch {
                                    kotlinx.coroutines.joinAll(
                                        launch { shapeVel.animateTo(0f, spring(1f, 240f, 0.001f)) },
                                        launch { panelShift.animateTo(0f, spring(1f, 300f, 0.5f)) },
                                    )
                                }
                            },
                            onDragCancel = {
                                dragging = false
                                dragOverIdx = -1
                                dragJob?.cancel()
                                dragJob = scope.launch {
                                    kotlinx.coroutines.joinAll(
                                        launch { indicator.animateTo(liveIdx.toFloat(), spring(0.8f, 400f)) },
                                        launch { shapeVel.animateTo(0f, spring(1f, 240f, 0.001f)) },
                                        launch { panelShift.animateTo(0f, spring(1f, 300f, 0.5f)) },
                                    )
                                }
                            },
                        )
                    },
            ) {
                NavItems(
                    items, tabWDp, selectedIndex, dragging, dragOverIdx,
                    interactive = true, onSelect = onSelect,
                )
            }

            // ③ 镜像层：alpha(0) 录进 tabsBd，前缀与可见行一致，图标放大 1.15
            Row(Modifier.fillMaxSize().padding(pad).alpha(0f).layerBackdrop(tabsBd)) {
                NavItems(
                    items, tabWDp, selectedIndex, dragging, dragOverIdx,
                    interactive = false, onSelect = {}, magnify = 1.15f,
                )
            }

            // ④ 选中胶囊（盖在图标之上，采样 combined）
            Box(
                Modifier
                    .offset {
                        IntOffset(
                            (indicator.value * tabW + padPx).roundToInt(),
                            padPx.roundToInt(),
                        )
                    }
                    .width(pillWDp).height(pillHDp)
                    .liquidGlassSurface(
                        backdrop = pillBd, corner = 28, refract = 14f,
                        refractAmount = 3.5f, chromatic = false, depth = false,
                        frost = 0f, veilAlpha = 0.10f,
                        tint = if (dark) Color(0xFF8FA6DC) else Color(0xFFE3EBFF),
                        tintAlpha = 0.05f, topHighlight = false, showShadow = false,
                        edgeWidth = 0f, innerRim = false,
                        layerBlock = {
                            val s = pillScale(shapeVel.value, pressProgress)
                            scaleX = s.first
                            scaleY = s.second
                        },
                    )
            )
        }
    }
}

/** 胶囊形变：按压缩放 + 速度拉伸（待办同款） */
private fun pillScale(velocity: Float, press: Float): Pair<Float, Float> {
    // ★参数与待办 app 完全统一（用户要求）：按压 39% 鼓起、速度拉伸 ±12% / 挤压 ±5%
    val base = 1f + 0.39f * press.coerceIn(0f, 1f)
    val stretch = (velocity * 0.09f).coerceIn(-0.12f, 0.12f)
    val squash = (velocity * 0.035f).coerceIn(-0.05f, 0.05f)
    return (base / (1f - stretch)) to (base * (1f - squash))
}

/** 一格图标（图标+文字），可见层与镜像层共用 */
@Composable
private fun RowScope.NavItems(
    items: List<NavItem>,
    tabWDp: Dp,
    idx: Int,
    dragging: Boolean,
    dragOverIdx: Int,
    interactive: Boolean,
    onSelect: (String) -> Unit,
    magnify: Float = 1f,
) {
    items.forEachIndexed { i, item ->
        val active = i == idx
        val highlighted = if (dragging) dragOverIdx == i else active
        val tint = when {
            dragging && dragOverIdx == i -> Color(0xFF6366F1)
            highlighted -> com.xixi.subscription.ui.theme.AccentIndigo
            else -> com.xixi.subscription.ui.theme.Ink
        }
        val iconScale by animateFloatAsState(
            targetValue = if (active) 1.18f else 1f,
            animationSpec = spring(0.45f, 780f), label = "tabIcon$i",
        )
        val lift by animateFloatAsState(
            targetValue = if (active) -1.5f else 0f,
            animationSpec = spring(0.6f, 700f), label = "tabLift$i",
        )
        Box(
            Modifier.width(tabWDp)
                .fillMaxHeight()
                .then(if (interactive) Modifier.safeClickable { onSelect(item.route) } else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = if (magnify == 1f) Modifier else Modifier.graphicsLayer {
                    scaleX = magnify; scaleY = magnify
                },
            ) {
                Icon(
                    if (active) item.selectedIcon else item.icon, item.label,
                    Modifier.size(22.dp).graphicsLayer {
                        scaleX = iconScale; scaleY = iconScale
                        translationY = lift.dp.toPx()
                    },
                    tint = tint,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    item.label, color = tint,
                    fontSize = com.xixi.subscription.ui.theme.Type.TINY, maxLines = 1, softWrap = false,
                    fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.graphicsLayer { translationY = lift.dp.toPx() * 0.5f },
                )
            }
        }
    }
}

/**
 * ★★玻璃开关（替代原生 Material Switch）—— 待办 v1.0.5.7 SettingSwitch 同款（指南第 7 条 / 3.3）：
 *   玻璃渐变白滑块 + 阴影；点击显式 spring 动画；拖动拉伸形变（scaleX 拉长 / scaleY 压扁）+
 *   松手 spring 吸附开/关位置；圆钮位移用 Modifier.offset { IntOffset }（graphicsLayer translationX
 *   在 Popup 浮层里不触发重绘，禁止使用）；拖动手势放 safeClickable 内层。
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val thumb = remember { Animatable(if (checked) 1f else 0f) }
    val stretch = remember { Animatable(0f) }
    var dragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }
    var dragStretch by remember { mutableFloatStateOf(0f) }
    val switchScope = rememberCoroutineScope()
    val switchView = androidx.compose.ui.platform.LocalView.current
    val switchSpring = spring<Float>(dampingRatio = 0.55f, stiffness = 300f)
    // 轨道 44x26、圆钮 20、左右内边距各 3 ⇒ 行程 18dp（与待办 SettingSwitch 完全一致）
    val travel = 18.dp
    val travelPx = with(LocalDensity.current) { travel.toPx() }

    // 外部状态变化（如云同步改设置）也同步圆钮；点击时由 handleToggle 显式跑动画
    LaunchedEffect(checked) {
        if (!dragging) thumb.animateTo(if (checked) 1f else 0f, switchSpring)
    }
    val progress = thumb.value
    val shownProgress = if (dragging) dragProgress else progress
    val trackColor = androidx.compose.ui.graphics.lerp(
        com.xixi.subscription.ui.theme.InkMuted.copy(alpha = 0.30f),
        com.xixi.subscription.ui.theme.AccentIndigo,
        shownProgress,
    )

    /** 点一下必定滑过去：不依赖 LaunchedEffect 的调度时机 */
    fun handleToggle() {
        val next = !checked
        switchScope.launch { thumb.animateTo(if (next) 1f else 0f, switchSpring) }
        onCheckedChange(next)
    }

    Box(
        modifier
            .size(44.dp, 26.dp)
            .clip(CircleShape)
            .background(trackColor)
            // 拖动手势放内层（safeClickable 之后）：横向拖动跟手，点击照常切换
            .safeClickable(role = androidx.compose.ui.semantics.Role.Switch) { handleToggle() }
            .pointerInput(travelPx) {
                var startProgress = 0f
                detectHorizontalDragGestures(
                    onDragStart = {
                        startProgress = if (dragging) dragProgress else thumb.value
                        dragging = true
                        dragProgress = startProgress
                        dragStretch = 0f
                        SafeTap.tap(switchView)
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        // 同步 State：滑块立即跟手，拖得越快横向拉伸越明显
                        dragProgress = (startProgress + dragAmount / travelPx).coerceIn(0f, 1f)
                        dragStretch = (kotlin.math.abs(dragAmount) * 0.022f).coerceIn(0f, 0.30f)
                    },
                    onDragEnd = {
                        val wantOn = dragProgress >= 0.5f
                        // 同步先清 dragging，保证随后 onCheckedChange 触发的 LaunchedEffect(checked) 不被跳过
                        dragging = false
                        switchScope.launch {
                            thumb.snapTo(dragProgress)
                            stretch.snapTo(dragStretch)
                            stretch.animateTo(0f, switchSpring)
                            thumb.animateTo(if (wantOn) 1f else 0f, switchSpring)
                        }
                        if (wantOn != checked) onCheckedChange(wantOn)
                    },
                    onDragCancel = {
                        dragging = false
                        switchScope.launch {
                            thumb.snapTo(dragProgress)
                            stretch.snapTo(dragStretch)
                            stretch.animateTo(0f, switchSpring)
                            thumb.animateTo(if (checked) 1f else 0f, switchSpring)
                        }
                    },
                )
            }
            .padding(3.dp),
    ) {
        // 玻璃质感滑块：渐变白 + 柔和阴影（待办同款三段渐变）
        Box(
            Modifier.size(20.dp)
                .offset {
                    IntOffset(
                        (travelPx * (if (dragging) dragProgress else thumb.value)).roundToInt(),
                        0
                    )
                }
                .clip(CircleShape)
                .shadow(
                    3.dp, CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.12f),
                    spotColor = Color.Black.copy(alpha = 0.18f),
                )
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.98f),
                        0.55f to Color.White.copy(alpha = 0.88f),
                        1f to Color(0xFFE7EEFF).copy(alpha = 0.94f),
                    )
                )
                .graphicsLayer {
                    val st = if (dragging) dragStretch else stretch.value
                    scaleX = 1f + st
                    scaleY = 1f - st * 0.42f
                }
        )
    }
}

/** ★玻璃按钮（替代原生 Button/OutlinedButton）—— 待办同款自绘玻璃 */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    danger: Boolean = false,
) {
    val dark = LocalIsDark.current
    val cs = MaterialTheme.colorScheme
    val bg = when {
        danger -> if (dark) Color(0xFF7F1D1D).copy(alpha = 0.7f) else Color(0xFFFEE2E2)
        primary -> if (dark) cs.primary.copy(alpha = 0.85f) else cs.primary
        else -> if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.65f)
    }
    val fg = when {
        danger -> if (dark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
        primary -> if (dark) Color(0xFF1E1B4B) else Color.White
        else -> if (dark) Color.White else Color(0xFF1F2937)
    }
    Box(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, if (dark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .safeClickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = fg, fontWeight = FontWeight.SemiBold)
    }
}
