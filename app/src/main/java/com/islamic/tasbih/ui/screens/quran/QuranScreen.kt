package com.islamic.tasbih.ui.screens.quran

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.islamic.tasbih.R
import com.islamic.tasbih.domain.model.QuranAyah
import com.islamic.tasbih.domain.model.QuranLaunchTarget
import com.islamic.tasbih.domain.model.QuranScriptMode
import com.islamic.tasbih.domain.model.QuranSurahPageSection
import com.islamic.tasbih.domain.model.QuranViewMode
import com.islamic.tasbih.domain.util.ArabicFormatter
import com.islamic.tasbih.domain.util.HapticFeedbackHelper
import com.islamic.tasbih.domain.util.QuranWirdCalculator
import com.islamic.tasbih.ui.components.QuranAuthorityDialog
import com.islamic.tasbih.ui.components.QuranIndexSheet
import com.islamic.tasbih.ui.components.QuranReaderPalette
import com.islamic.tasbih.ui.components.QuranViewOptionsSheet
import com.islamic.tasbih.ui.components.paletteForQuranTheme
import com.islamic.tasbih.ui.theme.minAccessibleTouchTarget
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuranScreen(
    onOpenSettings: () -> Unit,
    onFullScreenChanged: (Boolean) -> Unit = {},
    requestedLaunchTarget: QuranLaunchTarget? = null,
    deepLinkNonce: Long = 0L,
    onDeepLinkConsumed: () -> Unit = {},
    viewModel: QuranViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val minTouch = minAccessibleTouchTarget()
    val locale = Locale.getDefault()

    val uthmaniFontFamily = remember {
        FontFamily(Font(R.font.kfgqpc_hafs_v18))
    }
    val palette = paletteForQuranTheme(state.themeMode)

    var showIndexSheet by remember { mutableStateOf(false) }
    var showViewOptionsSheet by remember { mutableStateOf(false) }
    var showAuthorityDialog by remember { mutableStateOf(false) }
    var stopMarkPickPage by remember { mutableStateOf<Int?>(null) }
    var isFullScreen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(deepLinkNonce, requestedLaunchTarget) {
        if (deepLinkNonce > 0L && requestedLaunchTarget != null) {
            viewModel.handleLaunchTarget(requestedLaunchTarget)
            onDeepLinkConsumed()
        }
    }

    LaunchedEffect(isFullScreen) {
        onFullScreenChanged(isFullScreen)
    }
    DisposableEffect(Unit) {
        onDispose { onFullScreenChanged(false) }
    }

    val copiedMsg = stringResource(R.string.quran_copied_ayah)
    val stopClearedMsg = stringResource(R.string.quran_stop_mark_cleared_msg)
    val showStopSavedSnackbar: (QuranAyah) -> Unit = { ayah ->
        val msg = context.getString(
            R.string.quran_stop_mark_saved_msg,
            ayah.surahNameAr,
            ArabicFormatter.formatNumber(ayah.ayahNumber, locale),
            ArabicFormatter.formatNumber(ayah.page, locale)
        )
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    Scaffold(
        containerColor = palette.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (!isFullScreen) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = palette.surface,
                        titleContentColor = palette.textPrimary,
                        actionIconContentColor = palette.textPrimary
                    ),
                    title = {
                        Text(
                            text = stringResource(R.string.quran_title),
                            modifier = Modifier.semantics { heading() }
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { showIndexSheet = true },
                            modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Menu,
                                contentDescription = stringResource(R.string.quran_index_cd)
                            )
                        }
                        IconButton(
                            onClick = { showViewOptionsSheet = true },
                            modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = stringResource(R.string.quran_view_options_cd)
                            )
                        }
                        IconButton(
                            onClick = { showAuthorityDialog = true },
                            modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = stringResource(R.string.quran_authority_cd)
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.cd_open_settings)
                            )
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(palette.background),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = palette.accent)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.quran_loading),
                        color = palette.textPrimary
                    )
                }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(palette.background)
        ) {
            // Authority attribution strip + quick Read View controls when not in full screen
            if (!isFullScreen) {
                Surface(
                    color = palette.headerBackground,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { showAuthorityDialog = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.quran_authority_short_banner),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { isFullScreen = true },
                                modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Fullscreen,
                                    contentDescription = stringResource(R.string.quran_option_fullscreen),
                                    tint = palette.accent
                                )
                            }
                        }
                    }
                }

                // Reading Stop Mark (علامة التوقف) + Daily Quran Wird Quick Strip
                QuranStopMarkAndWirdCard(
                    state = state,
                    palette = palette,
                    locale = locale,
                    minTouch = minTouch,
                    onResumeStopMark = {
                        HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                        viewModel.jumpToStopMark()
                    },
                    onSetStopMarkHere = {
                        HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                        if (state.viewMode == QuranViewMode.MUSHAF_PAGE) {
                            stopMarkPickPage = state.currentPage
                        } else {
                            val currentAyah = state.versesForSurah(state.currentSurah)
                                .firstOrNull { it.ayahNumber == state.currentAyah }
                                ?: state.versesForSurah(state.currentSurah).firstOrNull()
                            if (currentAyah != null) {
                                viewModel.setStopMarkAt(currentAyah)
                                showStopSavedSnackbar(currentAyah)
                            }
                        }
                    },
                    onPickStopAyahOnPage = { stopMarkPickPage = state.currentPage },
                    onClearStopMark = {
                        viewModel.clearStopMark()
                        scope.launch { snackbarHostState.showSnackbar(stopClearedMsg) }
                    },
                    onJumpToDailyWird = {
                        HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                        viewModel.jumpToDailyWird()
                    },
                    onCompleteDailyWird = {
                        HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                        val pct = state.dailyWird?.completionPercent ?: 100
                        viewModel.completeDailyWirdToday()
                        val msg = context.getString(
                            R.string.quran_wird_done_msg,
                            ArabicFormatter.formatNumber(pct, locale)
                        )
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )
            }

            if (state.viewMode == QuranViewMode.MUSHAF_PAGE) {
                MushafPagePagerView(
                    state = state,
                    palette = palette,
                    uthmaniFontFamily = uthmaniFontFamily,
                    isFullScreen = isFullScreen,
                    minTouch = minTouch,
                    onPageSettled = { viewModel.onPageSettled(it) },
                    onToggleBookmark = { ayah, bookmarked ->
                        HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                        viewModel.toggleBookmark(ayah, bookmarked)
                    },
                    onPickStopMarkForPage = { page ->
                        HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                        stopMarkPickPage = page
                    },
                    onOpenIndex = { showIndexSheet = true },
                    onOpenViewOptions = { showViewOptionsSheet = true },
                    onExitFullScreen = { isFullScreen = false },
                    modifier = Modifier.weight(1f)
                )
            } else {
                VerseListReaderView(
                    state = state,
                    palette = palette,
                    uthmaniFontFamily = uthmaniFontFamily,
                    isFullScreen = isFullScreen,
                    minTouch = minTouch,
                    onPendingScrollConsumed = { viewModel.consumePendingScroll() },
                    onOpenIndex = { showIndexSheet = true },
                    onOpenViewOptions = { showViewOptionsSheet = true },
                    onExitFullScreen = { isFullScreen = false },
                    onPrevSurah = {
                        val prev = state.surahs.firstOrNull { it.number == state.currentSurah - 1 }
                        if (prev != null) viewModel.openSurah(prev)
                    },
                    onNextSurah = {
                        val next = state.surahs.firstOrNull { it.number == state.currentSurah + 1 }
                        if (next != null) viewModel.openSurah(next)
                    },
                    onToggleBookmark = { ayah, bookmarked ->
                        HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                        viewModel.toggleBookmark(ayah, bookmarked)
                    },
                    onSetStopMark = { ayah ->
                        HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                        viewModel.setStopMarkAt(ayah)
                        showStopSavedSnackbar(ayah)
                    },
                    onCopyAyah = { ayah ->
                        copyAyahToClipboard(context, ayah)
                        scope.launch { snackbarHostState.showSnackbar(copiedMsg) }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    val pageForPicker = stopMarkPickPage
    if (pageForPicker != null) {
        val pageAyahs = remember(state.catalog, pageForPicker) {
            state.catalog?.byPage?.get(pageForPicker).orEmpty()
        }
        StopMarkAyahPickerDialog(
            pageNumber = pageForPicker,
            ayahs = pageAyahs,
            currentStopSurah = if (state.hasStopMark) state.stopSurah else null,
            currentStopAyah = if (state.hasStopMark) state.stopAyah else null,
            locale = locale,
            minTouch = minTouch,
            onSelectAyah = { picked ->
                viewModel.setStopMarkAt(picked)
                stopMarkPickPage = null
                showStopSavedSnackbar(picked)
            },
            onDismiss = { stopMarkPickPage = null }
        )
    }

    if (showIndexSheet) {
        QuranIndexSheet(
            surahs = state.surahs,
            juzs = state.juzs,
            bookmarks = state.bookmarks,
            searchQuery = state.searchQuery,
            matchingSurahs = state.searchMatchingSurahs,
            matchingAyahs = state.searchMatchingAyahs,
            uthmaniFontFamily = uthmaniFontFamily,
            minTouch = minTouch,
            onSearchChange = { viewModel.updateSearchQuery(it) },
            onSelectSurah = { viewModel.openSurah(it) },
            onSelectJuz = { viewModel.openJuz(it) },
            onSelectAyah = { viewModel.openAyah(it) },
            onSelectPage = { viewModel.openPage(it) },
            onSelectBookmark = { bm -> viewModel.openPage(bm.pageNumber) },
            onRemoveBookmark = { viewModel.removeBookmark(it) },
            onDismiss = { showIndexSheet = false }
        )
    }

    if (showViewOptionsSheet) {
        QuranViewOptionsSheet(
            viewMode = state.viewMode,
            themeMode = state.themeMode,
            scriptMode = state.scriptMode,
            fontSizeSp = state.fontSizeSp,
            lineSpacing = state.lineSpacing,
            isFullScreen = isFullScreen,
            minTouch = minTouch,
            onSelectViewMode = { viewModel.setViewMode(it) },
            onSelectTheme = { viewModel.setTheme(it) },
            onSelectScriptMode = { viewModel.setScriptMode(it) },
            onChangeFontSize = { viewModel.setFontSizeSp(it) },
            onSelectLineSpacing = { viewModel.setLineSpacing(it) },
            onToggleFullScreen = { isFullScreen = it },
            onDismiss = { showViewOptionsSheet = false }
        )
    }

    if (showAuthorityDialog) {
        QuranAuthorityDialog(
            authority = state.authority,
            onlineResult = state.onlineVerification,
            minTouch = minTouch,
            onVerifyOnline = { viewModel.verifyOnlineAuthority() },
            onDismiss = { showAuthorityDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MushafPagePagerView(
    state: QuranUiState,
    palette: QuranReaderPalette,
    uthmaniFontFamily: FontFamily,
    isFullScreen: Boolean,
    minTouch: Dp,
    onPageSettled: (Int) -> Unit,
    onToggleBookmark: (QuranAyah, Boolean) -> Unit,
    onPickStopMarkForPage: (Int) -> Unit,
    onOpenIndex: () -> Unit,
    onOpenViewOptions: () -> Unit,
    onExitFullScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalPages = state.authority?.totalPages ?: 604
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = (state.currentPage - 1).coerceIn(0, totalPages - 1),
        pageCount = { totalPages }
    )

    LaunchedEffect(state.currentPage) {
        val targetIndex = (state.currentPage - 1).coerceIn(0, totalPages - 1)
        if (pagerState.currentPage != targetIndex) {
            pagerState.scrollToPage(targetIndex)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage + 1 }
            .distinctUntilChanged()
            .collect { settledPage ->
                onPageSettled(settledPage)
            }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Always lay out the Mushaf page pager RTL like a physical Madinah Mushaf
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                val pageNumber = pageIndex + 1
                val sections = remember(state.catalog, pageNumber) {
                    state.sectionsForPage(pageNumber)
                }
                val firstAyah = sections.firstOrNull()?.ayahs?.firstOrNull()
                val isPageBookmarked = sections.any { sec ->
                    sec.ayahs.any { ayah ->
                        state.bookmarks.any {
                            it.surahNumber == ayah.surahNumber && it.ayahNumber == ayah.ayahNumber
                        }
                    }
                }
                val isStopPage = state.hasStopMark && state.stopPage == pageNumber

                MushafSinglePageContent(
                    pageNumber = pageNumber,
                    totalPages = totalPages,
                    sections = sections,
                    firstAyah = firstAyah,
                    isPageBookmarked = isPageBookmarked,
                    isStopPage = isStopPage,
                    stopSurah = if (isStopPage) state.stopSurah else null,
                    stopAyah = if (isStopPage) state.stopAyah else null,
                    scriptMode = state.scriptMode,
                    fontSizeSp = state.fontSizeSp,
                    lineHeightMultiplier = state.lineSpacing.multiplier,
                    uthmaniFontFamily = uthmaniFontFamily,
                    palette = palette,
                    minTouch = minTouch,
                    onToggleBookmark = { ayah -> onToggleBookmark(ayah, isPageBookmarked) },
                    onPickStopMark = { onPickStopMarkForPage(pageNumber) }
                )
            }
        }

        // Bottom reading controls bar (Previous / Page Info / Next / Exit fullscreen)
        Surface(
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border)
        ) {
            val locale = Locale.getDefault()
            val displayedPage = pagerState.currentPage + 1
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FilledTonalButton(
                    onClick = {
                        if (pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                    },
                    enabled = pagerState.currentPage > 0,
                    modifier = Modifier.defaultMinSize(minHeight = minTouch)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                    Text(stringResource(R.string.quran_prev_page))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${ArabicFormatter.formatNumber(displayedPage, locale)} / ${
                            ArabicFormatter.formatNumber(totalPages, locale)
                        }",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        modifier = Modifier
                            .clickable(role = Role.Button, onClick = onOpenIndex)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                    if (isFullScreen) {
                        IconButton(
                            onClick = onOpenViewOptions,
                            modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = stringResource(R.string.quran_view_options_cd),
                                tint = palette.accent
                            )
                        }
                        IconButton(
                            onClick = onExitFullScreen,
                            modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FullscreenExit,
                                contentDescription = stringResource(R.string.quran_exit_fullscreen),
                                tint = palette.accent
                            )
                        }
                    }
                }

                FilledTonalButton(
                    onClick = {
                        if (pagerState.currentPage < totalPages - 1) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    enabled = pagerState.currentPage < totalPages - 1,
                    modifier = Modifier.defaultMinSize(minHeight = minTouch)
                ) {
                    Text(stringResource(R.string.quran_next_page))
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = null)
                }
            }
        }
    }
}

@Composable
private fun MushafSinglePageContent(
    pageNumber: Int,
    totalPages: Int,
    sections: List<QuranSurahPageSection>,
    firstAyah: QuranAyah?,
    isPageBookmarked: Boolean,
    isStopPage: Boolean,
    stopSurah: Int?,
    stopAyah: Int?,
    scriptMode: QuranScriptMode,
    fontSizeSp: Float,
    lineHeightMultiplier: Float,
    uthmaniFontFamily: FontFamily,
    palette: QuranReaderPalette,
    minTouch: Dp,
    onToggleBookmark: (QuranAyah) -> Unit,
    onPickStopMark: () -> Unit
) {
    val arLocale = Locale("ar")
    val appLocale = Locale.getDefault()
    val juzStr = firstAyah?.let { ArabicFormatter.formatNumber(it.juz, appLocale) } ?: ""
    val pageStr = ArabicFormatter.formatNumber(pageNumber, appLocale)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Mushaf page metadata strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = firstAyah?.surahNameAr.orEmpty(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.accent
            )
            Text(
                text = stringResource(R.string.quran_juz_title, juzStr),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.textSecondary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isStopPage) palette.accent else palette.headerBackground,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = minTouch)
                        .clickable(role = Role.Button, onClick = onPickStopMark)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isStopPage) Icons.Outlined.PushPin else Icons.Outlined.BookmarkAdd,
                            contentDescription = null,
                            tint = if (isStopPage) palette.surface else palette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isStopPage && stopAyah != null) {
                                "${stringResource(R.string.quran_stop_mark_badge)} • ${ArabicFormatter.formatNumber(stopAyah, appLocale)}"
                            } else {
                                stringResource(R.string.quran_stop_mark_title)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isStopPage) palette.surface else palette.accent
                        )
                    }
                }
                if (firstAyah != null) {
                    IconButton(
                        onClick = { onToggleBookmark(firstAyah) },
                        modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                    ) {
                        Icon(
                            imageVector = if (isPageBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = stringResource(R.string.quran_bookmark_toggle_cd),
                            tint = palette.accent
                        )
                    }
                }
            }
        }

        // Framed Mushaf Page Canvas
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = palette.surface,
            border = BorderStroke(1.5.dp, palette.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                sections.forEach { section ->
                    if (section.showSurahHeader) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = palette.headerBackground,
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Text(
                                text = "سُورَةُ ${section.surahNameAr}",
                                fontFamily = if (scriptMode == QuranScriptMode.UTHMANI) uthmaniFontFamily else FontFamily.Default,
                                fontSize = (fontSizeSp * 0.9f).coerceAtLeast(18f).sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.accent,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp, horizontal = 12.dp)
                                    .semantics { heading() }
                            )
                        }
                    }

                    if (section.showBismillah) {
                        Text(
                            text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                            fontFamily = if (scriptMode == QuranScriptMode.UTHMANI) uthmaniFontFamily else FontFamily.Default,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.7f).sp,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val bodyText = remember(section.ayahs, scriptMode) {
                        when (scriptMode) {
                            QuranScriptMode.UTHMANI -> section.ayahs.joinToString(separator = "  ") {
                                it.uthmaniText
                            }
                            QuranScriptMode.IMLAEI -> section.ayahs.joinToString(separator = " ") {
                                "${it.imlaeiText}\u00A0﴿${ArabicFormatter.formatNumber(it.ayahNumber, arLocale)}﴾"
                            }
                        }
                    }

                    val fontFamily = if (scriptMode == QuranScriptMode.UTHMANI) {
                        uthmaniFontFamily
                    } else {
                        FontFamily.Default
                    }

                    val pageSectionCd = stringResource(
                        R.string.quran_page_section_cd,
                        section.surahNameAr,
                        ArabicFormatter.formatNumber(section.ayahs.first().ayahNumber, appLocale),
                        ArabicFormatter.formatNumber(section.ayahs.last().ayahNumber, appLocale),
                        pageStr
                    )

                    Text(
                        text = bodyText,
                        fontFamily = fontFamily,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * lineHeightMultiplier).sp,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Justify,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                contentDescription = "$pageSectionCd. $bodyText"
                            }
                    )
                }
            }
        }

        Text(
            text = stringResource(
                R.string.quran_page_footer,
                pageStr,
                ArabicFormatter.formatNumber(totalPages, appLocale)
            ),
            style = MaterialTheme.typography.labelLarge,
            color = palette.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun VerseListReaderView(
    state: QuranUiState,
    palette: QuranReaderPalette,
    uthmaniFontFamily: FontFamily,
    isFullScreen: Boolean,
    minTouch: Dp,
    onPendingScrollConsumed: () -> Unit,
    onOpenIndex: () -> Unit,
    onOpenViewOptions: () -> Unit,
    onExitFullScreen: () -> Unit,
    onPrevSurah: () -> Unit,
    onNextSurah: () -> Unit,
    onToggleBookmark: (QuranAyah, Boolean) -> Unit,
    onSetStopMark: (QuranAyah) -> Unit,
    onCopyAyah: (QuranAyah) -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = Locale.getDefault()
    val arLocale = Locale("ar")
    val surahMeta = state.currentSurahMeta
    val verses = remember(state.catalog, state.currentSurah) {
        state.versesForSurah(state.currentSurah)
    }
    val hasBismillahHeader = surahMeta != null && surahMeta.number != 1 && surahMeta.number != 9
    val listState = rememberLazyListState()
    val fontFamily = if (state.scriptMode == QuranScriptMode.UTHMANI) {
        uthmaniFontFamily
    } else {
        FontFamily.Default
    }

    LaunchedEffect(state.pendingScrollToAyahId, verses) {
        val targetId = state.pendingScrollToAyahId ?: return@LaunchedEffect
        val idx = verses.indexOfFirst { it.id == targetId }
        if (idx >= 0) {
            val itemIndex = if (hasBismillahHeader) idx + 1 else idx
            listState.animateScrollToItem(itemIndex)
            onPendingScrollConsumed()
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Surah header selector bar
        Surface(
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = onPrevSurah,
                    enabled = state.currentSurah > 1,
                    modifier = Modifier.defaultMinSize(minHeight = minTouch)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                    Text(stringResource(R.string.quran_prev_surah))
                }

                FilledTonalButton(
                    onClick = onOpenIndex,
                    modifier = Modifier.defaultMinSize(minHeight = minTouch)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(surahMeta?.nameAr ?: "")
                }

                OutlinedButton(
                    onClick = onNextSurah,
                    enabled = state.currentSurah < 114,
                    modifier = Modifier.defaultMinSize(minHeight = minTouch)
                ) {
                    Text(stringResource(R.string.quran_next_surah))
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = null)
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (hasBismillahHeader) {
                item(key = "bismillah_surah") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = palette.headerBackground,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                fontFamily = fontFamily,
                                fontSize = state.fontSizeSp.sp,
                                lineHeight = (state.fontSizeSp * 1.7f).sp,
                                color = palette.accent,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            )
                        }
                    }
                }
            }

            items(verses, key = { it.id }) { ayah ->
                val isBookmarked = state.bookmarks.any {
                    it.surahNumber == ayah.surahNumber && it.ayahNumber == ayah.ayahNumber
                }
                val isStopMarked = state.hasStopMark &&
                    state.stopSurah == ayah.surahNumber &&
                    state.stopAyah == ayah.ayahNumber
                val displayText = when (state.scriptMode) {
                    QuranScriptMode.UTHMANI -> ayah.uthmaniText
                    QuranScriptMode.IMLAEI -> "${ayah.imlaeiText}\u00A0﴿${
                        ArabicFormatter.formatNumber(ayah.ayahNumber, arLocale)
                    }﴾"
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surface,
                    border = BorderStroke(
                        if (isStopMarked) 2.dp else 1.dp,
                        if (isStopMarked) palette.accent else palette.border
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (isStopMarked) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = palette.accent.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "📌 ${stringResource(R.string.quran_stop_mark_badge)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                                Text(
                                    text = "${ayah.surahNameAr} • ${
                                        stringResource(
                                            R.string.quran_ayah_number,
                                            ArabicFormatter.formatNumber(ayah.ayahNumber, locale)
                                        )
                                    } • ${
                                        stringResource(
                                            R.string.quran_page_short,
                                            ArabicFormatter.formatNumber(ayah.page, locale)
                                        )
                                    }",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { onSetStopMark(ayah) },
                                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                                ) {
                                    Icon(
                                        imageVector = if (isStopMarked) Icons.Outlined.PushPin else Icons.Outlined.BookmarkAdd,
                                        contentDescription = stringResource(R.string.quran_stop_mark_title),
                                        tint = palette.accent
                                    )
                                }
                                IconButton(
                                    onClick = { onCopyAyah(ayah) },
                                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = stringResource(R.string.quran_copy_ayah_cd),
                                        tint = palette.textSecondary
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleBookmark(ayah, isBookmarked) },
                                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                                ) {
                                    Icon(
                                        imageVector = if (isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = stringResource(R.string.quran_bookmark_toggle_cd),
                                        tint = palette.accent
                                    )
                                }
                            }
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = displayText,
                                fontFamily = fontFamily,
                                fontSize = state.fontSizeSp.sp,
                                lineHeight = (state.fontSizeSp * state.lineSpacing.multiplier).sp,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        if (isFullScreen) {
            Surface(
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onOpenViewOptions,
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.quran_view_options_title))
                    }
                    FilledTonalButton(
                        onClick = onExitFullScreen,
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    ) {
                        Icon(Icons.Outlined.FullscreenExit, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.quran_exit_fullscreen))
                    }
                }
            }
        }
    }
}

private fun copyAyahToClipboard(context: Context, ayah: QuranAyah) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    val text = "${ayah.uthmaniText} [${ayah.surahNameAr}: ${ayah.ayahNumber}]"
    clipboard.setPrimaryClip(ClipData.newPlainText(ayah.surahNameAr, text))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuranStopMarkAndWirdCard(
    state: QuranUiState,
    palette: QuranReaderPalette,
    locale: Locale,
    minTouch: Dp,
    onResumeStopMark: () -> Unit,
    onSetStopMarkHere: () -> Unit,
    onPickStopAyahOnPage: () -> Unit,
    onClearStopMark: () -> Unit,
    onJumpToDailyWird: () -> Unit,
    onCompleteDailyWird: () -> Unit
) {
    val isArabic = ArabicFormatter.isArabicLocale(locale)
    val isCurrentlyAtStopMark = state.hasStopMark && (
        (state.viewMode == QuranViewMode.MUSHAF_PAGE && state.currentPage == state.stopPage) ||
            (state.viewMode == QuranViewMode.VERSE_LIST && state.currentSurah == state.stopSurah)
        )

    Surface(
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 1. Reading Stop Mark Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (state.hasStopMark) Icons.Outlined.PushPin else Icons.Outlined.BookmarkAdd,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.hasStopMark) {
                            stringResource(
                                R.string.quran_stop_mark_banner_set,
                                state.stopSurahNameAr,
                                ArabicFormatter.formatNumber(state.stopAyah, locale),
                                ArabicFormatter.formatNumber(state.stopPage, locale)
                            )
                        } else {
                            stringResource(R.string.quran_stop_mark_banner_empty)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (state.hasStopMark) FontWeight.SemiBold else FontWeight.Normal,
                        color = palette.textPrimary
                    )
                }

                if (state.hasStopMark) {
                    IconButton(
                        onClick = onClearStopMark,
                        modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.quran_stop_mark_clear_cd),
                            tint = palette.textSecondary
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (state.hasStopMark && !isCurrentlyAtStopMark) {
                    FilledTonalButton(
                        onClick = onResumeStopMark,
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    ) {
                        Text(stringResource(R.string.quran_stop_mark_resume))
                    }
                }
                OutlinedButton(
                    onClick = if (state.viewMode == QuranViewMode.MUSHAF_PAGE) {
                        onPickStopAyahOnPage
                    } else {
                        onSetStopMarkHere
                    },
                    modifier = Modifier.defaultMinSize(minHeight = minTouch)
                ) {
                    Text(
                        stringResource(
                            if (state.hasStopMark) {
                                if (state.viewMode == QuranViewMode.MUSHAF_PAGE) {
                                    R.string.quran_stop_mark_pick_ayah
                                } else {
                                    R.string.quran_stop_mark_move_here
                                }
                            } else {
                                R.string.quran_stop_mark_set_here
                            }
                        )
                    )
                }

                val slice = state.dailyWird
                if (state.wirdEnabled && slice != null) {
                    OutlinedButton(
                        onClick = onJumpToDailyWird,
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoStories,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            if (state.isTodayWirdCompleted) {
                                stringResource(
                                    R.string.quran_wird_bar_done,
                                    ArabicFormatter.formatNumber(slice.completionPercent, locale)
                                )
                            } else {
                                stringResource(
                                    R.string.quran_wird_bar_title,
                                    QuranWirdCalculator.formatWirdRangeSummary(slice, locale, isArabic)
                                )
                            }
                        )
                    }
                    if (!state.isTodayWirdCompleted) {
                        FilledTonalButton(
                            onClick = onCompleteDailyWird,
                            modifier = Modifier.defaultMinSize(minHeight = minTouch)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.quran_wird_mark_done_btn))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StopMarkAyahPickerDialog(
    pageNumber: Int,
    ayahs: List<QuranAyah>,
    currentStopSurah: Int?,
    currentStopAyah: Int?,
    locale: Locale,
    minTouch: Dp,
    onSelectAyah: (QuranAyah) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    R.string.quran_stop_mark_pick_title,
                    ArabicFormatter.formatNumber(pageNumber, locale)
                ),
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier.height(320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ayahs, key = { it.id }) { ayah ->
                    val isCurrent = currentStopSurah == ayah.surahNumber &&
                        currentStopAyah == ayah.ayahNumber
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = minTouch)
                            .clickable(role = Role.Button) { onSelectAyah(ayah) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(
                                        R.string.quran_stop_mark_ayah_choice,
                                        ayah.surahNameAr,
                                        ArabicFormatter.formatNumber(ayah.ayahNumber, locale)
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = ayah.imlaeiText.take(65),
                                    maxLines = 1,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isCurrent) {
                                Icon(
                                    imageVector = Icons.Outlined.PushPin,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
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
