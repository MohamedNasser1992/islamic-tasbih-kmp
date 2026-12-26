package com.islamic.tasbih.ui.screens.adhkar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.islamic.tasbih.R
import com.islamic.tasbih.data.local.entity.Dhikr
import com.islamic.tasbih.domain.model.AdhkarCategory
import com.islamic.tasbih.domain.util.ArabicFormatter
import com.islamic.tasbih.domain.util.DhikrSpeechError
import com.islamic.tasbih.domain.util.HapticFeedbackHelper
import com.islamic.tasbih.ui.theme.minAccessibleTouchTarget
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdhkarScreen(
    onOpenSettings: () -> Unit,
    onOpenReminders: () -> Unit = {},
    onDhikrSelectedForTasbih: () -> Unit,
    viewModel: AdhkarViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val minTouch = minAccessibleTouchTarget()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingDhikr by remember { mutableStateOf<Dhikr?>(null) }
    var pendingConfirmDelete by remember { mutableStateOf<Dhikr?>(null) }
    var pendingConfirmReset by remember { mutableStateOf<Dhikr?>(null) }

    val deletedMsg = stringResource(R.string.adhkar_deleted_snackbar)
    val undoLabel = stringResource(R.string.undo)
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
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Long)
        }
    }

    val executeDeleteWithUndo: (Dhikr) -> Unit = { dhikr ->
        HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
        viewModel.deleteDhikr(dhikr)
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = deletedMsg,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.restoreDeletedDhikr(dhikr)
            }
        }
    }

    val requestDelete: (Dhikr) -> Unit = { dhikr ->
        if (state.accessibilityMode) {
            pendingConfirmDelete = dhikr
        } else {
            executeDeleteWithUndo(dhikr)
        }
    }

    val requestResetProgress: (Dhikr) -> Unit = { dhikr ->
        if (state.accessibilityMode && dhikr.currentCount > 0) {
            pendingConfirmReset = dhikr
        } else {
            HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
            viewModel.resetDhikrProgress(dhikr.id)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.adhkar_title),
                        modifier = Modifier.semantics { heading() }
                    )
                },
                actions = {
                    IconButton(
                        onClick = onOpenReminders,
                        modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Alarm,
                            contentDescription = stringResource(R.string.dhikr_reminders_open_cd)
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.adhkar_add_cd)
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Category Filter Chips (>= 48dp touch height)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AdhkarCategory.entries, key = { it.key }) { category ->
                    FilterChip(
                        selected = state.selectedCategory == category,
                        onClick = { viewModel.selectCategory(category) },
                        label = { Text(stringResource(category.labelRes)) },
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    )
                }
            }

            // Accessible quick toggle for voice reading on tap
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FilterChip(
                    selected = state.speakOnTap,
                    onClick = {
                        HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                        viewModel.setSpeakOnTap(!state.speakOnTap)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = null
                        )
                    },
                    label = { Text(stringResource(R.string.adhkar_tap_to_listen_banner)) },
                    modifier = Modifier.defaultMinSize(minHeight = minTouch)
                )

                if (state.speakingDhikrId != null) {
                    AssistChip(
                        onClick = {
                            HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                            viewModel.stopSpeaking()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.StopCircle,
                                contentDescription = null
                            )
                        },
                        label = { Text(stringResource(R.string.adhkar_stop_listening)) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            labelColor = MaterialTheme.colorScheme.onErrorContainer,
                            leadingIconContentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                    )
                }
            }

            if (state.items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.adhkar_empty_state),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.items, key = { it.id }) { dhikr ->
                        val currentDhikr by rememberUpdatedState(dhikr)
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart ||
                                    value == SwipeToDismissBoxValue.StartToEnd
                                ) {
                                    if (state.accessibilityMode) {
                                        pendingConfirmDelete = currentDhikr
                                        false
                                    } else {
                                        executeDeleteWithUndo(currentDhikr)
                                        true
                                    }
                                } else {
                                    false
                                }
                            }
                        )
                        LaunchedEffect(dhikr.id) {
                            if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
                                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                            }
                        }

                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 20.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        ) {
                            DhikrRowCard(
                                dhikr = dhikr,
                                isActive = dhikr.id == state.activeDhikrId,
                                isSpeaking = dhikr.id == state.speakingDhikrId,
                                speakOnTap = state.speakOnTap,
                                onToggleSpeak = {
                                    HapticFeedbackHelper.performActionFeedback(
                                        haptic = haptic,
                                        hapticsEnabled = state.hapticEnabled
                                    )
                                    viewModel.toggleSpeakDhikr(dhikr)
                                },
                                onSelect = {
                                    viewModel.stopSpeaking()
                                    HapticFeedbackHelper.performActionFeedback(
                                        haptic = haptic,
                                        hapticsEnabled = state.hapticEnabled
                                    )
                                    viewModel.selectActiveDhikr(dhikr.id)
                                    onDhikrSelectedForTasbih()
                                },
                                onEdit = { editingDhikr = dhikr },
                                onReset = { requestResetProgress(dhikr) },
                                onDelete = { requestDelete(dhikr) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditDhikrDialog(
            existing = null,
            onSave = { text, target, category ->
                showAddDialog = false
                viewModel.addDhikr(text, target, category)
            },
            onDismiss = { showAddDialog = false }
        )
    }

    editingDhikr?.let { targetDhikr ->
        AddEditDhikrDialog(
            existing = targetDhikr,
            onSave = { text, target, category ->
                editingDhikr = null
                viewModel.updateDhikr(targetDhikr, text, target, category)
            },
            onDismiss = { editingDhikr = null }
        )
    }

    pendingConfirmDelete?.let { targetDhikr ->
        AlertDialog(
            onDismissRequest = { pendingConfirmDelete = null },
            title = {
                Text(
                    text = stringResource(R.string.adhkar_delete_confirm_title),
                    modifier = Modifier.semantics { heading() }
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.adhkar_delete_confirm_message, targetDhikr.text)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingConfirmDelete = null
                        executeDeleteWithUndo(targetDhikr)
                    },
                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingConfirmDelete = null },
                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    pendingConfirmReset?.let { targetDhikr ->
        AlertDialog(
            onDismissRequest = { pendingConfirmReset = null },
            title = {
                Text(
                    text = stringResource(R.string.adhkar_reset_confirm_title),
                    modifier = Modifier.semantics { heading() }
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.adhkar_reset_confirm_message, targetDhikr.text)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingConfirmReset = null
                        HapticFeedbackHelper.performActionFeedback(haptic, state.hapticEnabled)
                        viewModel.resetDhikrProgress(targetDhikr.id)
                    },
                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                ) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingConfirmReset = null },
                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun DhikrRowCard(
    dhikr: Dhikr,
    isActive: Boolean,
    isSpeaking: Boolean,
    speakOnTap: Boolean,
    onToggleSpeak: () -> Unit,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onReset: () -> Unit,
    onDelete: () -> Unit
) {
    val locale = Locale.getDefault()
    val category = AdhkarCategory.fromKey(dhikr.category)
    val categoryLabel = stringResource(category.labelRes)
    val countFormatted = ArabicFormatter.formatNumber(dhikr.currentCount, locale)
    val targetFormatted = ArabicFormatter.formatNumber(dhikr.targetCount, locale)

    val rowCd = if (isActive) {
        stringResource(
            R.string.adhkar_row_active_cd,
            dhikr.text,
            categoryLabel,
            countFormatted,
            targetFormatted
        )
    } else {
        stringResource(
            R.string.adhkar_row_cd,
            dhikr.text,
            categoryLabel,
            countFormatted,
            targetFormatted
        )
    }

    val listenActionLabel = stringResource(
        if (isSpeaking) R.string.adhkar_stop_listening else R.string.adhkar_listen
    )
    val listenButtonCd = if (isSpeaking) {
        stringResource(R.string.adhkar_stop_listening_cd)
    } else {
        stringResource(R.string.adhkar_listen_cd, dhikr.text)
    }
    val useInTasbihCd = stringResource(R.string.adhkar_use_in_tasbih_cd, dhikr.text)
    val editLabel = stringResource(R.string.edit)
    val deleteLabel = stringResource(R.string.delete)
    val selectLabel = stringResource(R.string.adhkar_select_action)

    var menuExpanded by remember { mutableStateOf(false) }
    val minTouch = minAccessibleTouchTarget()

    val safeTarget = dhikr.targetCount.coerceAtLeast(1)
    val progress = (dhikr.currentCount.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        border = if (isSpeaking) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = minTouch)
                        .semantics(mergeDescendants = true) {
                            contentDescription = rowCd
                            role = Role.Button
                            customActions = listOf(
                                CustomAccessibilityAction(listenActionLabel) { onToggleSpeak(); true },
                                CustomAccessibilityAction(selectLabel) { onSelect(); true },
                                CustomAccessibilityAction(editLabel) { onEdit(); true },
                                CustomAccessibilityAction(deleteLabel) { onDelete(); true }
                            )
                        }
                        .combinedClickable(
                            onClick = if (speakOnTap) onToggleSpeak else onSelect,
                            onLongClick = onEdit
                        )
                ) {
                    Text(
                        text = dhikr.text,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isActive) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = categoryLabel,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        if (isActive) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.height(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.adhkar_active_badge),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }

                        Text(
                            text = stringResource(
                                R.string.adhkar_progress_text,
                                countFormatted,
                                targetFormatted
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isActive) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = stringResource(R.string.adhkar_more_options_cd)
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(listenActionLabel) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isSpeaking) {
                                        Icons.Outlined.StopCircle
                                    } else {
                                        Icons.AutoMirrored.Outlined.VolumeUp
                                    },
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onToggleSpeak()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(selectLabel) },
                            leadingIcon = {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onSelect()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(editLabel) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Edit, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.adhkar_reset_progress)) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Refresh, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onReset()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(deleteLabel) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Delete, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Accessible quick actions: Listen aloud + Select for Tasbih (scales cleanly at 200% font)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(end = 10.dp)
            ) {
                AssistChip(
                    onClick = onToggleSpeak,
                    leadingIcon = {
                        Icon(
                            imageVector = if (isSpeaking) {
                                Icons.Outlined.StopCircle
                            } else {
                                Icons.AutoMirrored.Outlined.VolumeUp
                            },
                            contentDescription = null
                        )
                    },
                    label = { Text(listenActionLabel) },
                    colors = if (isSpeaking) {
                        AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            labelColor = MaterialTheme.colorScheme.onPrimary,
                            leadingIconContentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        AssistChipDefaults.assistChipColors()
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = minTouch)
                        .semantics { contentDescription = listenButtonCd }
                )

                AssistChip(
                    onClick = onSelect,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null
                        )
                    },
                    label = { Text(stringResource(R.string.adhkar_use_in_tasbih)) },
                    modifier = Modifier
                        .defaultMinSize(minHeight = minTouch)
                        .semantics { contentDescription = useInTasbihCd }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditDhikrDialog(
    existing: Dhikr?,
    onSave: (text: String, target: Int, category: AdhkarCategory) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(existing) { mutableStateOf(existing?.text.orEmpty()) }
    var targetInput by remember(existing) {
        mutableStateOf(existing?.targetCount?.toString() ?: "")
    }
    var category by remember(existing) {
        mutableStateOf(
            existing?.let { AdhkarCategory.fromKey(it.category) } ?: AdhkarCategory.CUSTOM
        )
    }
    var textError by remember { mutableStateOf(false) }
    var targetError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (existing == null) R.string.adhkar_add_title else R.string.adhkar_edit_title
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
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        textError = false
                    },
                    label = { Text(stringResource(R.string.adhkar_text_label)) },
                    placeholder = { Text(stringResource(R.string.adhkar_text_hint)) },
                    minLines = 2,
                    maxLines = 5,
                    isError = textError,
                    supportingText = if (textError) {
                        { Text(stringResource(R.string.adhkar_text_required)) }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = targetInput,
                    onValueChange = {
                        targetInput = it
                        targetError = false
                    },
                    label = { Text(stringResource(R.string.adhkar_target_label)) },
                    placeholder = { Text(stringResource(R.string.adhkar_target_hint)) },
                    singleLine = true,
                    isError = targetError,
                    supportingText = if (targetError) {
                        { Text(stringResource(R.string.adhkar_target_invalid)) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = stringResource(R.string.adhkar_category_label),
                    style = MaterialTheme.typography.labelLarge
                )

                val minTouch = minAccessibleTouchTarget()
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdhkarCategory.selectableCategories.forEach { option ->
                        FilterChip(
                            selected = category == option,
                            onClick = { category = option },
                            label = { Text(stringResource(option.labelRes)) },
                            modifier = Modifier.defaultMinSize(minHeight = minTouch)
                        )
                    }
                }
            }
        },
        confirmButton = {
            val minTouch = minAccessibleTouchTarget()
            TextButton(
                onClick = {
                    val trimmed = text.trim()
                    if (trimmed.isEmpty()) {
                        textError = true
                        return@TextButton
                    }
                    val parsedTarget = if (targetInput.trim().isEmpty()) {
                        33
                    } else {
                        ArabicFormatter.parseFlexibleInt(targetInput)
                    }
                    if (parsedTarget == null || parsedTarget !in 1..9999) {
                        targetError = true
                        return@TextButton
                    }
                    onSave(trimmed, parsedTarget, category)
                },
                modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            val minTouch = minAccessibleTouchTarget()
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

