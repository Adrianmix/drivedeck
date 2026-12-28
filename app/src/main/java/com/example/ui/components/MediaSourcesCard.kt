package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.apps.InstalledApp
import com.example.navigation.ManeuverType
import com.example.navigation.NavigationNotificationState
import com.example.navigation.OsmMapMath
import com.example.navigation.OsmMapUiState
import com.example.navigation.PhoneNotificationState
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.PersianFontFamily
import com.example.ui.theme.TabularFigures
import com.example.ui.theme.containsPersianOrArabic
import kotlinx.coroutines.launch

@Composable
fun MediaSourcesCard(
    quickApps: List<InstalledApp>,
    activeSourcePackage: String,
    isPlaying: Boolean,
    navigationNotification: NavigationNotificationState,
    hasNotificationAccess: Boolean,
    autoShowNavCard: Boolean,
    osmMapState: OsmMapUiState = OsmMapUiState(),
    isBuiltInNavigating: Boolean = false,
    use24HourClock: Boolean = false,
    phoneNotifications: List<PhoneNotificationState> = emptyList(),
    showPhoneNotifications: Boolean = false,
    onLaunchApp: (InstalledApp) -> Unit,
    onAddQuickAppClick: () -> Unit,
    onOpenNavigationNotification: () -> Unit,
    onOpenBuiltInMap: () -> Unit = {},
    onOpenBuiltInSearch: () -> Unit = {},
    onToggleBuiltInSteps: () -> Unit = {},
    onClearBuiltInRoute: () -> Unit = {},
    onOpenPhoneNotification: (PhoneNotificationState) -> Unit = {},
    onOpenNotificationAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val cardShape = RoundedCornerShape(autoColors.cardSmallCornerRadius)
    val pageCount = if (showPhoneNotifications) 3 else 2
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })
    val scope = rememberCoroutineScope()
    val hasBuiltInRoute = osmMapState.activeRoute != null
    val hasAnyActiveNav = hasBuiltInRoute || navigationNotification.isActive
    var wasNavActive by remember { mutableStateOf(hasAnyActiveNav) }
    var wasBuiltInNavigating by remember { mutableStateOf(isBuiltInNavigating) }

    LaunchedEffect(hasAnyActiveNav, isBuiltInNavigating, autoShowNavCard) {
        if (!wasBuiltInNavigating && isBuiltInNavigating) {
            pagerState.animateScrollToPage(1)
        } else if (autoShowNavCard && !wasNavActive && hasAnyActiveNav) {
            pagerState.animateScrollToPage(1)
        } else if (autoShowNavCard && wasNavActive && !hasAnyActiveNav && pagerState.currentPage == 1) {
            pagerState.animateScrollToPage(0)
        }
        wasNavActive = hasAnyActiveNav
        wasBuiltInNavigating = isBuiltInNavigating
    }

    BoxWithConstraints(
        modifier = modifier
            .clip(cardShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(autoColors.cardSurfaceTop, autoColors.cardSurfaceBottom),
                ),
            )
            .border(autoColors.cardBorderWidth, autoColors.cardBorder, cardShape)
            .testTag("quick_apps_card"),
    ) {
        val compact = maxHeight < 150.dp
        val padH = if (compact) 12.dp else 14.dp
        val padTop = if (compact) 6.dp else 10.dp
        val itemGap = if (compact) 8.dp else 10.dp
        // Fixed tile & square icon dimensions prevent horizontal cropping/squishing on narrow screens
        val fixedIconSize = if (compact) 42.dp else 50.dp
        val fixedTileWidth = if (compact) 64.dp else 74.dp

        Column(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("quick_slot_pager"),
            ) { page ->
                when (page) {
                    0 -> {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalScroll(rememberScrollState())
                                .padding(start = padH, end = padH, top = padTop)
                                .testTag("quick_apps_row"),
                            horizontalArrangement = Arrangement.spacedBy(itemGap),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            quickApps.forEach { app ->
                                QuickAppTile(
                                    app = app,
                                    tileWidth = fixedTileWidth,
                                    iconSize = fixedIconSize,
                                    compact = compact,
                                    isActive = app.packageName == activeSourcePackage,
                                    isPlaying = isPlaying && app.packageName == activeSourcePackage,
                                    onClick = { onLaunchApp(app) },
                                )
                            }

                            AddQuickAppTile(
                                tileWidth = fixedTileWidth,
                                iconSize = fixedIconSize,
                                compact = compact,
                                showHint = quickApps.isEmpty(),
                                onClick = onAddQuickAppClick,
                            )
                        }
                    }

                    1 -> {
                        NavigationNotificationPage(
                            notification = navigationNotification,
                            osmMapState = osmMapState,
                            isBuiltInNavigating = isBuiltInNavigating,
                            use24HourClock = use24HourClock,
                            hasNotificationAccess = hasNotificationAccess,
                            compact = compact,
                            onOpenBuiltInMap = onOpenBuiltInMap,
                            onOpenBuiltInSearch = onOpenBuiltInSearch,
                            onToggleBuiltInSteps = onToggleBuiltInSteps,
                            onClearBuiltInRoute = onClearBuiltInRoute,
                            onOpenNotification = onOpenNavigationNotification,
                            onOpenNotificationAccess = onOpenNotificationAccess,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = padH, end = padH, top = padTop),
                        )
                    }

                    2 -> {
                        PhoneNotificationsPage(
                            notifications = phoneNotifications,
                            hasNotificationAccess = hasNotificationAccess,
                            compact = compact,
                            onOpenNotification = onOpenPhoneNotification,
                            onOpenNotificationAccess = onOpenNotificationAccess,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = padH, end = padH, top = padTop),
                        )
                    }
                }
            }

            // Dedicated non-overlapping bottom switcher bar (tap or swipe left/right)
            SwipePageIndicator(
                currentPage = pagerState.currentPage,
                pageCount = pageCount,
                hasActiveNotification = hasAnyActiveNav,
                hasPhoneNotifications = phoneNotifications.isNotEmpty(),
                onSelectPage = { target ->
                    scope.launch { pagerState.animateScrollToPage(target) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (compact) 4.dp else 6.dp)
                    .testTag("quick_slot_indicator"),
            )
        }
    }
}

@Composable
private fun NavigationNotificationPage(
    notification: NavigationNotificationState,
    osmMapState: OsmMapUiState,
    isBuiltInNavigating: Boolean,
    use24HourClock: Boolean,
    hasNotificationAccess: Boolean,
    compact: Boolean,
    onOpenBuiltInMap: () -> Unit,
    onOpenBuiltInSearch: () -> Unit,
    onToggleBuiltInSteps: () -> Unit,
    onClearBuiltInRoute: () -> Unit,
    onOpenNotification: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val activeRoute = osmMapState.activeRoute

    when {
        activeRoute != null -> {
            val colorScheme = MaterialTheme.colorScheme
            val step = activeRoute.steps.getOrNull(osmMapState.nextStepIndex)
            val instruction = step?.instruction?.ifBlank { activeRoute.destinationName } ?: activeRoute.destinationName
            val isPersianInstruction = remember(instruction) { containsPersianOrArabic(instruction) }
            val nextDistText = remember(osmMapState.distanceToNextTurnMeters) {
                OsmMapMath.formatDistance(osmMapState.distanceToNextTurnMeters)
            }
            val etaClock = remember(osmMapState.remainingDurationSeconds, use24HourClock) {
                OsmMapMath.formatArrivalClock(osmMapState.remainingDurationSeconds, use24HourClock = use24HourClock)
            }
            val etaDurationText = remember(osmMapState.remainingDurationSeconds) {
                OsmMapMath.formatDuration(osmMapState.remainingDurationSeconds)
            }
            val remainDistText = remember(osmMapState.remainingDistanceMeters) {
                OsmMapMath.formatDistance(osmMapState.remainingDistanceMeters)
            }
            val routeProgress = remember(activeRoute.totalDistanceMeters, osmMapState.remainingDistanceMeters) {
                if (activeRoute.totalDistanceMeters > 1.0) {
                    (1.0 - (osmMapState.remainingDistanceMeters / activeRoute.totalDistanceMeters))
                        .toFloat()
                        .coerceIn(0f, 1f)
                } else {
                    0f
                }
            }
            val cd = stringResource(R.string.cd_open_builtin_map)
            val interaction = remember { MutableInteractionSource() }

            Row(
                modifier = modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(bounded = true),
                        onClick = onOpenBuiltInMap,
                    )
                    .padding(start = 2.dp, top = 2.dp, bottom = 2.dp, end = 0.dp)
                    .semantics(mergeDescendants = false) { contentDescription = cd }
                    .testTag("nav_builtin_route_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 46.dp else 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = maneuverIcon(step?.maneuver ?: ManeuverType.STRAIGHT),
                        contentDescription = null,
                        tint = colorScheme.onPrimary,
                        modifier = Modifier.size(if (compact) 26.dp else 28.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = nextDistText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = if (compact) 15.sp else 17.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TabularFigures,
                            ),
                            color = colorScheme.primary,
                            maxLines = 1,
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (osmMapState.isRerouting) {
                                colorScheme.tertiaryContainer
                            } else {
                                colorScheme.primaryContainer
                            },
                        ) {
                            Text(
                                text = stringResource(
                                    when {
                                        osmMapState.isRerouting -> R.string.osm_map_rerouting
                                        isBuiltInNavigating -> R.string.osm_map_driving_badge
                                        else -> R.string.nav_notif_builtin_source
                                    },
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (osmMapState.isRerouting) {
                                    colorScheme.onTertiaryContainer
                                } else {
                                    colorScheme.onPrimaryContainer
                                },
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                        Text(
                            text = "${stringResource(R.string.osm_arrival_eta, etaClock)} · $etaDurationText",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontFeatureSettings = TabularFigures,
                            ),
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = instruction,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = if (isPersianInstruction) PersianFontFamily else DisplayFontFamily,
                            fontSize = if (compact) 13.sp else 14.sp,
                            lineHeight = if (isPersianInstruction) (if (compact) 18.sp else 20.sp) else (if (compact) 16.sp else 18.sp),
                            fontWeight = FontWeight.SemiBold,
                            textDirection = TextDirection.Content,
                        ),
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("nav_builtin_route_instruction"),
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LinearProgressIndicator(
                            progress = { routeProgress },
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape),
                            color = colorScheme.primary,
                            trackColor = colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        )
                        Text(
                            text = remainDistText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontFeatureSettings = TabularFigures,
                            ),
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }

                // Inline action controls moved off the map so the map canvas stays fully unobstructed.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onOpenBuiltInSearch,
                        modifier = Modifier.testTag("osm_open_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_osm_search_destination),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    if (activeRoute.steps.isNotEmpty()) {
                        IconButton(
                            onClick = onToggleBuiltInSteps,
                            modifier = Modifier.testTag("osm_toggle_steps_button"),
                        ) {
                            Icon(
                                imageVector = if (osmMapState.isStepsExpanded) {
                                    Icons.Rounded.ExpandLess
                                } else {
                                    Icons.Rounded.FormatListBulleted
                                },
                                contentDescription = stringResource(R.string.cd_osm_toggle_steps),
                                tint = colorScheme.primary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onClearBuiltInRoute,
                        modifier = Modifier.testTag("osm_clear_route_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_osm_clear_route),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }

        !hasNotificationAccess -> {
            Row(
                modifier = modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenNotificationAccess)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("nav_notification_permission_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 42.dp else 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(autoColors.statusWarning.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = autoColors.statusWarning,
                        modifier = Modifier.size(if (compact) 22.dp else 24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.nav_notif_permission_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.nav_notif_permission_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        notification.isActive -> {
            val interaction = remember { MutableInteractionSource() }
            val primaryText = notification.title.ifBlank { notification.text }
            val secondaryText = when {
                notification.title.isNotBlank() && notification.text.isNotBlank() -> notification.text
                notification.subText.isNotBlank() -> notification.subText
                else -> ""
            }
            val metaText = if (notification.title.isNotBlank() && notification.text.isNotBlank()) {
                notification.subText
            } else {
                ""
            }
            val isPersianPrimary = remember(primaryText) { containsPersianOrArabic(primaryText) }
            val isPersianSecondary = remember(secondaryText) { containsPersianOrArabic(secondaryText) }
            val isPersianMeta = remember(metaText) { containsPersianOrArabic(metaText) }
            val cd = stringResource(R.string.cd_open_nav_notif, notification.appName)
            val badgeBg = remember(notification.accentColorArgb, autoColors.statusSuccess) {
                notification.accentColorArgb?.let { Color(it).copy(alpha = 0.92f) }
                    ?: autoColors.statusSuccess.copy(alpha = 0.9f)
            }

            Row(
                modifier = modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(bounded = true),
                        onClick = onOpenNotification,
                    )
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .semantics(mergeDescendants = true) { contentDescription = cd }
                    .testTag("nav_notification_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
            ) {
                // Use the notification's accent color (e.g. Maps green) so white turn arrows stay crisp
                Box(
                    modifier = Modifier
                        .size(if (compact) 46.dp else 54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    if (notification.icon != null) {
                        Image(
                            bitmap = notification.icon,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(7.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Navigation,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(if (compact) 24.dp else 28.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(autoColors.statusSuccess),
                        )
                        Text(
                            text = notification.appName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (metaText.isNotBlank()) {
                            Text(
                                text = "· $metaText",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = if (isPersianMeta) PersianFontFamily else MaterialTheme.typography.labelSmall.fontFamily,
                                    fontSize = 10.sp,
                                    textDirection = TextDirection.Content,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (primaryText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = primaryText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = if (isPersianPrimary) PersianFontFamily else DisplayFontFamily,
                                fontSize = if (compact) 14.sp else 16.sp,
                                lineHeight = if (isPersianPrimary) (if (compact) 20.sp else 23.sp) else (if (compact) 18.sp else 20.sp),
                                fontWeight = FontWeight.SemiBold,
                                textDirection = TextDirection.Content,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = if (secondaryText.isNotBlank()) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("nav_notification_title"),
                        )
                    }

                    if (secondaryText.isNotBlank()) {
                        Text(
                            text = secondaryText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = if (isPersianSecondary) PersianFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                fontSize = if (compact) 12.sp else 13.sp,
                                lineHeight = if (isPersianSecondary) (if (compact) 17.sp else 19.sp) else (if (compact) 15.sp else 17.sp),
                                textDirection = TextDirection.Content,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("nav_notification_text"),
                        )
                    }
                }
            }
        }

        else -> {
            val interaction = remember { MutableInteractionSource() }
            Row(
                modifier = modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(bounded = true),
                        onClick = onOpenNotification,
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("nav_notification_empty"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 42.dp else 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(if (compact) 21.dp else 24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.nav_notif_empty_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.nav_notif_empty_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = stringResource(R.string.nav_notif_open_nav),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("nav_notification_open_button"),
                )
            }
        }
    }
}

@Composable
private fun PhoneNotificationsPage(
    notifications: List<PhoneNotificationState>,
    hasNotificationAccess: Boolean,
    compact: Boolean,
    onOpenNotification: (PhoneNotificationState) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    when {
        !hasNotificationAccess -> {
            Row(
                modifier = modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenNotificationAccess)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("phone_notification_permission_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 42.dp else 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(autoColors.statusWarning.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = autoColors.statusWarning,
                        modifier = Modifier.size(if (compact) 22.dp else 24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.nav_notif_permission_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.phone_notif_permission_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        notifications.isEmpty() -> {
            Row(
                modifier = modifier
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("phone_notifications_empty"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 42.dp else 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(if (compact) 21.dp else 24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.phone_notif_empty_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.phone_notif_empty_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        else -> {
            val latest = notifications.first()
            val extraCount = (notifications.size - 1).coerceAtLeast(0)
            val isPersianTitle = remember(latest.title) { containsPersianOrArabic(latest.title) }
            val isPersianText = remember(latest.text) { containsPersianOrArabic(latest.text) }
            val cd = stringResource(R.string.cd_open_phone_notif, latest.appName)

            Row(
                modifier = modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = { onOpenNotification(latest) })
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .semantics(mergeDescendants = true) { contentDescription = cd }
                    .testTag("phone_notification_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 44.dp else 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    if (latest.icon != null) {
                        Image(
                            bitmap = latest.icon,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(if (compact) 22.dp else 26.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = latest.appName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (extraCount > 0) {
                            Text(
                                text = stringResource(R.string.phone_notif_more_badge, extraCount),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Text(
                        text = latest.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = if (isPersianTitle) PersianFontFamily else DisplayFontFamily,
                            fontSize = if (compact) 13.sp else 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            textDirection = TextDirection.Content,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (latest.text.isNotBlank()) {
                        Text(
                            text = latest.text,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = if (isPersianText) PersianFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                fontSize = if (compact) 11.sp else 12.sp,
                                textDirection = TextDirection.Content,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipePageIndicator(
    currentPage: Int,
    pageCount: Int,
    hasActiveNotification: Boolean,
    hasPhoneNotifications: Boolean,
    onSelectPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val appsCd = stringResource(R.string.cd_switch_to_quick_apps)
    val notifCd = stringResource(R.string.cd_switch_to_nav_notif)
    val phoneCd = stringResource(R.string.cd_switch_to_phone_notif)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val pages = buildList {
            add(0 to appsCd)
            add(1 to notifCd)
            if (pageCount >= 3) add(2 to phoneCd)
        }
        pages.forEach { (page, cd) ->
            val selected = currentPage == page
            val pillWidth by animateDpAsState(
                targetValue = if (selected) 20.dp else 7.dp,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 450f),
                label = "pager_dot_width",
            )
            val pillColor by animateColorAsState(
                targetValue = when {
                    selected -> MaterialTheme.colorScheme.primary
                    page == 1 && hasActiveNotification -> autoColors.statusSuccess
                    page == 2 && hasPhoneNotifications -> autoColors.statusWarning
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
                },
                animationSpec = tween(180),
                label = "pager_dot_color",
            )
            // Keep the dot visually compact while giving each dot a generous clickable hit target
            Box(
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelectPage(page) },
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .semantics { contentDescription = cd },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(pillWidth)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(pillColor),
                )
            }
        }
    }
}

@Composable
private fun QuickAppTile(
    app: InstalledApp,
    tileWidth: Dp,
    iconSize: Dp,
    compact: Boolean,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val tileShape = RoundedCornerShape(14.dp)
    val cd = stringResource(R.string.cd_open_quick_app, app.label)
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .width(tileWidth)
            .clip(tileShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .semantics(mergeDescendants = true) { contentDescription = cd }
            .testTag("quick_app_tile_${app.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(modifier = Modifier.size(iconSize)) {
            QuickAppIcon(app = app, size = iconSize)
            if (isPlaying) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(autoColors.statusSuccess)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                )
            }
        }
        Spacer(modifier = Modifier.height(if (compact) 3.dp else 5.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (compact) 10.sp else 11.sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (isActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AddQuickAppTile(
    tileWidth: Dp,
    iconSize: Dp,
    compact: Boolean,
    showHint: Boolean,
    onClick: () -> Unit,
) {
    val tileShape = RoundedCornerShape(14.dp)
    val cd = stringResource(R.string.cd_add_quick_app)
    val interaction = remember { MutableInteractionSource() }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier
                .width(tileWidth)
                .clip(tileShape)
                .clickable(
                    interactionSource = interaction,
                    indication = ripple(bounded = true),
                    onClick = onClick,
                )
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .semantics(mergeDescendants = true) { contentDescription = cd }
                .testTag("quick_apps_add_button"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(iconSize * 0.56f),
                )
            }
            // Reserve label height so the '+' icon stays vertically aligned with app icons
            Spacer(modifier = Modifier.height(if (compact) 3.dp else 5.dp))
            Text(
                text = "",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.sp else 11.sp,
                ),
                maxLines = 1,
            )
        }

        if (showHint) {
            Text(
                text = stringResource(R.string.quick_apps_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickAppIcon(
    app: InstalledApp,
    size: Dp,
) {
    val shape = RoundedCornerShape(12.dp)
    if (app.icon != null) {
        Image(
            bitmap = app.icon,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(size)
                .clip(shape),
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(size * 0.55f),
            )
        }
    }
}
