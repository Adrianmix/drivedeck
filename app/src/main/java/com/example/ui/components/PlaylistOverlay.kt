package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.media.MediaBrowsePage
import com.example.media.MediaBrowserItemState
import com.example.media.MediaQueueItemState
import com.example.media.MediaTrackHistoryItem
import com.example.media.PowerampApiHelper
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures

private enum class PlaylistPanelMode { QUEUE, BROWSE }

@Composable
fun PlaylistOverlay(
    queue: List<MediaQueueItemState>,
    trackHistory: List<MediaTrackHistoryItem> = emptyList(),
    browseStack: List<MediaBrowsePage> = emptyList(),
    powerampNeedsPermission: Boolean = false,
    sourceAppName: String,
    hasActiveSession: Boolean,
    isPlaying: Boolean,
    isShuffleEnabled: Boolean,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSelectTrack: (Long) -> Unit,
    onSelectHistoryTrack: (MediaTrackHistoryItem) -> Unit = {},
    onOpenBrowseItem: (MediaBrowserItemState) -> Unit = {},
    onBrowseBack: () -> Boolean = { false },
    onPlayAllFromBrowse: (MediaBrowsePage, Boolean) -> Unit = { _, _ -> },
    onEnsureBrowseLoaded: () -> Unit = {},
    onRequestPowerampAccess: () -> Unit = {},
    onRefreshQueue: () -> Unit = {},
    onOpenPlayer: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasBrowseContent = browseStack.isNotEmpty()
    var mode by rememberSaveable {
        mutableStateOf(
            if (queue.isEmpty() && (hasBrowseContent || powerampNeedsPermission)) {
                PlaylistPanelMode.BROWSE
            } else {
                PlaylistPanelMode.QUEUE
            },
        )
    }

    LaunchedEffect(sourceAppName) {
        mode = if (queue.isEmpty() && (browseStack.isNotEmpty() || powerampNeedsPermission)) {
            PlaylistPanelMode.BROWSE
        } else {
            PlaylistPanelMode.QUEUE
        }
    }

    BackHandler(enabled = true) {
        if (mode == PlaylistPanelMode.BROWSE && onBrowseBack()) {
            // Handled by popping one folder level
        } else {
            onDismiss()
        }
    }

    val autoColors = DriveDeckTheme.colors
    val cardInteraction = remember { MutableInteractionSource() }
    val panelShape = RoundedCornerShape(20.dp)
    val currentBrowsePage = browseStack.lastOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(panelShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(autoColors.cardSurfaceTop, autoColors.cardSurfaceBottom),
                ),
            )
            .border(1.dp, autoColors.cardBorder, panelShape)
            .clickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = {},
            )
            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 12.dp)
            .testTag("playlist_overlay"),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (mode == PlaylistPanelMode.BROWSE && browseStack.size > 1) {
                    IconButton(
                        onClick = { onBrowseBack() },
                        modifier = Modifier.testTag("playlist_browse_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_playlist_browse_back),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    Icon(
                        imageVector = if (mode == PlaylistPanelMode.BROWSE) {
                            Icons.Rounded.LibraryMusic
                        } else {
                            Icons.AutoMirrored.Rounded.QueueMusic
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    val headerTitle = when {
                        mode == PlaylistPanelMode.BROWSE && currentBrowsePage != null -> currentBrowsePage.title
                        mode == PlaylistPanelMode.BROWSE -> stringResource(R.string.playlist_tab_browse)
                        queue.isNotEmpty() || trackHistory.isEmpty() -> stringResource(R.string.playlist_title)
                        else -> stringResource(R.string.playlist_recent_title)
                    }
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitleText = when {
                        mode == PlaylistPanelMode.BROWSE && currentBrowsePage != null && !currentBrowsePage.isLoading -> {
                            val count = currentBrowsePage.items.size
                            if (count == 1) stringResource(R.string.playlist_item_count_single)
                            else stringResource(R.string.playlist_item_count, count)
                        }
                        mode == PlaylistPanelMode.QUEUE && queue.isNotEmpty() -> {
                            if (queue.size == 1) stringResource(R.string.playlist_track_count_single)
                            else stringResource(R.string.playlist_track_count, queue.size)
                        }
                        mode == PlaylistPanelMode.QUEUE && trackHistory.isNotEmpty() -> {
                            stringResource(R.string.playlist_recent_subtitle, trackHistory.size)
                        }
                        else -> sourceAppName
                    }
                    if (subtitleText.isNotBlank()) {
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    onRefreshQueue()
                    if (mode == PlaylistPanelMode.BROWSE) onEnsureBrowseLoaded()
                },
                modifier = Modifier.testTag("playlist_refresh_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh_playlist),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("playlist_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close_playlist),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Compact Queue / Browse switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 8.dp, top = 4.dp, bottom = 8.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .border(1.dp, autoColors.cardBorder, RoundedCornerShape(14.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PlaylistModeTab(
                label = stringResource(R.string.playlist_tab_queue),
                selected = mode == PlaylistPanelMode.QUEUE,
                testTag = "playlist_tab_queue",
                onClick = { mode = PlaylistPanelMode.QUEUE },
                modifier = Modifier.weight(1f),
            )
            PlaylistModeTab(
                label = stringResource(R.string.playlist_tab_browse),
                selected = mode == PlaylistPanelMode.BROWSE,
                testTag = "playlist_tab_browse",
                onClick = {
                    mode = PlaylistPanelMode.BROWSE
                    onEnsureBrowseLoaded()
                },
                modifier = Modifier.weight(1f),
            )
        }

        if (powerampNeedsPermission) {
            PowerampAccessBanner(
                onRequestAccess = onRequestPowerampAccess,
                modifier = Modifier.padding(end = 8.dp, bottom = 8.dp),
            )
        }

        when (mode) {
            PlaylistPanelMode.QUEUE -> PlaylistQueueBody(
                queue = queue,
                trackHistory = trackHistory,
                sourceAppName = sourceAppName,
                hasActiveSession = hasActiveSession,
                isPlaying = isPlaying,
                isShuffleEnabled = isShuffleEnabled,
                onPlayAll = onPlayAll,
                onShuffleAll = onShuffleAll,
                onSelectTrack = onSelectTrack,
                onSelectHistoryTrack = onSelectHistoryTrack,
                onOpenBrowse = {
                    mode = PlaylistPanelMode.BROWSE
                    onEnsureBrowseLoaded()
                },
                onOpenPlayer = {
                    onDismiss()
                    onOpenPlayer()
                },
                modifier = Modifier.weight(1f),
            )

            PlaylistPanelMode.BROWSE -> PlaylistBrowseBody(
                page = currentBrowsePage,
                sourceAppName = sourceAppName,
                hasActiveSession = hasActiveSession,
                isPlaying = isPlaying,
                isShuffleEnabled = isShuffleEnabled,
                onOpenItem = onOpenBrowseItem,
                onPlayAll = { page, shuffle -> onPlayAllFromBrowse(page, shuffle) },
                onRetry = onEnsureBrowseLoaded,
                onOpenPlayer = {
                    onDismiss()
                    onOpenPlayer()
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PlaylistModeTab(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(150),
        label = "playlist_mode_bg_$testTag",
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(150),
        label = "playlist_mode_fg_$testTag",
    )
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = fgColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun PowerampAccessBanner(
    onRequestAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.LockOpen,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.playlist_poweramp_access_title),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.playlist_poweramp_access_body),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FilledTonalButton(
            onClick = onRequestAccess,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("playlist_grant_poweramp_button"),
        ) {
            Text(
                text = stringResource(R.string.playlist_poweramp_grant_action),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PlaylistQueueBody(
    queue: List<MediaQueueItemState>,
    trackHistory: List<MediaTrackHistoryItem>,
    sourceAppName: String,
    hasActiveSession: Boolean,
    isPlaying: Boolean,
    isShuffleEnabled: Boolean,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSelectTrack: (Long) -> Unit,
    onSelectHistoryTrack: (MediaTrackHistoryItem) -> Unit,
    onOpenBrowse: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (queue.isEmpty() && trackHistory.isEmpty()) {
            EmptyPlaylistCard(
                title = stringResource(R.string.playlist_empty_title),
                body = stringResource(R.string.playlist_empty_body),
                sourceAppName = sourceAppName,
                hasActiveSession = hasActiveSession,
                secondaryActionLabel = stringResource(R.string.playlist_tab_browse),
                onSecondaryAction = onOpenBrowse,
                onOpenPlayer = onOpenPlayer,
                modifier = Modifier.weight(1f),
            )
        } else if (queue.isEmpty()) {
            Text(
                text = stringResource(R.string.playlist_recent_hint),
                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp, bottom = 8.dp),
            )
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(end = 8.dp)
                    .testTag("playlist_history_list"),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                contentPadding = PaddingValues(bottom = 4.dp),
            ) {
                itemsIndexed(
                    items = trackHistory,
                    key = { _, item -> item.key },
                    contentType = { _, _ -> "history_row" },
                ) { index, item ->
                    PlaylistHistoryRow(
                        item = item,
                        isCurrent = index == 0,
                        isPlaying = index == 0 && isPlaying,
                        onClick = { onSelectHistoryTrack(item) },
                    )
                }
            }
            if (hasActiveSession && sourceAppName.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                OpenPlayerButton(
                    sourceAppName = sourceAppName,
                    onClick = onOpenPlayer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp),
                )
            }
        } else {
            PlayShuffleRow(
                isShuffleEnabled = isShuffleEnabled,
                onPlayAll = onPlayAll,
                onShuffleAll = onShuffleAll,
                modifier = Modifier.padding(end = 8.dp, bottom = 8.dp),
            )
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(end = 8.dp)
                    .testTag("playlist_track_list"),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                contentPadding = PaddingValues(bottom = 4.dp),
            ) {
                itemsIndexed(
                    items = queue,
                    key = { index, item -> item.powerampUri ?: item.mediaId ?: "${item.queueId}_$index" },
                    contentType = { _, _ -> "queue_row" },
                ) { index, item ->
                    PlaylistTrackRow(
                        index = index + 1,
                        item = item,
                        isPlaying = isPlaying && item.isActive,
                        onClick = { onSelectTrack(item.queueId) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaylistBrowseBody(
    page: MediaBrowsePage?,
    sourceAppName: String,
    hasActiveSession: Boolean,
    isPlaying: Boolean,
    isShuffleEnabled: Boolean,
    onOpenItem: (MediaBrowserItemState) -> Unit,
    onPlayAll: (MediaBrowsePage, Boolean) -> Unit,
    onRetry: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        when {
            page == null -> {
                EmptyPlaylistCard(
                    title = stringResource(R.string.playlist_browse_empty_title),
                    body = stringResource(R.string.playlist_browse_empty_body),
                    sourceAppName = sourceAppName,
                    hasActiveSession = hasActiveSession,
                    secondaryActionLabel = stringResource(R.string.playlist_retry_action),
                    onSecondaryAction = onRetry,
                    onOpenPlayer = onOpenPlayer,
                    modifier = Modifier.weight(1f),
                )
            }

            page.isLoading -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(30.dp),
                            strokeWidth = 3.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.playlist_browse_loading),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            page.items.isEmpty() -> {
                EmptyPlaylistCard(
                    title = stringResource(R.string.playlist_browse_empty_title),
                    body = page.error ?: stringResource(R.string.playlist_browse_empty_body),
                    sourceAppName = sourceAppName,
                    hasActiveSession = hasActiveSession,
                    secondaryActionLabel = stringResource(R.string.playlist_retry_action),
                    onSecondaryAction = onRetry,
                    onOpenPlayer = onOpenPlayer,
                    modifier = Modifier.weight(1f),
                )
            }

            else -> {
                val hasPlayable = page.items.any { it.isPlayable } ||
                    page.nodeId.startsWith(PowerampApiHelper.NODE_PLAYLIST_PREFIX)
                if (hasPlayable) {
                    PlayShuffleRow(
                        isShuffleEnabled = isShuffleEnabled,
                        onPlayAll = { onPlayAll(page, false) },
                        onShuffleAll = { onPlayAll(page, true) },
                        modifier = Modifier.padding(end = 8.dp, bottom = 8.dp),
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(end = 8.dp)
                        .testTag("playlist_browse_list"),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    contentPadding = PaddingValues(bottom = 4.dp),
                ) {
                    itemsIndexed(
                        items = page.items,
                        key = { index, item -> "${item.id}_$index" },
                        contentType = { _, item -> if (item.isBrowsable) "browse_folder" else "browse_track" },
                    ) { index, item ->
                        BrowseItemRow(
                            index = index + 1,
                            item = item,
                            isPlaying = isPlaying && item.isActive,
                            onClick = { onOpenItem(item) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayShuffleRow(
    isShuffleEnabled: Boolean,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playAllCd = stringResource(R.string.cd_playlist_play_all)
    val shuffleCd = stringResource(R.string.cd_playlist_shuffle)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onPlayAll,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .semantics { contentDescription = playAllCd }
                .testTag("playlist_play_all_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.playlist_play_all),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        FilledTonalButton(
            onClick = onShuffleAll,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = if (isShuffleEnabled) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                contentColor = if (isShuffleEnabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .semantics { contentDescription = shuffleCd }
                .testTag("playlist_shuffle_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = stringResource(R.string.playlist_shuffle),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EmptyPlaylistCard(
    title: String,
    body: String,
    sourceAppName: String,
    hasActiveSession: Boolean,
    secondaryActionLabel: String,
    onSecondaryAction: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalButton(
                onClick = onSecondaryAction,
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("playlist_secondary_action_button"),
            ) {
                Text(
                    text = secondaryActionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                )
            }
            if (hasActiveSession && sourceAppName.isNotBlank()) {
                OpenPlayerButton(sourceAppName = sourceAppName, onClick = onOpenPlayer)
            }
        }
    }
}

@Composable
private fun OpenPlayerButton(
    sourceAppName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("playlist_open_player_button"),
    ) {
        Text(
            text = stringResource(R.string.playlist_open_player, sourceAppName),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun BrowseItemRow(
    index: Int,
    item: MediaBrowserItemState,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val rowShape = RoundedCornerShape(12.dp)
    val interaction = remember { MutableInteractionSource() }
    val cd = stringResource(
        if (item.isBrowsable) R.string.cd_open_browse_folder else R.string.cd_play_queue_item,
        item.title,
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(rowShape)
            .background(
                if (item.isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            )
            .border(
                width = 1.dp,
                color = if (item.isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else autoColors.cardBorder,
                shape = rowShape,
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .semantics(mergeDescendants = true) { contentDescription = cd }
            .testTag("playlist_browse_item_$index"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.width(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            when {
                isPlaying -> Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = autoColors.statusSuccess,
                    modifier = Modifier.size(18.dp),
                )
                item.isBrowsable && item.title.contains("playlist", ignoreCase = true) -> Icon(
                    imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                item.isBrowsable -> Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                item.isActive -> Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                else -> Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = if (item.isActive || item.isBrowsable) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (item.isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.subtitle.isNotBlank()) {
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (item.isBrowsable) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun PlaylistTrackRow(
    index: Int,
    item: MediaQueueItemState,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val rowShape = RoundedCornerShape(12.dp)
    val cd = stringResource(R.string.cd_play_queue_item, item.title)
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(rowShape)
            .background(
                if (item.isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            )
            .border(
                width = 1.dp,
                color = if (item.isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else autoColors.cardBorder,
                shape = rowShape,
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .semantics(mergeDescendants = true) { contentDescription = cd }
            .testTag("playlist_track_item_${item.queueId}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.width(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (isPlaying) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = autoColors.statusSuccess,
                    modifier = Modifier.size(18.dp),
                )
            } else if (item.isActive) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Text(
                    text = index.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = if (item.isActive) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (item.isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.subtitle.isNotBlank()) {
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PlaylistHistoryRow(
    item: MediaTrackHistoryItem,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val rowShape = RoundedCornerShape(12.dp)
    val cd = stringResource(R.string.cd_play_queue_item, item.title)
    val interaction = remember { MutableInteractionSource() }
    val subtitleText = listOf(item.artist, item.sourceAppName)
        .filter { it.isNotBlank() }
        .joinToString(" · ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(rowShape)
            .background(
                if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.68f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            )
            .border(
                width = 1.dp,
                color = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.42f) else autoColors.cardBorder,
                shape = rowShape,
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .semantics(mergeDescendants = true) { contentDescription = cd }
            .testTag("playlist_history_item_${item.title.lowercase().replace(' ', '_')}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.width(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            when {
                isPlaying -> Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = autoColors.statusSuccess,
                    modifier = Modifier.size(18.dp),
                )
                isCurrent -> Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                else -> Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitleText.isNotBlank()) {
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
