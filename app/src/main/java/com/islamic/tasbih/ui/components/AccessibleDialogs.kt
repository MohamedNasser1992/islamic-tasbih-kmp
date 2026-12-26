package com.islamic.tasbih.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.islamic.tasbih.R
import com.islamic.tasbih.domain.model.FallbackCity
import com.islamic.tasbih.domain.util.ArabicFormatter
import com.islamic.tasbih.domain.util.PresetCities
import com.islamic.tasbih.ui.theme.minAccessibleTouchTarget
import java.util.Locale

@Composable
fun ResetConfirmationDialog(
    currentCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val formattedCount = ArabicFormatter.formatNumber(currentCount, Locale.getDefault())
    val minTouch = minAccessibleTouchTarget()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.tasbih_reset_dialog_title),
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Text(text = stringResource(R.string.tasbih_reset_dialog_message, formattedCount))
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
            ) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun GoalEditDialog(
    initialGoal: Int,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember(initialGoal) { mutableStateOf(initialGoal.toString()) }
    var showError by remember { mutableStateOf(false) }
    val minTouch = minAccessibleTouchTarget()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.tasbih_goal_dialog_title),
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        showError = false
                    },
                    label = { Text(stringResource(R.string.tasbih_goal_dialog_hint)) },
                    singleLine = true,
                    isError = showError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                if (showError) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.tasbih_goal_invalid),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = ArabicFormatter.parseFlexibleInt(input)
                    if (parsed != null && parsed in 1..999) {
                        onSave(parsed)
                    } else {
                        showError = true
                    }
                },
                modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun CityPickerDialog(
    selectedCityId: String?,
    onSelectCity: (FallbackCity?) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val isArabic = ArabicFormatter.isArabicLocale(Locale.getDefault())
    val minTouch = minAccessibleTouchTarget()
    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) PresetCities.all
        else PresetCities.all.filter {
            it.nameAr.contains(q, ignoreCase = true) ||
                it.nameEn.lowercase().contains(q) ||
                it.countryEn.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.prayer_city_picker_title),
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.prayer_city_search_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    if (selectedCityId != null) {
                        item(key = "use_device_gps") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = minTouch)
                                    .clickable(role = Role.Button) {
                                        onSelectCity(null)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.prayer_location_current),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            HorizontalDivider()
                        }
                    }

                    items(filtered, key = { it.id }) { city ->
                        val title = if (isArabic) city.nameAr else city.nameEn
                        val isSelected = city.id == selectedCityId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = minTouch)
                                .clickable(role = Role.Button) {
                                    onSelectCity(city)
                                }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = city.countryEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider()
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

