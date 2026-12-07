@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.tamadon.gallereels

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(vm: AppViewModel, onClose: () -> Unit) {
    val s by vm.store.settings.collectAsState()
    val favs by vm.store.favorites.collectAsState()
    val previewCount = remember(s, favs, vm.allMedia) { vm.filter(s, favs).size }
    var foldersExpanded by rememberSaveable { mutableStateOf(false) }

    fun upd(t: (AppSettings) -> AppSettings) = vm.store.update(t)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = Modifier.fillMaxSize().pointerInput(Unit) {},
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                    }
                    Text(
                        "تنظیمات",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 16.dp,
                        vertical = 8.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Text(
                                "با تنظیمات فعلی، $previewCount مورد در ریلز نمایش داده می‌شود.",
                                Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }

                    // ---- نوع محتوا
                    item { SectionTitle("نوع محتوا") }
                    item {
                        ChipRow(
                            options = listOf(
                                ContentType.VIDEO_ONLY to "فقط ویدیو",
                                ContentType.VIDEO_AND_IMAGE to "ویدیو و تصویر",
                                ContentType.IMAGE_ONLY to "فقط تصویر",
                            ),
                            selected = s.contentType,
                            onSelect = { v -> upd { it.copy(contentType = v) } },
                        )
                    }

                    // ---- ترتیب
                    item { SectionTitle("ترتیب نمایش") }
                    item {
                        ChipRow(
                            options = listOf(
                                SortMode.RANDOM to "تصادفی",
                                SortMode.NEWEST to "جدیدترین",
                                SortMode.OLDEST to "قدیمی‌ترین",
                                SortMode.NAME to "نام فایل",
                                SortMode.SIZE to "حجم (بزرگ‌تر اول)",
                            ),
                            selected = s.sort,
                            onSelect = { v -> upd { it.copy(sort = v) } },
                        )
                    }
                    if (s.sort == SortMode.RANDOM) {
                        item {
                            OutlinedButton(onClick = { vm.reshuffle() }) { Text("بُر زدن دوباره") }
                        }
                        item {
                            SwitchRow(
                                title = "با هر بار باز شدن برنامه بُر بخورد",
                                subtitle = "خاموش = ترتیب تصادفی بین دفعات ثابت می‌ماند",
                                checked = s.reshuffleOnLaunch,
                                onChange = { v -> upd { it.copy(reshuffleOnLaunch = v) } },
                            )
                        }
                    }

                    // ---- پوشه‌ها
                    item { SectionTitle("پوشه‌ها") }
                    item {
                        ChipRow(
                            options = listOf(
                                false to "فقط پوشه‌های انتخاب‌شده",
                                true to "همه به‌جز انتخاب‌شده‌ها",
                            ),
                            selected = s.excludeFolders,
                            onSelect = { v -> upd { it.copy(excludeFolders = v) } },
                        )
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (s.folders.isEmpty()) "هیچ پوشه‌ای انتخاب نشده؛ همه پوشه‌ها نمایش داده می‌شوند."
                                else "${s.folders.size} پوشه انتخاب شده",
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (s.folders.isNotEmpty()) {
                                TextButton(onClick = { upd { it.copy(folders = emptySet()) } }) {
                                    Text("پاک کردن انتخاب")
                                }
                            }
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = { foldersExpanded = !foldersExpanded },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                if (foldersExpanded) "بستن لیست پوشه‌ها"
                                else "نمایش همه پوشه‌ها (${vm.folders.size})"
                            )
                        }
                    }
                    if (foldersExpanded) {
                        items(vm.folders, key = { it.id }) { f ->
                            val checked = f.id in s.folders
                            val toggle = {
                                upd {
                                    it.copy(
                                        folders = if (f.id in it.folders) {
                                            it.folders - f.id
                                        } else {
                                            it.folders + f.id
                                        }
                                    )
                                }
                            }
                            Row(
                                Modifier.fillMaxWidth().clickable { toggle() },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = checked, onCheckedChange = { toggle() })
                                Column(Modifier.weight(1f)) {
                                    Text(f.name)
                                    Text(
                                        "${f.videos} ویدیو · ${f.images} تصویر",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    // ---- پخش ویدیو
                    item { SectionTitle("پخش ویدیو") }
                    item {
                        SwitchRow(
                            title = "بعد از پایان ویدیو برو به بعدی",
                            subtitle = "خاموش = ویدیو مرتب تکرار می‌شود",
                            checked = s.videoEnd == VideoEnd.NEXT,
                            onChange = { v -> upd { it.copy(videoEnd = if (v) VideoEnd.NEXT else VideoEnd.LOOP) } },
                        )
                    }
                    item {
                        SwitchRow(
                            title = "شروع بدون صدا",
                            checked = s.startMuted,
                            onChange = { v ->
                                upd { it.copy(startMuted = v) }
                                vm.muted = v
                            },
                        )
                    }
                    item { Text("سرعت پخش", style = MaterialTheme.typography.bodyMedium) }
                    item {
                        ChipRow(
                            options = listOf(
                                0.5f to "0.5x",
                                0.75f to "0.75x",
                                1f to "1x",
                                1.25f to "1.25x",
                                1.5f to "1.5x",
                                2f to "2x",
                            ),
                            selected = s.speed,
                            onSelect = { v -> upd { it.copy(speed = v) } },
                        )
                    }
                    item { Text("نحوه نمایش در صفحه", style = MaterialTheme.typography.bodyMedium) }
                    item {
                        ChipRow(
                            options = listOf(
                                false to "کامل (بدون برش)",
                                true to "پر کردن صفحه",
                            ),
                            selected = s.fillScreen,
                            onSelect = { v -> upd { it.copy(fillScreen = v) } },
                        )
                    }
                    item {
                        SliderRow(
                            title = "حداقل مدت ویدیو",
                            valueText = if (s.minVideoSec == 0) "غیرفعال" else "${s.minVideoSec} ثانیه",
                            value = s.minVideoSec.toFloat(),
                            range = 0f..120f,
                            steps = 23,
                            onChange = { v -> upd { it.copy(minVideoSec = (v / 5f).roundToInt() * 5) } },
                        )
                    }

                    // ---- تصاویر
                    item { SectionTitle("تصاویر") }
                    item {
                        SwitchRow(
                            title = "رفتن خودکار به مورد بعدی",
                            subtitle = "بعد از چند ثانیه، تصویر به‌صورت خودکار رد می‌شود",
                            checked = s.autoAdvanceImages,
                            onChange = { v -> upd { it.copy(autoAdvanceImages = v) } },
                        )
                    }
                    if (s.autoAdvanceImages) {
                        item {
                            SliderRow(
                                title = "مدت نمایش هر تصویر",
                                valueText = "${s.imageSeconds} ثانیه",
                                value = s.imageSeconds.toFloat(),
                                range = 2f..30f,
                                steps = 27,
                                onChange = { v -> upd { it.copy(imageSeconds = v.roundToInt()) } },
                            )
                        }
                    }

                    // ---- علاقه‌مندی‌ها
                    item { SectionTitle("علاقه‌مندی‌ها") }
                    item {
                        SwitchRow(
                            title = "فقط علاقه‌مندی‌ها",
                            subtitle = "${favs.size} مورد علامت خورده (دابل‌تپ وسط صفحه = لایک)",
                            checked = s.onlyFavorites,
                            onChange = { v -> upd { it.copy(onlyFavorites = v) } },
                        )
                    }

                    // ---- عمومی
                    item { SectionTitle("عمومی") }
                    item {
                        SwitchRow(
                            title = "نمایش نام فایل و پوشه",
                            checked = s.showInfo,
                            onChange = { v -> upd { it.copy(showInfo = v) } },
                        )
                    }
                    item {
                        SwitchRow(
                            title = "روشن ماندن صفحه",
                            checked = s.keepScreenOn,
                            onChange = { v -> upd { it.copy(keepScreenOn = v) } },
                        )
                    }
                    item {
                        SwitchRow(
                            title = "ادامه از آخرین مورد دیده‌شده",
                            checked = s.resumeLast,
                            onChange = { v -> upd { it.copy(resumeLast = v) } },
                        )
                    }

                    // ---- رسانه‌ها
                    item { SectionTitle("حافظه") }
                    item {
                        Text(
                            "${vm.allMedia.size} فایل پیدا شده",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    item {
                        Button(onClick = { vm.scan() }, enabled = !vm.loading) {
                            Text(if (vm.loading) "در حال اسکن…" else "اسکن دوباره حافظه")
                        }
                    }

                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Column(Modifier.padding(top = 14.dp)) {
        HorizontalDivider()
        Text(
            text,
            Modifier.padding(top = 10.dp),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun <T> ChipRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            FilterChip(
                selected = value == selected,
                onClick = { onSelect(value) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun SliderRow(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(valueText, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range, steps = steps)
    }
}
