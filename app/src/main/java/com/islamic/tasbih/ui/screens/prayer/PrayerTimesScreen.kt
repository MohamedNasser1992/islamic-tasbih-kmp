package com.islamic.tasbih.ui.screens.prayer

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.islamic.tasbih.R
import com.islamic.tasbih.domain.model.CalculationMethodOption
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.model.PrayerTimeItem
import com.islamic.tasbih.domain.model.PrayerTrackingStatus
import com.islamic.tasbih.domain.util.ArabicFormatter
import com.islamic.tasbih.domain.util.HapticFeedbackHelper
import com.islamic.tasbih.notification.PrayerAlarmReceiver
import com.islamic.tasbih.ui.components.CityPickerDialog
import com.islamic.tasbih.ui.components.PrayerTimeRow
import com.islamic.tasbih.ui.components.PrayerTrackingSummaryView
import com.islamic.tasbih.ui.components.TodayPrayerTrackerCard
import com.islamic.tasbih.ui.theme.minAccessibleTouchTarget
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PrayerTimesScreen(
    onOpenSettings: () -> Unit,
    requestedSubTab: Int? = null,
    deepLinkNonce: Long = 0L,
    onDeepLinkConsumed: () -> Unit = {},
    viewModel: PrayerTimesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val locale = Locale.getDefault()
    val isArabic = ArabicFormatter.isArabicLocale(locale)
    val minTouch = minAccessibleTouchTarget()

    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Today & Track, 1 = Summary
    var selectedPrayerKey by rememberSaveable { mutableStateOf<String?>(null) }
    var showCityPicker by remember { mutableStateOf(false) }
    var methodMenuExpanded by remember { mutableStateOf(false) }
    var lastMilestoneKey by rememberSaveable { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(deepLinkNonce, requestedSubTab) {
        if (deepLinkNonce > 0L && requestedSubTab != null) {
            selectedSubTab = requestedSubTab
            viewModel.selectLogDate(LocalDate.now())
            listState.animateScrollToItem(0)
            onDeepLinkConsumed()
        }
    }

    // Optional countdown milestone haptic (15-min window before next prayer while actively viewing)
    val nextCountdown = state.prayerTimes?.nextPrayer
    val isWithinQuarterHour = nextCountdown != null &&
        nextCountdown.remainingHours == 0L &&
        nextCountdown.remainingMinutes in 1L..15L
    LaunchedEffect(nextCountdown?.prayer, isWithinQuarterHour, state.hapticEnabled) {
        if (nextCountdown != null && isWithinQuarterHour) {
            val milestoneKey = "${state.prayerTimes?.dateKey}_${nextCountdown.prayer.key}_15m"
            if (lastMilestoneKey != milestoneKey) {
                lastMilestoneKey = milestoneKey
                HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionResult(granted)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.prayer_title),
                        modifier = Modifier.semantics { heading() }
                    )
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.refresh(force = true) },
                        modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.prayer_refresh_cd)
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
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = { viewModel.refresh(force = true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Sub-tab switcher: Today Times & Tracking vs Weekly/Monthly Summary
                item(key = "subtabs") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = selectedSubTab == 0,
                            onClick = { selectedSubTab = 0 },
                            leadingIcon = { Icon(Icons.Outlined.Today, contentDescription = null) },
                            label = { Text(stringResource(R.string.prayer_tab_today_track)) },
                            modifier = Modifier.defaultMinSize(minHeight = minTouch)
                        )
                        FilterChip(
                            selected = selectedSubTab == 1,
                            onClick = { selectedSubTab = 1 },
                            leadingIcon = { Icon(Icons.Outlined.BarChart, contentDescription = null) },
                            label = { Text(stringResource(R.string.prayer_tab_summary)) },
                            modifier = Modifier.defaultMinSize(minHeight = minTouch)
                        )
                    }
                }

                if (selectedSubTab == 1) {
                    val summary = state.periodSummary
                    if (summary != null) {
                        item(key = "summary_dashboard") {
                            PrayerTrackingSummaryView(
                                summary = summary,
                                periodOffset = state.periodOffset,
                                minTouch = minTouch,
                                onSelectPeriodType = { viewModel.selectPeriodType(it) },
                                onShiftPeriod = { viewModel.shiftPeriod(it) },
                                onSelectDayToEdit = { clickedDate ->
                                    viewModel.selectLogDate(clickedDate)
                                    selectedSubTab = 0
                                }
                            )
                        }
                    }
                } else {
                    // Hero Prayer Tracker Card ("صلاتك اليوم X / 5" with 5 circular prayer selectors)
                    item(key = "daily_tracker_card") {
                        val methodDisplay = state.prayerTimes?.methodName?.takeIf { it.isNotBlank() }
                            ?: stringResource(state.selectedMethod.labelRes)
                        TodayPrayerTrackerCard(
                            selectedDate = state.selectedLogDate,
                            statuses = state.dayStatuses,
                            locationLabel = state.prayerTimes?.locationLabel,
                            methodLabel = methodDisplay,
                            trackingReminderEnabled = state.trackingReminderEnabled,
                            selectedPrayer = selectedPrayerKey?.let { PrayerName.fromKey(it) },
                            reduceMotion = state.accessibilityMode,
                            minTouch = minTouch,
                            onSelectPrayerCircle = { clickedPrayer ->
                                HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                                selectedPrayerKey = if (selectedPrayerKey == clickedPrayer.key) {
                                    null
                                } else {
                                    clickedPrayer.key
                                }
                            },
                            onSelectStatus = { prayer, clickedStatus ->
                                HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                                viewModel.setPrayerStatus(prayer, clickedStatus)
                                if (state.selectedLogDate == LocalDate.now()) {
                                    PrayerAlarmReceiver.dismissTrackingReminder(context, prayer)
                                }
                            },
                            onClearStatus = { prayer ->
                                HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                                viewModel.clearPrayerStatus(prayer)
                            },
                            onOpenReport = { selectedSubTab = 1 },
                            onPreviousDay = { viewModel.shiftLogDate(-1) },
                            onNextDay = { viewModel.shiftLogDate(+1) },
                            onResetToToday = { viewModel.selectLogDate(LocalDate.now()) }
                        )
                    }

                    // Header card: location, Hijri summary, next prayer countdown, method picker
                    item(key = "header") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                state.hijriDate?.let { hijri ->
                                    val monthName = if (isArabic) hijri.monthNameAr else hijri.monthNameEn
                                    val hijriText = "${ArabicFormatter.formatNumber(hijri.day, locale)} $monthName ${
                                        ArabicFormatter.formatNumber(hijri.year, locale)
                                    } ${stringResource(R.string.hijri_year_suffix)}"
                                    Text(
                                        text = hijriText,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }

                                val countdown = state.prayerTimes?.nextPrayer
                                if (countdown != null) {
                                    val nextName = stringResource(countdown.prayer.labelRes)
                                    Text(
                                        text = stringResource(R.string.prayer_countdown_label, nextName),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    val remainingStr = when {
                                        countdown.remainingHours > 0 -> stringResource(
                                            R.string.prayer_countdown_hm,
                                            ArabicFormatter.formatNumber(countdown.remainingHours, locale),
                                            ArabicFormatter.formatNumber(countdown.remainingMinutes, locale)
                                        )
                                        countdown.remainingMinutes > 0 -> stringResource(
                                            R.string.prayer_countdown_m,
                                            ArabicFormatter.formatNumber(countdown.remainingMinutes, locale)
                                        )
                                        else -> stringResource(R.string.prayer_countdown_less_minute)
                                    }
                                    Text(
                                        text = remainingStr,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showCityPicker = true },
                                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                                    ) {
                                        Icon(Icons.Outlined.LocationCity, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            state.prayerTimes?.locationLabel
                                                ?: stringResource(R.string.prayer_choose_city)
                                        )
                                    }

                                    Box {
                                        OutlinedButton(
                                            onClick = { methodMenuExpanded = true },
                                            modifier = Modifier.defaultMinSize(minHeight = minTouch)
                                        ) {
                                            Icon(Icons.Outlined.Tune, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(state.selectedMethod.labelRes))
                                        }

                                        DropdownMenu(
                                            expanded = methodMenuExpanded,
                                            onDismissRequest = { methodMenuExpanded = false }
                                        ) {
                                            CalculationMethodOption.entries.forEach { method ->
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(method.labelRes)) },
                                                    onClick = {
                                                        methodMenuExpanded = false
                                                        viewModel.selectMethod(method)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Offline / server unreachable fallback banner
                    if (state.hasNetworkWarning) {
                        item(key = "network_warning") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.WarningAmber,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.prayer_cached_offline_notice),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { viewModel.refresh(force = true) },
                                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                                    ) {
                                        Text(stringResource(R.string.retry))
                                    }
                                }
                            }
                        }
                    }

                    // Location permission / availability banner
                    if (state.locationBanner != LocationBannerState.NONE) {
                        item(key = "location_banner") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.prayer_location_missing_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.prayer_location_missing_body),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (state.locationBanner == LocationBannerState.PERMISSION_NEEDED) {
                                            Button(
                                                onClick = {
                                                    permissionLauncher.launch(
                                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                                    )
                                                },
                                                modifier = Modifier.defaultMinSize(minHeight = minTouch)
                                            ) {
                                                Text(stringResource(R.string.prayer_grant_location))
                                            }
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                                )
                                            },
                                            modifier = Modifier.defaultMinSize(minHeight = minTouch)
                                        ) {
                                            Text(stringResource(R.string.prayer_open_location_settings))
                                        }
                                        OutlinedButton(
                                            onClick = { showCityPicker = true },
                                            modifier = Modifier.defaultMinSize(minHeight = minTouch)
                                        ) {
                                            Text(stringResource(R.string.prayer_choose_city))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val times = state.prayerTimes
                    if (times == null && state.isLoading) {
                        item(key = "loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator()
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(stringResource(R.string.prayer_loading))
                                }
                            }
                        }
                    }

                    // Render either full 6 times (when available) OR the 5 obligatory prayers so
                    // prayer times & tracking remain clean and accessible offline/before permission.
                    val displayItems: List<PrayerTimeItem> = times?.items ?: PrayerName.obligatoryPrayers.map { p ->
                        PrayerTimeItem(
                            name = p,
                            formattedTime = "--:--",
                            time = LocalTime.MIDNIGHT,
                            isNext = false,
                            isAlertEnabled = false
                        )
                    }

                    items(displayItems, key = { it.name.key }) { item ->
                        val status = if (item.name.isObligatoryPrayer) {
                            state.dayStatuses[item.name] ?: PrayerTrackingStatus.NOT_LOGGED
                        } else {
                            null
                        }
                        PrayerTimeRow(
                            item = item,
                            trackingStatus = status,
                            onClick = if (item.name.isObligatoryPrayer) {
                                {
                                    HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                                    selectedPrayerKey = item.name.key
                                    coroutineScope.launch { listState.animateScrollToItem(1) }
                                }
                            } else {
                                null
                            }
                        )
                    }

                    if (times != null) {
                        item(key = "footer") {
                            val updatedText = ArabicFormatter.formatTimestamp(times.fetchedAtMillis, locale)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.prayer_last_updated, updatedText),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (times.methodName.isNotBlank()) {
                                    Text(
                                        text = "${stringResource(R.string.prayer_method_label)}: ${times.methodName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        CityPickerDialog(
            selectedCityId = state.selectedFallbackCityId,
            onSelectCity = { city ->
                showCityPicker = false
                viewModel.selectFallbackCity(city)
            },
            onDismiss = { showCityPicker = false }
        )
    }
}
