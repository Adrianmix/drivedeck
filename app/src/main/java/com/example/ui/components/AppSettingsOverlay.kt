package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.apps.InstalledApp
import com.example.data.DashboardTheme
import com.example.data.NightClockConfig
import com.example.data.NightClockStyle
import com.example.data.SpeedometerStyle
import com.example.data.PerformanceMode
import com.example.data.RailAlignment
import com.example.data.RailPosition
import com.example.data.SpeedUnit
import com.example.data.ThemeMode
import com.example.data.VisualizerColorMode
import com.example.data.VisualizerStyle
import com.example.media.AudioSpectrumState
import com.example.media.MediaDiagnosticsState
import com.example.navigation.OsmTilePrefetchState
import com.example.system.OfflineCityPack
import com.example.system.OfflineDownloadState
import com.example.system.OfflineWeatherCache
import com.example.system.RouteProviderOption
import com.example.system.SystemDiagnosticsState
import com.example.system.WeatherProviderOption
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal enum class SettingsCategory(
    val titleRes: Int,
    val descRes: Int,
    val icon: ImageVector,
) {
    DISPLAY(
        titleRes = R.string.app_settings_cat_display,
        descRes = R.string.app_settings_cat_display_desc,
        icon = Icons.Rounded.DisplaySettings,
    ),
    THEMES(
        titleRes = R.string.app_settings_cat_themes,
        descRes = R.string.app_settings_cat_themes_desc,
        icon = Icons.Rounded.Palette,
    ),
    DRIVING(
        titleRes = R.string.app_settings_cat_driving,
        descRes = R.string.app_settings_cat_driving_desc,
        icon = Icons.Rounded.Speed,
    ),
    MEDIA(
        titleRes = R.string.app_settings_cat_media,
        descRes = R.string.app_settings_cat_media_desc,
        icon = Icons.Rounded.GraphicEq,
    ),
    SYSTEM(
        titleRes = R.string.app_settings_cat_system,
        descRes = R.string.app_settings_cat_system_desc,
        icon = Icons.Rounded.SettingsApplications,
    ),
    DIAGNOSTICS(
        titleRes = R.string.app_settings_cat_diagnostics,
        descRes = R.string.app_settings_cat_diagnostics_desc,
        icon = Icons.Rounded.BugReport,
    ),
    ABOUT(
        titleRes = R.string.app_settings_cat_about,
        descRes = R.string.app_settings_cat_about_desc,
        icon = Icons.Rounded.Info,
    ),
}

@Composable
fun AppSettingsOverlay(
    themeMode: ThemeMode,
    performanceMode: PerformanceMode,
    dashboardTheme: DashboardTheme,
    railPosition: RailPosition,
    railAlignment: RailAlignment,
    nightClockStyle: NightClockStyle,
    nightClockConfig: NightClockConfig = NightClockConfig(),
    openNightClockOnStart: Boolean,
    showClockOnSpeedometer: Boolean = false,
    dashboardClockStyle: NightClockStyle = NightClockStyle.DIGITAL_CLEAN,
    showShamsiDate: Boolean,
    shamsiOnlyDate: Boolean = false,
    speedUnit: SpeedUnit,
    speedometerStyle: SpeedometerStyle,
    speedLimitValue: Int,
    speedLimitAlertSound: Boolean,
    visualizerStyle: VisualizerStyle,
    visualizerIdleMode: Boolean,
    visualizerIntensity: Float,
    visualizerScale: Float,
    visualizerColorMode: VisualizerColorMode,
    visualizerManualColorArgb: Long,
    audioSpectrumFlow: StateFlow<AudioSpectrumState>,
    systemDiagnosticsFlow: StateFlow<SystemDiagnosticsState>,
    mediaDiagnosticsFlow: StateFlow<MediaDiagnosticsState>,
    offlineCitiesFlow: StateFlow<List<OfflineCityPack>>,
    offlineWeatherCacheFlow: StateFlow<OfflineWeatherCache>,
    autoCachedStreetCountFlow: StateFlow<Int>,
    offlineDownloadStateFlow: StateFlow<OfflineDownloadState>,
    osmTilePrefetchStateFlow: StateFlow<OsmTilePrefetchState>,
    use24HourClock: Boolean,
    fullscreenEnabled: Boolean,
    keepScreenOn: Boolean,
    setupChecklistDismissed: Boolean,
    autoSunsetTheme: Boolean,
    sunriseTimeText: String?,
    sunsetTimeText: String?,
    autoShowNavCard: Boolean,
    showMapModule: Boolean,
    showPhoneNotifications: Boolean,
    btAutoPlay: Boolean,
    autoPlayOnStart: Boolean,
    autoWakePlayer: Boolean,
    launchOnBoot: Boolean,
    journalEntryCount: Int,
    selectedNavigationApp: InstalledApp?,
    selectedDefaultMusicApp: InstalledApp?,
    selectedEqApp: InstalledApp?,
    selectedBluetoothPlayerApp: InstalledApp?,
    quickAppsCount: Int,
    hasNotificationAccess: Boolean,
    showMediaSeekBar: Boolean,
    showMediaShuffle: Boolean,
    showMediaPrevious: Boolean,
    showMediaRewind10: Boolean,
    showMediaForward10: Boolean,
    showMediaNext: Boolean,
    showMediaRepeat: Boolean,
    showMediaEqButton: Boolean,
    localFadeOnPlayPause: Boolean,
    localCrossfadeSeconds: Int,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onSelectDashboardTheme: (DashboardTheme) -> Unit,
    onSelectRailPosition: (RailPosition) -> Unit,
    onSelectRailAlignment: (RailAlignment) -> Unit,
    onSelectNightClockStyle: (NightClockStyle) -> Unit,
    onUpdateNightClockConfig: (NightClockConfig) -> Unit = {},
    onToggleOpenNightClockOnStart: (Boolean) -> Unit,
    onToggleShowClockOnSpeedometer: (Boolean) -> Unit = {},
    onSelectDashboardClockStyle: (NightClockStyle) -> Unit = {},
    onToggleShowShamsiDate: (Boolean) -> Unit,
    onToggleShamsiOnlyDate: (Boolean) -> Unit = {},
    onSelectSpeedUnit: (SpeedUnit) -> Unit,
    onSelectSpeedometerStyle: (SpeedometerStyle) -> Unit,
    onSetSpeedLimit: (Int) -> Unit,
    onToggleSpeedLimitAlertSound: (Boolean) -> Unit,
    onSelectVisualizerStyle: (VisualizerStyle) -> Unit,
    onToggleVisualizerIdleMode: (Boolean) -> Unit,
    onChangeVisualizerIntensity: (Float) -> Unit,
    onChangeVisualizerScale: (Float) -> Unit,
    onSelectVisualizerColorMode: (VisualizerColorMode) -> Unit,
    onSelectVisualizerManualColor: (Long) -> Unit,
    onToggleFullscreen: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleAutoSunsetTheme: (Boolean) -> Unit,
    onToggleAutoShowNavCard: (Boolean) -> Unit,
    onToggleShowMapModule: (Boolean) -> Unit,
    onToggleShowPhoneNotifications: (Boolean) -> Unit,
    onToggleBtAutoPlay: (Boolean) -> Unit,
    onToggleAutoPlayOnStart: (Boolean) -> Unit,
    onToggleAutoWakePlayer: (Boolean) -> Unit,
    onToggleLaunchOnBoot: (Boolean) -> Unit,
    onToggleShowMediaSeekBar: (Boolean) -> Unit,
    onToggleShowMediaShuffle: (Boolean) -> Unit,
    onToggleShowMediaPrevious: (Boolean) -> Unit,
    onToggleShowMediaRewind10: (Boolean) -> Unit,
    onToggleShowMediaForward10: (Boolean) -> Unit,
    onToggleShowMediaNext: (Boolean) -> Unit,
    onToggleShowMediaRepeat: (Boolean) -> Unit,
    onToggleShowMediaEqButton: (Boolean) -> Unit,
    onToggleLocalFadeOnPlayPause: (Boolean) -> Unit,
    onSelectLocalCrossfadeSeconds: (Int) -> Unit,
    onOpenMusicPanel: () -> Unit,
    onRescanLocalMusic: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenNightClock: () -> Unit,
    onCustomizeRailOrder: () -> Unit,
    onChangeNavigationApp: () -> Unit,
    onChangeDefaultMusicApp: () -> Unit,
    onChangeEqApp: () -> Unit,
    onChangeBluetoothPlayerApp: () -> Unit,
    onManageQuickApps: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestAudioPermission: () -> Unit,
    onDismissSetupChecklist: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onRunMediaDiagnostics: () -> Unit,
    onSelectRouteProvider: (RouteProviderOption) -> Unit,
    onSelectWeatherProvider: (WeatherProviderOption) -> Unit,
    onPingServices: () -> Unit,
    onRequestPowerampAccess: () -> Unit,
    onClearMapCache: () -> Unit,
    onCopyDiagnosticsReport: (String) -> Unit,
    onSelectOfflineRadius: (Int) -> Unit,
    onDownloadOfflineArea: () -> Unit,
    onPrecacheAreaTiles: () -> Unit,
    onCancelTilePrefetch: () -> Unit,
    onRefreshOfflineCity: (String) -> Unit,
    onDeleteOfflineCity: (String) -> Unit,
    onClearAutoCachedStreets: () -> Unit,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    onResetSettings: () -> Unit,
    onOpenGitHubRepo: () -> Unit,
    onCopyGitHubRepo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = true, onBack = onDismiss)

    var selectedCategory by rememberSaveable { mutableStateOf(SettingsCategory.DISPLAY) }
    val autoColors = DriveDeckTheme.colors
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val primaryGlow = MaterialTheme.colorScheme.primary
    val backdropInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    val panelShape = remember(autoColors.cardCornerRadius) {
        RoundedCornerShape(autoColors.cardCornerRadius.coerceIn(14.dp, 28.dp))
    }
    val scrimColor = remember(autoColors.drawerScrim, isPerfMode) {
        if (isPerfMode) autoColors.drawerScrim.copy(alpha = 1f) else autoColors.drawerScrim.copy(alpha = 0.88f)
    }
    val ambientWashModifier = if (isPerfMode) {
        Modifier
    } else {
        Modifier.drawWithCache {
            val primaryCenter = Offset(size.width * 0.16f, 0f)
            val primaryRadius = size.maxDimension * 0.55f
            val primaryBrush = Brush.radialGradient(
                colors = listOf(
                    primaryGlow.copy(alpha = if (autoColors.isDark) 0.14f else 0.08f),
                    Color.Transparent,
                ),
                center = primaryCenter,
                radius = primaryRadius.coerceAtLeast(1f),
            )
            val secondaryCenter = Offset(size.width * 0.90f, size.height * 0.15f)
            val secondaryRadius = size.maxDimension * 0.45f
            val secondaryBrush = Brush.radialGradient(
                colors = listOf(
                    autoColors.gaugeGlow.copy(alpha = if (autoColors.isDark) 0.09f else 0.05f),
                    Color.Transparent,
                ),
                center = secondaryCenter,
                radius = secondaryRadius.coerceAtLeast(1f),
            )
            onDrawBehind {
                drawCircle(brush = primaryBrush, center = primaryCenter, radius = primaryRadius)
                drawCircle(brush = secondaryBrush, center = secondaryCenter, radius = secondaryRadius)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(scrimColor)
            .clickable(
                interactionSource = backdropInteraction,
                indication = null,
                onClick = onDismiss,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("app_settings_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1080.dp)
                .clip(panelShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            autoColors.cardSurfaceTop,
                            autoColors.cardSurfaceBottom,
                        ),
                    ),
                )
                .then(ambientWashModifier)
                .border(autoColors.cardBorderWidth, autoColors.overlayBorder, panelShape)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = {},
                ),
        ) {
            val wideHeader = maxWidth >= 700.dp
            val compactHeight = maxHeight < 430.dp
            val contentPadH = if (maxWidth < 560.dp) 14.dp else 20.dp
            val contentPadV = if (compactHeight) 10.dp else 14.dp

            Column(modifier = Modifier.fillMaxSize()) {
                // Unified top automotive console header with all 7 category tabs
                SettingsConsoleHeader(
                    wideHeader = wideHeader,
                    compactHeight = compactHeight,
                    selectedCategory = selectedCategory,
                    hasNotificationAccess = hasNotificationAccess,
                    onSelectCategory = { selectedCategory = it },
                    onDismiss = onDismiss,
                )

                HorizontalDivider(
                    thickness = 1.dp,
                    color = autoColors.cardBorder,
                )

                AnimatedContent(
                    targetState = selectedCategory,
                    transitionSpec = {
                        if (isPerfMode) {
                            fadeIn(tween(70)) togetherWith fadeOut(tween(50))
                        } else {
                            (fadeIn(tween(180)) + slideInVertically(tween(190)) { it / 20 }) togetherWith
                                fadeOut(tween(110))
                        }
                    },
                    modifier = Modifier.weight(1f),
                    label = "settings_category_content",
                ) { category ->
                    val scrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(horizontal = contentPadH, vertical = contentPadV),
                        verticalArrangement = Arrangement.spacedBy(if (compactHeight) 10.dp else 14.dp),
                    ) {
                        // Subtle contextual subtitle row inside detail canvas
                        if (!compactHeight) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(category.descRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(R.string.app_settings_version, BuildConfig.VERSION_NAME),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = DisplayFontFamily,
                                        fontFeatureSettings = TabularFigures,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                )
                            }
                        }

                        when (category) {
                            SettingsCategory.DISPLAY -> DisplaySettingsSection(
                                themeMode = themeMode,
                                fullscreenEnabled = fullscreenEnabled,
                                autoSunsetTheme = autoSunsetTheme,
                                railPosition = railPosition,
                                railAlignment = railAlignment,
                                sunriseTimeText = sunriseTimeText,
                                sunsetTimeText = sunsetTimeText,
                                compactHeight = compactHeight,
                                onSelectThemeMode = onSelectThemeMode,
                                onToggleFullscreen = onToggleFullscreen,
                                onToggleAutoSunsetTheme = onToggleAutoSunsetTheme,
                                onSelectRailPosition = onSelectRailPosition,
                                onSelectRailAlignment = onSelectRailAlignment,
                                onCustomizeRailOrder = onCustomizeRailOrder,
                            )

                            SettingsCategory.THEMES -> ThemesSettingsSection(
                                dashboardTheme = dashboardTheme,
                                nightClockStyle = nightClockStyle,
                                nightClockConfig = nightClockConfig,
                                openNightClockOnStart = openNightClockOnStart,
                                showClockOnSpeedometer = showClockOnSpeedometer,
                                dashboardClockStyle = dashboardClockStyle,
                                compactHeight = compactHeight,
                                onSelectDashboardTheme = onSelectDashboardTheme,
                                onSelectNightClockStyle = onSelectNightClockStyle,
                                onUpdateNightClockConfig = onUpdateNightClockConfig,
                                onToggleOpenNightClockOnStart = onToggleOpenNightClockOnStart,
                                onToggleShowClockOnSpeedometer = onToggleShowClockOnSpeedometer,
                                onSelectDashboardClockStyle = onSelectDashboardClockStyle,
                                onOpenNightClock = onOpenNightClock,
                            )

                            SettingsCategory.DRIVING -> DrivingSettingsSection(
                                speedUnit = speedUnit,
                                speedometerStyle = speedometerStyle,
                                speedLimitValue = speedLimitValue,
                                speedLimitAlertSound = speedLimitAlertSound,
                                autoShowNavCard = autoShowNavCard,
                                showMapModule = showMapModule,
                                showPhoneNotifications = showPhoneNotifications,
                                journalEntryCount = journalEntryCount,
                                onSelectSpeedUnit = onSelectSpeedUnit,
                                onSelectSpeedometerStyle = onSelectSpeedometerStyle,
                                onSetSpeedLimit = onSetSpeedLimit,
                                onToggleSpeedLimitAlertSound = onToggleSpeedLimitAlertSound,
                                onToggleAutoShowNavCard = onToggleAutoShowNavCard,
                                onToggleShowMapModule = onToggleShowMapModule,
                                onToggleShowPhoneNotifications = onToggleShowPhoneNotifications,
                                onOpenJournal = onOpenJournal,
                            )

                            SettingsCategory.MEDIA -> {
                                val captureStatusFlow = remember(audioSpectrumFlow) {
                                    audioSpectrumFlow.map { it.captureStatus }.distinctUntilChanged()
                                }
                                val captureStatus by captureStatusFlow.collectAsStateWithLifecycle(
                                    initialValue = audioSpectrumFlow.value.captureStatus,
                                )
                                MediaSettingsSection(
                                    visualizerStyle = visualizerStyle,
                                    visualizerIdleMode = visualizerIdleMode,
                                    visualizerIntensity = visualizerIntensity,
                                    visualizerScale = visualizerScale,
                                    visualizerColorMode = visualizerColorMode,
                                    visualizerManualColorArgb = visualizerManualColorArgb,
                                    visualizerCaptureStatus = captureStatus,
                                    btAutoPlay = btAutoPlay,
                                    autoPlayOnStart = autoPlayOnStart,
                                    autoWakePlayer = autoWakePlayer,
                                    hasNotificationAccess = hasNotificationAccess,
                                    showMediaSeekBar = showMediaSeekBar,
                                    showMediaShuffle = showMediaShuffle,
                                    showMediaPrevious = showMediaPrevious,
                                    showMediaRewind10 = showMediaRewind10,
                                    showMediaForward10 = showMediaForward10,
                                    showMediaNext = showMediaNext,
                                    showMediaRepeat = showMediaRepeat,
                                    showMediaEqButton = showMediaEqButton,
                                    localFadeOnPlayPause = localFadeOnPlayPause,
                                    localCrossfadeSeconds = localCrossfadeSeconds,
                                    onSelectVisualizerStyle = onSelectVisualizerStyle,
                                    onToggleVisualizerIdleMode = onToggleVisualizerIdleMode,
                                    onChangeVisualizerIntensity = onChangeVisualizerIntensity,
                                    onChangeVisualizerScale = onChangeVisualizerScale,
                                    onSelectVisualizerColorMode = onSelectVisualizerColorMode,
                                    onSelectVisualizerManualColor = onSelectVisualizerManualColor,
                                    onToggleBtAutoPlay = onToggleBtAutoPlay,
                                    onToggleAutoPlayOnStart = onToggleAutoPlayOnStart,
                                    onToggleAutoWakePlayer = onToggleAutoWakePlayer,
                                    onToggleShowMediaSeekBar = onToggleShowMediaSeekBar,
                                    onToggleShowMediaShuffle = onToggleShowMediaShuffle,
                                    onToggleShowMediaPrevious = onToggleShowMediaPrevious,
                                    onToggleShowMediaRewind10 = onToggleShowMediaRewind10,
                                    onToggleShowMediaForward10 = onToggleShowMediaForward10,
                                    onToggleShowMediaNext = onToggleShowMediaNext,
                                    onToggleShowMediaRepeat = onToggleShowMediaRepeat,
                                    onToggleShowMediaEqButton = onToggleShowMediaEqButton,
                                    onToggleLocalFadeOnPlayPause = onToggleLocalFadeOnPlayPause,
                                    onSelectLocalCrossfadeSeconds = onSelectLocalCrossfadeSeconds,
                                    onOpenMusicPanel = onOpenMusicPanel,
                                    onRescanLocalMusic = onRescanLocalMusic,
                                    onOpenNotificationAccess = onOpenNotificationAccess,
                                    onRequestAudioPermission = onRequestAudioPermission,
                                )
                            }

                            SettingsCategory.SYSTEM -> {
                                val offlineCities by offlineCitiesFlow.collectAsStateWithLifecycle()
                                val offlineWeatherCache by offlineWeatherCacheFlow.collectAsStateWithLifecycle()
                                val autoCachedStreetCount by autoCachedStreetCountFlow.collectAsStateWithLifecycle()
                                val offlineDownloadState by offlineDownloadStateFlow.collectAsStateWithLifecycle()
                                val tilePrefetchState by osmTilePrefetchStateFlow.collectAsStateWithLifecycle()
                                SystemSettingsSection(
                                    selectedNavigationApp = selectedNavigationApp,
                                    selectedDefaultMusicApp = selectedDefaultMusicApp,
                                    selectedEqApp = selectedEqApp,
                                    selectedBluetoothPlayerApp = selectedBluetoothPlayerApp,
                                    quickAppsCount = quickAppsCount,
                                    launchOnBoot = launchOnBoot,
                                    keepScreenOn = keepScreenOn,
                                    showShamsiDate = showShamsiDate,
                                    shamsiOnlyDate = shamsiOnlyDate,
                                    performanceMode = performanceMode,
                                    offlineCities = offlineCities,
                                    offlineWeatherCache = offlineWeatherCache,
                                    autoCachedStreetCount = autoCachedStreetCount,
                                    offlineDownloadState = offlineDownloadState,
                                    tilePrefetchState = tilePrefetchState,
                                    use24HourClock = use24HourClock,
                                    onToggleLaunchOnBoot = onToggleLaunchOnBoot,
                                    onToggleKeepScreenOn = onToggleKeepScreenOn,
                                    onToggleShowShamsiDate = onToggleShowShamsiDate,
                                    onToggleShamsiOnlyDate = onToggleShamsiOnlyDate,
                                    onSelectPerformanceMode = onSelectPerformanceMode,
                                    onChangeNavigationApp = onChangeNavigationApp,
                                    onChangeDefaultMusicApp = onChangeDefaultMusicApp,
                                    onChangeEqApp = onChangeEqApp,
                                    onChangeBluetoothPlayerApp = onChangeBluetoothPlayerApp,
                                    onManageQuickApps = onManageQuickApps,
                                    onOpenDefaultLauncherSettings = onOpenDefaultLauncherSettings,
                                    onOpenSystemSettings = onOpenSystemSettings,
                                    onSelectOfflineRadius = onSelectOfflineRadius,
                                    onDownloadOfflineArea = onDownloadOfflineArea,
                                    onPrecacheAreaTiles = onPrecacheAreaTiles,
                                    onCancelTilePrefetch = onCancelTilePrefetch,
                                    onRefreshOfflineCity = onRefreshOfflineCity,
                                    onDeleteOfflineCity = onDeleteOfflineCity,
                                    onClearAutoCachedStreets = onClearAutoCachedStreets,
                                    onExportSettings = onExportSettings,
                                    onImportSettings = onImportSettings,
                                    onResetSettings = onResetSettings,
                                )
                            }

                            SettingsCategory.DIAGNOSTICS -> {
                                val sysDiag by systemDiagnosticsFlow.collectAsStateWithLifecycle()
                                val diagnostics by mediaDiagnosticsFlow.collectAsStateWithLifecycle()
                                val captureStatusFlow = remember(audioSpectrumFlow) {
                                    audioSpectrumFlow.map { it.captureStatus }.distinctUntilChanged()
                                }
                                val captureStatus by captureStatusFlow.collectAsStateWithLifecycle(
                                    initialValue = audioSpectrumFlow.value.captureStatus,
                                )
                                DiagnosticsSettingsSection(
                                    systemDiagnostics = sysDiag,
                                    diagnostics = diagnostics,
                                    visualizerCaptureStatus = captureStatus,
                                    setupChecklistDismissed = setupChecklistDismissed,
                                    onOpenNotificationAccess = onOpenNotificationAccess,
                                    onRequestLocationPermission = onRequestLocationPermission,
                                    onDismissSetupChecklist = onDismissSetupChecklist,
                                    onRunDiagnostics = onRunMediaDiagnostics,
                                    onRequestPowerampAccess = onRequestPowerampAccess,
                                    onClearMapCache = onClearMapCache,
                                    onOpenDefaultLauncherSettings = onOpenDefaultLauncherSettings,
                                    onOpenBatterySettings = onOpenBatterySettings,
                                    onCopyReport = onCopyDiagnosticsReport,
                                    onSelectRouteProvider = onSelectRouteProvider,
                                    onSelectWeatherProvider = onSelectWeatherProvider,
                                    onPingServices = onPingServices,
                                )
                            }

                            SettingsCategory.ABOUT -> AboutSettingsSection(
                                dashboardTheme = dashboardTheme,
                                speedUnit = speedUnit,
                                hasNotificationAccess = hasNotificationAccess,
                                onOpenGitHubRepo = onOpenGitHubRepo,
                                onCopyGitHubRepo = onCopyGitHubRepo,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsConsoleHeader(
    wideHeader: Boolean,
    compactHeight: Boolean,
    selectedCategory: SettingsCategory,
    hasNotificationAccess: Boolean,
    onSelectCategory: (SettingsCategory) -> Unit,
    onDismiss: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val headerBg = autoColors.railBackground.copy(alpha = if (autoColors.isDark) 0.52f else 0.72f)

    if (wideHeader) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBg)
                .padding(
                    start = 18.dp,
                    end = 10.dp,
                    top = if (compactHeight) 6.dp else 10.dp,
                    bottom = if (compactHeight) 6.dp else 10.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsBrandEmblem(compact = compactHeight)

            // Centered scrollable capsule tab dock for all 7 settings categories
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = if (autoColors.isDark) 0.70f else 0.88f))
                        .border(1.dp, autoColors.cardBorder, RoundedCornerShape(50))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SettingsCategory.entries.forEach { category ->
                        HeaderCategoryTab(
                            category = category,
                            selected = category == selectedCategory,
                            showAlertDot = category == SettingsCategory.MEDIA && !hasNotificationAccess,
                            onClick = { onSelectCategory(category) },
                        )
                    }
                }
            }

            SettingsCloseButton(onDismiss = onDismiss)
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBg),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SettingsBrandEmblem(compact = true)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SettingsStatusBadge(hasNotificationAccess = hasNotificationAccess)
                    SettingsCloseButton(onDismiss = onDismiss)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 14.dp, end = 14.dp, bottom = 10.dp, top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SettingsCategory.entries.forEach { category ->
                    HeaderCategoryTab(
                        category = category,
                        selected = category == selectedCategory,
                        showAlertDot = category == SettingsCategory.MEDIA && !hasNotificationAccess,
                        onClick = { onSelectCategory(category) },
                        standalone = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsBrandEmblem(compact: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 34.dp else 38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                            MaterialTheme.colorScheme.primaryContainer,
                        ),
                    ),
                )
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(if (compact) 18.dp else 20.dp),
            )
        }
        Column {
            Text(
                text = stringResource(R.string.app_settings_title),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = DisplayFontFamily,
                    fontSize = if (compact) 14.sp else 15.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SettingsStatusBadge(hasNotificationAccess: Boolean) {
    val autoColors = DriveDeckTheme.colors
    val dotColor = if (hasNotificationAccess) autoColors.statusSuccess else autoColors.statusWarning
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(dotColor.copy(alpha = 0.14f))
            .border(1.dp, dotColor.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = stringResource(
                if (hasNotificationAccess) R.string.app_settings_status_ready
                else R.string.app_settings_status_setup,
            ),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun HeaderCategoryTab(
    category: SettingsCategory,
    selected: Boolean,
    showAlertDot: Boolean,
    onClick: () -> Unit,
    standalone: Boolean = false,
) {
    val autoColors = DriveDeckTheme.colors
    val isPerfMode = DriveDeckTheme.isPerformanceMode
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primary
            standalone -> MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
            else -> Color.Transparent
        },
        animationSpec = tween(if (isPerfMode) 0 else 170),
        label = "header_tab_bg_${category.name}",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(if (isPerfMode) 0 else 170),
        label = "header_tab_fg_${category.name}",
    )
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .then(
                if (standalone && !selected) {
                    Modifier.border(1.dp, autoColors.cardBorder, RoundedCornerShape(50))
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = if (standalone) 13.dp else 11.dp)
            .testTag("settings_tab_${category.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = category.icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = stringResource(category.titleRes),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        if (showAlertDot) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.onPrimary else autoColors.statusWarning,
                    ),
            )
        }
    }
}

@Composable
private fun SettingsCloseButton(onDismiss: () -> Unit) {
    val autoColors = DriveDeckTheme.colors
    IconButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("app_settings_close_button"),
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
                contentDescription = stringResource(R.string.cd_close_app_settings),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
