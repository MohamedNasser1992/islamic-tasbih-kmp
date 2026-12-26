package com.islamic.tasbih.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islamic.tasbih.R
import com.islamic.tasbih.data.local.entity.QuranBookmarkEntity
import com.islamic.tasbih.domain.model.QuranAuthorityMetadata
import com.islamic.tasbih.domain.model.QuranAyah
import com.islamic.tasbih.domain.model.QuranJuzMeta
import com.islamic.tasbih.domain.model.QuranLineSpacing
import com.islamic.tasbih.domain.model.QuranOnlineVerificationResult
import com.islamic.tasbih.domain.model.QuranScriptMode
import com.islamic.tasbih.domain.model.QuranSurahMeta
import com.islamic.tasbih.domain.model.QuranThemeMode
import com.islamic.tasbih.domain.model.QuranViewMode
import com.islamic.tasbih.domain.util.ArabicFormatter
import java.util.Locale
import kotlin.math.roundToInt

data class QuranReaderPalette(
    val background: Color,
    val surface: Color,
    val headerBackground: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val border: Color
)

fun paletteForQuranTheme(mode: QuranThemeMode): QuranReaderPalette = when (mode) {
    QuranThemeMode.CLASSIC_MUSHAF -> QuranReaderPalette(
        background = Color(0xFFFBF4E4),
        surface = Color(0xFFFFFBF2),
        headerBackground = Color(0xFFF1E4C8),
        textPrimary = Color(0xFF1A1610),
        textSecondary = Color(0xFF5A4930),
        accent = Color(0xFF0D5C43),
        border = Color(0xFFD5BE92)
    )
    QuranThemeMode.LIGHT -> QuranReaderPalette(
        background = Color(0xFFFFFFFF),
        surface = Color(0xFFF7FAF8),
        headerBackground = Color(0xFFE7F2EC),
        textPrimary = Color(0xFF111613),
        textSecondary = Color(0xFF3E4A44),
        accent = Color(0xFF0D5C43),
        border = Color(0xFFC5D4CC)
    )
    QuranThemeMode.SEPIA -> QuranReaderPalette(
        background = Color(0xFFEFE1C4),
        surface = Color(0xFFF5E9D0),
        headerBackground = Color(0xFFE3CEA6),
        textPrimary = Color(0xFF261B10),
        textSecondary = Color(0xFF59432C),
        accent = Color(0xFF7D570D),
        border = Color(0xFFC7AD7F)
    )
    QuranThemeMode.NIGHT -> QuranReaderPalette(
        background = Color(0xFF101613),
        surface = Color(0xFF17201C),
        headerBackground = Color(0xFF1E2B25),
        textPrimary = Color(0xFFE9EFEA),
        textSecondary = Color(0xFFB5C4BC),
        accent = Color(0xFF6AD8B0),
        border = Color(0xFF31443C)
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuranViewOptionsSheet(
    viewMode: QuranViewMode,
    themeMode: QuranThemeMode,
    scriptMode: QuranScriptMode,
    fontSizeSp: Float,
    lineSpacing: QuranLineSpacing,
    isFullScreen: Boolean,
    minTouch: Dp,
    onSelectViewMode: (QuranViewMode) -> Unit,
    onSelectTheme: (QuranThemeMode) -> Unit,
    onSelectScriptMode: (QuranScriptMode) -> Unit,
    onChangeFontSize: (Float) -> Unit,
    onSelectLineSpacing: (QuranLineSpacing) -> Unit,
    onToggleFullScreen: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val locale = Locale.getDefault()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.quran_view_options_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close))
                }
            }

            // 1. Reading Mode: Mushaf Page (604 pages) vs Verse-by-Verse List
            Text(
                text = stringResource(R.string.quran_option_layout_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuranViewMode.entries.forEach { mode ->
                    FilterChip(
                        selected = viewMode == mode,
                        onClick = { onSelectViewMode(mode) },
                        label = { Text(stringResource(mode.labelRes)) },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    )
                }
            }

            // 2. Reading Theme (Classic Mushaf / Day Light / Sepia / Night)
            Text(
                text = stringResource(R.string.quran_option_theme_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuranThemeMode.entries.forEach { theme ->
                    FilterChip(
                        selected = themeMode == theme,
                        onClick = { onSelectTheme(theme) },
                        label = { Text(stringResource(theme.labelRes)) },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    )
                }
            }

            // 3. Script Style (Uthmani KFGQPC v18 vs Simplified Imla'i)
            Text(
                text = stringResource(R.string.quran_option_script_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuranScriptMode.entries.forEach { script ->
                    FilterChip(
                        selected = scriptMode == script,
                        onClick = { onSelectScriptMode(script) },
                        label = { Text(stringResource(script.labelRes)) },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    )
                }
            }

            // 4. Font Size Slider + Minus/Plus controls
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.quran_option_font_size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${ArabicFormatter.formatNumber(fontSizeSp.roundToInt(), locale)} sp",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onChangeFontSize((fontSizeSp - 2f).coerceAtLeast(18f)) },
                        modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                    ) {
                        Text("أ-", fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = fontSizeSp,
                        onValueChange = onChangeFontSize,
                        valueRange = 18f..38f,
                        steps = 9,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { onChangeFontSize((fontSizeSp + 2f).coerceAtMost(38f)) },
                        modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                    ) {
                        Text("أ+", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 5. Line Spacing
            Text(
                text = stringResource(R.string.quran_option_spacing_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuranLineSpacing.entries.forEach { spacing ->
                    FilterChip(
                        selected = lineSpacing == spacing,
                        onClick = { onSelectLineSpacing(spacing) },
                        label = { Text(stringResource(spacing.labelRes)) },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    )
                }
            }

            // 6. Focused Fullscreen Read Mode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = minTouch),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.quran_option_fullscreen),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.quran_option_fullscreen_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = isFullScreen,
                    onCheckedChange = onToggleFullScreen
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuranIndexSheet(
    surahs: List<QuranSurahMeta>,
    juzs: List<QuranJuzMeta>,
    bookmarks: List<QuranBookmarkEntity>,
    searchQuery: String,
    matchingSurahs: List<QuranSurahMeta>,
    matchingAyahs: List<QuranAyah>,
    uthmaniFontFamily: FontFamily,
    minTouch: Dp,
    onSearchChange: (String) -> Unit,
    onSelectSurah: (QuranSurahMeta) -> Unit,
    onSelectJuz: (QuranJuzMeta) -> Unit,
    onSelectAyah: (QuranAyah) -> Unit,
    onSelectPage: (Int) -> Unit,
    onSelectBookmark: (QuranBookmarkEntity) -> Unit,
    onRemoveBookmark: (QuranBookmarkEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val locale = Locale.getDefault()
    var activeTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Surahs, 1 = Juz, 2 = Bookmarks

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 380.dp, max = 640.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.quran_index_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close))
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.quran_search_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Quick Page jump if query is a valid Madinah Mushaf page 1..604
            val numericPage = searchQuery.trim().let { ArabicFormatter.parseFlexibleInt(it) }
            if (numericPage != null && numericPage in 1..604) {
                FilledTonalButton(
                    onClick = {
                        onSelectPage(numericPage)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = minTouch)
                ) {
                    Text(
                        stringResource(
                            R.string.quran_jump_to_page,
                            ArabicFormatter.formatNumber(numericPage, locale)
                        )
                    )
                }
            }

            if (searchQuery.isBlank()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        label = { Text(stringResource(R.string.quran_tab_surahs)) },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    )
                    FilterChip(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        label = { Text(stringResource(R.string.quran_tab_juzs)) },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    )
                    FilterChip(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        label = {
                            Text(
                                "${stringResource(R.string.quran_tab_bookmarks)} (${
                                    ArabicFormatter.formatNumber(bookmarks.size, locale)
                                })"
                            )
                        },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (searchQuery.isNotBlank()) {
                    if (matchingSurahs.isNotEmpty()) {
                        item(key = "sr_surah_hdr") {
                            Text(
                                text = stringResource(R.string.quran_tab_surahs),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(matchingSurahs, key = { "surah_${it.number}" }) { surah ->
                            SurahIndexRow(surah = surah, minTouch = minTouch) {
                                onSelectSurah(surah)
                                onDismiss()
                            }
                        }
                    }

                    if (matchingAyahs.isNotEmpty()) {
                        item(key = "sr_ayah_hdr") {
                            Text(
                                text = stringResource(R.string.quran_search_verses_header),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(matchingAyahs, key = { "ayah_${it.id}" }) { ayah ->
                            AyahSearchResultRow(
                                ayah = ayah,
                                uthmaniFontFamily = uthmaniFontFamily,
                                minTouch = minTouch
                            ) {
                                onSelectAyah(ayah)
                                onDismiss()
                            }
                        }
                    }
                } else {
                    when (activeTab) {
                        0 -> items(surahs, key = { "s_${it.number}" }) { surah ->
                            SurahIndexRow(surah = surah, minTouch = minTouch) {
                                onSelectSurah(surah)
                                onDismiss()
                            }
                        }
                        1 -> items(juzs, key = { "j_${it.number}" }) { juz ->
                            JuzIndexRow(juz = juz, minTouch = minTouch) {
                                onSelectJuz(juz)
                                onDismiss()
                            }
                        }
                        2 -> {
                            if (bookmarks.isEmpty()) {
                                item(key = "empty_bm") {
                                    Text(
                                        text = stringResource(R.string.quran_bookmarks_empty),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 24.dp)
                                    )
                                }
                            } else {
                                items(bookmarks, key = { "bm_${it.surahNumber}_${it.ayahNumber}" }) { bm ->
                                    BookmarkIndexRow(
                                        bookmark = bm,
                                        minTouch = minTouch,
                                        onClick = {
                                            onSelectBookmark(bm)
                                            onDismiss()
                                        },
                                        onDelete = { onRemoveBookmark(bm) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurahIndexRow(
    surah: QuranSurahMeta,
    minTouch: Dp,
    onClick: () -> Unit
) {
    val locale = Locale.getDefault()
    val isArabic = ArabicFormatter.isArabicLocale(locale)
    val numStr = ArabicFormatter.formatNumber(surah.number, locale)
    val ayahsStr = ArabicFormatter.formatNumber(surah.ayahCount, locale)
    val pageStr = ArabicFormatter.formatNumber(surah.startPage, locale)
    val revLabel = stringResource(
        if (surah.isMeccan) R.string.quran_meccan else R.string.quran_medinan
    )
    val title = if (isArabic) surah.nameAr else "${surah.nameEn} (${surah.nameAr})"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minTouch)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = numStr,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$revLabel • ${stringResource(R.string.quran_ayah_count, ayahsStr)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = stringResource(R.string.quran_page_short, pageStr),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun JuzIndexRow(
    juz: QuranJuzMeta,
    minTouch: Dp,
    onClick: () -> Unit
) {
    val locale = Locale.getDefault()
    val juzStr = ArabicFormatter.formatNumber(juz.number, locale)
    val pageStr = ArabicFormatter.formatNumber(juz.startPage, locale)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minTouch)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.quran_juz_title, juzStr),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${juz.startSurahNameAr} — ${
                        stringResource(
                            R.string.quran_ayah_number,
                            ArabicFormatter.formatNumber(juz.startAyahNumber, locale)
                        )
                    }",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = stringResource(R.string.quran_page_short, pageStr),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun AyahSearchResultRow(
    ayah: QuranAyah,
    uthmaniFontFamily: FontFamily,
    minTouch: Dp,
    onClick: () -> Unit
) {
    val locale = Locale.getDefault()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minTouch)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "${ayah.surahNameAr} (${
                    ArabicFormatter.formatNumber(ayah.surahNumber, locale)
                }:${ArabicFormatter.formatNumber(ayah.ayahNumber, locale)}) • ${
                    stringResource(R.string.quran_page_short, ArabicFormatter.formatNumber(ayah.page, locale))
                }",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = ayah.uthmaniText,
                    fontFamily = uthmaniFontFamily,
                    fontSize = 18.sp,
                    lineHeight = 32.sp,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun BookmarkIndexRow(
    bookmark: QuranBookmarkEntity,
    minTouch: Dp,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val locale = Locale.getDefault()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minTouch),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Outlined.BookmarkAdded,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "${bookmark.surahNameAr} — ${
                            stringResource(
                                R.string.quran_ayah_number,
                                ArabicFormatter.formatNumber(bookmark.ayahNumber, locale)
                            )
                        }",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(
                            R.string.quran_page_short,
                            ArabicFormatter.formatNumber(bookmark.pageNumber, locale)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.delete)
                )
            }
        }
    }
}

@Composable
fun QuranAuthorityDialog(
    authority: QuranAuthorityMetadata?,
    onlineResult: QuranOnlineVerificationResult,
    minTouch: Dp,
    onVerifyOnline: () -> Unit,
    onDismiss: () -> Unit
) {
    val locale = Locale.getDefault()
    val isArabic = ArabicFormatter.isArabicLocale(locale)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.quran_authority_dialog_title),
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (authority != null) {
                    Text(
                        text = if (isArabic) authority.authorityNameAr else authority.authorityNameEn,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isArabic) authority.editionLabelAr else authority.editionLabelEn,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = stringResource(
                            R.string.quran_authority_stats,
                            ArabicFormatter.formatNumber(authority.totalSurahs, locale),
                            ArabicFormatter.formatNumber(authority.totalPages, locale),
                            ArabicFormatter.formatNumber(authority.totalAyahs, locale)
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        color = if (authority.isIntegrityVerified) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (authority.isIntegrityVerified) {
                                stringResource(
                                    R.string.quran_authority_sha_verified,
                                    authority.actualSha256.take(16)
                                )
                            } else {
                                stringResource(R.string.quran_authority_sha_mismatch)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.quran_authority_source_url, authority.authorityUrl),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider()

                when (onlineResult) {
                    QuranOnlineVerificationResult.Idle -> Unit
                    QuranOnlineVerificationResult.Checking -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.quran_authority_online_checking),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    is QuranOnlineVerificationResult.Verified -> {
                        Text(
                            text = stringResource(
                                R.string.quran_authority_online_ok,
                                ArabicFormatter.formatNumber(onlineResult.chapterCount, locale)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    is QuranOnlineVerificationResult.Failed -> {
                        Text(
                            text = stringResource(R.string.quran_authority_online_fail),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                Button(
                    onClick = onVerifyOnline,
                    enabled = onlineResult !is QuranOnlineVerificationResult.Checking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = minTouch)
                ) {
                    Text(stringResource(R.string.quran_authority_verify_button))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
            ) {
                Text(stringResource(R.string.close))
            }
        }
    )
}
