package com.islamic.tasbih.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.islamic.tasbih.R
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.model.PrayerTrackingStatus
import com.islamic.tasbih.domain.model.TrackingPeriodType
import com.islamic.tasbih.domain.util.ArabicFormatter
import com.islamic.tasbih.domain.util.DailyPrayerLogSummary
import com.islamic.tasbih.domain.util.PrayerBreakdownStat
import com.islamic.tasbih.domain.util.PrayerTrackingPeriodSummary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TrackerDarkCardBg = Color(0xFF151A26)
private val TrackerDarkCardBorder = Color(0xFF2B3447)
private val TrackerDarkCircleBg = Color(0xFF1D2332)
private val TrackerDarkCircleBorder = Color(0xFF3A445C)
private val TrackerGoldDark = Color(0xFFE3BE5D)
private val TrackerGoldLight = Color(0xFF8C6200)
private val TrackerGoldBorderLight = Color(0xFFD6A329)

private val PrayedGreenFill = Color(0xFF38CC82)
private val PrayedGreenOn = Color(0xFF042412)
private val MissedCoralFill = Color(0xFFF47C79)
private val MissedCoralOn = Color(0xFF330707)
private val QadaAmberFill = Color(0xFFE7AE3A)
private val QadaAmberOn = Color(0xFF2B1C00)

/**
 * Hero daily prayer tracker card featuring 5 horizontal prayer status circles, gold report link,
 * and an expandable action panel ("صليت" / "فاتتني" / compact "قضاء").
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayPrayerTrackerCard(
    selectedDate: LocalDate,
    statuses: Map<PrayerName, PrayerTrackingStatus>,
    locationLabel: String?,
    methodLabel: String?,
    trackingReminderEnabled: Boolean,
    selectedPrayer: PrayerName?,
    reduceMotion: Boolean,
    minTouch: Dp,
    onSelectPrayerCircle: (PrayerName) -> Unit,
    onSelectStatus: (PrayerName, PrayerTrackingStatus) -> Unit,
    onClearStatus: (PrayerName) -> Unit,
    onOpenReport: () -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onResetToToday: () -> Unit
) {
    val locale = Locale.getDefault()
    val isArabic = ArabicFormatter.isArabicLocale(locale)
    val today = LocalDate.now()
    val isToday = selectedDate == today
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val completedCount = PrayerName.obligatoryPrayers.count { statuses[it]?.isCompleted == true }
    val completedFormatted = ArabicFormatter.formatNumber(completedCount, locale)
    val totalFormatted = ArabicFormatter.formatNumber(PrayerName.obligatoryPrayers.size, locale)

    val titleText = if (isToday) {
        stringResource(R.string.prayer_tracker_today_title)
    } else {
        ArabicFormatter.formatGregorianDate(selectedDate, locale)
    }

    val cardBg = if (isDark) TrackerDarkCardBg else MaterialTheme.colorScheme.surfaceContainerLow
    val cardBorder = if (isDark) {
        BorderStroke(1.dp, TrackerDarkCardBorder)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    val primaryInk = if (isDark) Color(0xFFF3F5FA) else MaterialTheme.colorScheme.onSurface
    val secondaryInk = if (isDark) Color(0xFFA7B2C6) else MaterialTheme.colorScheme.onSurfaceVariant
    val goldTextColor = if (isDark) TrackerGoldDark else TrackerGoldLight
    val goldBorderColor = if (isDark) TrackerGoldDark else TrackerGoldBorderLight

    val reportButtonCd = stringResource(R.string.prayer_tracker_open_report_cd)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = cardBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Row: "صلاتك اليوم   ٠ / ٥" + "< التقرير"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) { heading() }
                ) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = primaryInk
                    )
                    Text(
                        text = stringResource(
                            R.string.prayer_tracker_compact_ratio,
                            completedFormatted,
                            totalFormatted
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryInk
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onOpenReport)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .semantics(mergeDescendants = true) {
                            contentDescription = reportButtonCd
                        }
                ) {
                    Text(
                        text = stringResource(R.string.prayer_tracker_report_link),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = goldTextColor
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = goldTextColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Subtitle Row: Location · Calculation Method + Compact Date Navigation
            val resolvedLocation = locationLabel?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.prayer_location_pending_short)
            val resolvedMethod = methodLabel?.takeIf { it.isNotBlank() }
            val locationSubtitle = if (resolvedMethod != null) {
                "$resolvedLocation · $resolvedMethod"
            } else {
                resolvedLocation
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) {}
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = Color(0xFFEF6A5B),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = locationSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryInk
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isToday) {
                        TextButton(
                            onClick = onResetToToday,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.defaultMinSize(minHeight = minTouch)
                        ) {
                            Text(
                                text = stringResource(R.string.prayer_tracker_today_label),
                                color = goldTextColor,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                    IconButton(
                        onClick = onPreviousDay,
                        modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.prayer_tracker_prev_day_cd),
                            tint = secondaryInk
                        )
                    }
                    IconButton(
                        onClick = onNextDay,
                        enabled = !isToday,
                        modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.prayer_tracker_next_day_cd),
                            tint = if (isToday) secondaryInk.copy(alpha = 0.35f) else secondaryInk
                        )
                    }
                }
            }

            // 5 Horizontal Circular Prayer Indicators
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top
            ) {
                PrayerName.obligatoryPrayers.forEach { prayer ->
                    val status = statuses[prayer] ?: PrayerTrackingStatus.NOT_LOGGED
                    val isSelected = selectedPrayer == prayer
                    val prayerLabel = stringResource(prayer.labelRes)
                    val statusLabel = stringResource(status.labelRes)
                    val circleCd = stringResource(
                        R.string.prayer_tracker_circle_cd,
                        prayerLabel,
                        statusLabel
                    )
                    val qadaShortGlyph = if (isArabic) "ق" else "L"

                    val circleBg = when (status) {
                        PrayerTrackingStatus.PRAYED_ON_TIME -> PrayedGreenFill
                        PrayerTrackingStatus.PRAYED_LATE -> QadaAmberFill
                        PrayerTrackingStatus.MISSED -> MissedCoralFill
                        PrayerTrackingStatus.NOT_LOGGED -> {
                            if (isDark) TrackerDarkCircleBg else MaterialTheme.colorScheme.surfaceContainerHighest
                        }
                    }
                    val circleBorder = when {
                        isSelected -> BorderStroke(2.5.dp, goldBorderColor)
                        status == PrayerTrackingStatus.NOT_LOGGED -> BorderStroke(
                            1.5.dp,
                            if (isDark) TrackerDarkCircleBorder else MaterialTheme.colorScheme.outline
                        )
                        else -> null
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = minTouch)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.Button) {
                                onSelectPrayerCircle(prayer)
                            }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                            .semantics(mergeDescendants = true) {
                                selected = isSelected
                                stateDescription = statusLabel
                                contentDescription = circleCd
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(circleBg)
                                .then(
                                    if (circleBorder != null) {
                                        Modifier.border(circleBorder, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            when (status) {
                                PrayerTrackingStatus.PRAYED_ON_TIME -> Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = PrayedGreenOn,
                                    modifier = Modifier.size(24.dp)
                                )
                                PrayerTrackingStatus.PRAYED_LATE -> Text(
                                    text = qadaShortGlyph,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = QadaAmberOn
                                )
                                PrayerTrackingStatus.MISSED -> Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = null,
                                    tint = MissedCoralOn,
                                    modifier = Modifier.size(24.dp)
                                )
                                PrayerTrackingStatus.NOT_LOGGED -> Text(
                                    text = "—",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) Color(0xFFD0D7E5) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = prayerLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) goldTextColor else primaryInk,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }

            // Expandable Action Panel when a prayer circle is selected
            if (selectedPrayer != null && selectedPrayer.isObligatoryPrayer) {
                val activeStatus = statuses[selectedPrayer] ?: PrayerTrackingStatus.NOT_LOGGED
                val prayerLabel = stringResource(selectedPrayer.labelRes)
                val panelTitle = stringResource(R.string.prayer_tracker_selected_heading, prayerLabel)

                @Composable
                fun ExpandedPanel() {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizontalDivider(
                            color = if (isDark) TrackerDarkCardBorder else MaterialTheme.colorScheme.outlineVariant
                        )

                        Text(
                            text = panelTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = primaryInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { heading() }
                        )

                        // Twin primary buttons matching reference: "✓ صليت" and "✕ فاتتني"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val onTimeSelected = activeStatus == PrayerTrackingStatus.PRAYED_ON_TIME
                            Button(
                                onClick = {
                                    onSelectStatus(selectedPrayer, PrayerTrackingStatus.PRAYED_ON_TIME)
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrayedGreenFill,
                                    contentColor = PrayedGreenOn
                                ),
                                border = if (onTimeSelected) {
                                    BorderStroke(2.5.dp, primaryInk)
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = maxOf(minTouch, 52.dp))
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.prayer_status_prayed_short),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            val missedSelected = activeStatus == PrayerTrackingStatus.MISSED
                            Button(
                                onClick = {
                                    onSelectStatus(selectedPrayer, PrayerTrackingStatus.MISSED)
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MissedCoralFill,
                                    contentColor = MissedCoralOn
                                ),
                                border = if (missedSelected) {
                                    BorderStroke(2.5.dp, primaryInk)
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = maxOf(minTouch, 52.dp))
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.prayer_status_missed_button),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Compact integrated "قضاء" option (plus optional Clear if logged)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val qadaSelected = activeStatus == PrayerTrackingStatus.PRAYED_LATE
                            FilterChip(
                                selected = qadaSelected,
                                onClick = {
                                    onSelectStatus(selectedPrayer, PrayerTrackingStatus.PRAYED_LATE)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.AccessTime,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.prayer_status_late_compact),
                                        fontWeight = if (qadaSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QadaAmberFill,
                                    selectedLabelColor = QadaAmberOn,
                                    selectedLeadingIconColor = QadaAmberOn,
                                    containerColor = if (isDark) TrackerDarkCircleBg else MaterialTheme.colorScheme.surfaceContainer,
                                    labelColor = if (isDark) goldTextColor else MaterialTheme.colorScheme.onSurface,
                                    iconColor = if (isDark) goldTextColor else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = qadaSelected,
                                    borderColor = goldBorderColor.copy(alpha = 0.65f)
                                ),
                                modifier = Modifier.defaultMinSize(minHeight = minTouch)
                            )

                            if (activeStatus != PrayerTrackingStatus.NOT_LOGGED) {
                                OutlinedButton(
                                    onClick = { onClearStatus(selectedPrayer) },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isDark) TrackerDarkCircleBorder else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier.defaultMinSize(minHeight = minTouch)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = null,
                                        tint = secondaryInk,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.prayer_tracker_clear_status),
                                        color = secondaryInk
                                    )
                                }
                            }
                        }
                    }
                }

                if (reduceMotion) {
                    ExpandedPanel()
                } else {
                    AnimatedVisibility(visible = true) {
                        ExpandedPanel()
                    }
                }
            }

            if (trackingReminderEnabled && selectedPrayer == null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.semantics(mergeDescendants = true) {}
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = goldTextColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.prayer_tracker_reminder_active_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryInk
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrayerTrackingSummaryView(
    summary: PrayerTrackingPeriodSummary,
    periodOffset: Int,
    minTouch: Dp,
    onSelectPeriodType: (TrackingPeriodType) -> Unit,
    onShiftPeriod: (Int) -> Unit,
    onSelectDayToEdit: (LocalDate) -> Unit
) {
    val locale = Locale.getDefault()
    val effectiveLocale = if (ArabicFormatter.isArabicLocale(locale)) Locale("ar", "SA") else Locale.ENGLISH
    val datePattern = DateTimeFormatter.ofPattern("d MMM", effectiveLocale)
    val monthPattern = DateTimeFormatter.ofPattern("MMMM yyyy", effectiveLocale)

    val periodTitle = when (summary.periodType) {
        TrackingPeriodType.WEEKLY -> {
            val startStr = summary.startDate.format(datePattern)
            val endStr = summary.endDate.format(datePattern)
            val formattedRange = if (ArabicFormatter.isArabicLocale(locale)) {
                ArabicFormatter.toArabicDigits("$startStr - $endStr")
            } else {
                "$startStr – $endStr"
            }
            if (periodOffset == 0) {
                "${stringResource(R.string.prayer_summary_this_week)}\n$formattedRange"
            } else {
                formattedRange
            }
        }
        TrackingPeriodType.MONTHLY -> {
            val rawMonth = summary.startDate.format(monthPattern)
            if (ArabicFormatter.isArabicLocale(locale)) ArabicFormatter.toArabicDigits(rawMonth) else rawMonth
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Weekly / Monthly period type toggle
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = summary.periodType == TrackingPeriodType.WEEKLY,
                onClick = { onSelectPeriodType(TrackingPeriodType.WEEKLY) },
                label = { Text(stringResource(R.string.prayer_summary_weekly)) },
                modifier = Modifier.defaultMinSize(minHeight = minTouch)
            )
            FilterChip(
                selected = summary.periodType == TrackingPeriodType.MONTHLY,
                onClick = { onSelectPeriodType(TrackingPeriodType.MONTHLY) },
                label = { Text(stringResource(R.string.prayer_summary_monthly)) },
                modifier = Modifier.defaultMinSize(minHeight = minTouch)
            )
        }

        // Period navigation header
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { onShiftPeriod(-1) },
                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.prayer_summary_prev_period_cd)
                    )
                }

                Text(
                    text = periodTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = { onShiftPeriod(+1) },
                    enabled = periodOffset < 0,
                    modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.prayer_summary_next_period_cd)
                    )
                }
            }
        }

        // Overall KPI Card
        val completedNum = ArabicFormatter.formatNumber(summary.completedCount, locale)
        val totalSlotsNum = ArabicFormatter.formatNumber(summary.totalSlots, locale)
        val pctNum = ArabicFormatter.formatNumber(summary.completionPercent, locale)

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.prayer_summary_overall_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.semantics { heading() }
                )

                Text(
                    text = stringResource(
                        R.string.prayer_summary_overall_value,
                        completedNum,
                        totalSlotsNum,
                        pctNum
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )

                LinearProgressIndicator(
                    progress = {
                        if (summary.totalSlots <= 0) 0f
                        else (summary.completedCount / summary.totalSlots.toFloat()).coerceIn(0f, 1f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SummaryStatPill(
                        label = stringResource(
                            R.string.prayer_summary_stat_on_time,
                            ArabicFormatter.formatNumber(summary.onTimeCount, locale)
                        )
                    )
                    SummaryStatPill(
                        label = stringResource(
                            R.string.prayer_summary_stat_late,
                            ArabicFormatter.formatNumber(summary.lateCount, locale)
                        )
                    )
                    SummaryStatPill(
                        label = stringResource(
                            R.string.prayer_summary_stat_missed,
                            ArabicFormatter.formatNumber(summary.missedCount, locale)
                        )
                    )
                    SummaryStatPill(
                        label = stringResource(
                            R.string.prayer_summary_stat_streak,
                            ArabicFormatter.formatNumber(summary.currentStreakDays, locale)
                        )
                    )
                }
            }
        }

        // Per-Prayer Breakdown Card (الفجر, الظهر, العصر, المغرب, العشاء)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.prayer_summary_per_prayer_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )

                summary.perPrayerStats.forEachIndexed { index, stat ->
                    if (index > 0) HorizontalDivider()
                    PrayerBreakdownRow(stat = stat)
                }
            }
        }

        // Daily Breakdown Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.prayer_summary_daily_log_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = stringResource(R.string.prayer_summary_daily_tap_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                summary.dailyRows.forEach { day ->
                    if (!day.isFuture) {
                        DailySummaryRowItem(
                            day = day,
                            minTouch = minTouch,
                            onClick = { onSelectDayToEdit(day.date) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatPill(label: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PrayerBreakdownRow(stat: PrayerBreakdownStat) {
    val locale = Locale.getDefault()
    val prayerLabel = stringResource(stat.prayer.labelRes)
    val completedStr = ArabicFormatter.formatNumber(stat.completedCount, locale)
    val targetStr = ArabicFormatter.formatNumber(stat.targetDays, locale)
    val pctStr = ArabicFormatter.formatNumber(stat.completionPercent, locale)

    val rowCd = stringResource(
        R.string.prayer_summary_prayer_cd,
        prayerLabel,
        completedStr,
        targetStr,
        pctStr
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = rowCd
            },
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = prayerLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "$completedStr / $targetStr ($pctStr%)",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        LinearProgressIndicator(
            progress = {
                if (stat.targetDays <= 0) 0f
                else (stat.completedCount / stat.targetDays.toFloat()).coerceIn(0f, 1f)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        )

        Text(
            text = stringResource(
                R.string.prayer_summary_breakdown_detail,
                ArabicFormatter.formatNumber(stat.onTimeCount, locale),
                ArabicFormatter.formatNumber(stat.lateCount, locale),
                ArabicFormatter.formatNumber(stat.missedCount, locale)
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailySummaryRowItem(
    day: DailyPrayerLogSummary,
    minTouch: Dp,
    onClick: () -> Unit
) {
    val locale = Locale.getDefault()
    val effectiveLocale = if (ArabicFormatter.isArabicLocale(locale)) Locale("ar", "SA") else Locale.ENGLISH
    val dayPattern = DateTimeFormatter.ofPattern("EEE d MMM", effectiveLocale)
    val rawLabel = day.date.format(dayPattern)
    val dateLabel = if (ArabicFormatter.isArabicLocale(locale)) ArabicFormatter.toArabicDigits(rawLabel) else rawLabel
    val countLabel = "${ArabicFormatter.formatNumber(day.completedCount, locale)} / ${
        ArabicFormatter.formatNumber(PrayerName.obligatoryPrayers.size, locale)
    }"

    val cd = stringResource(R.string.prayer_summary_day_row_cd, dateLabel, countLabel)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minTouch)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = cd
            },
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (day.completedCount == PrayerName.obligatoryPrayers.size) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (day.completedCount == PrayerName.obligatoryPrayers.size) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PrayerName.obligatoryPrayers.forEach { prayer ->
                    val status = day.statuses[prayer] ?: PrayerTrackingStatus.NOT_LOGGED
                    val shortName = stringResource(prayer.labelRes)
                    val mark = when (status) {
                        PrayerTrackingStatus.PRAYED_ON_TIME -> "✓"
                        PrayerTrackingStatus.PRAYED_LATE -> "~"
                        PrayerTrackingStatus.MISSED -> "✕"
                        PrayerTrackingStatus.NOT_LOGGED -> "•"
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when (status) {
                            PrayerTrackingStatus.PRAYED_ON_TIME -> MaterialTheme.colorScheme.primaryContainer
                            PrayerTrackingStatus.PRAYED_LATE -> MaterialTheme.colorScheme.secondaryContainer
                            PrayerTrackingStatus.MISSED -> MaterialTheme.colorScheme.errorContainer
                            PrayerTrackingStatus.NOT_LOGGED -> MaterialTheme.colorScheme.surfaceContainerHighest
                        }
                    ) {
                        Text(
                            text = "$shortName $mark",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}
