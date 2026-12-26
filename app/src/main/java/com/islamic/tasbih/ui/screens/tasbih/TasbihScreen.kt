package com.islamic.tasbih.ui.screens.tasbih

import android.media.AudioAttributes
import android.media.SoundPool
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.islamic.tasbih.R
import com.islamic.tasbih.domain.util.ArabicFormatter
import com.islamic.tasbih.domain.util.DhikrSpeechError
import com.islamic.tasbih.domain.util.HapticFeedbackHelper
import com.islamic.tasbih.ui.components.GoalEditDialog
import com.islamic.tasbih.ui.components.ResetConfirmationDialog
import com.islamic.tasbih.ui.components.TasbihCounter
import com.islamic.tasbih.ui.theme.minAccessibleTouchTarget
import kotlinx.coroutines.flow.collectLatest
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TasbihScreen(
    onOpenSettings: () -> Unit,
    onNavigateToAdhkar: () -> Unit,
    viewModel: TasbihViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val locale = Locale.getDefault()
    val minTouch = minAccessibleTouchTarget()

    var showResetDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }

    // Low-latency SoundPool for optional bead click
    val soundPool = remember {
        SoundPool.Builder()
            .setMaxStreams(3)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
    }
    var clickSoundId by remember { mutableIntStateOf(0) }
    DisposableEffect(soundPool) {
        clickSoundId = soundPool.load(context, R.raw.tasbih_click, 1)
        onDispose { soundPool.release() }
    }

    val currentHapticEnabled by rememberUpdatedState(state.hapticEnabled)
    val goalReachedMsg = stringResource(R.string.tasbih_goal_reached_announcement)
    val ttsUnavailableMsg = stringResource(R.string.adhkar_tts_unavailable)
    val ttsArabicMissingMsg = stringResource(R.string.adhkar_tts_arabic_missing)

    DisposableEffect(viewModel) {
        onDispose { viewModel.stopSpeaking() }
    }

    LaunchedEffect(viewModel, ttsUnavailableMsg, ttsArabicMissingMsg) {
        viewModel.speechErrorEvents.collectLatest { err ->
            val msg = when (err) {
                DhikrSpeechError.ENGINE_UNAVAILABLE -> ttsUnavailableMsg
                DhikrSpeechError.ARABIC_VOICE_UNAVAILABLE -> ttsArabicMissingMsg
            }
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(viewModel, goalReachedMsg) {
        viewModel.goalReachedEvents.collectLatest {
            HapticFeedbackHelper.performGoalCelebration(
                context = context,
                hapticsEnabled = currentHapticEnabled
            )
            snackbarHostState.showSnackbar(goalReachedMsg)
        }
    }

    val formattedCount = ArabicFormatter.formatNumber(state.currentCount, locale)
    val formattedTarget = ArabicFormatter.formatNumber(state.targetCount, locale)
    val formattedToday = ArabicFormatter.formatNumber(state.todayTotal, locale)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.tasbih_title),
                        modifier = Modifier.semantics { heading() }
                    )
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.toggleSoundClick() },
                        modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                    ) {
                        Icon(
                            imageVector = if (state.soundEnabled) {
                                Icons.AutoMirrored.Outlined.VolumeUp
                            } else {
                                Icons.AutoMirrored.Outlined.VolumeOff
                            },
                            contentDescription = stringResource(
                                if (state.soundEnabled) R.string.tasbih_sound_on_cd
                                else R.string.tasbih_sound_off_cd
                            )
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
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Active Dhikr Header Card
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
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = state.activeDhikr?.text ?: stringResource(R.string.tasbih_free_mode),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = onNavigateToAdhkar,
                            label = { Text(stringResource(R.string.tasbih_choose_dhikr)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ListAlt,
                                    contentDescription = null
                                )
                            },
                            modifier = Modifier.defaultMinSize(minHeight = minTouch)
                        )

                        if (state.activeDhikr != null) {
                            AssistChip(
                                onClick = {
                                    HapticFeedbackHelper.performActionFeedback(
                                        haptic = haptic,
                                        hapticsEnabled = state.hapticEnabled
                                    )
                                    viewModel.toggleSpeakActiveDhikr()
                                },
                                label = {
                                    Text(
                                        stringResource(
                                            if (state.isSpeakingActiveDhikr) {
                                                R.string.tasbih_stop_dhikr_voice
                                            } else {
                                                R.string.tasbih_listen_dhikr
                                            }
                                        )
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (state.isSpeakingActiveDhikr) {
                                            Icons.Outlined.StopCircle
                                        } else {
                                            Icons.AutoMirrored.Outlined.VolumeUp
                                        },
                                        contentDescription = null
                                    )
                                },
                                colors = if (state.isSpeakingActiveDhikr) {
                                    AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        labelColor = MaterialTheme.colorScheme.onPrimary,
                                        leadingIconContentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    AssistChipDefaults.assistChipColors()
                                },
                                modifier = Modifier.defaultMinSize(minHeight = minTouch)
                            )

                            AssistChip(
                                onClick = {
                                    viewModel.stopSpeaking()
                                    HapticFeedbackHelper.performActionFeedback(
                                        haptic = haptic,
                                        hapticsEnabled = state.hapticEnabled
                                    )
                                    viewModel.selectActiveDhikr(null)
                                },
                                label = { Text(stringResource(R.string.tasbih_switch_to_free)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = null
                                    )
                                },
                                modifier = Modifier.defaultMinSize(minHeight = minTouch)
                            )
                        }
                    }
                }
            }

            // Primary Tappable Tasbih Counter Circle
            TasbihCounter(
                count = state.currentCount,
                target = state.targetCount,
                activeDhikrText = state.activeDhikr?.text,
                onIncrement = {
                    HapticFeedbackHelper.performTasbihTap(
                        context = context,
                        haptic = haptic,
                        hapticsEnabled = state.hapticEnabled,
                        enhancedAccessibilityMode = state.accessibilityMode
                    )
                    if (state.soundEnabled && clickSoundId != 0) {
                        soundPool.play(clickSoundId, 0.7f, 0.7f, 1, 0, 1.0f)
                    }
                    viewModel.increment()
                },
                onRequestReset = {
                    if (state.currentCount > 0) {
                        showResetDialog = true
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )

            Text(
                text = stringResource(R.string.tasbih_tap_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            // Goal reached indicator (never blocks further counting)
            if (state.currentCount >= state.targetCount) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.semantics {
                        liveRegion = LiveRegionMode.Polite
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.tasbih_goal_reached_badge),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Progress summary & today's total
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = stringResource(
                            R.string.adhkar_progress_text,
                            formattedCount,
                            formattedTarget
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = stringResource(R.string.tasbih_today_total, formattedToday),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // Action Buttons
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { showGoalDialog = true },
                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Flag,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.tasbih_change_goal))
                }

                FilledTonalButton(
                    onClick = {
                        if (state.currentCount > 0) {
                            showResetDialog = true
                        }
                    },
                    enabled = state.currentCount > 0,
                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.tasbih_reset))
                }
            }
        }
    }

    if (showResetDialog) {
        ResetConfirmationDialog(
            currentCount = state.currentCount,
            onConfirm = {
                showResetDialog = false
                HapticFeedbackHelper.performActionFeedback(
                    haptic = haptic,
                    hapticsEnabled = state.hapticEnabled
                )
                viewModel.resetCounter()
            },
            onDismiss = { showResetDialog = false }
        )
    }

    if (showGoalDialog) {
        GoalEditDialog(
            initialGoal = state.targetCount,
            onSave = { newGoal ->
                showGoalDialog = false
                viewModel.updateGoal(newGoal)
            },
            onDismiss = { showGoalDialog = false }
        )
    }
}
