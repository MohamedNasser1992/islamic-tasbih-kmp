package com.islamic.tasbih.ui.screens.settings

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.islamic.tasbih.BuildConfig
import com.islamic.tasbih.R
import com.islamic.tasbih.domain.model.AdhanSoundOption
import com.islamic.tasbih.domain.model.AppLanguage
import com.islamic.tasbih.domain.model.CalculationMethodOption
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.util.ArabicFormatter
import com.islamic.tasbih.domain.util.QuranWirdCalculator
import com.islamic.tasbih.notification.AdhanPlaybackService
import com.islamic.tasbih.notification.PrayerAlarmReceiver
import com.islamic.tasbih.ui.components.AppOverviewAndDedicationSection
import com.islamic.tasbih.ui.components.DeveloperInfoSection
import com.islamic.tasbih.ui.theme.minAccessibleTouchTarget
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isAdhanPlaying by AdhanPlaybackService.isPlaying.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val minTouch = minAccessibleTouchTarget()

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemStates()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    hasNotifPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val testScheduledMsg = stringResource(R.string.settings_test_scheduled)
    val adhkarRestoredMsg = stringResource(R.string.settings_adhkar_restored)
    var methodMenuExpanded by remember { mutableStateOf(false) }
    var showTalkBackInstructions by remember { mutableStateOf(false) }
    var showWirdTimePicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        modifier = Modifier.semantics { heading() }
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Tasbih Settings
            SectionHeader(title = stringResource(R.string.settings_section_tasbih))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SwitchSettingRow(
                        title = stringResource(R.string.settings_sound_label),
                        checked = state.settings.soundClickEnabled,
                        onCheckedChange = { viewModel.setSoundClickEnabled(it) }
                    )
                    HorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = max(56.dp, minTouch))
                            .clickable(role = Role.Button) {
                                viewModel.restoreDefaultAdhkar()
                                scope.launch {
                                    snackbarHostState.showSnackbar(adhkarRestoredMsg)
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Restore, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.settings_restore_adhkar),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }

            // 2. Adhan Notifications
            SectionHeader(title = stringResource(R.string.settings_section_notifications))

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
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
                        Text(
                            text = stringResource(R.string.perm_notif_rationale_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.perm_notif_rationale_body),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            modifier = Modifier.defaultMinSize(minHeight = minTouch)
                        ) {
                            Text(stringResource(R.string.perm_allow))
                        }
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !state.canScheduleExactAlarms) {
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
                        Text(
                            text = stringResource(R.string.perm_exact_alarm_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.perm_exact_alarm_body),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(intent)
                            },
                            modifier = Modifier.defaultMinSize(minHeight = minTouch)
                        ) {
                            Text(stringResource(R.string.perm_open_settings))
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SwitchSettingRow(
                        title = stringResource(R.string.settings_notifications_master),
                        checked = state.settings.adhanNotificationsEnabled,
                        onCheckedChange = { viewModel.setAdhanMasterEnabled(it) }
                    )

                    if (state.settings.adhanNotificationsEnabled) {
                        HorizontalDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_adhan_sound_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Text(
                                text = stringResource(R.string.settings_adhan_sound_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            AdhanSoundOption.entries.forEach { option ->
                                val selected = state.settings.adhanSoundOption == option
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = minTouch)
                                        .selectable(
                                            selected = selected,
                                            role = Role.RadioButton,
                                            onClick = { viewModel.setAdhanSoundOption(option) }
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = selected,
                                            onClick = null
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(option.labelRes),
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                            Text(
                                                text = stringResource(option.descRes),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        PrayerName.obligatoryPrayers.forEach { prayer ->
                            HorizontalDivider()
                            val prayerLabel = stringResource(prayer.labelRes)
                            val toggleLabel = stringResource(
                                R.string.settings_prayer_sound_toggle,
                                prayerLabel
                            )
                            SwitchSettingRow(
                                title = toggleLabel,
                                checked = state.settings.enabledPrayers[prayer] ?: true,
                                onCheckedChange = { enabled ->
                                    viewModel.setPrayerAlertEnabled(prayer, enabled)
                                }
                            )
                        }
                    }

                    HorizontalDivider()
                    SwitchSettingRow(
                        title = stringResource(R.string.settings_tracking_reminder_title),
                        subtitle = stringResource(R.string.settings_tracking_reminder_subtitle),
                        checked = state.settings.prayerTrackingReminderEnabled,
                        onCheckedChange = { viewModel.setPrayerTrackingReminderEnabled(it) }
                    )

                    HorizontalDivider()
                    SwitchSettingRow(
                        title = stringResource(R.string.settings_quran_wird_title),
                        subtitle = stringResource(R.string.settings_quran_wird_subtitle),
                        checked = state.settings.quranWirdEnabled,
                        onCheckedChange = { viewModel.setQuranWirdEnabled(it) }
                    )

                    if (state.settings.quranWirdEnabled) {
                        val locale = Locale.getDefault()
                        val rawWirdTime = String.format(
                            Locale.US,
                            "%02d:%02d",
                            state.settings.quranWirdHour,
                            state.settings.quranWirdMinute
                        )
                        val formattedWirdTime = ArabicFormatter.formatTimeDisplay(rawWirdTime, locale)
                        val timeCd = stringResource(
                            R.string.settings_quran_wird_time_cd,
                            formattedWirdTime
                        )
                        HorizontalDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = minTouch)
                                .clickable(role = Role.Button) { showWirdTimePicker = true }
                                .semantics { contentDescription = timeCd }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoStories,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.settings_quran_wird_time_label),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = formattedWirdTime,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        HorizontalDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_quran_wird_count_label),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuranWirdCalculator.supportedWirdCounts.forEach { countOption ->
                                    val selected = state.settings.quranWirdAyahCount == countOption
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.setQuranWirdAyahCount(countOption) },
                                        label = {
                                            Text(
                                                stringResource(
                                                    R.string.settings_quran_wird_count_chip,
                                                    ArabicFormatter.formatNumber(countOption, locale)
                                                )
                                            )
                                        },
                                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalButton(
                    onClick = {
                        viewModel.scheduleTestNotificationInTwoMinutes()
                        scope.launch { snackbarHostState.showSnackbar(testScheduledMsg) }
                    },
                    modifier = Modifier.defaultMinSize(minHeight = minTouch)
                ) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_test_notification))
                }

                OutlinedButton(
                    onClick = {
                        PrayerAlarmReceiver.postNotification(
                            context = context,
                            prayer = PrayerName.DHUHR,
                            rawTime = "",
                            isTest = true,
                            soundOption = state.settings.adhanSoundOption,
                            appLanguage = state.settings.appLanguage
                        )
                    },
                    modifier = Modifier.defaultMinSize(minHeight = minTouch)
                ) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_test_notification_now))
                }

                if (isAdhanPlaying) {
                    Button(
                        onClick = {
                            context.startService(AdhanPlaybackService.stopIntent(context))
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    ) {
                        Icon(Icons.Outlined.StopCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_stop_adhan_now))
                    }
                }

                OutlinedButton(
                    onClick = {
                        PrayerAlarmReceiver.postTrackingReminderNotification(
                            context = context,
                            prayer = PrayerName.DHUHR,
                            rawTime = "12:15",
                            isTest = true,
                            appLanguage = state.settings.appLanguage
                        )
                    },
                    modifier = Modifier.defaultMinSize(minHeight = minTouch)
                ) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_test_tracking_reminder_now))
                }

                OutlinedButton(
                    onClick = {
                        viewModel.triggerTestQuranWirdNow(context)
                    },
                    modifier = Modifier.defaultMinSize(minHeight = minTouch)
                ) {
                    Icon(Icons.Outlined.AutoStories, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_test_quran_wird_now))
                }
            }

            // 3. Prayer Calculation Method
            SectionHeader(title = stringResource(R.string.settings_section_prayer))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.prayer_method_label),
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedButton(
                        onClick = { methodMenuExpanded = true },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    ) {
                        Text(stringResource(state.settings.calculationMethod.labelRes))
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
                                    viewModel.setCalculationMethod(method)
                                }
                            )
                        }
                    }
                }
            }

            // 4. Language
            SectionHeader(title = stringResource(R.string.settings_section_language))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = state.settings.appLanguage == lang,
                        onClick = { viewModel.setAppLanguage(lang) },
                        label = { Text(stringResource(lang.labelRes)) },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    )
                }
            }

            // 5. Accessibility Section (placed directly ABOVE About section)
            SectionHeader(title = stringResource(R.string.settings_section_accessibility))

            if (state.systemTalkBackActive) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccessibilityNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.settings_talkback_active_banner),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SwitchSettingRow(
                        title = stringResource(R.string.settings_accessibility_mode_title),
                        subtitle = stringResource(R.string.settings_accessibility_mode_subtitle),
                        checked = state.settings.accessibilityMode,
                        onCheckedChange = { viewModel.setAccessibilityMode(it) }
                    )
                    HorizontalDivider()
                    SwitchSettingRow(
                        title = stringResource(R.string.settings_dhikr_speak_on_tap_title),
                        subtitle = stringResource(R.string.settings_dhikr_speak_on_tap_subtitle),
                        checked = state.settings.dhikrSpeakOnTap,
                        onCheckedChange = { viewModel.setDhikrSpeakOnTap(it) }
                    )
                    HorizontalDivider()
                    SwitchSettingRow(
                        title = stringResource(R.string.settings_haptics_title),
                        checked = state.settings.hapticEnabled,
                        onCheckedChange = { viewModel.setHapticEnabled(it) }
                    )
                    HorizontalDivider()
                    SwitchSettingRow(
                        title = stringResource(R.string.settings_show_welcome_title),
                        checked = state.settings.showWelcome,
                        onCheckedChange = { viewModel.setShowWelcome(it) }
                    )
                    HorizontalDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                try {
                                    context.startActivity(
                                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                    )
                                } catch (_: ActivityNotFoundException) {
                                    context.startActivity(Intent(Settings.ACTION_SETTINGS))
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = minTouch)
                        ) {
                            Icon(Icons.Outlined.AccessibilityNew, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_open_talkback))
                        }

                        Text(
                            text = stringResource(R.string.settings_talkback_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedButton(
                            onClick = { showTalkBackInstructions = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = minTouch)
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_talkback_instructions))
                        }
                    }
                }
            }

            // 6. About & Privacy Section
            SectionHeader(title = stringResource(R.string.settings_section_about))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val versionText = if (ArabicFormatter.isArabicLocale(Locale.getDefault())) {
                        ArabicFormatter.toArabicDigits(BuildConfig.VERSION_NAME)
                    } else {
                        BuildConfig.VERSION_NAME
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.settings_about_version, versionText),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    HorizontalDivider()
                    DeveloperInfoSection(minTouch = minTouch)

                    HorizontalDivider()
                    AppOverviewAndDedicationSection(showSummaryHeading = true)

                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.settings_privacy_note),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showTalkBackInstructions) {
        AlertDialog(
            onDismissRequest = { showTalkBackInstructions = false },
            title = {
                Text(
                    text = stringResource(R.string.settings_talkback_instructions),
                    modifier = Modifier.semantics { heading() }
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.talkback_instructions_body),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { showTalkBackInstructions = false },
                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                ) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    if (showWirdTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = state.settings.quranWirdHour,
            initialMinute = state.settings.quranWirdMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showWirdTimePicker = false },
            title = {
                Text(
                    text = stringResource(R.string.settings_quran_wird_pick_time_title),
                    modifier = Modifier.semantics { heading() }
                )
            },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setQuranWirdTime(timePickerState.hour, timePickerState.minute)
                        showWirdTimePicker = false
                    },
                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showWirdTimePicker = false },
                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun SwitchSettingRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    val minTouch = minAccessibleTouchTarget()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = max(56.dp, minTouch))
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null
        )
    }
}
