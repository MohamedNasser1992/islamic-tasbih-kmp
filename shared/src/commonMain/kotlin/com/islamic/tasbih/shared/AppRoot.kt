package com.islamic.tasbih.shared

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.islamic.tasbih.shared.data.local.SharedAppSnapshot
import com.islamic.tasbih.shared.data.local.SharedTasbihStore
import com.islamic.tasbih.shared.data.remote.AlAdhanKtorClient
import com.islamic.tasbih.shared.di.initSharedKoin
import com.islamic.tasbih.shared.domain.model.SharedAdhkarCategory
import com.islamic.tasbih.shared.domain.model.SharedAppLanguage
import com.islamic.tasbih.shared.domain.model.SharedCalculationMethod
import com.islamic.tasbih.shared.domain.model.SharedDhikr
import com.islamic.tasbih.shared.domain.model.SharedDhikrReminder
import com.islamic.tasbih.shared.domain.model.SharedPrayerName
import com.islamic.tasbih.shared.domain.model.SharedPrayerTrackingStatus
import com.islamic.tasbih.shared.domain.model.SharedPresetCities
import com.islamic.tasbih.shared.domain.util.SharedArabicFormatter
import com.islamic.tasbih.shared.domain.util.SharedHijriConverter
import com.islamic.tasbih.shared.domain.util.SharedPrayerTimeCalculator
import com.islamic.tasbih.shared.domain.util.SharedQiblaCalculator
import com.islamic.tasbih.shared.platform.PlatformHaptics
import com.islamic.tasbih.shared.platform.PlatformNotificationScheduler
import com.islamic.tasbih.shared.platform.PlatformSpeechReader
import com.islamic.tasbih.shared.resources.Res
import com.islamic.tasbih.shared.resources.app_logo
import com.islamic.tasbih.shared.ui.theme.SharedIslamicTasbihTheme
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.painterResource
import org.koin.mp.KoinPlatformTools
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class SharedTab(val titleAr: String, val titleEn: String) {
    TASBIH("التسبيح", "Tasbih"),
    ADHKAR("الأذكار", "Adhkar"),
    PRAYER("المواقيت", "Prayers"),
    TOOLS("الأدوات", "Tools"),
    SETTINGS("الإعدادات", "Settings")
}

@Composable
fun SharedTasbihApp() {
    initSharedKoin()
    val koin = remember { KoinPlatformTools.defaultContext().get() }
    val store = remember { koin.get<SharedTasbihStore>() }
    val apiClient = remember { koin.get<AlAdhanKtorClient>() }
    val haptics = remember { koin.get<PlatformHaptics>() }
    val speechReader = remember { koin.get<PlatformSpeechReader>() }
    val notifScheduler = remember { koin.get<PlatformNotificationScheduler>() }

    val snapshot by store.snapshotFlow.collectAsState(initial = SharedAppSnapshot())
    val isArabic = when (snapshot.appLanguage) {
        SharedAppLanguage.ARABIC -> true
        SharedAppLanguage.ENGLISH -> false
        SharedAppLanguage.SYSTEM -> SharedArabicFormatter.isArabicTag(currentLanguageTag())
    }
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    var selectedTab by remember { mutableStateOf(SharedTab.TASBIH) }

    LaunchedEffect(Unit) {
        notifScheduler.requestPermissionIfNeeded()
    }

    SharedIslamicTasbihTheme {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            Scaffold(
                bottomBar = {
                    NavigationBar {
                        SharedTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                SharedTab.TASBIH -> Icons.Outlined.RadioButtonChecked
                                SharedTab.ADHKAR -> Icons.AutoMirrored.Outlined.ListAlt
                                SharedTab.PRAYER -> Icons.Outlined.AccessTime
                                SharedTab.TOOLS -> Icons.Outlined.Explore
                                SharedTab.SETTINGS -> Icons.Outlined.Settings
                            }
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = { Icon(icon, contentDescription = null) },
                                label = { Text(if (isArabic) tab.titleAr else tab.titleEn) }
                            )
                        }
                    }
                }
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    when (selectedTab) {
                        SharedTab.TASBIH -> SharedTasbihScreen(
                            snapshot = snapshot,
                            isArabic = isArabic,
                            store = store,
                            haptics = haptics,
                            speechReader = speechReader,
                            onGoToAdhkar = { selectedTab = SharedTab.ADHKAR }
                        )
                        SharedTab.ADHKAR -> SharedAdhkarScreen(
                            snapshot = snapshot,
                            isArabic = isArabic,
                            store = store,
                            haptics = haptics,
                            speechReader = speechReader,
                            onSelectedForTasbih = { selectedTab = SharedTab.TASBIH }
                        )
                        SharedTab.PRAYER -> SharedPrayerScreen(
                            snapshot = snapshot,
                            isArabic = isArabic,
                            store = store,
                            apiClient = apiClient
                        )
                        SharedTab.TOOLS -> SharedToolsScreen(
                            snapshot = snapshot,
                            isArabic = isArabic,
                            store = store,
                            notifScheduler = notifScheduler
                        )
                        SharedTab.SETTINGS -> SharedSettingsScreen(
                            snapshot = snapshot,
                            isArabic = isArabic,
                            store = store
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SharedTasbihScreen(
    snapshot: SharedAppSnapshot,
    isArabic: Boolean,
    store: SharedTasbihStore,
    haptics: PlatformHaptics,
    speechReader: PlatformSpeechReader,
    onGoToAdhkar: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val activeDhikr = snapshot.adhkar.firstOrNull { it.id == snapshot.activeDhikrId }
    val count = activeDhikr?.currentCount ?: snapshot.mainCount
    val target = (activeDhikr?.targetCount ?: snapshot.dailyGoal).coerceAtLeast(1)
    val progress = (count.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    var showResetConfirm by remember { mutableStateOf(false) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val countStr = SharedArabicFormatter.formatNumber(count, isArabic)
    val targetStr = SharedArabicFormatter.formatNumber(target, isArabic)
    val todayStr = SharedArabicFormatter.formatNumber(snapshot.todayTotal, isArabic)
    val counterCd = if (isArabic) {
        "العدد الحالي: $countStr، الهدف: $targetStr"
    } else {
        "Current count: $countStr, Goal: $targetStr"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isArabic) "مسبحة و عبادة" else "Tasbih & Worship",
                        modifier = Modifier.semantics { heading() }
                    )
                }
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = activeDhikr?.text ?: if (isArabic) "تسبيح حر" else "Free Tasbih",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AssistChip(
                            onClick = onGoToAdhkar,
                            label = { Text(if (isArabic) "اختيار ذكر" else "Choose Dhikr") },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                        if (activeDhikr != null) {
                            AssistChip(
                                onClick = { speechReader.speak(activeDhikr.text, isArabic) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null) },
                                label = { Text(if (isArabic) "استماع للذكر" else "Listen") },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                            AssistChip(
                                onClick = { scope.launch { store.setActiveDhikr(-1L) } },
                                label = { Text(if (isArabic) "تسبيح حر" else "Free Mode") },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(230.dp)
                    .clip(CircleShape)
                    .semantics {
                        contentDescription = counterCd
                        liveRegion = LiveRegionMode.Polite
                    }
                    .clickable {
                        if (snapshot.hapticsEnabled) {
                            if (count + 1 == target) haptics.goalReached() else haptics.tap()
                        }
                        scope.launch { store.incrementCounter() }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    val stroke = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(trackColor, 0f, 360f, false, style = stroke)
                    drawArc(primaryColor, -90f, 360f * progress, false, style = stroke)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = countStr,
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "/ $targetStr",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = if (isArabic) "مجموع اليوم: $todayStr" else "Today Total: $todayStr",
                style = MaterialTheme.typography.titleMedium
            )

            OutlinedButton(
                onClick = { if (count > 0) showResetConfirm = true },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isArabic) "إعادة تعيين" else "Reset")
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(if (isArabic) "إعادة تعيين العداد" else "Reset Counter") },
            text = { Text(if (isArabic) "هل تريد تصفير العدد الحالي؟" else "Reset current count to zero?") },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    scope.launch { store.resetCounter() }
                }) { Text(if (isArabic) "نعم" else "Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SharedAdhkarScreen(
    snapshot: SharedAppSnapshot,
    isArabic: Boolean,
    store: SharedTasbihStore,
    haptics: PlatformHaptics,
    speechReader: PlatformSpeechReader,
    onSelectedForTasbih: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedCategory by remember { mutableStateOf(SharedAdhkarCategory.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }
    var newText by remember { mutableStateOf("") }
    var newTarget by remember { mutableStateOf("33") }

    val filtered = remember(snapshot.adhkar, selectedCategory) {
        if (selectedCategory == SharedAdhkarCategory.ALL) snapshot.adhkar
        else snapshot.adhkar.filter { it.category.equals(selectedCategory.key, ignoreCase = true) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isArabic) "الأذكار" else "Adhkar",
                        modifier = Modifier.semantics { heading() }
                    )
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Outlined.Add, contentDescription = if (isArabic) "إضافة ذكر" else "Add Dhikr")
            }
        }
    ) { inner ->
        Column(modifier = Modifier.fillMaxSize().padding(inner)) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SharedAdhkarCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label(isArabic)) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { dhikr ->
                    val prog = (dhikr.currentCount.toFloat() / dhikr.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (snapshot.hapticsEnabled) haptics.tap()
                                if (snapshot.speakOnTap) {
                                    speechReader.speak(dhikr.text, isArabic)
                                } else {
                                    scope.launch { store.setActiveDhikr(dhikr.id) }
                                    onSelectedForTasbih()
                                }
                            },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = dhikr.text,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            LinearProgressIndicator(progress = { prog }, modifier = Modifier.fillMaxWidth())
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AssistChip(
                                    onClick = { speechReader.speak(dhikr.text, isArabic) },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null) },
                                    label = { Text(if (isArabic) "استماع" else "Listen") },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                                AssistChip(
                                    onClick = {
                                        speechReader.stop()
                                        scope.launch { store.setActiveDhikr(dhikr.id) }
                                        onSelectedForTasbih()
                                    },
                                    leadingIcon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null) },
                                    label = { Text(if (isArabic) "تسبيح به" else "Use in Tasbih") },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                                if (!dhikr.isBuiltIn) {
                                    AssistChip(
                                        onClick = { scope.launch { store.deleteDhikr(dhikr.id) } },
                                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                                        label = { Text(if (isArabic) "حذف" else "Delete") },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (isArabic) "إضافة ذكر جديد" else "Add New Dhikr") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newText,
                        onValueChange = { newText = it },
                        label = { Text(if (isArabic) "نص الذكر" else "Dhikr text") },
                        minLines = 2
                    )
                    OutlinedTextField(
                        value = newTarget,
                        onValueChange = { newTarget = it.filter { c -> c.isDigit() } },
                        label = { Text(if (isArabic) "العدد المستهدف" else "Target count") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = newText.trim()
                    if (trimmed.isNotEmpty()) {
                        scope.launch { store.addDhikr(trimmed, newTarget.toIntOrNull() ?: 33, "custom") }
                        newText = ""
                        showAddDialog = false
                    }
                }) { Text(if (isArabic) "حفظ" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SharedPrayerScreen(
    snapshot: SharedAppSnapshot,
    isArabic: Boolean,
    store: SharedTasbihStore,
    apiClient: AlAdhanKtorClient
) {
    val scope = rememberCoroutineScope()
    val city = SharedPresetCities.findById(snapshot.selectedCityId)
    val nowLocal = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()) }
    val todayIso = nowLocal.date.toString()
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    suspend fun refreshTimes() {
        loading = true
        errorMsg = null
        val res = apiClient.fetchPrayerTimes(
            date = nowLocal.date,
            latitude = city.latitude,
            longitude = city.longitude,
            methodId = snapshot.calculationMethod.apiId,
            locationLabel = city.name(isArabic)
        )
        res.onSuccess { store.savePrayerTimes(it) }
            .onFailure { errorMsg = it.message ?: "Network error" }
        loading = false
    }

    LaunchedEffect(snapshot.selectedCityId, snapshot.calculationMethod) {
        refreshTimes()
    }

    val times = snapshot.cachedPrayerTimes
    val nextPrayer = times?.let {
        SharedPrayerTimeCalculator.findNextPrayer(it, nowLocal.hour * 60 + nowLocal.minute)
    }
    val prayedCount = SharedPrayerName.obligatory.count { p ->
        val s = SharedPrayerTrackingStatus.fromKey(snapshot.prayerLogs["$todayIso|${p.key}"])
        s == SharedPrayerTrackingStatus.PRAYED_ON_TIME || s == SharedPrayerTrackingStatus.PRAYED_LATE
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isArabic) "مواقيت الصلاة" else "Prayer Times",
                        modifier = Modifier.semantics { heading() }
                    )
                },
                actions = {
                    IconButton(onClick = { scope.launch { refreshTimes() } }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = if (isArabic) "تحديث" else "Refresh")
                    }
                }
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Today's 5-Prayer Tracker
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isArabic) {
                            "صلاتك اليوم ${SharedArabicFormatter.formatNumber(prayedCount, true)} / ٥"
                        } else {
                            "Today's Prayers $prayedCount / 5"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SharedPrayerName.obligatory.forEach { prayer ->
                            val currentStatus = SharedPrayerTrackingStatus.fromKey(
                                snapshot.prayerLogs["$todayIso|${prayer.key}"]
                            )
                            val isPrayed = currentStatus == SharedPrayerTrackingStatus.PRAYED_ON_TIME
                            FilterChip(
                                selected = isPrayed,
                                onClick = {
                                    val next = if (isPrayed) {
                                        SharedPrayerTrackingStatus.MISSED
                                    } else {
                                        SharedPrayerTrackingStatus.PRAYED_ON_TIME
                                    }
                                    scope.launch { store.setPrayerLog(todayIso, prayer, next) }
                                },
                                label = { Text("${prayer.label(isArabic)} (${currentStatus.label(isArabic)})") },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }
            }

            // City & Next Prayer summary
            if (nextPrayer != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = city.name(isArabic),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        val hrs = nextPrayer.remainingMinutes / 60
                        val mins = nextPrayer.remainingMinutes % 60
                        Text(
                            text = if (isArabic) {
                                "الصلاة القادمة: ${nextPrayer.prayer.label(true)} • ${SharedArabicFormatter.formatTimeDisplay(nextPrayer.timeString, true)}"
                            } else {
                                "Next: ${nextPrayer.prayer.label(false)} • ${nextPrayer.timeString}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = if (isArabic) {
                                "المتبقي: ${SharedArabicFormatter.formatNumber(hrs, true)} س ${SharedArabicFormatter.formatNumber(mins, true)} د"
                            } else {
                                "In ${hrs}h ${mins}m"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            if (errorMsg != null && times == null) {
                Text(
                    text = if (isArabic) "تعذر جلب المواقيت حالياً. حاول التحديث." else "Could not fetch prayer times.",
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (times != null) {
                val rows = listOf(
                    SharedPrayerName.FAJR to times.fajr,
                    SharedPrayerName.SUNRISE to times.sunrise,
                    SharedPrayerName.DHUHR to times.dhuhr,
                    SharedPrayerName.ASR to times.asr,
                    SharedPrayerName.MAGHRIB to times.maghrib,
                    SharedPrayerName.ISHA to times.isha
                )
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        rows.forEachIndexed { idx, (prayer, rawTime) ->
                            val isNext = nextPrayer?.prayer == prayer
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = prayer.label(isArabic),
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = SharedArabicFormatter.formatTimeDisplay(rawTime, isArabic),
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                            if (idx < rows.lastIndex) HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SharedToolsScreen(
    snapshot: SharedAppSnapshot,
    isArabic: Boolean,
    store: SharedTasbihStore,
    notifScheduler: PlatformNotificationScheduler
) {
    val scope = rememberCoroutineScope()
    val city = SharedPresetCities.findById(snapshot.selectedCityId)
    val qiblaBearing = remember(city) {
        SharedQiblaCalculator.calculateQiblaBearing(city.latitude, city.longitude)
    }
    val today = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date }
    val hijri = remember(today, snapshot.hijriOffset) {
        SharedHijriConverter.gregorianToHijri(today, snapshot.hijriOffset)
    }
    val primaryColor = MaterialTheme.colorScheme.primary

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isArabic) "القبلة والهجري والمنبهات" else "Qibla, Hijri & Alarms",
                        modifier = Modifier.semantics { heading() }
                    )
                }
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Qibla Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isArabic) "اتجاه القبلة (${city.nameAr})" else "Qibla Direction (${city.nameEn})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Canvas(modifier = Modifier.size(140.dp)) {
                        val r = size.minDimension / 2f - 8f
                        drawCircle(color = primaryColor.copy(alpha = 0.15f), radius = r)
                        drawCircle(color = primaryColor, radius = r, style = Stroke(width = 4f))
                        val rad = (qiblaBearing - 90.0) * PI / 180.0
                        val end = Offset(
                            center.x + (r * 0.8f * cos(rad)).toFloat(),
                            center.y + (r * 0.8f * sin(rad)).toFloat()
                        )
                        drawLine(color = primaryColor, start = center, end = end, strokeWidth = 8f, cap = StrokeCap.Round)
                    }
                    val degInt = qiblaBearing.roundToInt()
                    Text(
                        text = if (isArabic) {
                            "اتجاه القبلة: ${SharedArabicFormatter.formatNumber(degInt, true)}° من الشمال"
                        } else {
                            "Qibla Bearing: $degInt° from North"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            // Hijri Calendar Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isArabic) "التقويم الهجري" else "Hijri Calendar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isArabic) {
                            "${SharedArabicFormatter.formatNumber(hijri.day, true)} ${hijri.monthNameAr} ${SharedArabicFormatter.formatNumber(hijri.year, true)} هـ"
                        } else {
                            "${hijri.day} ${hijri.monthNameEn} ${hijri.year} AH"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(-2, -1, 0, 1, 2).forEach { offset ->
                            FilterChip(
                                selected = snapshot.hijriOffset == offset,
                                onClick = { scope.launch { store.setHijriOffset(offset) } },
                                label = { Text(if (offset > 0) "+$offset" else "$offset") },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }
            }

            // Custom Dhikr Reminders Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "منبهات الأذكار" else "Adhkar Alarms",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        FilledTonalButton(
                            onClick = {
                                scope.launch {
                                    val saved = store.saveReminder(
                                        SharedDhikrReminder(
                                            id = 0L,
                                            title = if (isArabic) "تذكير بالذكر" else "Dhikr Reminder",
                                            dhikrText = snapshot.adhkar.firstOrNull()?.text
                                                ?: "سبحان الله وبحمده",
                                            startHour = 8,
                                            startMinute = 0,
                                            repeatCountPerDay = 3,
                                            intervalMinutes = 180
                                        )
                                    )
                                    notifScheduler.scheduleDhikrReminder(saved)
                                }
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Alarm, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isArabic) "إضافة منبه" else "Add Alarm")
                        }
                    }
                    snapshot.reminders.forEach { rem ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rem.dhikrText, maxLines = 2, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "${SharedArabicFormatter.formatTwoDigits(rem.startHour)}:${SharedArabicFormatter.formatTwoDigits(rem.startMinute)} • ${rem.repeatCountPerDay}x",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    notifScheduler.cancelDhikrReminder(rem.id)
                                    store.deleteReminder(rem.id)
                                }
                            }) {
                                Icon(Icons.Outlined.Delete, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SharedSettingsScreen(
    snapshot: SharedAppSnapshot,
    isArabic: Boolean,
    store: SharedTasbihStore
) {
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isArabic) "الإعدادات" else "Settings",
                        modifier = Modifier.semantics { heading() }
                    )
                }
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Language
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isArabic) "اللغة" else "Language",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SharedAppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = snapshot.appLanguage == lang,
                                onClick = { scope.launch { store.setAppLanguage(lang) } },
                                label = { Text(if (isArabic) lang.labelAr else lang.labelEn) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }
            }

            // Accessibility toggles
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isArabic) "الاهتزاز عند التسبيح" else "Haptic feedback on tasbih")
                        Switch(
                            checked = snapshot.hapticsEnabled,
                            onCheckedChange = { scope.launch { store.setHapticsEnabled(it) } }
                        )
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isArabic) "قراءة الذكر بالصوت عند النقر" else "Read dhikr aloud on tap")
                        Switch(
                            checked = snapshot.speakOnTap,
                            onCheckedChange = { scope.launch { store.setSpeakOnTap(it) } }
                        )
                    }
                }
            }

            // City selector
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isArabic) "المدينة" else "City",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SharedPresetCities.all.forEach { city ->
                            FilterChip(
                                selected = snapshot.selectedCityId == city.id,
                                onClick = { scope.launch { store.setSelectedCity(city.id) } },
                                label = { Text(city.name(isArabic)) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }
            }

            // About & Sadaqah Jariyah card
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(Res.drawable.app_logo),
                        contentDescription = if (isArabic) "شعار التطبيق" else "App Logo",
                        modifier = Modifier.size(72.dp).clip(CircleShape)
                    )
                    Text(
                        text = if (isArabic) "مسبحة و عبادة" else "Tasbih & Worship",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isArabic) {
                            "محمد ناصر مبارك عبيد — مهندس برمجيات\nmohamed.nasser1992@gmail.com"
                        } else {
                            "Mohammed Nasser Mubarak Obaid — Software Engineer\nmohamed.nasser1992@gmail.com"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isArabic) {
                            "صدقة جارية عن والديّ الغاليين ﴿رَبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا﴾"
                        } else {
                            "Ongoing charity dedicated to my beloved parents"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
