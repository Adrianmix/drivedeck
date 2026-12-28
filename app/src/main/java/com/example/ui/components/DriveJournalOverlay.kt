package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DriveJournalUtils
import com.example.data.JournalEntry
import com.example.data.JournalTag
import com.example.data.SpeedUnit
import com.example.system.SpeedometerTracker
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.PersianFontFamily
import com.example.ui.theme.TabularFigures
import com.example.ui.theme.containsPersianOrArabic
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class JournalFilter(val labelRes: Int) {
    ALL(R.string.journal_filter_all),
    DRIVE(R.string.journal_filter_drives),
    FUEL(R.string.journal_filter_fuel),
    SERVICE(R.string.journal_filter_service),
    NOTE(R.string.journal_filter_notes),
}

@Composable
fun DriveJournalOverlay(
    entries: List<JournalEntry>,
    odometerMeters: Double,
    activeTripDistanceMeters: Double,
    speedUnit: SpeedUnit,
    onSaveCurrentTrip: () -> Unit,
    onAddManualEntry: (JournalTag, String, String) -> Unit,
    onUpdateEntry: (JournalEntry) -> Unit,
    onExportCsv: () -> Unit,
    onDeleteEntry: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = true, onBack = onDismiss)

    val autoColors = DriveDeckTheme.colors
    val primaryGlow = MaterialTheme.colorScheme.primary
    val useImperial = speedUnit == SpeedUnit.MPH
    val panelShape = RoundedCornerShape(autoColors.cardCornerRadius.coerceIn(14.dp, 28.dp))

    var selectedFilter by rememberSaveable { mutableStateOf(JournalFilter.ALL) }
    var isComposerOpen by rememberSaveable { mutableStateOf(false) }
    var editingEntryId by rememberSaveable { mutableStateOf<String?>(null) }
    var composerTag by rememberSaveable { mutableStateOf(JournalTag.FUEL) }
    var composerTitle by rememberSaveable { mutableStateOf("") }
    var composerNote by rememberSaveable { mutableStateOf("") }

    val filteredEntries = remember(entries, selectedFilter) {
        when (selectedFilter) {
            JournalFilter.ALL -> entries
            JournalFilter.DRIVE -> entries.filter { it.tag == JournalTag.DRIVE }
            JournalFilter.FUEL -> entries.filter { it.tag == JournalTag.FUEL }
            JournalFilter.SERVICE -> entries.filter { it.tag == JournalTag.SERVICE }
            JournalFilter.NOTE -> entries.filter { it.tag == JournalTag.NOTE }
        }
    }
    val summaryStats = remember(entries) { DriveJournalUtils.computeSummaryStats(entries) }
    val odoFormatted = SpeedometerTracker.formatDistanceValue(odometerMeters, useImperial)
    val recentDistFormatted = SpeedometerTracker.formatDistanceValue(summaryStats.last30DaysDistanceMeters, useImperial)
    val peakSpeedValue = if (useImperial) SpeedometerTracker.kmhToMph(summaryStats.maxSpeedKmh) else summaryStats.maxSpeedKmh
    val unitLabel = stringResource(if (useImperial) R.string.unit_mi_short else R.string.unit_km_short)
    val speedUnitLabel = stringResource(if (useImperial) R.string.unit_mph else R.string.unit_kmh)

    val backdropInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(autoColors.drawerScrim.copy(alpha = 0.88f))
            .clickable(
                interactionSource = backdropInteraction,
                indication = null,
                onClick = onDismiss,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("drive_journal_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1040.dp)
                .clip(panelShape)
                .background(
                    Brush.verticalGradient(
                        listOf(autoColors.cardSurfaceTop, autoColors.cardSurfaceBottom),
                    ),
                )
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryGlow.copy(alpha = if (autoColors.isDark) 0.14f else 0.08f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.15f, 0f),
                            radius = size.maxDimension * 0.55f,
                        ),
                        center = Offset(size.width * 0.15f, 0f),
                        radius = size.maxDimension * 0.55f,
                    )
                }
                .border(autoColors.cardBorderWidth, autoColors.overlayBorder, panelShape)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = {},
                ),
        ) {
            val compactHeight = maxHeight < 430.dp
            val panelWidth = maxWidth
            val padH = if (panelWidth < 560.dp) 14.dp else 20.dp

            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(autoColors.railBackground.copy(alpha = if (autoColors.isDark) 0.52f else 0.72f))
                        .padding(
                            start = padH,
                            end = 10.dp,
                            top = if (compactHeight) 6.dp else 10.dp,
                            bottom = if (compactHeight) 6.dp else 10.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compactHeight) 34.dp else 38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                RoundedCornerShape(11.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.journal_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        if (!compactHeight) {
                            Text(
                                text = stringResource(R.string.journal_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Save current trip action
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (activeTripDistanceMeters >= SpeedometerTracker.MIN_SAVEABLE_TRIP_METERS) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                                },
                            )
                            .border(1.dp, autoColors.cardBorder, RoundedCornerShape(50))
                            .clickable(onClick = onSaveCurrentTrip)
                            .padding(horizontal = 12.dp)
                            .testTag("journal_save_trip_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = stringResource(R.string.cd_save_current_trip),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        if (panelWidth >= 540.dp) {
                            Text(
                                text = stringResource(R.string.journal_action_save_trip),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }

                    // Export CSV action
                    IconButton(
                        onClick = onExportCsv,
                        enabled = entries.isNotEmpty(),
                        modifier = Modifier.testTag("journal_export_csv_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                .border(1.dp, autoColors.cardBorder, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileDownload,
                                contentDescription = stringResource(R.string.journal_export_csv),
                                tint = if (entries.isNotEmpty()) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    // Add note/fuel/service button
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable {
                                if (isComposerOpen) {
                                    editingEntryId = null
                                    composerTitle = ""
                                    composerNote = ""
                                    isComposerOpen = false
                                } else {
                                    editingEntryId = null
                                    composerTag = JournalTag.FUEL
                                    composerTitle = ""
                                    composerNote = ""
                                    isComposerOpen = true
                                }
                            }
                            .padding(horizontal = 13.dp)
                            .testTag("journal_add_entry_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (isComposerOpen) Icons.Rounded.Close else Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_journal_entry),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        if (panelWidth >= 500.dp) {
                            Text(
                                text = stringResource(R.string.journal_action_add),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("journal_close_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                .border(1.dp, autoColors.cardBorder, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close_journal),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = autoColors.cardBorder)

                // Summary Strip + Filter Chips
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = padH, vertical = if (compactHeight) 8.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compactHeight) 6.dp else 10.dp),
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DiagnosticPill(
                                label = stringResource(R.string.journal_summary_odometer),
                                value = "$odoFormatted $unitLabel",
                                accent = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            DiagnosticPill(
                                label = stringResource(R.string.journal_stats_30d_distance),
                                value = "$recentDistFormatted $unitLabel",
                                accent = autoColors.statusSuccess,
                                modifier = Modifier.weight(1f),
                            )
                            DiagnosticPill(
                                label = stringResource(R.string.journal_stats_30d_fuel),
                                value = summaryStats.last30DaysFuelStops.toString(),
                                accent = autoColors.statusWarning,
                                modifier = Modifier.weight(1f),
                            )
                            DiagnosticPill(
                                label = stringResource(R.string.journal_stats_peak_speed),
                                value = "$peakSpeedValue $speedUnitLabel",
                                accent = autoColors.gaugeGlow,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        JournalFilter.entries.forEach { filter ->
                            val selected = filter == selectedFilter
                            val interaction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .width(92.dp)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else autoColors.cardBorder,
                                        shape = RoundedCornerShape(50),
                                    )
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = ripple(bounded = true),
                                        onClick = { selectedFilter = filter },
                                    )
                                    .padding(horizontal = 8.dp)
                                    .testTag("journal_filter_${filter.name.lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(filter.labelRes),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Inline Quick-Add Entry Composer
                AnimatedVisibility(
                    visible = isComposerOpen,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = padH, vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                            .border(1.dp, autoColors.cardBorder, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (editingEntryId != null) {
                            Text(
                                text = stringResource(R.string.journal_edit_entry),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val tagOptions = if (editingEntryId != null && composerTag == JournalTag.DRIVE) {
                                listOf(JournalTag.DRIVE)
                            } else {
                                listOf(JournalTag.FUEL, JournalTag.SERVICE, JournalTag.NOTE)
                            }
                            tagOptions.forEach { tag ->
                                val selected = composerTag == tag
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surface,
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else autoColors.cardBorder,
                                            RoundedCornerShape(12.dp),
                                        )
                                        .clickable { composerTag = tag }
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = journalTagLabel(tag),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = composerTitle,
                                onValueChange = { composerTitle = it },
                                label = { Text(stringResource(R.string.journal_input_title)) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("journal_title_input"),
                            )
                            OutlinedTextField(
                                value = composerNote,
                                onValueChange = { composerNote = it },
                                label = { Text(stringResource(R.string.journal_input_note)) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.3f)
                                    .testTag("journal_note_input"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                onClick = {
                                    editingEntryId = null
                                    composerTitle = ""
                                    composerNote = ""
                                    isComposerOpen = false
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(stringResource(R.string.journal_action_cancel))
                            }
                            Button(
                                onClick = {
                                    val targetId = editingEntryId
                                    val existing = if (targetId != null) {
                                        entries.firstOrNull { it.id == targetId }
                                    } else {
                                        null
                                    }
                                    if (existing != null) {
                                        onUpdateEntry(
                                            existing.copy(
                                                tag = composerTag,
                                                title = composerTitle.trim(),
                                                note = composerNote.trim(),
                                            ),
                                        )
                                    } else {
                                        onAddManualEntry(composerTag, composerTitle, composerNote)
                                    }
                                    editingEntryId = null
                                    composerTitle = ""
                                    composerNote = ""
                                    isComposerOpen = false
                                },
                                enabled = composerTitle.isNotBlank() || composerNote.isNotBlank(),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("journal_submit_entry_button"),
                            ) {
                                Text(
                                    stringResource(
                                        if (editingEntryId != null) R.string.journal_save_changes
                                        else R.string.journal_action_save,
                                    ),
                                )
                            }
                        }
                    }
                }

                // Entries List
                if (filteredEntries.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.journal_empty_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.journal_empty_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 420.dp),
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = padH, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(
                            items = filteredEntries,
                            key = { it.id },
                            contentType = { it.tag },
                        ) { entry ->
                            JournalEntryCard(
                                entry = entry,
                                useImperial = useImperial,
                                onEdit = {
                                    editingEntryId = entry.id
                                    composerTag = entry.tag
                                    composerTitle = entry.title
                                    composerNote = entry.note
                                    isComposerOpen = true
                                },
                                onDelete = {
                                    if (editingEntryId == entry.id) {
                                        editingEntryId = null
                                        isComposerOpen = false
                                    }
                                    onDeleteEntry(entry.id)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalEntryCard(
    entry: JournalEntry,
    useImperial: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val cardShape = RoundedCornerShape(16.dp)
    val (icon, tint) = when (entry.tag) {
        JournalTag.DRIVE -> Icons.Rounded.DirectionsCar to MaterialTheme.colorScheme.primary
        JournalTag.FUEL -> Icons.Rounded.LocalGasStation to autoColors.statusWarning
        JournalTag.SERVICE -> Icons.Rounded.Build to autoColors.gaugeGlow
        JournalTag.NOTE -> Icons.Rounded.Notes to autoColors.statusSuccess
    }
    val dateText = remember(entry.timestampMs) {
        val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy · HH:mm", Locale.US)
        Instant.ofEpochMilli(entry.timestampMs)
            .atZone(ZoneId.systemDefault())
            .format(formatter)
    }
    val unitLabel = stringResource(if (useImperial) R.string.unit_mi_short else R.string.unit_km_short)
    val speedUnitLabel = stringResource(if (useImperial) R.string.unit_mph else R.string.unit_kmh)
    val isPersianNote = remember(entry.note) { containsPersianOrArabic(entry.note) }
    val isPersianLoc = remember(entry.locationLabel) { containsPersianOrArabic(entry.locationLabel) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(
                    alpha = if (autoColors.isDark) 0.34f else 0.45f,
                ),
            )
            .border(1.dp, autoColors.cardBorder, cardShape)
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .testTag("journal_entry_${entry.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = entry.title.ifBlank { journalTagLabel(entry.tag) },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            textDirection = TextDirection.Content,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = journalTagLabel(entry.tag),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = tint,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(tint.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = TabularFigures,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("journal_edit_${entry.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.cd_journal_edit_entry),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp),
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("journal_delete_${entry.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_journal_entry),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (entry.tag == JournalTag.DRIVE && entry.distanceMeters > 0.0) {
            val dist = SpeedometerTracker.formatDistanceValue(entry.distanceMeters, useImperial)
            val dur = SpeedometerTracker.formatTripDuration(entry.durationMs)
            val maxSpd = if (useImperial) SpeedometerTracker.kmhToMph(entry.maxSpeedKmh) else entry.maxSpeedKmh
            val avgSpd = if (useImperial) SpeedometerTracker.kmhToMph(entry.avgSpeedKmh) else entry.avgSpeedKmh

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    JournalStatChip(Icons.Rounded.Route, "$dist $unitLabel")
                    JournalStatChip(Icons.Rounded.Schedule, dur)
                    JournalStatChip(Icons.Rounded.Speed, "Avg $avgSpd · Max $maxSpd $speedUnitLabel")
                }
            }
        }

        if (entry.locationLabel.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Place,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = entry.locationLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = if (isPersianLoc) PersianFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                        textDirection = TextDirection.Content,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (entry.note.isNotBlank()) {
            Text(
                text = entry.note,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = if (isPersianNote) PersianFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                    textDirection = TextDirection.Content,
                ),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun JournalStatChip(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = TabularFigures,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun journalTagLabel(tag: JournalTag): String = stringResource(
    when (tag) {
        JournalTag.DRIVE -> R.string.journal_tag_drive
        JournalTag.FUEL -> R.string.journal_tag_fuel
        JournalTag.SERVICE -> R.string.journal_tag_service
        JournalTag.NOTE -> R.string.journal_tag_note
    },
)
