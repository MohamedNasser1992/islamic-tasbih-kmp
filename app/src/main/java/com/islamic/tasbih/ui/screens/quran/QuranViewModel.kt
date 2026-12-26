package com.islamic.tasbih.ui.screens.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamic.tasbih.data.local.entity.QuranBookmarkEntity
import com.islamic.tasbih.data.repository.QuranRepository
import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.domain.model.DailyQuranWirdSlice
import com.islamic.tasbih.domain.model.QuranAuthorityMetadata
import com.islamic.tasbih.domain.model.QuranAyah
import com.islamic.tasbih.domain.model.QuranJuzMeta
import com.islamic.tasbih.domain.model.QuranLaunchTarget
import com.islamic.tasbih.domain.model.QuranLineSpacing
import com.islamic.tasbih.domain.model.QuranOnlineVerificationResult
import com.islamic.tasbih.domain.model.QuranScriptMode
import com.islamic.tasbih.domain.model.QuranSurahMeta
import com.islamic.tasbih.domain.model.QuranSurahPageSection
import com.islamic.tasbih.domain.model.QuranThemeMode
import com.islamic.tasbih.domain.model.QuranViewMode
import com.islamic.tasbih.domain.util.ParsedQuranCatalog
import com.islamic.tasbih.domain.util.QuranDataParser
import com.islamic.tasbih.domain.util.QuranWirdCalculator
import com.islamic.tasbih.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class QuranUiState(
    val isLoading: Boolean = true,
    val catalog: ParsedQuranCatalog? = null,
    val authority: QuranAuthorityMetadata? = null,
    val onlineVerification: QuranOnlineVerificationResult = QuranOnlineVerificationResult.Idle,
    val surahs: List<QuranSurahMeta> = emptyList(),
    val juzs: List<QuranJuzMeta> = emptyList(),
    val bookmarks: List<QuranBookmarkEntity> = emptyList(),
    val viewMode: QuranViewMode = QuranViewMode.MUSHAF_PAGE,
    val themeMode: QuranThemeMode = QuranThemeMode.CLASSIC_MUSHAF,
    val scriptMode: QuranScriptMode = QuranScriptMode.UTHMANI,
    val fontSizeSp: Float = 24f,
    val lineSpacing: QuranLineSpacing = QuranLineSpacing.COMFORTABLE,
    val currentPage: Int = 1,
    val currentSurah: Int = 1,
    val currentAyah: Int = 1,
    val hasStopMark: Boolean = false,
    val stopPage: Int = 1,
    val stopSurah: Int = 1,
    val stopAyah: Int = 1,
    val stopSurahNameAr: String = "",
    val wirdEnabled: Boolean = true,
    val dailyWird: DailyQuranWirdSlice? = null,
    val isTodayWirdCompleted: Boolean = false,
    val pendingScrollToAyahId: Int? = null,
    val searchQuery: String = "",
    val searchMatchingSurahs: List<QuranSurahMeta> = emptyList(),
    val searchMatchingAyahs: List<QuranAyah> = emptyList(),
    val accessibilityMode: Boolean = false,
    val hapticEnabled: Boolean = true
) {
    val currentSurahMeta: QuranSurahMeta?
        get() = surahs.firstOrNull { it.number == currentSurah }

    fun sectionsForPage(page: Int): List<QuranSurahPageSection> {
        val list = catalog?.byPage?.get(page).orEmpty()
        return QuranDataParser.buildPageSections(list)
    }

    fun versesForSurah(surahNumber: Int): List<QuranAyah> =
        catalog?.bySurah?.get(surahNumber).orEmpty()
}

@HiltViewModel
class QuranViewModel @Inject constructor(
    private val quranRepository: QuranRepository,
    private val settingsRepository: SettingsRepository,
    private val widgetUpdater: WidgetUpdater
) : ViewModel() {

    private val catalogFlow = MutableStateFlow<ParsedQuranCatalog?>(null)
    private val searchQueryFlow = MutableStateFlow("")
    private val matchingSurahsFlow = MutableStateFlow<List<QuranSurahMeta>>(emptyList())
    private val matchingAyahsFlow = MutableStateFlow<List<QuranAyah>>(emptyList())
    private val onlineVerifyFlow = MutableStateFlow<QuranOnlineVerificationResult>(
        QuranOnlineVerificationResult.Idle
    )
    private val pendingScrollToAyahIdFlow = MutableStateFlow<Int?>(null)

    val uiState: StateFlow<QuranUiState> = combine(
        catalogFlow,
        quranRepository.observeBookmarks(),
        settingsRepository.settingsFlow,
        combine(
            searchQueryFlow,
            matchingSurahsFlow,
            matchingAyahsFlow,
            onlineVerifyFlow,
            pendingScrollToAyahIdFlow
        ) { query, mSurahs, mAyahs, verify, pendingScroll ->
            SearchAndVerify(query, mSurahs, mAyahs, verify, pendingScroll)
        }
    ) { catalog, bookmarks, settings, sv ->
        val stopSurahName = settings.quranStopSurahNameAr.ifBlank {
            catalog?.surahs?.firstOrNull { it.number == settings.quranStopSurah }?.nameAr.orEmpty()
        }
        val dailySlice = catalog?.let {
            QuranWirdCalculator.buildDailyWirdSlice(
                catalog = it,
                cursorAyahId = settings.quranWirdCursorAyahId,
                ayahCount = settings.quranWirdAyahCount
            )
        }
        val todayIso = LocalDate.now().toString()
        QuranUiState(
            isLoading = catalog == null,
            catalog = catalog,
            authority = catalog?.authority,
            onlineVerification = sv.verification,
            surahs = catalog?.surahs.orEmpty(),
            juzs = catalog?.juzs.orEmpty(),
            bookmarks = bookmarks,
            viewMode = settings.quranViewMode,
            themeMode = settings.quranTheme,
            scriptMode = settings.quranScriptMode,
            fontSizeSp = settings.quranFontSizeSp,
            lineSpacing = settings.quranLineSpacing,
            currentPage = settings.quranLastPage.coerceIn(1, (catalog?.authority?.totalPages ?: 604)),
            currentSurah = settings.quranLastSurah.coerceIn(1, 114),
            currentAyah = settings.quranLastAyah,
            hasStopMark = settings.hasQuranStopMark,
            stopPage = settings.quranStopPage,
            stopSurah = settings.quranStopSurah,
            stopAyah = settings.quranStopAyah,
            stopSurahNameAr = stopSurahName,
            wirdEnabled = settings.quranWirdEnabled,
            dailyWird = dailySlice,
            isTodayWirdCompleted = settings.quranWirdLastCompletedDateIso == todayIso,
            pendingScrollToAyahId = sv.pendingScrollToAyahId,
            searchQuery = sv.query,
            searchMatchingSurahs = if (sv.query.isBlank()) catalog?.surahs.orEmpty() else sv.surahs,
            searchMatchingAyahs = sv.ayahs,
            accessibilityMode = settings.accessibilityMode,
            hapticEnabled = settings.hapticEnabled
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QuranUiState()
    )

    private data class SearchAndVerify(
        val query: String,
        val surahs: List<QuranSurahMeta>,
        val ayahs: List<QuranAyah>,
        val verification: QuranOnlineVerificationResult,
        val pendingScrollToAyahId: Int?
    )

    init {
        viewModelScope.launch {
            val loaded = quranRepository.getCatalog()
            catalogFlow.value = loaded
            matchingSurahsFlow.value = loaded.surahs
        }
    }

    fun onPageSettled(page: Int) {
        val catalog = catalogFlow.value ?: return
        val clamped = page.coerceIn(1, catalog.authority.totalPages)
        val firstAyah = catalog.byPage[clamped]?.firstOrNull() ?: return
        viewModelScope.launch {
            settingsRepository.setQuranLastPosition(
                page = clamped,
                surah = firstAyah.surahNumber,
                ayah = firstAyah.ayahNumber
            )
        }
    }

    fun openSurah(surah: QuranSurahMeta) {
        viewModelScope.launch {
            settingsRepository.setQuranLastPosition(
                page = surah.startPage,
                surah = surah.number,
                ayah = 1
            )
        }
    }

    fun openJuz(juz: QuranJuzMeta) {
        viewModelScope.launch {
            settingsRepository.setQuranLastPosition(
                page = juz.startPage,
                surah = juz.startSurahNumber,
                ayah = juz.startAyahNumber
            )
        }
    }

    fun openAyah(ayah: QuranAyah) {
        viewModelScope.launch {
            settingsRepository.setQuranLastPosition(
                page = ayah.page,
                surah = ayah.surahNumber,
                ayah = ayah.ayahNumber
            )
        }
    }

    fun openPage(page: Int) {
        val catalog = catalogFlow.value ?: return
        val clamped = page.coerceIn(1, catalog.authority.totalPages)
        val first = catalog.byPage[clamped]?.firstOrNull() ?: return
        viewModelScope.launch {
            settingsRepository.setQuranLastPosition(
                page = clamped,
                surah = first.surahNumber,
                ayah = first.ayahNumber
            )
        }
    }

    fun setViewMode(mode: QuranViewMode) {
        viewModelScope.launch { settingsRepository.setQuranViewMode(mode) }
    }

    fun setTheme(theme: QuranThemeMode) {
        viewModelScope.launch { settingsRepository.setQuranTheme(theme) }
    }

    fun setScriptMode(scriptMode: QuranScriptMode) {
        viewModelScope.launch { settingsRepository.setQuranScriptMode(scriptMode) }
    }

    fun setFontSizeSp(sizeSp: Float) {
        viewModelScope.launch { settingsRepository.setQuranFontSizeSp(sizeSp) }
    }

    fun setLineSpacing(spacing: QuranLineSpacing) {
        viewModelScope.launch { settingsRepository.setQuranLineSpacing(spacing) }
    }

    fun toggleBookmark(ayah: QuranAyah, currentlyBookmarked: Boolean) {
        viewModelScope.launch {
            quranRepository.toggleBookmark(ayah, currentlyBookmarked)
        }
    }

    fun removeBookmark(bookmark: QuranBookmarkEntity) {
        viewModelScope.launch {
            quranRepository.removeBookmark(bookmark.surahNumber, bookmark.ayahNumber)
        }
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
        viewModelScope.launch {
            matchingSurahsFlow.value = quranRepository.searchSurahs(query)
            matchingAyahsFlow.value = quranRepository.searchAyahs(query)
        }
    }

    fun verifyOnlineAuthority() {
        viewModelScope.launch {
            onlineVerifyFlow.value = QuranOnlineVerificationResult.Checking
            onlineVerifyFlow.value = quranRepository.verifyAgainstOnlineAuthority()
        }
    }

    fun setStopMarkAt(ayah: QuranAyah) {
        viewModelScope.launch {
            settingsRepository.setQuranStopMark(
                page = ayah.page,
                surah = ayah.surahNumber,
                ayah = ayah.ayahNumber,
                surahNameAr = ayah.surahNameAr
            )
            widgetUpdater.updatePrayer()
        }
    }

    fun setStopMarkAtPage(page: Int) {
        val catalog = catalogFlow.value ?: return
        val first = catalog.byPage[page.coerceIn(1, catalog.authority.totalPages)]?.firstOrNull()
            ?: return
        setStopMarkAt(first)
    }

    fun clearStopMark() {
        viewModelScope.launch {
            settingsRepository.clearQuranStopMark()
            widgetUpdater.updatePrayer()
        }
    }

    fun jumpToStopMark() {
        viewModelScope.launch {
            val catalog = catalogFlow.filterNotNull().first()
            val settings = settingsRepository.getSnapshot()
            if (!settings.hasQuranStopMark) return@launch
            val targetAyah = catalog.bySurah[settings.quranStopSurah]
                ?.firstOrNull { it.ayahNumber == settings.quranStopAyah }
                ?: catalog.byPage[settings.quranStopPage]?.firstOrNull()
            settingsRepository.setQuranLastPosition(
                page = targetAyah?.page ?: settings.quranStopPage,
                surah = targetAyah?.surahNumber ?: settings.quranStopSurah,
                ayah = targetAyah?.ayahNumber ?: settings.quranStopAyah
            )
            pendingScrollToAyahIdFlow.value = targetAyah?.id
        }
    }

    fun jumpToDailyWird() {
        viewModelScope.launch {
            val catalog = catalogFlow.filterNotNull().first()
            val settings = settingsRepository.getSnapshot()
            val slice = QuranWirdCalculator.buildDailyWirdSlice(
                catalog = catalog,
                cursorAyahId = settings.quranWirdCursorAyahId,
                ayahCount = settings.quranWirdAyahCount
            ) ?: return@launch
            val start = slice.startAyah
            settingsRepository.setQuranLastPosition(
                page = start.page,
                surah = start.surahNumber,
                ayah = start.ayahNumber
            )
            pendingScrollToAyahIdFlow.value = start.id
        }
    }

    fun completeDailyWirdToday() {
        viewModelScope.launch {
            val catalog = catalogFlow.filterNotNull().first()
            val settings = settingsRepository.getSnapshot()
            val slice = QuranWirdCalculator.buildDailyWirdSlice(
                catalog = catalog,
                cursorAyahId = settings.quranWirdCursorAyahId,
                ayahCount = settings.quranWirdAyahCount
            ) ?: return@launch
            settingsRepository.completeDailyWird(
                nextCursorAyahId = slice.nextCursorAyahId,
                completedDateIso = LocalDate.now().toString()
            )
            widgetUpdater.updatePrayer()
        }
    }

    fun consumePendingScroll() {
        pendingScrollToAyahIdFlow.value = null
    }

    fun handleLaunchTarget(target: QuranLaunchTarget) {
        when (target) {
            QuranLaunchTarget.RESUME_STOP_MARK -> jumpToStopMark()
            QuranLaunchTarget.OPEN_DAILY_WIRD -> jumpToDailyWird()
        }
    }
}
