package com.xixi.subscription.ui.assets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xixi.subscription.data.Asset
import com.xixi.subscription.data.AssetCategory
import com.xixi.subscription.data.Currencies
import com.xixi.subscription.ui.MainViewModel
import com.xixi.subscription.ui.UiState
import com.xixi.subscription.ui.components.GlassButton
import com.xixi.subscription.ui.components.Group
import com.xixi.subscription.ui.components.IconTile
import com.xixi.subscription.ui.components.PageHeader
import com.xixi.subscription.ui.components.Pill
import com.xixi.subscription.ui.components.SoftCard
import com.xixi.subscription.ui.components.SubIcon
import com.xixi.subscription.ui.safeClickable
import com.xixi.subscription.ui.theme.LocalExtra
import com.xixi.subscription.ui.theme.TabularNums

/** 资产页：单独一页记录现在拥有东西的价值（总估值 / 分类分布 / 资产清单） */
@Composable
fun AssetsScreen(
    vm: MainViewModel,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
) {
    val st by vm.state.collectAsState()
    val cs = MaterialTheme.colorScheme
    val extra = LocalExtra.current
    val cur = st.settings.displayCurrency
    val assets = st.assets
    val total = assets.sumOf { st.rates.convert(it.value, it.currency, cur) }
    val groups = AssetCategory.entries.map { c ->
        val list = assets.filter { it.category == c }
        c to list.sumOf { st.rates.convert(it.value, it.currency, cur) }
    }.filter { (_, v) -> v > 0.0 }.sortedByDescending { it.second }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { pad ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(2) }) {
                PageHeader(
                    title = "资产",
                    actions = {
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(extra.accentBrush)
                                .safeClickable(onClick = onAdd).padding(horizontal = 14.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Add, null, Modifier.size(17.dp), tint = Color.White)
                                Spacer(Modifier.width(4.dp))
                                Text("添加", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    },
                )
            }

            item(span = { GridItemSpan(2) }) {
                SoftCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Column(Modifier.weight(1f)) {
                                Text("总估值", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    Currencies.format(total, cur),
                                    style = MaterialTheme.typography.headlineSmall.merge(TabularNums),
                                    color = cs.onSurface,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Pill("${assets.size} 项", cs.primary)
                                Pill("${groups.size} 类", cs.onSurfaceVariant)
                            }
                        }
                        if (groups.isNotEmpty()) {
                            Row(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(cs.surfaceContainerHigh)) {
                                groups.forEach { (c, v) ->
                                    Box(
                                        Modifier.weight((v / total).toFloat().coerceIn(0f, 1f)).fillMaxHeight()
                                            .background(c.barColor()),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (assets.isEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    SoftCard(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        Column(
                            Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            IconTile(Icons.Rounded.Diamond, cs.primary, size = 56.dp)
                            Text("还没有资产", style = MaterialTheme.typography.titleMedium)
                            Box(Modifier.widthIn(max = 160.dp)) { GlassButton("添加资产", onAdd, primary = true) }
                        }
                    }
                }
            } else {
                if (groups.isNotEmpty()) item(span = { GridItemSpan(2) }) {
                    Group("分布") {
                        Column(Modifier.padding(vertical = 6.dp)) {
                            groups.forEach { (c, v) ->
                                val pct = if (total > 0) kotlin.math.round(v / total * 100).toInt() else 0
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconTile(c.icon(), c.tint(), size = 34.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(c.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                            Text("$pct%", style = MaterialTheme.typography.labelMedium.merge(TabularNums), color = cs.onSurfaceVariant)
                                        }
                                        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(cs.surfaceContainerHigh)) {
                                            Box(Modifier.fillMaxWidth(pct / 100f).height(5.dp).clip(CircleShape).background(c.tint()))
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        Currencies.format(v, cur),
                                        style = MaterialTheme.typography.titleSmall.merge(TabularNums),
                                    )
                                }
                            }
                        }
                    }
                }

                item(span = { GridItemSpan(2) }) {
                    Text(
                        "资产清单 · ${assets.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 4.dp),
                    )
                }
                items(assets, key = { it.id }) { a -> AssetTile(a, st, cur, Modifier.fillMaxWidth()) { onOpen(a.id) } }
            }

            item(span = { GridItemSpan(2) }) {
                Spacer(Modifier.height(96.dp))
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }
}

/** 资产方格：一行两个，方形卡片，沿用 SoftCard 材质配方 */
@Composable
private fun AssetTile(
    a: Asset,
    st: UiState,
    cur: String,
    modifier: Modifier = Modifier,
    onOpen: (Long) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val extra = LocalExtra.current
    val converted = st.rates.convert(a.value, a.currency, cur)
    val change = if (a.purchasePrice > 0.0) (a.value - a.purchasePrice) / a.purchasePrice else 0.0
    val shape = RoundedCornerShape(20.dp)
    val cardBg = if (extra.dark) Color(0xFF1E293B).copy(alpha = 0.82f) else Color.White.copy(alpha = 0.78f)
    val cardBorder = if (extra.dark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.55f)
    Box(
        modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, cardBorder, shape)
            .safeClickable { onOpen(a.id) },
    ) {
        Column(
            Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SubIcon(a.iconType, a.iconValue, a.color, a.name, size = 48.dp)
                Spacer(Modifier.weight(1f))
                if (a.purchasePrice > 0.0) {
                    Pill(
                        "${if (change >= 0) "+" else ""}${kotlin.math.round(change * 100)}%",
                        if (change >= 0) Color(0xFFE5484D) else Color(0xFF1AA260),
                    )
                }
            }
            Column {
                Text(a.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(a.category.label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(
                    Currencies.formatList(converted, cur),
                    style = MaterialTheme.typography.titleMedium.merge(TabularNums),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AssetCategory.tint(): Color = when (this) {
    AssetCategory.DIGITAL -> Color(0xFF4F46E5)
    AssetCategory.PRECIOUS -> Color(0xFFD97706)
    AssetCategory.HOME -> Color(0xFF0D9488)
    AssetCategory.VEHICLE -> Color(0xFF2563EB)
    AssetCategory.COLLECTIBLE -> Color(0xFF9333EA)
    AssetCategory.CASH -> Color(0xFF059669)
    AssetCategory.OTHER -> Color(0xFF64748B)
}

private fun AssetCategory.icon(): ImageVector = when (this) {
    AssetCategory.DIGITAL -> Icons.Rounded.Laptop
    AssetCategory.PRECIOUS -> Icons.Rounded.MonetizationOn
    AssetCategory.HOME -> Icons.Rounded.Home
    AssetCategory.VEHICLE -> Icons.Rounded.DirectionsCar
    AssetCategory.COLLECTIBLE -> Icons.Rounded.Diamond
    AssetCategory.CASH -> Icons.Rounded.Savings
    AssetCategory.OTHER -> Icons.Rounded.Category
}

/** 分类占比条用的静态色（不随重组变化） */
private fun AssetCategory.barColor(): Color = when (this) {
    AssetCategory.DIGITAL -> Color(0xFF4F46E5)
    AssetCategory.PRECIOUS -> Color(0xFFD97706)
    AssetCategory.HOME -> Color(0xFF0D9488)
    AssetCategory.VEHICLE -> Color(0xFF2563EB)
    AssetCategory.COLLECTIBLE -> Color(0xFF9333EA)
    AssetCategory.CASH -> Color(0xFF059669)
    AssetCategory.OTHER -> Color(0xFF64748B)
}
