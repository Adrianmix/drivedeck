package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.apps.InstalledApp
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme

@Composable
fun NavigationAppPickerOverlay(
    allApps: List<InstalledApp>,
    selectedPackage: String,
    onSelectApp: (InstalledApp) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DefaultAppPickerOverlay(
        title = stringResource(R.string.nav_picker_title),
        subtitle = stringResource(R.string.nav_picker_subtitle),
        suggestedLabel = stringResource(R.string.nav_picker_section_suggested),
        allAppsLabel = stringResource(R.string.nav_picker_section_all),
        closeCd = stringResource(R.string.cd_close_nav_picker),
        icon = Icons.Rounded.Navigation,
        allApps = allApps,
        selectedKey = selectedPackage,
        matchByExactId = false,
        isSuggested = { it.isNavigationApp },
        overlayTestTag = "nav_app_picker_overlay",
        closeTestTag = "nav_app_picker_close_button",
        searchTestTag = "nav_app_picker_search_input",
        gridTestTag = "nav_app_picker_grid",
        tileTagPrefix = "nav_picker_tile",
        selectCdRes = R.string.cd_select_nav_app,
        onSelectApp = onSelectApp,
        onDismiss = onDismiss,
        modifier = modifier,
    )
}

@Composable
fun EqAppPickerOverlay(
    allApps: List<InstalledApp>,
    selectedAppId: String,
    onSelectApp: (InstalledApp) -> Unit,
    onOpenSystemEq: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DefaultAppPickerOverlay(
        title = stringResource(R.string.eq_picker_title),
        subtitle = stringResource(R.string.eq_picker_subtitle),
        suggestedLabel = stringResource(R.string.eq_picker_section_suggested),
        allAppsLabel = stringResource(R.string.nav_picker_section_all),
        closeCd = stringResource(R.string.cd_close_eq_picker),
        icon = Icons.Rounded.Equalizer,
        allApps = allApps,
        selectedKey = selectedAppId,
        matchByExactId = true,
        isSuggested = { it.isEqApp },
        overlayTestTag = "eq_app_picker_overlay",
        closeTestTag = "eq_app_picker_close_button",
        searchTestTag = "eq_app_picker_search_input",
        gridTestTag = "eq_app_picker_grid",
        tileTagPrefix = "eq_picker_tile",
        selectCdRes = R.string.cd_select_eq_app,
        secondaryActionLabel = stringResource(R.string.eq_picker_system_action),
        secondaryActionIcon = Icons.Rounded.Settings,
        secondaryActionTestTag = "eq_picker_system_button",
        onSecondaryAction = onOpenSystemEq,
        onSelectApp = onSelectApp,
        onDismiss = onDismiss,
        modifier = modifier,
    )
}

@Composable
fun BluetoothPlayerPickerOverlay(
    allApps: List<InstalledApp>,
    selectedAppId: String,
    onSelectApp: (InstalledApp) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DefaultAppPickerOverlay(
        title = stringResource(R.string.bt_player_picker_title),
        subtitle = stringResource(R.string.bt_player_picker_subtitle),
        suggestedLabel = stringResource(R.string.bt_player_picker_section_suggested),
        allAppsLabel = stringResource(R.string.nav_picker_section_all),
        closeCd = stringResource(R.string.cd_close_bt_player_picker),
        icon = Icons.Rounded.BluetoothAudio,
        allApps = allApps,
        selectedKey = selectedAppId,
        matchByExactId = true,
        isSuggested = { it.isBluetoothPlayerApp || it.isMediaApp },
        overlayTestTag = "bt_player_picker_overlay",
        closeTestTag = "bt_player_picker_close_button",
        searchTestTag = "bt_player_picker_search_input",
        gridTestTag = "bt_player_picker_grid",
        tileTagPrefix = "bt_player_picker_tile",
        selectCdRes = R.string.cd_select_bt_player_app,
        onSelectApp = onSelectApp,
        onDismiss = onDismiss,
        modifier = modifier,
    )
}

@Composable
private fun DefaultAppPickerOverlay(
    title: String,
    subtitle: String,
    suggestedLabel: String,
    allAppsLabel: String,
    closeCd: String,
    icon: ImageVector,
    allApps: List<InstalledApp>,
    selectedKey: String,
    matchByExactId: Boolean,
    isSuggested: (InstalledApp) -> Boolean,
    overlayTestTag: String,
    closeTestTag: String,
    searchTestTag: String,
    gridTestTag: String,
    tileTagPrefix: String,
    selectCdRes: Int,
    onSelectApp: (InstalledApp) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryActionLabel: String? = null,
    secondaryActionIcon: ImageVector? = null,
    secondaryActionTestTag: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    BackHandler(enabled = true, onBack = onDismiss)

    val autoColors = DriveDeckTheme.colors
    val keyboardController = LocalSoftwareKeyboardController.current
    val backdropInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    var searchQuery by remember { mutableStateOf("") }

    fun matchesSelected(app: InstalledApp): Boolean {
        if (selectedKey.isBlank()) return false
        return if (matchByExactId) {
            if ('/' in selectedKey) app.id == selectedKey else app.packageName == selectedKey
        } else {
            app.packageName == selectedKey
        }
    }

    val (suggestedApps, otherApps) = remember(allApps, searchQuery, selectedKey, matchByExactId) {
        val trimmed = searchQuery.trim()
        val matches = if (trimmed.isEmpty()) {
            allApps
        } else {
            allApps.filter { app ->
                app.label.contains(trimmed, ignoreCase = true) ||
                    app.packageName.contains(trimmed, ignoreCase = true)
            }
        }
        matches.partition { isSuggested(it) || matchesSelected(it) }
    }

    val panelShape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(autoColors.drawerScrim.copy(alpha = 0.85f))
            .clickable(
                interactionSource = backdropInteraction,
                indication = null,
                onClick = {
                    keyboardController?.hide()
                    onDismiss()
                },
            )
            .padding(18.dp)
            .testTag(overlayTestTag),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .clip(panelShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, autoColors.cardBorder, panelShape)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = {},
                )
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    OutlinedButton(
                        onClick = {
                            keyboardController?.hide()
                            onSecondaryAction()
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .then(
                                if (secondaryActionTestTag != null) Modifier.testTag(secondaryActionTestTag)
                                else Modifier,
                            ),
                    ) {
                        if (secondaryActionIcon != null) {
                            Icon(
                                imageVector = secondaryActionIcon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = secondaryActionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }

                IconButton(
                    onClick = {
                        keyboardController?.hide()
                        onDismiss()
                    },
                    modifier = Modifier.testTag(closeTestTag),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = closeCd,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val searchShape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(searchShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .border(1.dp, autoColors.cardBorder, searchShape)
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.nav_picker_search_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { keyboardController?.hide() },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(searchTestTag),
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_drawer_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (suggestedApps.isEmpty() && otherApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.drawer_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag(gridTestTag),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (suggestedApps.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "header_suggested") {
                            Text(
                                text = suggestedLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                            )
                        }
                        items(items = suggestedApps, key = { "sug_${it.id}" }) { app ->
                            AppPickerTile(
                                app = app,
                                isSelected = matchesSelected(app),
                                selectCdRes = selectCdRes,
                                tileTagPrefix = tileTagPrefix,
                                onClick = {
                                    keyboardController?.hide()
                                    onSelectApp(app)
                                },
                            )
                        }
                    }

                    if (otherApps.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "header_all") {
                            Text(
                                text = allAppsLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = if (suggestedApps.isNotEmpty()) 10.dp else 4.dp, bottom = 2.dp),
                            )
                        }
                        items(items = otherApps, key = { "all_${it.id}" }) { app ->
                            AppPickerTile(
                                app = app,
                                isSelected = matchesSelected(app),
                                selectCdRes = selectCdRes,
                                tileTagPrefix = tileTagPrefix,
                                onClick = {
                                    keyboardController?.hide()
                                    onSelectApp(app)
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
private fun AppPickerTile(
    app: InstalledApp,
    isSelected: Boolean,
    selectCdRes: Int,
    tileTagPrefix: String,
    onClick: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val tileShape = RoundedCornerShape(16.dp)
    val iconShape = RoundedCornerShape(14.dp)
    val cd = stringResource(selectCdRes, app.label)
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 92.dp)
            .clip(tileShape)
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
            )
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else autoColors.cardBorder,
                shape = tileShape,
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) { contentDescription = cd }
            .testTag("${tileTagPrefix}_${app.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(iconShape),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(iconShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
