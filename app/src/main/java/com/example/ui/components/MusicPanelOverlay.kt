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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.media.LocalAlbum
import com.example.media.LocalArtist
import com.example.media.LocalFolder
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
    onSkipNext: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onRescanLibrary: () -> Unit,
    onRequestAudioPermission: () -> Unit,
    onPickMusicFolder: () -> Unit,
    onClearCustomFolder: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(LocalLibraryTab.SONGS) }
    var searchQuery by remember { mutableStateOf("") }
    var drilldown by remember { mutableStateOf<MusicDrilldown?>(null) }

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

    val filteredSongs = remember(library.tracks, searchQuery) {
        LocalMusicConstants.filterTracks(library.tracks, searchQuery)
    }
    val filteredAlbums = remember(library.albums, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) library.albums
        else library.albums.filter { it.name.lowercase().contains(q) || it.artist.lowercase().contains(q) }
    }
    val filteredArtists = remember(library.artists, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) library.artists
        else library.artists.filter { it.name.lowercase().contains(q) }
    }
    val filteredFolders = remember(library.folders, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) library.folders
        else library.folders.filter { it.name.lowercase().contains(q) || it.path.lowercase().contains(q) }
    }
    val filteredDrilldownTracks = remember(drilldown, searchQuery) {
        drilldown?.let { LocalMusicConstants.filterTracks(it.tracks, searchQuery) } ?: emptyList()
    }

    val playlistTracks = remember(playback.queue, library.tracks, searchQuery) {
        val source = if (playback.queue.isNotEmpty()) playback.queue else library.tracks
        LocalMusicConstants.filterTracks(source, searchQuery)
    }

    val activePlayAllList = when {
        drilldown != null -> filteredDrilldownTracks
        selectedTab == LocalLibraryTab.QUEUE -> playlistTracks
        else -> filteredSongs
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(autoColors.drawerScrim.copy(alpha = 0.86f))
            .clickable(
                interactionSource = backdropInteraction,
                indication = null,
                onClick = onDismiss,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("music_panel_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
                .clip(panelShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, autoColors.cardBorder, panelShape)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = {},
                )
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (drilldown != null) {
                        IconButton(
                            onClick = { drilldown = null },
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
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LibraryMusic,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = drilldown?.title ?: stringResource(R.string.music_panel_title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                textDirection = TextDirection.Content,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val subtitle = drilldown?.subtitle ?: when {
                            library.isScanning -> stringResource(R.string.music_panel_scanning)
                            library.tracks.isEmpty() -> stringResource(R.string.music_panel_empty_subtitle)
                            else -> stringResource(R.string.music_panel_track_count, library.tracks.size)
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularFigures),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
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
                                modifier = Modifier.size(22.dp),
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
                            modifier = Modifier.size(22.dp),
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
                                modifier = Modifier.size(22.dp),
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
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            // Permission banner when neither MediaStore permission nor custom folder is active
            if (!library.hasAudioPermission && library.customFolderUri.isBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.music_panel_permission_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.music_panel_permission_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedButton(
                            onClick = onPickMusicFolder,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("music_panel_banner_folder_button"),
                        ) {
                            Text(stringResource(R.string.music_panel_pick_folder_short))
                        }
                        Button(
                            onClick = onRequestAudioPermission,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("music_panel_allow_permission_button"),
                        ) {
                            Text(stringResource(R.string.music_panel_allow_access))
                        }
                    }
                }
            } else if (library.customFolderUri.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                            library.customFolderName.ifEmpty { "Music" },
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        onClick = onClearCustomFolder,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("music_panel_clear_folder_button"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.music_panel_remove_folder),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Search + Tabs + Play All/Shuffle Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Search field
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .border(1.dp, autoColors.cardBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.music_panel_search_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                maxLines = 1,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                textDirection = TextDirection.Content,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("music_panel_search_input"),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("music_panel_clear_search_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_search),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // Quick Play All & Shuffle buttons
                if (activePlayAllList.isNotEmpty()) {
                    Button(
                        onClick = { onPlayAll(activePlayAllList, false) },
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("music_panel_play_all_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.music_panel_play_all),
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = { onPlayAll(activePlayAllList, true) },
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("music_panel_shuffle_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.music_panel_shuffle),
                            maxLines = 1,
                        )
                    }
                }
            }

            // Tabs (hidden during drilldown)
            if (drilldown == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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

            // Main content list
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when {
                    drilldown != null -> {
                        if (filteredDrilldownTracks.isEmpty()) {
                            MusicEmptyState(stringResource(R.string.music_panel_no_matches))
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(filteredDrilldownTracks, key = { it.id }) { track ->
                                    TrackListRow(
                                        track = track,
                                        isCurrent = playback.currentTrack?.id == track.id,
                                        isPlaying = playback.isPlaying && playback.currentTrack?.id == track.id,
                                        onClick = { onPlayTrack(track, filteredDrilldownTracks) },
                                    )
                                }
                            }
                        }
                    }

                    selectedTab == LocalLibraryTab.QUEUE -> {
                        if (playlistTracks.isEmpty()) {
                            MusicEmptyState(
                                if (searchQuery.isNotBlank()) stringResource(R.string.music_panel_no_matches)
                                else stringResource(R.string.music_panel_playlist_empty),
                            )
                        } else {
                            val usingLiveQueue = playback.queue.isNotEmpty()
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                itemsIndexed(playlistTracks, key = { idx, item -> "${item.id}_$idx" }) { idx, track ->
                                    val isCurrent = track.id == playback.currentTrack?.id
                                    TrackListRow(
                                        track = track,
                                        isCurrent = isCurrent,
                                        isPlaying = isCurrent && playback.isPlaying,
                                        leadingIndex = idx + 1,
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

                    library.tracks.isEmpty() && !library.isScanning -> {
                        MusicEmptyState(
                            if (library.errorMessage.isNotBlank()) library.errorMessage
                            else stringResource(R.string.music_panel_no_tracks_found),
                        )
                    }

                    selectedTab == LocalLibraryTab.SONGS -> {
                        if (filteredSongs.isEmpty()) {
                            MusicEmptyState(stringResource(R.string.music_panel_no_matches))
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(filteredSongs, key = { it.id }) { track ->
                                    TrackListRow(
                                        track = track,
                                        isCurrent = playback.currentTrack?.id == track.id,
                                        isPlaying = playback.isPlaying && playback.currentTrack?.id == track.id,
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
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(filteredAlbums, key = { it.key }) { album ->
                                    GroupListRow(
                                        icon = Icons.Rounded.Album,
                                        title = album.name,
                                        subtitle = "${album.artist} • ${stringResource(R.string.music_panel_track_count, album.trackCount)}",
                                        onClick = {
                                            drilldown = MusicDrilldown(
                                                title = album.name,
                                                subtitle = album.artist,
                                                tracks = album.tracks,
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
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(filteredArtists, key = { it.key }) { artist ->
                                    GroupListRow(
                                        icon = Icons.Rounded.Person,
                                        title = artist.name,
                                        subtitle = stringResource(
                                            R.string.music_panel_artist_subtitle,
                                            artist.albumCount,
                                            artist.trackCount,
                                        ),
                                        onClick = {
                                            drilldown = MusicDrilldown(
                                                title = artist.name,
                                                subtitle = "${artist.trackCount} tracks",
                                                tracks = artist.tracks,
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
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(filteredFolders, key = { it.path }) { folder ->
                                    GroupListRow(
                                        icon = Icons.Rounded.Folder,
                                        title = folder.name,
                                        subtitle = "${folder.path} • ${stringResource(R.string.music_panel_track_count, folder.trackCount)}",
                                        onClick = {
                                            drilldown = MusicDrilldown(
                                                title = folder.name,
                                                subtitle = folder.path,
                                                tracks = folder.tracks,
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

            // Mini Now Playing Bar at the bottom when a local track is loaded
            val currentTrack = playback.currentTrack
            if (playback.hasLoadedTrack && currentTrack != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .testTag("music_panel_mini_player"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            val art = playback.albumArt
                            if (art != null) {
                                Image(
                                    bitmap = art,
                                    contentDescription = currentTrack.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentTrack.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    textDirection = TextDirection.Content,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = currentTrack.artist,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    textDirection = TextDirection.Content,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        IconButton(
                            onClick = onTogglePlayPause,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("music_panel_mini_play_pause"),
                        ) {
                            Icon(
                                imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(
                                    if (playback.isPlaying) R.string.cd_pause else R.string.cd_play,
                                ),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        IconButton(
                            onClick = onSkipNext,
                            modifier = Modifier.testTag("music_panel_mini_next"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = stringResource(R.string.cd_next_track),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp),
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
) {
    val autoColors = DriveDeckTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
        },
        modifier = Modifier
            .heightIn(min = 48.dp)
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else autoColors.cardBorder,
                shape = RoundedCornerShape(14.dp),
            )
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TrackListRow(
    track: LocalTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    leadingIndex: Int? = null,
) {
    val autoColors = DriveDeckTheme.colors
    val rowShape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(rowShape)
            .background(
                if (isCurrent) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                },
            )
            .border(
                width = 1.dp,
                color = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else autoColors.cardBorder,
                shape = rowShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("music_track_row_${track.id.hashCode()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                isPlaying -> Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                leadingIndex != null -> Text(
                    text = leadingIndex.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 15.sp,
                    textDirection = TextDirection.Content,
                ),
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${track.artist} • ${track.album}",
                style = MaterialTheme.typography.bodySmall.copy(
                    textDirection = TextDirection.Content,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (track.durationMs > 0L) {
            Text(
                text = LocalMusicConstants.formatDuration(track.durationMs),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularFigures),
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
    onClick: () -> Unit,
    testTag: String,
) {
    val autoColors = DriveDeckTheme.colors
    val rowShape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(rowShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
            .border(1.dp, autoColors.cardBorder, rowShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    textDirection = TextDirection.Content,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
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
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
