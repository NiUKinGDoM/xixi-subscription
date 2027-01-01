package com.xixi.subscription.ui.assets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.xixi.subscription.data.Asset
import com.xixi.subscription.data.AssetCategory
import com.xixi.subscription.data.Currencies
import com.xixi.subscription.data.IconType
import com.xixi.subscription.ui.GlassTextButton
import com.xixi.subscription.ui.MainViewModel
import com.xixi.subscription.ui.components.AppAlertDialog
import com.xixi.subscription.ui.components.CurrencyPickerDialog
import com.xixi.subscription.ui.components.GlassButton
import com.xixi.subscription.ui.components.Group
import com.xixi.subscription.ui.components.IconPickerSheet
import com.xixi.subscription.ui.components.ImageCropDialog
import com.xixi.subscription.ui.components.PaletteColors
import com.xixi.subscription.ui.components.SubIcon
import com.xixi.subscription.ui.edit.Field
import com.xixi.subscription.ui.safeClickable
import com.xixi.subscription.ui.theme.LocalExtra
import com.xixi.subscription.ui.theme.TabularNums
import kotlinx.coroutines.flow.first

private class AssetForm {
    var name by mutableStateOf("")
    var value by mutableStateOf("")
    var currency by mutableStateOf("CNY")
    var purchasePrice by mutableStateOf("")
    var category by mutableStateOf(AssetCategory.DIGITAL)
    var iconType by mutableStateOf(IconType.PRESET)
    var iconValue by mutableStateOf("asset_laptop")
    var color by mutableStateOf(0xFF4F46E5.toInt())
    var note by mutableStateOf("")
    var original by mutableStateOf<Asset?>(null)
    var loaded by mutableStateOf(false)

    fun load(a: Asset) {
        original = a
        name = a.name
        value = format(a.value)
        currency = a.currency
        purchasePrice = if (a.purchasePrice > 0.0) format(a.purchasePrice) else ""
        category = a.category
        iconType = a.iconType
        iconValue = a.iconValue
        color = a.color
        note = a.note
    }

    fun build(): Asset? {
        val n = name.trim()
        val v = value.replace(",", "").toDoubleOrNull()?.takeIf { it >= 0 } ?: return null
        val pp = if (purchasePrice.isBlank()) 0.0 else (purchasePrice.replace(",", "").toDoubleOrNull()?.takeIf { it >= 0 } ?: return null)
        val o = original
        return Asset(
            id = o?.id ?: 0,
            name = n,
            category = category,
            value = v,
            currency = currency,
            purchasePrice = pp,
            iconType = iconType,
            iconValue = iconValue,
            color = color,
            note = note.trim(),
            createdAt = o?.createdAt ?: System.currentTimeMillis(),
        )
    }

    private fun format(v: Double) = v.toBigDecimal().stripTrailingZeros().toPlainString()
}

private val AssetFormSaver = listSaver<AssetForm, Any?>(
    save = { listOf(it.name, it.value, it.currency, it.purchasePrice, it.category.name, it.iconType.name, it.iconValue, it.color, it.note, it.loaded) },
    restore = { l ->
        AssetForm().apply {
            name = l[0] as String; value = l[1] as String; currency = l[2] as String
            purchasePrice = l[3] as String; category = AssetCategory.valueOf(l[4] as String)
            iconType = IconType.valueOf(l[5] as String); iconValue = l[6] as String
            color = l[7] as Int; note = l[8] as String; loaded = l[9] as Boolean
        }
    },
)

@Composable
fun AssetEditScreen(vm: MainViewModel, id: Long, onBack: () -> Unit) {
    val form = rememberSaveable(saver = AssetFormSaver) { AssetForm() }
    val st by vm.state.collectAsState()
    val extra = LocalExtra.current
    val cs = MaterialTheme.colorScheme
    var iconSheet by rememberSaveable { mutableStateOf(false) }
    var cropUri by rememberSaveable { mutableStateOf<android.net.Uri?>(null) }
    var currencyDlg by remember { mutableStateOf(false) }
    var deleteDlg by remember { mutableStateOf(false) }
    var showErrors by rememberSaveable { mutableStateOf(false) }
    val photo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) { iconSheet = false; cropUri = uri }
    }

    LaunchedEffect(id) {
        if (form.loaded) return@LaunchedEffect
        if (id > 0) vm.state.value.assets.firstOrNull { it.id == id }?.let(form::load)
        else form.currency = vm.state.value.settings.displayCurrency
        form.loaded = true
    }

    fun save() {
        val a = form.build()
        if (a == null) {
            showErrors = true
            vm.toast("请填写名称和有效的估值")
            return
        }
        vm.saveAsset(a, onDone = onBack)
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(if (id > 0) "编辑资产" else "新建资产", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回") } },
                actions = {
                    if (id > 0) IconButton(onClick = { deleteDlg = true }) { Icon(Icons.Rounded.DeleteOutline, "删除", tint = extra.danger) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = cs.background),
            )
        },
        bottomBar = {
            Box(
                Modifier.fillMaxWidth().background(cs.background).navigationBarsPadding().imePadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Box(
                    Modifier.fillMaxWidth().height(54.dp)
                        .shadow(12.dp, RoundedCornerShape(18.dp), spotColor = Color(0xFF4F46E5))
                        .clip(RoundedCornerShape(18.dp)).background(extra.accentBrush).safeClickable { save() },
                    contentAlignment = Alignment.Center,
                ) { Text(if (id > 0) "保存修改" else "添加资产", style = MaterialTheme.typography.titleMedium, color = Color.White) }
            }
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.clickable(interactionSource = null, indication = null) { iconSheet = true }) {
                    Box(Modifier.shadow(18.dp, RoundedCornerShape(26.dp), spotColor = Color(form.color).copy(alpha = 0.6f), ambientColor = Color(form.color).copy(alpha = 0.3f))) {
                        SubIcon(form.iconType, form.iconValue, form.color, form.name.ifBlank { "资" }, size = 88.dp)
                    }
                    Box(
                        Modifier.align(Alignment.BottomEnd).offset(x = 6.dp, y = 6.dp).size(30.dp).clip(CircleShape)
                            .background(cs.background).padding(3.dp).clip(CircleShape).background(extra.accentBrush),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Edit, "更换图标", Modifier.size(15.dp), tint = Color.White) }
                }
                Spacer(Modifier.height(18.dp))
                Field(
                    form.name, { form.name = it }, "资产名称",
                    isError = showErrors && form.name.isBlank(), modifier = Modifier.fillMaxWidth(),
                )
            }

            Group("价值") {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Field(
                            form.value, { form.value = it.filter { c -> c.isDigit() || c == '.' } }, "当前估值",
                            keyboard = KeyboardType.Decimal,
                            isError = showErrors && form.value.toDoubleOrNull() == null,
                            modifier = Modifier.weight(1f),
                            textStyle = MaterialTheme.typography.titleLarge.merge(TabularNums),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(
                            Modifier.clip(RoundedCornerShape(14.dp)).background(cs.surfaceContainer).safeClickable { currencyDlg = true }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(Currencies.listSymbol(form.currency), style = MaterialTheme.typography.titleMedium)
                            Text(Currencies.name(form.currency), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                    }
                    Field(
                        form.purchasePrice, { form.purchasePrice = it.filter { c -> c.isDigit() || c == '.' } }, "购入价（可选）",
                        keyboard = KeyboardType.Decimal,
                        isError = showErrors && form.purchasePrice.isNotBlank() && form.purchasePrice.toDoubleOrNull() == null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Group("分类") {
                FlowRow(
                    Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AssetCategory.entries.forEach { c ->
                        val sel = form.category == c
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp))
                                .background(if (sel) cs.primary.copy(alpha = 0.16f) else cs.surfaceContainer)
                                .safeClickable { form.category = c }.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(c.label, style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                color = if (sel) cs.primary else cs.onSurfaceVariant)
                        }
                    }
                }
            }

            Group("备注") {
                Field(form.note, { form.note = it }, "备注（可选）", singleLine = false, modifier = Modifier.fillMaxWidth().padding(12.dp))
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (iconSheet) {
        IconPickerSheet(
            color = form.color, name = form.name,
            onDismiss = { iconSheet = false },
            onPick = { t, v -> form.iconType = t; form.iconValue = v; iconSheet = false },
            onColor = { form.color = it },
            onPickPhoto = {
                photo.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
        )
    }
    cropUri?.let { uri ->
        ImageCropDialog(uri, onDismiss = { cropUri = null }, onDone = { name -> form.iconType = IconType.CUSTOM; form.iconValue = name; cropUri = null })
    }
    if (currencyDlg) CurrencyPickerDialog(form.currency, { currencyDlg = false }) { form.currency = it; currencyDlg = false }
    if (deleteDlg) {
        AppAlertDialog(
            onDismissRequest = { deleteDlg = false },
            title = { Text("删除「${form.name}」？") },
            text = { Text("删除后无法恢复。") },
            confirmButton = {
                GlassTextButton(onClick = { form.original?.let(vm::deleteAsset); deleteDlg = false; onBack() }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { GlassTextButton(onClick = { deleteDlg = false }) { Text("取消") } },
        )
    }
}
