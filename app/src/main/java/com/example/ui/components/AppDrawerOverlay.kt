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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.R
import com.example.apps.InstalledApp
import com.example.ui.theme.DriveDeckTheme

private val DrawerSearchShape = RoundedCornerShape(16.dp)
private val DrawerTileShape = RoundedCornerShape(18.dp)
private val DrawerIconShape = RoundedCornerShape(16.dp)

@Composable
fun AppDrawerOverlay(
    apps: List<InstalledApp>,
    hiddenAppIds: Set<String>,
    isLoading: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onAppClick: (InstalledApp) -> Unit,
    onToggleAppHidden: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isManagingHidden by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        if (isManagingHidden) {
            isManagingHidden = false
        } else {
            onDismiss()
        }
    }

    val autoColors = DriveDeckTheme.colors
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val keyboardController = LocalSoftwareKeyboardController.current
    val backdropInteraction = remember { MutableInteractionSource() }
    val scrimColor = remember(autoColors.drawerScrim, isPerfMode) {
        if (isPerfMode) autoColors.drawerScrim.copy(alpha = 1f) else autoColors.drawerScrim
    }

    val hiddenCount = remember(apps, hiddenAppIds) {
        apps.count { it.id in hiddenAppIds }
    }

    val filteredApps = remember(apps, hiddenAppIds, searchQuery, isManagingHidden) {
        val trimmed = searchQuery.trim().lowercase()
        val base = if (isManagingHidden) {
            apps
        } else if (hiddenAppIds.isEmpty()) {
            apps
        } else {
            apps.filter { it.id !in hiddenAppIds }
        }
        val matching = if (trimmed.isEmpty()) {
            base
        } else {
            base.filter { app ->
                val key = app.searchKey
                if (key.isNotEmpty()) {
                    key.contains(trimmed)
                } else {
                    app.label.contains(trimmed, ignoreCase = true) ||
                        app.packageName.contains(trimmed, ignoreCase = true) ||
                        app.activityName.contains(trimmed, ignoreCase = true)
                }
            }
        }
        if (isManagingHidden) {
            matching.sortedWith(
                compareBy<InstalledApp> { it.id in hiddenAppIds }
                    .thenBy { it.label.lowercase() },
            )
        } else {
            matching
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(scrimColor)
            .clickable(
                interactionSource = backdropInteraction,
                indication = null,
                onClick = {},
            )
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("app_drawer_overlay"),
    ) {
        // Header row: title + search input + manage hidden + close button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column {
                Text(
                    text = stringResource(
                        if (isManagingHidden) R.string.drawer_manage_hidden else R.string.drawer_title,
                    ),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
                if (hiddenCount > 0) {
                    Text(
                        text = stringResource(R.string.drawer_hidden_count, hiddenCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            val searchShape = DrawerSearchShape
            Row(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 420.dp)
                    .heightIn(min = 48.dp)
                    .clip(searchShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, autoColors.cardBorder, searchShape)
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.drawer_search_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { keyboardController?.hide() },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_drawer_search_input"),
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.testTag("app_drawer_clear_search"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_drawer_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (isManagingHidden) {
                Button(
                    onClick = { isManagingHidden = false },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("app_drawer_manage_done_button"),
                ) {
                    Text(
                        text = stringResource(R.string.drawer_manage_done),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            } else {
                IconButton(
                    onClick = {
                        keyboardController?.hide()
                        isManagingHidden = true
                    },
                    modifier = Modifier.testTag("app_drawer_manage_hidden_button"),
                ) {
                    Icon(
                        imageVector = if (hiddenCount > 0) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = stringResource(R.string.cd_manage_hidden_apps),
                        tint = if (hiddenCount > 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        },
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            IconButton(
                onClick = {
                    keyboardController?.hide()
                    isManagingHidden = false
                    onDismiss()
                },
                modifier = Modifier.testTag("app_drawer_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close_drawer),
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when {
            isLoading && apps.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.drawer_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            filteredApps.isEmpty() -> {
                val allAppsHidden = !isManagingHidden && searchQuery.isBlank() && apps.isNotEmpty()
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (allAppsHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(
                                if (allAppsHidden) R.string.drawer_all_hidden else R.string.drawer_empty,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (allAppsHidden) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { isManagingHidden = true },
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("app_drawer_empty_manage_button"),
                            ) {
                                Text(text = stringResource(R.string.drawer_show_hidden_action))
                            }
                        }
                    }
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 112.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("app_drawer_grid"),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(
                        items = filteredApps,
                        key = { it.id },
                        contentType = { "app_tile" },
                    ) { app ->
                        val isHidden = isManagingHidden && app.id in hiddenAppIds
                        AppDrawerTile(
                            app = app,
                            isManagingHidden = isManagingHidden,
                            isHidden = isHidden,
                            onClick = {
                                if (isManagingHidden) {
                                    onToggleAppHidden(app.id)
                                } else {
                                    keyboardController?.hide()
                                    onAppClick(app)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppDrawerTile(
    app: InstalledApp,
    isManagingHidden: Boolean,
    isHidden: Boolean,
    onClick: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val manageCd = if (isManagingHidden) {
        stringResource(if (isHidden) R.string.cd_show_app else R.string.cd_hide_app, app.label)
    } else {
        app.label
    }
    val dimIcon = isManagingHidden && isHidden
    val iconMod = if (dimIcon) {
        Modifier
            .size(56.dp)
            .clip(DrawerIconShape)
            .graphicsLayer { alpha = 0.42f }
    } else {
        Modifier
            .size(56.dp)
            .clip(DrawerIconShape)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DrawerTileShape)
            .then(
                if (dimIcon) {
                    Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) { contentDescription = manageCd }
            .testTag("app_tile_${app.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = iconMod,
                )
            } else {
                Box(
                    modifier = iconMod
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, autoColors.cardBorder, DrawerIconShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            if (isManagingHidden) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            if (isHidden) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                        .border(1.5.dp, autoColors.drawerScrim, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = if (isHidden) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        },
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onBackground.copy(
                alpha = if (isManagingHidden && isHidden) 0.55f else 1f,
            ),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
