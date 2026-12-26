package com.islamic.tasbih.ui.screens.reminders

import android.app.Activity
import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.IntentCompat
import com.islamic.tasbih.R
import com.islamic.tasbih.data.local.entity.Dhikr
import com.islamic.tasbih.data.local.entity.DhikrReminder
import com.islamic.tasbih.domain.model.AdhanSoundOption
import com.islamic.tasbih.domain.util.ArabicFormatter
import com.islamic.tasbih.domain.util.DhikrReminderCalculator
import com.islamic.tasbih.domain.util.HapticFeedbackHelper
import com.islamic.tasbih.notification.PrayerNotificationChannel
import com.islamic.tasbih.ui.theme.minAccessibleTouchTarget
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DhikrRemindersScreen(
    onBack: () -> Unit,
    viewModel: DhikrRemindersViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val minTouch = minAccessibleTouchTarget()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<DhikrReminder?>(null) }

    val savedMsg = stringResource(R.string.dhikr_reminder_saved_snackbar)
    val deletedMsg = stringResource(R.string.dhikr_reminder_deleted_snackbar)
    val testSentMsg = stringResource(R.string.dhikr_reminder_test_sent)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.dhikr_reminders_title),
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.dhikr_reminders_add_cd)
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { paddingValues ->
        if (state.reminders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Alarm,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.height(52.dp)
                    )
                    Text(
                        text = stringResource(R.string.dhikr_reminders_empty_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.dhikr_reminders_empty_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.dhikr_reminder_dialog_add))
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.reminders, key = { it.id }) { reminder ->
                    DhikrReminderCard(
                        reminder = reminder,
                        onToggleEnabled = { enabled ->
                            HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                            viewModel.toggleEnabled(reminder, enabled)
                        },
                        onTestNow = {
                            HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                            viewModel.testReminderNow(context, reminder)
                            scope.launch { snackbarHostState.showSnackbar(testSentMsg) }
                        },
                        onEdit = { editingReminder = reminder },
                        onDelete = {
                            HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                            viewModel.deleteReminder(reminder)
                            scope.launch { snackbarHostState.showSnackbar(deletedMsg) }
                        }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditDhikrReminderDialog(
            existing = null,
            availableAdhkar = state.availableAdhkar,
            onSave = { title, text, hour, minute, repeats, interval, daysMask, soundMode, soundUri, soundTitle ->
                showAddDialog = false
                viewModel.saveReminder(
                    existing = null,
                    title = title,
                    dhikrText = text,
                    startHour = hour,
                    startMinute = minute,
                    repeatCountPerDay = repeats,
                    intervalMinutes = interval,
                    daysOfWeekMask = daysMask,
                    soundMode = soundMode,
                    customSoundUri = soundUri,
                    customSoundTitle = soundTitle
                )
                scope.launch { snackbarHostState.showSnackbar(savedMsg) }
            },
            onDismiss = { showAddDialog = false }
        )
    }

    editingReminder?.let { target ->
        AddEditDhikrReminderDialog(
            existing = target,
            availableAdhkar = state.availableAdhkar,
            onSave = { title, text, hour, minute, repeats, interval, daysMask, soundMode, soundUri, soundTitle ->
                editingReminder = null
                viewModel.saveReminder(
                    existing = target,
                    title = title,
                    dhikrText = text,
                    startHour = hour,
                    startMinute = minute,
                    repeatCountPerDay = repeats,
                    intervalMinutes = interval,
                    daysOfWeekMask = daysMask,
                    soundMode = soundMode,
                    customSoundUri = soundUri,
                    customSoundTitle = soundTitle
                )
                scope.launch { snackbarHostState.showSnackbar(savedMsg) }
            },
            onDismiss = { editingReminder = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DhikrReminderCard(
    reminder: DhikrReminder,
    onToggleEnabled: (Boolean) -> Unit,
    onTestNow: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val locale = Locale.getDefault()
    val minTouch = minAccessibleTouchTarget()
    val dailyTimes = remember(
        reminder.startHour,
        reminder.startMinute,
        reminder.repeatCountPerDay,
        reminder.intervalMinutes
    ) {
        DhikrReminderCalculator.dailyTriggerTimes(
            startHour = reminder.startHour,
            startMinute = reminder.startMinute,
            repeatCountPerDay = reminder.repeatCountPerDay,
            intervalMinutes = reminder.intervalMinutes
        )
    }
    val timesPreview = dailyTimes.joinToString(" • ") { formatLocalTime(it, locale) }
    val daysSummary = formatDaysSummary(reminder.daysOfWeekMask)
    val repeatSummary = if (reminder.repeatCountPerDay <= 1) {
        stringResource(R.string.dhikr_reminder_repeats_once)
    } else {
        stringResource(
            R.string.dhikr_reminder_repeats_value,
            ArabicFormatter.formatNumber(reminder.repeatCountPerDay, locale)
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (reminder.isEnabled) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = reminder.title.ifBlank {
                            stringResource(R.string.notif_dhikr_reminder_default_title)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = reminder.dhikrText,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = reminder.isEnabled,
                    onCheckedChange = onToggleEnabled
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = repeatSummary,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = daysSummary,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = soundSummaryLabel(
                            soundMode = reminder.soundMode,
                            customSoundTitle = reminder.customSoundTitle
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.dhikr_reminder_times_preview, timesPreview),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AssistChip(
                    onClick = onTestNow,
                    leadingIcon = {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null)
                    },
                    label = { Text(stringResource(R.string.dhikr_reminder_test_now)) },
                    modifier = Modifier.defaultMinSize(minHeight = minTouch)
                )
                AssistChip(
                    onClick = onEdit,
                    leadingIcon = {
                        Icon(Icons.Outlined.Edit, contentDescription = null)
                    },
                    label = { Text(stringResource(R.string.edit)) },
                    modifier = Modifier.defaultMinSize(minHeight = minTouch)
                )
                AssistChip(
                    onClick = onDelete,
                    leadingIcon = {
                        Icon(Icons.Outlined.Delete, contentDescription = null)
                    },
                    label = { Text(stringResource(R.string.delete)) },
                    modifier = Modifier.defaultMinSize(minHeight = minTouch)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddEditDhikrReminderDialog(
    existing: DhikrReminder?,
    availableAdhkar: List<Dhikr>,
    onSave: (
        title: String,
        dhikrText: String,
        startHour: Int,
        startMinute: Int,
        repeatCountPerDay: Int,
        intervalMinutes: Int,
        daysOfWeekMask: Int,
        soundMode: String,
        customSoundUri: String?,
        customSoundTitle: String?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val locale = Locale.getDefault()
    val minTouch = minAccessibleTouchTarget()

    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var dhikrText by remember { mutableStateOf(existing?.dhikrText.orEmpty()) }
    var startHour by remember { mutableIntStateOf(existing?.startHour ?: 8) }
    var startMinute by remember { mutableIntStateOf(existing?.startMinute ?: 0) }
    var repeatCount by remember { mutableIntStateOf(existing?.repeatCountPerDay ?: 1) }
    var intervalMinutes by remember { mutableIntStateOf(existing?.intervalMinutes ?: 120) }
    var daysMask by remember { mutableIntStateOf(existing?.daysOfWeekMask ?: DhikrReminder.ALL_DAYS_MASK) }
    var soundMode by remember { mutableStateOf(existing?.soundMode ?: DhikrReminder.SOUND_SYSTEM_DEFAULT) }
    var customSoundUri by remember { mutableStateOf(existing?.customSoundUri) }
    var customSoundTitle by remember { mutableStateOf(existing?.customSoundTitle) }

    var showTextError by remember { mutableStateOf(false) }
    var showDaysError by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var previewRingtone by remember { mutableStateOf<Ringtone?>(null) }
    var isPreviewing by remember { mutableStateOf(false) }

    fun stopPreview() {
        runCatching { previewRingtone?.stop() }
        previewRingtone = null
        isPreviewing = false
    }

    DisposableEffect(Unit) {
        onDispose { stopPreview() }
    }

    val ringtonePickerTitle = stringResource(R.string.dhikr_reminder_ringtone_picker_title)
    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri = result.data?.let {
                IntentCompat.getParcelableExtra(
                    it,
                    RingtoneManager.EXTRA_RINGTONE_PICKED_URI,
                    Uri::class.java
                )
            }
            if (pickedUri != null) {
                val resolvedTitle = runCatching {
                    RingtoneManager.getRingtone(context, pickedUri)?.getTitle(context)
                }.getOrNull()
                soundMode = DhikrReminder.SOUND_CUSTOM_URI
                customSoundUri = pickedUri.toString()
                customSoundTitle = resolvedTitle
            }
        }
    }

    fun launchRingtonePicker() {
        stopPreview()
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, ringtonePickerTitle)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            val existingUri = customSoundUri?.takeIf { it.isNotBlank() }
                ?.let { runCatching { Uri.parse(it) }.getOrNull() }
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
        }
        runCatching { ringtonePickerLauncher.launch(intent) }
    }

    fun togglePreview() {
        if (isPreviewing) {
            stopPreview()
            return
        }
        val uri: Uri? = when (soundMode) {
            DhikrReminder.SOUND_SILENT -> null
            DhikrReminder.SOUND_APP_CHIME ->
                PrayerNotificationChannel.soundUri(context, AdhanSoundOption.SHORT_CHIME)
            DhikrReminder.SOUND_CUSTOM_URI ->
                customSoundUri?.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
        if (uri != null) {
            runCatching {
                val r = RingtoneManager.getRingtone(context, uri)
                if (r != null) {
                    previewRingtone = r
                    r.play()
                    isPreviewing = true
                }
            }
        }
    }

    val previewTimes = remember(startHour, startMinute, repeatCount, intervalMinutes) {
        DhikrReminderCalculator.dailyTriggerTimes(
            startHour = startHour,
            startMinute = startMinute,
            repeatCountPerDay = repeatCount,
            intervalMinutes = intervalMinutes
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (existing == null) R.string.dhikr_reminder_dialog_add
                    else R.string.dhikr_reminder_dialog_edit
                ),
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Quick pick from existing Adhkar
                if (availableAdhkar.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.dhikr_reminder_pick_existing),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(availableAdhkar, key = { it.id }) { dhikr ->
                            FilterChip(
                                selected = dhikrText.trim() == dhikr.text.trim(),
                                onClick = {
                                    dhikrText = dhikr.text
                                    showTextError = false
                                },
                                label = {
                                    Text(
                                        text = dhikr.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(160.dp)
                                    )
                                },
                                modifier = Modifier.defaultMinSize(minHeight = minTouch)
                            )
                        }
                    }
                }

                // Custom or selected Dhikr text shown in notification
                OutlinedTextField(
                    value = dhikrText,
                    onValueChange = {
                        dhikrText = it
                        showTextError = false
                    },
                    label = { Text(stringResource(R.string.dhikr_reminder_text_label)) },
                    placeholder = { Text(stringResource(R.string.dhikr_reminder_text_placeholder)) },
                    isError = showTextError,
                    supportingText = if (showTextError) {
                        { Text(stringResource(R.string.dhikr_reminder_text_error)) }
                    } else null,
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                // Optional alarm title
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.dhikr_reminder_title_label)) },
                    placeholder = { Text(stringResource(R.string.dhikr_reminder_title_placeholder)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Start time selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.dhikr_reminder_start_time_label),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = formatLocalTime(LocalTime.of(startHour, startMinute), locale),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    ) {
                        Icon(Icons.Outlined.AccessTime, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.dhikr_reminder_change_time))
                    }
                }

                // Daily repeat count (1..24) with stepper + presets
                Text(
                    text = stringResource(R.string.dhikr_reminder_repeats_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (repeatCount > DhikrReminderCalculator.MIN_REPEATS_PER_DAY) {
                                repeatCount--
                            }
                        },
                        modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                    ) {
                        Icon(Icons.Outlined.Remove, contentDescription = "-")
                    }
                    Text(
                        text = if (repeatCount <= 1) {
                            stringResource(R.string.dhikr_reminder_repeats_once)
                        } else {
                            stringResource(
                                R.string.dhikr_reminder_repeats_value,
                                ArabicFormatter.formatNumber(repeatCount, locale)
                            )
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(
                        onClick = {
                            if (repeatCount < DhikrReminderCalculator.MAX_REPEATS_PER_DAY) {
                                repeatCount++
                            }
                        },
                        modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "+")
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DhikrReminderCalculator.supportedRepeatPresets.forEach { preset ->
                        FilterChip(
                            selected = repeatCount == preset,
                            onClick = { repeatCount = preset },
                            label = { Text(ArabicFormatter.formatNumber(preset, locale)) },
                            modifier = Modifier.defaultMinSize(minHeight = minTouch)
                        )
                    }
                }

                // Interval selector when repeating multiple times per day
                if (repeatCount > 1) {
                    Text(
                        text = stringResource(R.string.dhikr_reminder_interval_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DhikrReminderCalculator.supportedIntervalMinutes.forEach { mins ->
                            FilterChip(
                                selected = intervalMinutes == mins,
                                onClick = { intervalMinutes = mins },
                                label = { Text(intervalLabel(mins)) },
                                modifier = Modifier.defaultMinSize(minHeight = minTouch)
                            )
                        }
                    }
                }

                // Live preview of scheduled daily trigger times
                Text(
                    text = stringResource(
                        R.string.dhikr_reminder_times_preview,
                        previewTimes.joinToString(" • ") { formatLocalTime(it, locale) }
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )

                // Days of week selector
                Text(
                    text = stringResource(R.string.dhikr_reminder_days_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = {
                            daysMask = DhikrReminder.ALL_DAYS_MASK
                            showDaysError = false
                        },
                        label = { Text(stringResource(R.string.dhikr_reminder_days_everyday)) },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    )
                    AssistChip(
                        onClick = {
                            daysMask = DhikrReminderCalculator.dayBit(DayOfWeek.FRIDAY)
                            showDaysError = false
                        },
                        label = { Text(stringResource(R.string.dhikr_reminder_days_friday)) },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DhikrReminderCalculator.orderedDaysOfWeek.forEach { day ->
                        val selected = DhikrReminderCalculator.isDaySelected(daysMask, day)
                        val fullLabel = dayFullName(day)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                daysMask = DhikrReminderCalculator.toggleDay(daysMask, day)
                                showDaysError = false
                            },
                            label = { Text(dayShortName(day)) },
                            modifier = Modifier
                                .defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                                .semantics { contentDescription = fullLabel }
                        )
                    }
                }
                if (showDaysError) {
                    Text(
                        text = stringResource(R.string.dhikr_reminder_days_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                // Alarm ringtone / tone customization
                Text(
                    text = stringResource(R.string.dhikr_reminder_sound_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = soundMode == DhikrReminder.SOUND_SYSTEM_DEFAULT,
                        onClick = {
                            stopPreview()
                            soundMode = DhikrReminder.SOUND_SYSTEM_DEFAULT
                        },
                        label = { Text(stringResource(R.string.dhikr_reminder_sound_default)) },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    )
                    FilterChip(
                        selected = soundMode == DhikrReminder.SOUND_APP_CHIME,
                        onClick = {
                            stopPreview()
                            soundMode = DhikrReminder.SOUND_APP_CHIME
                        },
                        label = { Text(stringResource(R.string.dhikr_reminder_sound_chime)) },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    )
                    FilterChip(
                        selected = soundMode == DhikrReminder.SOUND_CUSTOM_URI,
                        onClick = { launchRingtonePicker() },
                        leadingIcon = { Icon(Icons.Outlined.MusicNote, contentDescription = null) },
                        label = {
                            Text(
                                text = if (soundMode == DhikrReminder.SOUND_CUSTOM_URI &&
                                    !customSoundTitle.isNullOrBlank()
                                ) {
                                    customSoundTitle!!
                                } else {
                                    stringResource(R.string.dhikr_reminder_sound_custom)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    )
                    FilterChip(
                        selected = soundMode == DhikrReminder.SOUND_SILENT,
                        onClick = {
                            stopPreview()
                            soundMode = DhikrReminder.SOUND_SILENT
                        },
                        label = { Text(stringResource(R.string.dhikr_reminder_sound_silent)) },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { launchRingtonePicker() },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    ) {
                        Icon(Icons.Outlined.MusicNote, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.dhikr_reminder_pick_ringtone))
                    }
                    if (soundMode != DhikrReminder.SOUND_SILENT) {
                        AssistChip(
                            onClick = { togglePreview() },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isPreviewing) {
                                        Icons.Outlined.StopCircle
                                    } else {
                                        Icons.Outlined.PlayArrow
                                    },
                                    contentDescription = null
                                )
                            },
                            label = {
                                Text(
                                    stringResource(
                                        if (isPreviewing) R.string.dhikr_reminder_stop_preview
                                        else R.string.dhikr_reminder_preview_tone
                                    )
                                )
                            },
                            modifier = Modifier.defaultMinSize(minHeight = minTouch)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = dhikrText.trim()
                    if (trimmed.isEmpty()) {
                        showTextError = true
                        return@TextButton
                    }
                    if (daysMask == 0) {
                        showDaysError = true
                        return@TextButton
                    }
                    stopPreview()
                    onSave(
                        title,
                        trimmed,
                        startHour,
                        startMinute,
                        repeatCount,
                        intervalMinutes,
                        daysMask,
                        soundMode,
                        customSoundUri,
                        customSoundTitle
                    )
                },
                modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    stopPreview()
                    onDismiss()
                },
                modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    )

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = startHour,
            initialMinute = startMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.dhikr_reminder_start_time_label)) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        startHour = timePickerState.hour
                        startMinute = timePickerState.minute
                        showTimePicker = false
                    },
                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                ) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showTimePicker = false },
                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

private fun formatLocalTime(time: LocalTime, locale: Locale): String {
    val raw = String.format(Locale.US, "%02d:%02d", time.hour, time.minute)
    return ArabicFormatter.formatTimeDisplay(raw, locale)
}

@Composable
private fun intervalLabel(minutes: Int): String = when (minutes) {
    30 -> stringResource(R.string.dhikr_reminder_interval_30m)
    60 -> stringResource(R.string.dhikr_reminder_interval_60m)
    120 -> stringResource(R.string.dhikr_reminder_interval_120m)
    180 -> stringResource(R.string.dhikr_reminder_interval_180m)
    else -> stringResource(R.string.dhikr_reminder_interval_240m)
}

@Composable
private fun dayShortName(day: DayOfWeek): String = when (day) {
    DayOfWeek.SATURDAY -> stringResource(R.string.day_short_sat)
    DayOfWeek.SUNDAY -> stringResource(R.string.day_short_sun)
    DayOfWeek.MONDAY -> stringResource(R.string.day_short_mon)
    DayOfWeek.TUESDAY -> stringResource(R.string.day_short_tue)
    DayOfWeek.WEDNESDAY -> stringResource(R.string.day_short_wed)
    DayOfWeek.THURSDAY -> stringResource(R.string.day_short_thu)
    DayOfWeek.FRIDAY -> stringResource(R.string.day_short_fri)
}

@Composable
private fun dayFullName(day: DayOfWeek): String = when (day) {
    DayOfWeek.SATURDAY -> stringResource(R.string.day_full_sat)
    DayOfWeek.SUNDAY -> stringResource(R.string.day_full_sun)
    DayOfWeek.MONDAY -> stringResource(R.string.day_full_mon)
    DayOfWeek.TUESDAY -> stringResource(R.string.day_full_tue)
    DayOfWeek.WEDNESDAY -> stringResource(R.string.day_full_wed)
    DayOfWeek.THURSDAY -> stringResource(R.string.day_full_thu)
    DayOfWeek.FRIDAY -> stringResource(R.string.day_full_fri)
}

@Composable
private fun formatDaysSummary(mask: Int): String {
    if (mask == DhikrReminder.ALL_DAYS_MASK) {
        return stringResource(R.string.dhikr_reminder_days_everyday)
    }
    val selected = DhikrReminderCalculator.orderedDaysOfWeek.filter {
        DhikrReminderCalculator.isDaySelected(mask, it)
    }
    if (selected.isEmpty()) return "-"
    val names = selected.map { dayFullName(it) }
    return names.joinToString("، ")
}

@Composable
private fun soundSummaryLabel(soundMode: String, customSoundTitle: String?): String = when (soundMode) {
    DhikrReminder.SOUND_APP_CHIME -> stringResource(R.string.dhikr_reminder_sound_chime)
    DhikrReminder.SOUND_SILENT -> stringResource(R.string.dhikr_reminder_sound_silent)
    DhikrReminder.SOUND_CUSTOM_URI -> customSoundTitle?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.dhikr_reminder_sound_custom)
    else -> stringResource(R.string.dhikr_reminder_sound_default)
}
