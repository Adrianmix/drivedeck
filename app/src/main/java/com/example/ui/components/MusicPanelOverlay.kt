package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.media.GroupedLocalLibrary
import com.example.media.LocalLibraryState
import com.example.media.LocalLibraryTab
import com.example.media.LocalMusicConstants
import com.example.media.LocalMusicPlaybackState
import com.example.media.LocalTrack
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures

private data class MusicDrilldown(
    val title: String,
    val subtitle: String,
    val tracks: List<LocalTrack>,
)

@Composable
fun MusicPanelOverlay(
    library: LocalLibraryState,
    playback: LocalMusicPlaybackState,
    showEqButton: Boolean,
    onPlayTrack: (LocalTrack, List<LocalTrack>) -> Unit,
    onPlayAll: (List<LocalTrack>, Boolean) -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onRescanLibrary: () -> Unit,
    onToggleUsbMusicMode: () -> Unit,
    onRequestAudioPermission: () -> Unit,
    onPickMusicFolder: () -> Unit,
    onClearCustomFolder: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(LocalLibraryTab.SONGS) }
    var searchQuery by remember { mutableStateOf("") }
    var drilldown by remember { mutableStateOf<MusicDrilldown?>(null) }

    LaunchedEffect(library.isUsbOnlyMode) {
        drilldown = null
    }

    BackHandler(enabled = true) {
        if (drilldown != null) {
            drilldown = null
        } else {
            onDismiss()
        }
    }

    val autoColors = DriveDeckTheme.colors
    val backdropInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    val panelShape = RoundedCornerShape(24.dp)

    val activeSourceTracks = remember(library.tracks, library.isUsbOnlyMode) {
        if (library.isUsbOnlyMode) LocalMusicConstants.filterUsbTracks(library.tracks)
        else library.tracks
    }
    val activeGrouped = remember(
        activeSourceTracks,
        library.isUsbOnlyMode,
        library.albums,
        library.artists,
        library.folders,
    ) {
        if (library.isUsbOnlyMode) {
            LocalMusicConstants.groupLocalLibrary(activeSourceTracks)
        } else {
            GroupedLocalLibrary(
                albums = library.albums,
                artists = library.artists,
                folders = library.folders,
            )
        }
    }

    val filteredSongs = remember(activeSourceTracks, searchQuery) {
        LocalMusicConstants.filterTracks(activeSourceTracks, searchQuery)
    }
    val filteredAlbums = remember(activeGrouped.albums, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) activeGrouped.albums
        else activeGrouped.albums.filter {
            it.name.lowercase().contains(q) || it.artist.lowercase().contains(q)
        }
    }
    val filteredArtists = remember(activeGrouped.artists, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) activeGrouped.artists
        else activeGrouped.artists.filter { it.name.lowercase().contains(q) }
    }
    val filteredFolders = remember(activeGrouped.folders, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) activeGrouped.folders
        else activeGrouped.folders.filter {
            it.name.lowercase().contains(q) || it.path.lowercase().contains(q)
        }
    }
    val filteredDrilldownTracks = remember(drilldown, searchQuery) {
        drilldown?.let { LocalMusicConstants.filterTracks(it.tracks, searchQuery) } ?: emptyList()
    }
    val playlistTracks = remember(playback.queue, activeSourceTracks, library.isUsbOnlyMode, searchQuery) {
        val source = if (library.isUsbOnlyMode) {
            activeSourceTracks
        } else if (playback.queue.isNotEmpty()) {
            playback.queue
        } else {
            activeSourceTracks
        }
        LocalMusicConstants.filterTracks(source, searchQuery)
    }

    val activePlayAllList = when {
        drilldown != null -> filteredDrilldownTracks
        selectedTab == LocalLibraryTab.QUEUE -> playlistTracks
        else -> filteredSongs
    }
    val usingLiveQueue = !library.isUsbOnlyMode && playback.queue.isNotEmpty()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(autoColors.drawerScrim.copy(alpha = 0.86f))
            .clickable(
                interactionSource = backdropInteraction,
                indication = null,
                onClick = onDismiss,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("music_panel_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1040.dp)
                .clip(panelShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, autoColors.cardBorder, panelShape)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = {},
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Compact Top Header
            MusicPanelHeader(
                library = library,
                drilldown = drilldown,
                activeTrackCount = activeSourceTracks.size,
                showEqButton = showEqButton,
                onBack = { drilldown = null },
                onOpenEqualizer = onOpenEqualizer,
                onToggleUsbMusicMode = onToggleUsbMusicMode,
                onPickMusicFolder = onPickMusicFolder,
                onRescanLibrary = onRescanLibrary,
                onDismiss = onDismiss,
            )

            // Main adaptive body: two-pane side-by-side on wide/landscape displays, stacked on narrow
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val isWide = maxWidth >= 600.dp
                if (isWide) {
                    val leftPaneWidth = (maxWidth * 0.35f).coerceIn(248.dp, 310.dp)
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Left Pane: compact player, search, icon actions, category switcher, custom folder chip
                        Column(
                            modifier = Modifier
                                .width(leftPaneWidth)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MusicMiniPlayerCard(
                                playback = playback,
                                onTogglePlayPause = onTogglePlayPause,
                                onSkipPrevious = onSkipPrevious,
                                onSkipNext = onSkipNext,
                            )

                            MusicSearchField(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                hint = stringResource(R.string.music_panel_search_short),
                            )

                            MusicActionIconRow(
                                trackCount = activePlayAllList.size,
                                isUsbOnlyMode = library.isUsbOnlyMode,
                                canPlay = activePlayAllList.isNotEmpty(),
                                onPlayAll = { onPlayAll(activePlayAllList, false) },
                                onShuffle = { onPlayAll(activePlayAllList, true) },
                            )

                            MusicCategoryGrid(
                                selectedTab = selectedTab,
                                isDrilldownActive = drilldown != null,
                                playlistCount = playlistTracks.size,
                                onSelectTab = { tab ->
                                    drilldown = null
                                    selectedTab = tab
                                },
                            )

                            if (library.customFolderUri.isNotBlank()) {
                                CustomFolderChip(
                                    folderName = library.customFolderName,
                                    onClear = onClearCustomFolder,
                                )
                            }
                        }

                        // Right Pane: permission banner (when needed) + full-height scrollable music list with artwork
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (!library.hasAudioPermission && library.customFolderUri.isBlank() && !library.isUsbOnlyMode) {
                                MusicPermissionBanner(
                                    onPickMusicFolder = onPickMusicFolder,
                                    onRequestAudioPermission = onRequestAudioPermission,
                                )
                            }

                            MusicContentList(
                                library = library,
                                playback = playback,
                                activeSourceTracks = activeSourceTracks,
                                selectedTab = selectedTab,
                                searchQuery = searchQuery,
                                drilldown = drilldown,
                                filteredSongs = filteredSongs,
                                filteredAlbums = filteredAlbums,
                                filteredArtists = filteredArtists,
                                filteredFolders = filteredFolders,
                                filteredDrilldownTracks = filteredDrilldownTracks,
                                playlistTracks = playlistTracks,
                                usingLiveQueue = usingLiveQueue,
                                onSelectDrilldown = { drilldown = it },
                                onPlayTrack = onPlayTrack,
                                onJumpToQueueIndex = onJumpToQueueIndex,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            )
                        }
                    }
                } else {
                    // Narrow portrait fallback
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!library.hasAudioPermission && library.customFolderUri.isBlank() && !library.isUsbOnlyMode) {
                            MusicPermissionBanner(
                                onPickMusicFolder = onPickMusicFolder,
                                onRequestAudioPermission = onRequestAudioPermission,
                            )
                        } else if (library.customFolderUri.isNotBlank()) {
                            CustomFolderChip(
                                folderName = library.customFolderName,
                                onClear = onClearCustomFolder,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MusicSearchField(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                hint = stringResource(R.string.music_panel_search_short),
                                modifier = Modifier.weight(1f),
                            )
                            if (activePlayAllList.isNotEmpty()) {
                                MusicCompactPlayShuffleButtons(
                                    onPlayAll = { onPlayAll(activePlayAllList, false) },
                                    onShuffle = { onPlayAll(activePlayAllList, true) },
                                )
                            }
                        }

                        if (drilldown == null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                MusicTabChip(
                                    label = stringResource(R.string.music_tab_songs),
                                    icon = Icons.Rounded.MusicNote,
                                    selected = selectedTab == LocalLibraryTab.SONGS,
                                    onClick = { selectedTab = LocalLibraryTab.SONGS },
                                    testTag = "music_tab_songs",
                                )
                                MusicTabChip(
                                    label = stringResource(R.string.music_tab_albums),
                                    icon = Icons.Rounded.Album,
                                    selected = selectedTab == LocalLibraryTab.ALBUMS,
                                    onClick = { selectedTab = LocalLibraryTab.ALBUMS },
                                    testTag = "music_tab_albums",
                                )
                                MusicTabChip(
                                    label = stringResource(R.string.music_tab_artists),
                                    icon = Icons.Rounded.Person,
                                    selected = selectedTab == LocalLibraryTab.ARTISTS,
                                    onClick = { selectedTab = LocalLibraryTab.ARTISTS },
                                    testTag = "music_tab_artists",
                                )
                                MusicTabChip(
                                    label = stringResource(R.string.music_tab_folders),
                                    icon = Icons.Rounded.Folder,
                                    selected = selectedTab == LocalLibraryTab.FOLDERS,
                                    onClick = { selectedTab = LocalLibraryTab.FOLDERS },
                                    testTag = "music_tab_folders",
                                )
                                MusicTabChip(
                                    label = if (playlistTracks.isNotEmpty()) {
                                        stringResource(R.string.music_tab_playlist_count, playlistTracks.size)
                                    } else {
                                        stringResource(R.string.music_tab_playlist)
                                    },
                                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                    selected = selectedTab == LocalLibraryTab.QUEUE,
                                    onClick = { selectedTab = LocalLibraryTab.QUEUE },
                                    testTag = "music_tab_playlist",
                                )
                            }
                        }

                        MusicContentList(
                            library = library,
                            playback = playback,
                            activeSourceTracks = activeSourceTracks,
                            selectedTab = selectedTab,
                            searchQuery = searchQuery,
                            drilldown = drilldown,
                            filteredSongs = filteredSongs,
                            filteredAlbums = filteredAlbums,
                            filteredArtists = filteredArtists,
                            filteredFolders = filteredFolders,
                            filteredDrilldownTracks = filteredDrilldownTracks,
                            playlistTracks = playlistTracks,
                            usingLiveQueue = usingLiveQueue,
                            onSelectDrilldown = { drilldown = it },
                            onPlayTrack = onPlayTrack,
                            onJumpToQueueIndex = onJumpToQueueIndex,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )

                        MusicMiniPlayerCard(
                            playback = playback,
                            onTogglePlayPause = onTogglePlayPause,
                            onSkipPrevious = onSkipPrevious,
                            onSkipNext = onSkipNext,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicPanelHeader(
    library: LocalLibraryState,
    drilldown: MusicDrilldown?,
    activeTrackCount: Int,
    showEqButton: Boolean,
    onBack: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onToggleUsbMusicMode: () -> Unit,
    onPickMusicFolder: () -> Unit,
    onRescanLibrary: () -> Unit,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (drilldown != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("music_panel_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_music_panel_back),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (library.isUsbOnlyMode) Icons.Rounded.Usb else Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = drilldown?.title ?: stringResource(R.string.music_panel_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            textDirection = TextDirection.Content,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (library.isUsbOnlyMode && drilldown == null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.music_panel_usb_mode_badge),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        }
                    }
                }
                val subtitle = drilldown?.subtitle ?: when {
                    library.isScanning -> stringResource(R.string.music_panel_scanning)
                    library.isUsbOnlyMode && library.usbDeviceLabel.isNotBlank() ->
                        "${stringResource(R.string.music_panel_usb_label, library.usbDeviceLabel)} • ${stringResource(R.string.music_panel_track_count, activeTrackCount)}"
                    library.isUsbOnlyMode -> stringResource(R.string.music_panel_usb_subtitle, activeTrackCount)
                    activeTrackCount == 0 -> stringResource(R.string.music_panel_empty_subtitle)
                    else -> stringResource(R.string.music_panel_track_count, activeTrackCount)
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TabularFigures),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            if (showEqButton) {
                IconButton(
                    onClick = onOpenEqualizer,
                    modifier = Modifier.testTag("music_panel_eq_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Equalizer,
                        contentDescription = stringResource(R.string.cd_open_equalizer),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // USB removable storage button — enabled when a USB drive is connected
            val usbCd = stringResource(
                when {
                    !library.isUsbConnected -> R.string.cd_music_panel_usb_disconnected
                    library.isUsbOnlyMode -> R.string.cd_music_panel_usb_active
                    else -> R.string.cd_music_panel_usb_scan
                },
            )
            IconButton(
                onClick = onToggleUsbMusicMode,
                enabled = library.isUsbConnected,
                modifier = Modifier
                    .semantics { contentDescription = usbCd }
                    .testTag("music_panel_usb_button"),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (library.isUsbOnlyMode) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(
                                alpha = if (library.isUsbConnected) 0.48f else 0.2f,
                            ),
                        )
                        .then(
                            if (library.isUsbOnlyMode) {
                                Modifier.border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                    shape = CircleShape,
                                )
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Usb,
                        contentDescription = null,
                        tint = when {
                            library.isUsbOnlyMode -> MaterialTheme.colorScheme.primary
                            library.isUsbConnected -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .size(19.dp)
                            .alpha(if (library.isUsbConnected) 1f else 0.36f),
                    )
                }
            }

            IconButton(
                onClick = onPickMusicFolder,
                modifier = Modifier.testTag("music_panel_pick_folder_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CreateNewFolder,
                    contentDescription = stringResource(R.string.music_panel_pick_folder),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = onRescanLibrary,
                modifier = Modifier.testTag("music_panel_rescan_button"),
            ) {
                if (library.isScanning) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.music_panel_rescan),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("music_panel_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close_music_panel),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun MusicMiniPlayerCard(
    playback: LocalMusicPlaybackState,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val currentTrack = playback.currentTrack
    val hasTrack = playback.hasLoadedTrack && currentTrack != null

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (hasTrack) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else autoColors.cardBorder,
                shape = RoundedCornerShape(16.dp),
            )
            .testTag("music_panel_mini_player"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val art = playback.albumArt
                if (art != null) {
                    Image(
                        bitmap = art,
                        contentDescription = currentTrack?.title ?: stringResource(R.string.music_panel_mini_idle_title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                } else {
                    TrackArtworkThumbnail(
                        albumArtUriString = currentTrack?.albumArtUriString,
                        trackUriString = currentTrack?.uriString,
                        contentDescription = currentTrack?.title ?: stringResource(R.string.music_panel_mini_idle_title),
                        size = 46.dp,
                        cornerRadius = 10.dp,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentTrack?.title ?: stringResource(R.string.music_panel_mini_idle_title),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            textDirection = TextDirection.Content,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = currentTrack?.artist ?: stringResource(R.string.music_panel_mini_idle_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(
                            textDirection = TextDirection.Content,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (currentTrack != null && currentTrack.durationMs > 0L) {
                        Text(
                            text = LocalMusicConstants.formatDuration(currentTrack.durationMs),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = TabularFigures,
                                fontSize = 10.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            maxLines = 1,
                        )
                    }
                }
            }

            // Compact Prev / Play-Pause / Next row (all preserving 48.dp outer touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                IconButton(
                    onClick = onSkipPrevious,
                    enabled = hasTrack,
                    modifier = Modifier.testTag("music_panel_mini_prev"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_previous_track),
                        tint = if (hasTrack) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(22.dp),
                    )
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    enabled = hasTrack,
                    modifier = Modifier.testTag("music_panel_mini_play_pause"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (hasTrack) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(
                                if (playback.isPlaying) R.string.cd_pause else R.string.cd_play,
                            ),
                            tint = if (hasTrack) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onSkipNext,
                    enabled = hasTrack,
                    modifier = Modifier.testTag("music_panel_mini_next"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next_track),
                        tint = if (hasTrack) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MusicSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
            .border(1.dp, autoColors.cardBorder, RoundedCornerShape(13.dp))
            .padding(start = 10.dp, end = if (query.isNotEmpty()) 0.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(17.dp),
        )
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDirection = TextDirection.Content,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("music_panel_search_input"),
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.testTag("music_panel_clear_search_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_clear_search),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

@Composable
private fun MusicActionIconRow(
    trackCount: Int,
    isUsbOnlyMode: Boolean,
    canPlay: Boolean,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = if (isUsbOnlyMode) {
                stringResource(R.string.music_panel_usb_subtitle, trackCount)
            } else {
                stringResource(R.string.music_panel_track_count, trackCount)
            },
            style = MaterialTheme.typography.labelSmall.copy(
                fontFeatureSettings = TabularFigures,
                fontWeight = FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (canPlay) {
            MusicCompactPlayShuffleButtons(
                onPlayAll = onPlayAll,
                onShuffle = onShuffle,
            )
        }
    }
}

@Composable
private fun MusicCompactPlayShuffleButtons(
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val playAllCd = stringResource(R.string.cd_playlist_play_all)
    val shuffleCd = stringResource(R.string.cd_playlist_shuffle)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        IconButton(
            onClick = onPlayAll,
            modifier = Modifier
                .semantics { contentDescription = playAllCd }
                .testTag("music_panel_play_all_button"),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
        IconButton(
            onClick = onShuffle,
            modifier = Modifier
                .semantics { contentDescription = shuffleCd }
                .testTag("music_panel_shuffle_button"),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                    .border(1.dp, autoColors.cardBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

@Composable
private fun MusicCategoryGrid(
    selectedTab: LocalLibraryTab,
    isDrilldownActive: Boolean,
    playlistCount: Int,
    onSelectTab: (LocalLibraryTab) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MusicTabChip(
                label = stringResource(R.string.music_tab_songs),
                icon = Icons.Rounded.MusicNote,
                selected = !isDrilldownActive && selectedTab == LocalLibraryTab.SONGS,
                onClick = { onSelectTab(LocalLibraryTab.SONGS) },
                testTag = "music_tab_songs",
                modifier = Modifier.weight(1f),
            )
            MusicTabChip(
                label = stringResource(R.string.music_tab_albums),
                icon = Icons.Rounded.Album,
                selected = !isDrilldownActive && selectedTab == LocalLibraryTab.ALBUMS,
                onClick = { onSelectTab(LocalLibraryTab.ALBUMS) },
                testTag = "music_tab_albums",
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MusicTabChip(
                label = stringResource(R.string.music_tab_artists),
                icon = Icons.Rounded.Person,
                selected = !isDrilldownActive && selectedTab == LocalLibraryTab.ARTISTS,
                onClick = { onSelectTab(LocalLibraryTab.ARTISTS) },
                testTag = "music_tab_artists",
                modifier = Modifier.weight(1f),
            )
            MusicTabChip(
                label = stringResource(R.string.music_tab_folders),
                icon = Icons.Rounded.Folder,
                selected = !isDrilldownActive && selectedTab == LocalLibraryTab.FOLDERS,
                onClick = { onSelectTab(LocalLibraryTab.FOLDERS) },
                testTag = "music_tab_folders",
                modifier = Modifier.weight(1f),
            )
        }
        MusicTabChip(
            label = if (playlistCount > 0) {
                stringResource(R.string.music_tab_playlist_count, playlistCount)
            } else {
                stringResource(R.string.music_tab_playlist)
            },
            icon = Icons.AutoMirrored.Rounded.QueueMusic,
            selected = !isDrilldownActive && selectedTab == LocalLibraryTab.QUEUE,
            onClick = { onSelectTab(LocalLibraryTab.QUEUE) },
            testTag = "music_tab_playlist",
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MusicPermissionBanner(
    onPickMusicFolder: () -> Unit,
    onRequestAudioPermission: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.music_panel_permission_title),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.music_panel_permission_body),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = onPickMusicFolder,
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("music_panel_banner_folder_button"),
            ) {
                Text(
                    text = stringResource(R.string.music_panel_pick_folder_short),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
            }
            Button(
                onClick = onRequestAudioPermission,
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("music_panel_allow_permission_button"),
            ) {
                Text(
                    text = stringResource(R.string.music_panel_allow_access),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CustomFolderChip(
    folderName: String,
    onClear: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .border(1.dp, autoColors.cardBorder, RoundedCornerShape(12.dp))
            .padding(start = 10.dp, end = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Folder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = stringResource(
                R.string.music_panel_custom_folder_chip,
                folderName.ifEmpty { "Music" },
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = onClear,
            modifier = Modifier.testTag("music_panel_clear_folder_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.music_panel_remove_folder),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun MusicContentList(
    library: LocalLibraryState,
    playback: LocalMusicPlaybackState,
    activeSourceTracks: List<LocalTrack>,
    selectedTab: LocalLibraryTab,
    searchQuery: String,
    drilldown: MusicDrilldown?,
    filteredSongs: List<LocalTrack>,
    filteredAlbums: List<com.example.media.LocalAlbum>,
    filteredArtists: List<com.example.media.LocalArtist>,
    filteredFolders: List<com.example.media.LocalFolder>,
    filteredDrilldownTracks: List<LocalTrack>,
    playlistTracks: List<LocalTrack>,
    usingLiveQueue: Boolean,
    onSelectDrilldown: (MusicDrilldown) -> Unit,
    onPlayTrack: (LocalTrack, List<LocalTrack>) -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        when {
            drilldown != null -> {
                if (filteredDrilldownTracks.isEmpty()) {
                    MusicEmptyState(stringResource(R.string.music_panel_no_matches))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        items(filteredDrilldownTracks, key = { it.id }) { track ->
                            TrackListRow(
                                track = track,
                                isCurrent = playback.currentTrack?.id == track.id,
                                isPlaying = playback.isPlaying && playback.currentTrack?.id == track.id,
                                showUsbBadge = !library.isUsbOnlyMode && track.isRemovableUsb,
                                onClick = { onPlayTrack(track, filteredDrilldownTracks) },
                            )
                        }
                    }
                }
            }

            selectedTab == LocalLibraryTab.QUEUE -> {
                if (playlistTracks.isEmpty()) {
                    MusicEmptyState(
                        when {
                            searchQuery.isNotBlank() -> stringResource(R.string.music_panel_no_matches)
                            library.isUsbOnlyMode -> stringResource(R.string.music_panel_no_usb_tracks)
                            else -> stringResource(R.string.music_panel_playlist_empty)
                        },
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        itemsIndexed(playlistTracks, key = { idx, item -> "${item.id}_$idx" }) { idx, track ->
                            val isCurrent = track.id == playback.currentTrack?.id
                            TrackListRow(
                                track = track,
                                isCurrent = isCurrent,
                                isPlaying = isCurrent && playback.isPlaying,
                                showUsbBadge = !library.isUsbOnlyMode && track.isRemovableUsb,
                                onClick = {
                                    if (usingLiveQueue && searchQuery.isBlank()) {
                                        onJumpToQueueIndex(idx)
                                    } else {
                                        onPlayTrack(track, playlistTracks)
                                    }
                                },
                            )
                        }
                    }
                }
            }

            activeSourceTracks.isEmpty() && !library.isScanning -> {
                MusicEmptyState(
                    when {
                        library.isUsbOnlyMode -> stringResource(R.string.music_panel_no_usb_tracks)
                        library.errorMessage.isNotBlank() -> library.errorMessage
                        else -> stringResource(R.string.music_panel_no_tracks_found)
                    },
                )
            }

            selectedTab == LocalLibraryTab.SONGS -> {
                if (filteredSongs.isEmpty()) {
                    MusicEmptyState(stringResource(R.string.music_panel_no_matches))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        items(filteredSongs, key = { it.id }) { track ->
                            TrackListRow(
                                track = track,
                                isCurrent = playback.currentTrack?.id == track.id,
                                isPlaying = playback.isPlaying && playback.currentTrack?.id == track.id,
                                showUsbBadge = !library.isUsbOnlyMode && track.isRemovableUsb,
                                onClick = { onPlayTrack(track, filteredSongs) },
                            )
                        }
                    }
                }
            }

            selectedTab == LocalLibraryTab.ALBUMS -> {
                if (filteredAlbums.isEmpty()) {
                    MusicEmptyState(stringResource(R.string.music_panel_no_matches))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        items(filteredAlbums, key = { it.key }) { album ->
                            val firstTrack = album.tracks.firstOrNull()
                            GroupListRow(
                                icon = Icons.Rounded.Album,
                                title = album.name,
                                subtitle = "${album.artist} • ${stringResource(R.string.music_panel_track_count, album.trackCount)}",
                                albumArtUriString = album.albumArtUriString ?: firstTrack?.albumArtUriString,
                                trackUriString = firstTrack?.uriString,
                                onClick = {
                                    onSelectDrilldown(
                                        MusicDrilldown(
                                            title = album.name,
                                            subtitle = album.artist,
                                            tracks = album.tracks,
                                        ),
                                    )
                                },
                                testTag = "music_album_row_${album.key.hashCode()}",
                            )
                        }
                    }
                }
            }

            selectedTab == LocalLibraryTab.ARTISTS -> {
                if (filteredArtists.isEmpty()) {
                    MusicEmptyState(stringResource(R.string.music_panel_no_matches))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        items(filteredArtists, key = { it.key }) { artist ->
                            val firstTrack = artist.tracks.firstOrNull { !it.albumArtUriString.isNullOrBlank() }
                                ?: artist.tracks.firstOrNull()
                            GroupListRow(
                                icon = Icons.Rounded.Person,
                                title = artist.name,
                                subtitle = stringResource(
                                    R.string.music_panel_artist_subtitle,
                                    artist.albumCount,
                                    artist.trackCount,
                                ),
                                albumArtUriString = firstTrack?.albumArtUriString,
                                trackUriString = firstTrack?.uriString,
                                onClick = {
                                    onSelectDrilldown(
                                        MusicDrilldown(
                                            title = artist.name,
                                            subtitle = "${artist.trackCount} tracks",
                                            tracks = artist.tracks,
                                        ),
                                    )
                                },
                                testTag = "music_artist_row_${artist.key.hashCode()}",
                            )
                        }
                    }
                }
            }

            selectedTab == LocalLibraryTab.FOLDERS -> {
                if (filteredFolders.isEmpty()) {
                    MusicEmptyState(stringResource(R.string.music_panel_no_matches))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        items(filteredFolders, key = { it.path }) { folder ->
                            val isUsbFolder = folder.tracks.isNotEmpty() && folder.tracks.all { it.isRemovableUsb }
                            GroupListRow(
                                icon = if (isUsbFolder) Icons.Rounded.Usb else Icons.Rounded.Folder,
                                title = folder.name,
                                subtitle = "${folder.path} • ${stringResource(R.string.music_panel_track_count, folder.trackCount)}",
                                albumArtUriString = null,
                                trackUriString = null,
                                onClick = {
                                    onSelectDrilldown(
                                        MusicDrilldown(
                                            title = folder.name,
                                            subtitle = folder.path,
                                            tracks = folder.tracks,
                                        ),
                                    )
                                },
                                testTag = "music_folder_row_${folder.path.hashCode()}",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicTabChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f)
        },
        modifier = modifier
            .heightIn(min = 48.dp)
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else autoColors.cardBorder,
                shape = RoundedCornerShape(12.dp),
            )
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TrackListRow(
    track: LocalTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    showUsbBadge: Boolean = false,
    onClick: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val rowShape = RoundedCornerShape(13.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(rowShape)
            .background(
                if (isCurrent) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.26f)
                },
            )
            .border(
                width = 1.dp,
                color = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else autoColors.cardBorder,
                shape = rowShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag("music_track_row_${track.id.hashCode()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TrackArtworkThumbnail(
            albumArtUriString = track.albumArtUriString,
            trackUriString = track.uriString,
            contentDescription = track.title,
            size = 42.dp,
            cornerRadius = 9.dp,
            isActive = isCurrent,
            isPlaying = isPlaying,
            activeTint = MaterialTheme.colorScheme.primary,
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 14.sp,
                    textDirection = TextDirection.Content,
                ),
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${track.artist} • ${track.album}",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    textDirection = TextDirection.Content,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (showUsbBadge) {
            Icon(
                imageVector = Icons.Rounded.Usb,
                contentDescription = stringResource(R.string.music_panel_usb_mode_badge),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                modifier = Modifier.size(15.dp),
            )
        }

        if (track.durationMs > 0L) {
            Text(
                text = LocalMusicConstants.formatDuration(track.durationMs),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TabularFigures),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GroupListRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    albumArtUriString: String?,
    trackUriString: String?,
    onClick: () -> Unit,
    testTag: String,
) {
    val autoColors = DriveDeckTheme.colors
    val rowShape = RoundedCornerShape(13.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(rowShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.26f))
            .border(1.dp, autoColors.cardBorder, rowShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!albumArtUriString.isNullOrBlank() || !trackUriString.isNullOrBlank()) {
            TrackArtworkThumbnail(
                albumArtUriString = albumArtUriString,
                trackUriString = trackUriString,
                contentDescription = title,
                size = 42.dp,
                cornerRadius = 9.dp,
                fallbackIcon = icon,
            )
        } else {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    textDirection = TextDirection.Content,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    textDirection = TextDirection.Content,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MusicEmptyState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.LibraryMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(38.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
