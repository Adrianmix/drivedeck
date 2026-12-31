package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.VisualizerColorMode
import com.example.data.VisualizerStyle
import com.example.media.AudioSpectrumState
import com.example.media.MediaPlaybackState
import com.example.navigation.GeoPoint
import com.example.navigation.OsmCachedTile
import com.example.navigation.OsmMapUiState
import com.example.navigation.OsmSearchResult
import com.example.navigation.SavedPlacesState
import com.example.system.LocationSpeedState
import com.example.ui.theme.DriveDeckTheme
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Swipeable hero console hosting the Media Player on page 0 and the interactive
 * OpenStreetMap + directions view on page 1, sharing one outer cockpit card frame.
 */
@Composable
fun PlayerMapPagerCard(
    media: MediaPlaybackState,
    locationSpeed: LocationSpeedState,
    isOnline: Boolean,
    showMapModule: Boolean,
    audioSpectrumFlow: StateFlow<AudioSpectrumState>,
    mediaPositionMsFlow: StateFlow<Long>,
    osmMapStateFlow: StateFlow<OsmMapUiState>,
    osmTileVersionFlow: StateFlow<Long>,
    savedPlacesFlow: StateFlow<SavedPlacesState>,
    use24HourClock: Boolean,
    isHomeVisible: Boolean,
    visualizerStyle: VisualizerStyle,
    visualizerIdleMode: Boolean = true,
    visualizerIntensity: Float,
    visualizerScale: Float,
    visualizerColorMode: VisualizerColorMode,
    visualizerManualColorArgb: Long,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onRewind10s: () -> Unit,
    onForward10s: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSelectSession: (String) -> Unit,
    onOpenActivePlayer: () -> Unit,
    onOpenMusicPlayerPicker: () -> Unit,
    onOpenEqualizer: () -> Unit,
    isPlaylistOpen: Boolean,
    onTogglePlaylist: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    hasLocalAudioPermission: Boolean = true,
    onRequestLocalAudioPermission: () -> Unit = {},
    showSeekBar: Boolean,
    showShuffle: Boolean,
    showPrevious: Boolean,
    showRewind10: Boolean,
    showForward10: Boolean,
    showNext: Boolean,
    showRepeat: Boolean,
    showEqButton: Boolean,
    getCachedOsmTile: (Int, Int, Int, Boolean) -> OsmCachedTile?,
    onRequestOsmTile: (Int, Int, Int, Boolean) -> Unit,
    onOsmQueryChange: (String) -> Unit,
    onOsmSearchSubmit: () -> Unit,
    onOsmClearSearch: () -> Unit,
    onOsmSelectSearchResult: (OsmSearchResult) -> Unit,
    onOsmLongPressMap: (GeoPoint) -> Unit,
    onOsmToggleSteps: () -> Unit,
    onOsmClearRoute: () -> Unit,
    onSetHomePlace: (String, GeoPoint) -> Unit,
    onSetWorkPlace: (String, GeoPoint) -> Unit,
    onClearHomePlace: () -> Unit,
    onClearWorkPlace: () -> Unit,
    onClearRecentPlaces: () -> Unit,
    onOpenExternalNav: () -> Unit,
    openMapPageNonce: Int = 0,
    openMapSearchNonce: Int = 0,
    onNavigatingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    // When the map module is disabled (default), render MediaCard directly with zero pager/map overhead.
    if (!showMapModule) {
        MediaCard(
            media = media,
            audioSpectrumFlow = audioSpectrumFlow,
            mediaPositionMsFlow = mediaPositionMsFlow,
            isHomeVisible = isHomeVisible,
            visualizerStyle = visualizerStyle,
            visualizerIdleMode = visualizerIdleMode,
            visualizerIntensity = visualizerIntensity,
            visualizerScale = visualizerScale,
            visualizerColorMode = visualizerColorMode,
            visualizerManualColorArgb = visualizerManualColorArgb,
            onTogglePlayPause = onTogglePlayPause,
            onSkipPrevious = onSkipPrevious,
            onSkipNext = onSkipNext,
            onRewind10s = onRewind10s,
            onForward10s = onForward10s,
            onSeekTo = onSeekTo,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
            onSelectSession = onSelectSession,
            onOpenActivePlayer = onOpenActivePlayer,
            onOpenMusicPlayerPicker = onOpenMusicPlayerPicker,
            onOpenEqualizer = onOpenEqualizer,
            isPlaylistOpen = isPlaylistOpen,
            onTogglePlaylist = onTogglePlaylist,
            onOpenNotificationAccess = onOpenNotificationAccess,
            hasLocalAudioPermission = hasLocalAudioPermission,
            onRequestLocalAudioPermission = onRequestLocalAudioPermission,
            showSeekBar = showSeekBar,
            showShuffle = showShuffle,
            showPrevious = showPrevious,
            showRewind10 = showRewind10,
            showForward10 = showForward10,
            showNext = showNext,
            showRepeat = showRepeat,
            showEqButton = showEqButton,
            showCardFrame = true,
            modifier = modifier,
        )
        return
    }

    val cardShape = remember(autoColors.cardCornerRadius) { RoundedCornerShape(autoColors.cardCornerRadius) }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()
    var isMapStarted by rememberSaveable { mutableStateOf(false) }
    val osmMapSessionState = remember { OsmMapSessionState() }

    LaunchedEffect(openMapPageNonce) {
        if (openMapPageNonce > 0) {
            if (isPerfMode) pagerState.scrollToPage(1)
            else pagerState.animateScrollToPage(1)
        }
    }

    // Collect map state here so tile refreshes only recompose the map pane, never the dashboard.
    val osmMapState by osmMapStateFlow.collectAsStateWithLifecycle()
    val hasActiveRoute = osmMapState.activeRoute != null

    Column(
        modifier = modifier
            .clip(cardShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(autoColors.cardSurfaceTop, autoColors.cardSurfaceBottom),
                ),
            )
            .border(autoColors.cardBorderWidth, autoColors.cardBorder, cardShape)
            .testTag("player_map_pager_card"),
    ) {
        HorizontalPager(
            state = pagerState,
            // Allow map pan/pinch/long-press on page 1 without fighting the horizontal pager.
            userScrollEnabled = pagerState.currentPage == 0,
            // Keep off-screen map page unloaded so it never bleeds over or consumes CPU on Player.
            beyondViewportPageCount = 0,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds(),
        ) { page ->
            if (page == 0) {
                MediaCard(
                    media = media,
                    audioSpectrumFlow = audioSpectrumFlow,
                    mediaPositionMsFlow = mediaPositionMsFlow,
                    isHomeVisible = isHomeVisible && pagerState.currentPage == 0,
                    visualizerStyle = visualizerStyle,
                    visualizerIdleMode = visualizerIdleMode,
                    visualizerIntensity = visualizerIntensity,
                    visualizerScale = visualizerScale,
                    visualizerColorMode = visualizerColorMode,
                    visualizerManualColorArgb = visualizerManualColorArgb,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipPrevious = onSkipPrevious,
                    onSkipNext = onSkipNext,
                    onRewind10s = onRewind10s,
                    onForward10s = onForward10s,
                    onSeekTo = onSeekTo,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    onSelectSession = onSelectSession,
                    onOpenActivePlayer = onOpenActivePlayer,
                    onOpenMusicPlayerPicker = onOpenMusicPlayerPicker,
                    onOpenEqualizer = onOpenEqualizer,
                    isPlaylistOpen = isPlaylistOpen,
                    onTogglePlaylist = onTogglePlaylist,
                    onOpenNotificationAccess = onOpenNotificationAccess,
                    hasLocalAudioPermission = hasLocalAudioPermission,
                    onRequestLocalAudioPermission = onRequestLocalAudioPermission,
                    showSeekBar = showSeekBar,
                    showShuffle = showShuffle,
                    showPrevious = showPrevious,
                    showRewind10 = showRewind10,
                    showForward10 = showForward10,
                    showNext = showNext,
                    showRepeat = showRepeat,
                    showEqButton = showEqButton,
                    showCardFrame = false,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val tileVersion by osmTileVersionFlow.collectAsStateWithLifecycle()
                val savedPlaces by savedPlacesFlow.collectAsStateWithLifecycle()
                OsmMapCard(
                    mapState = osmMapState,
                    tileVersion = tileVersion,
                    savedPlaces = savedPlaces,
                    use24HourClock = use24HourClock,
                    locationSpeed = locationSpeed,
                    isOnline = isOnline,
                    isMapStarted = isMapStarted,
                    onStartMap = { isMapStarted = true },
                    onStopMap = { isMapStarted = false },
                    getCachedTile = getCachedOsmTile,
                    onRequestTile = onRequestOsmTile,
                    onQueryChange = onOsmQueryChange,
                    onSearchSubmit = onOsmSearchSubmit,
                    onClearSearch = onOsmClearSearch,
                    onSelectSearchResult = onOsmSelectSearchResult,
                    onLongPressMap = onOsmLongPressMap,
                    onToggleSteps = onOsmToggleSteps,
                    onClearRoute = onOsmClearRoute,
                    onSetHomePlace = onSetHomePlace,
                    onSetWorkPlace = onSetWorkPlace,
                    onClearHomePlace = onClearHomePlace,
                    onClearWorkPlace = onClearWorkPlace,
                    onClearRecentPlaces = onClearRecentPlaces,
                    onOpenExternalNav = onOpenExternalNav,
                    openMapSearchNonce = openMapSearchNonce,
                    onNavigatingChanged = onNavigatingChanged,
                    sessionState = osmMapSessionState,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            thickness = 1.dp,
        )

        HeroSwitcherBar(
            currentPage = pagerState.currentPage,
            hasActiveRoute = hasActiveRoute,
            onSelectPage = { target ->
                scope.launch {
                    if (isPerfMode) pagerState.scrollToPage(target)
                    else pagerState.animateScrollToPage(target)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f))
                .padding(horizontal = 10.dp),
        )
    }
}

@Composable
private fun HeroSwitcherBar(
    currentPage: Int,
    hasActiveRoute: Boolean,
    onSelectPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        HeroSwitcherTab(
            label = stringResource(R.string.hero_tab_player),
            icon = Icons.Rounded.MusicNote,
            isSelected = currentPage == 0,
            showBadgeDot = false,
            badgeColor = autoColors.statusSuccess,
            contentDescription = stringResource(R.string.cd_switch_to_player),
            testTag = "hero_pager_tab_player",
            onClick = { onSelectPage(0) },
            modifier = Modifier.weight(1f),
        )
        HeroSwitcherTab(
            label = stringResource(R.string.hero_tab_map),
            icon = Icons.Rounded.Map,
            isSelected = currentPage == 1,
            showBadgeDot = hasActiveRoute,
            badgeColor = autoColors.statusSuccess,
            contentDescription = stringResource(R.string.cd_switch_to_map),
            testTag = "hero_pager_tab_map",
            onClick = { onSelectPage(1) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun HeroSwitcherTab(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    showBadgeDot: Boolean,
    badgeColor: Color,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val pillBg by animateColorAsState(
        targetValue = if (isSelected) colorScheme.primaryContainer.copy(alpha = 0.85f) else Color.Transparent,
        animationSpec = tween(if (isPerfMode) 0 else 180),
        label = "hero_tab_bg",
    )
    val contentTint by animateColorAsState(
        targetValue = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
        animationSpec = tween(if (isPerfMode) 0 else 180),
        label = "hero_tab_tint",
    )
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .height(48.dp)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
                this.selected = isSelected
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(shape)
                .background(pillBg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentTint,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = contentTint,
                maxLines = 1,
            )
            if (showBadgeDot) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(badgeColor),
                )
            }
        }
    }
}
