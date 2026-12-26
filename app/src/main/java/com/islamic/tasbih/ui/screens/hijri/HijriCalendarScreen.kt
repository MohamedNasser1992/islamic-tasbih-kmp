package com.islamic.tasbih.ui.screens.hijri

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.islamic.tasbih.R
import com.islamic.tasbih.domain.util.ArabicFormatter
import com.islamic.tasbih.ui.theme.minAccessibleTouchTarget
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HijriCalendarScreen(
    onOpenSettings: () -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: HijriViewModel = hiltViewModel()
) {
    val hijri by viewModel.hijriState.collectAsStateWithLifecycle()
    val locale = Locale.getDefault()
    val isArabic = ArabicFormatter.isArabicLocale(locale)

    val dayFormatted = ArabicFormatter.formatNumber(hijri.day, locale)
    val yearFormatted = ArabicFormatter.formatNumber(hijri.year, locale)
    val monthName = if (isArabic) hijri.monthNameAr else hijri.monthNameEn
    val hijriFull = "$dayFormatted $monthName $yearFormatted ${stringResource(R.string.hijri_year_suffix)}"
    val gregorianFormatted = ArabicFormatter.formatGregorianDate(hijri.gregorianDate, locale)
    val cardCd = stringResource(R.string.hijri_date_cd, hijriFull, gregorianFormatted)
    val minTouch = minAccessibleTouchTarget()

    val offsetValues = listOf(-2, -1, 0, 1, 2)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.hijri_title),
                        modifier = Modifier.semantics { heading() }
                    )
                },
                navigationIcon = {
                    if (onBack != null) {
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
                },
                actions = {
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Main Hijri + Gregorian Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        contentDescription = cardCd
                    },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Text(
                        text = dayFormatted,
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "$monthName $yearFormatted ${stringResource(R.string.hijri_year_suffix)}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center
                    )

                    if (hijri.dayOffset != 0) {
                        val absOffsetStr = ArabicFormatter.formatNumber(abs(hijri.dayOffset), locale)
                        val adjustedText = if (hijri.dayOffset > 0) {
                            stringResource(R.string.hijri_adjusted_plus, absOffsetStr)
                        } else {
                            stringResource(R.string.hijri_adjusted_minus, absOffsetStr)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = adjustedText,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = stringResource(R.string.hijri_gregorian_label, gregorianFormatted),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Manual Offset Correction Card (-2..+2)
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.hijri_correction_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.hijri_correction_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        offsetValues.forEach { offset ->
                            val sign = when {
                                offset > 0 -> "+${ArabicFormatter.formatNumber(offset, locale)}"
                                offset < 0 -> "-${ArabicFormatter.formatNumber(abs(offset), locale)}"
                                else -> ArabicFormatter.formatNumber(0, locale)
                            }
                            val optionCd = stringResource(R.string.hijri_offset_option_cd, sign)
                            FilterChip(
                                selected = hijri.dayOffset == offset,
                                onClick = { viewModel.setDayOffset(offset) },
                                label = { Text(sign) },
                                modifier = Modifier
                                    .defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                                    .semantics {
                                        contentDescription = optionCd
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}

