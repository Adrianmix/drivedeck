package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.ForkLeft
import androidx.compose.material.icons.rounded.ForkRight
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.RoundaboutRight
import androidx.compose.material.icons.rounded.Straight
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.TurnSharpLeft
import androidx.compose.material.icons.rounded.TurnSharpRight
import androidx.compose.material.icons.rounded.TurnSlightLeft
import androidx.compose.material.icons.rounded.TurnSlightRight
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SpeedUnit
import com.example.navigation.GeoPoint
import com.example.navigation.ManeuverKind
import com.example.navigation.NavigationUiState
import com.example.navigation.NeshanRoutingMath
import com.example.navigation.NeshanServiceError
import com.example.navigation.SearchPlace
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val METERS_TO_FEET = 3.28084
private const val METERS_TO_MILES = 0.000621371

@Composable
fun SearchResultsDropdown(
    query: String,
    navigation: NavigationUiState,
    userLocation: GeoPoint?,
    speedUnit: SpeedUnit,
    onSelectPlace: (SearchPlace) -> Unit,
    onOpenExternalSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
    maxListHeight: Dp = 240.dp,
) {
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val trimmedQuery = query.trim()

    Column(
        modifier = modifier
            .clip(shape)
            .background(autoColors.mapOverlaySurface)
            .border(1.dp, autoColors.mapOverlayBorder, shape)
            .testTag("nav_search_results"),
    ) {
        when {
            !navigation.isServiceKeyConfigured -> {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(
                        text = stringResource(R.string.nav_service_key_missing_title),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.nav_service_key_missing_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (trimmedQuery.isNotEmpty()) {
                    HorizontalDivider(color = autoColors.mapOverlayBorder)
                    ExternalNeshanSearchRow(
                        query = trimmedQuery,
                        onClick = { onOpenExternalSearch(trimmedQuery) },
                    )
                }
            }

            navigation.isSearching -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.nav_search_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            navigation.searchError != null -> {
                Text(
                    text = serviceErrorMessage(navigation.searchError),
                    style = MaterialTheme.typography.bodySmall,
                    color = autoColors.statusWarning,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                )
                if (trimmedQuery.isNotEmpty()) {
                    HorizontalDivider(color = autoColors.mapOverlayBorder)
                    ExternalNeshanSearchRow(
                        query = trimmedQuery,
                        onClick = { onOpenExternalSearch(trimmedQuery) },
                    )
                }
            }

            navigation.searchResults.isNotEmpty() -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxListHeight),
                ) {
                    itemsIndexed(
                        items = navigation.searchResults,
                        key = { index, place -> "${place.location.latitude}_${place.location.longitude}_$index" },
                    ) { index, place ->
                        val distanceLabel = userLocation?.let { origin ->
                            val meters = NeshanRoutingMath.haversineMeters(origin, place.location)
                            formatDistanceLabel(meters, speedUnit)
                        }
                        SearchPlaceRow(
                            place = place,
                            distanceLabel = distanceLabel,
                            onClick = { onSelectPlace(place) },
                        )
                        if (index < navigation.searchResults.lastIndex) {
                            HorizontalDivider(
                                color = autoColors.mapOverlayBorder,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            )
                        }
                    }
                    if (trimmedQuery.isNotEmpty()) {
                        item(key = "external_fallback") {
                            HorizontalDivider(color = autoColors.mapOverlayBorder)
                            ExternalNeshanSearchRow(
                                query = trimmedQuery,
                                onClick = { onOpenExternalSearch(trimmedQuery) },
                            )
                        }
                    }
                }
            }

            navigation.hasSearched && trimmedQuery.length >= 2 -> {
                Text(
                    text = stringResource(R.string.nav_search_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                )
                HorizontalDivider(color = autoColors.mapOverlayBorder)
                ExternalNeshanSearchRow(
                    query = trimmedQuery,
                    onClick = { onOpenExternalSearch(trimmedQuery) },
                )
            }
        }
    }
}

@Composable
private fun SearchPlaceRow(
    place: SearchPlace,
    distanceLabel: String?,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("nav_search_result_item"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Place,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = place.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    textDirection = TextDirection.Content,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
            if (place.subtitle.isNotEmpty()) {
                Text(
                    text = place.subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        textDirection = TextDirection.Content,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (distanceLabel != null) {
            Text(
                text = distanceLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TabularFigures),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ExternalNeshanSearchRow(
    query: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("nav_external_search_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = stringResource(R.string.nav_open_in_neshan_query, query),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Medium,
                textDirection = TextDirection.Content,
            ),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun RouteGuidanceCard(
    navigation: NavigationUiState,
    speedDisplay: Int,
    speedUnit: SpeedUnit,
    clockTickKey: String,
    onStartNavigation: () -> Unit,
    onClearRoute: () -> Unit,
    onOpenExternal: (SearchPlace) -> Unit,
    onToggleSpeedUnit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val route = navigation.activeRoute
    val progress = navigation.progress
    val unitLabel = stringResource(
        if (speedUnit == SpeedUnit.KMH) R.string.unit_kmh else R.string.unit_mph,
    )

    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(autoColors.cardSurfaceTop, autoColors.cardSurfaceBottom),
                ),
            )
            .border(1.dp, autoColors.cardBorder, shape)
            .testTag("nav_guidance_card"),
    ) {
        val compact = maxHeight < 175.dp
        val padH = if (compact) 14.dp else 20.dp
        val padV = if (compact) 8.dp else 14.dp
        val showSpeedReadout = maxWidth >= 260.dp

        if (route == null && navigation.isCalculatingRoute) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = padH, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(if (compact) 22.dp else 26.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.nav_route_calculating),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = if (compact) 15.sp else 17.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onClearRoute,
                    modifier = Modifier.testTag("nav_close_route_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_nav_close_route),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            return@BoxWithConstraints
        }

        if (route == null) return@BoxWithConstraints

        val remainingMeters = progress?.remainingDistanceMeters ?: route.totalDistanceMeters
        val remainingSeconds = progress?.remainingDurationSeconds ?: route.totalDurationSeconds
        val etaText = remember(remainingSeconds.roundToInt() / 30, clockTickKey) {
            val arrival = LocalTime.now().plusSeconds(remainingSeconds.roundToInt().toLong().coerceAtLeast(0L))
            arrival.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
        }
        val durationText = formatDurationLabel(remainingSeconds)
        val distanceText = formatDistanceLabel(remainingMeters, speedUnit)
        val summaryLine = stringResource(R.string.nav_eta_summary, etaText, durationText, distanceText)

        if (!navigation.isNavigating) {
            // Route overview preview displayed inside the speedometer container
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = padH, end = padH, top = padV, bottom = padV),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = autoColors.routeDestinationPin,
                        modifier = Modifier.size(if (compact) 22.dp else 26.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = route.destination.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = if (compact) 15.sp else 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                textDirection = TextDirection.Content,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = summaryLine,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = if (compact) 12.sp else 14.sp,
                                fontFeatureSettings = TabularFigures,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!compact && route.summary.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.nav_via_route, route.summary),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    textDirection = TextDirection.Content,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    IconButton(
                        onClick = onClearRoute,
                        modifier = Modifier.testTag("nav_close_route_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_nav_close_route),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onStartNavigation,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = autoColors.routeLineCore,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("nav_start_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Navigation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.nav_route_start),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                        )
                    }

                    IconButton(
                        onClick = { onOpenExternal(route.destination) },
                        modifier = Modifier.testTag("nav_open_external_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.cd_nav_open_external),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        } else {
            // Active turn-by-turn driving card sized for the speedometer container
            val hasArrived = progress?.hasArrived == true
            val upcomingStep = if (route.steps.isNotEmpty() && progress != null) {
                route.steps.getOrNull(progress.upcomingStepIndex)
            } else {
                route.steps.firstOrNull()
            }
            val icon = when {
                hasArrived -> Icons.Rounded.Flag
                upcomingStep != null -> maneuverIcon(upcomingStep.maneuver)
                else -> Icons.Rounded.Straight
            }
            val headline = when {
                navigation.isRerouting -> stringResource(R.string.nav_route_rerouting)
                hasArrived -> stringResource(R.string.nav_route_arrived)
                else -> {
                    val stepMeters = progress?.distanceToNextManeuverMeters ?: remainingMeters
                    stringResource(R.string.nav_in_distance, formatDistanceLabel(stepMeters, speedUnit))
                }
            }
            val instructionText = upcomingStep?.instruction?.takeIf { it.isNotBlank() && !hasArrived }
                ?: upcomingStep?.name?.takeIf { it.isNotBlank() && !hasArrived }
                ?: if (hasArrived) route.destination.title else stringResource(R.string.nav_route_continue)

            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = padH, vertical = if (compact) 6.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
                ) {
                    val badgeSize = if (compact) 48.dp else 64.dp
                    val badgeShape = RoundedCornerShape(if (compact) 14.dp else 18.dp)
                    Box(
                        modifier = Modifier
                            .size(badgeSize)
                            .clip(badgeShape)
                            .background(
                                if (hasArrived) {
                                    autoColors.statusSuccess.copy(alpha = 0.14f)
                                } else {
                                    autoColors.railActiveIndicator
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (navigation.isRerouting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(if (compact) 22.dp else 28.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            Icon(
                                imageVector = icon,
                                contentDescription = stringResource(R.string.cd_nav_maneuver),
                                tint = if (hasArrived) autoColors.statusSuccess else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(if (compact) 30.dp else 40.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = DisplayFontFamily,
                                fontSize = if (compact) 20.sp else 28.sp,
                                lineHeight = if (compact) 24.sp else 32.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TabularFigures,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = instructionText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = if (compact) 12.sp else 15.sp,
                                lineHeight = if (compact) 16.sp else 20.sp,
                                textDirection = TextDirection.Content,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (compact) 2 else 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (showSpeedReadout) {
                        val speedCd = stringResource(R.string.cd_speedometer_gauge, speedDisplay, unitLabel)
                        val speedInteraction = remember { MutableInteractionSource() }
                        val chipShape = RoundedCornerShape(14.dp)
                        Column(
                            modifier = Modifier
                                .widthIn(min = 52.dp)
                                .heightIn(min = 48.dp)
                                .clip(chipShape)
                                .background(autoColors.railCapsuleBackground)
                                .border(1.dp, autoColors.cardBorder, chipShape)
                                .clickable(
                                    interactionSource = speedInteraction,
                                    indication = ripple(bounded = true),
                                    onClick = onToggleSpeedUnit,
                                )
                                .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 4.dp)
                                .semantics(mergeDescendants = true) { contentDescription = speedCd }
                                .testTag("nav_speed_readout"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = speedDisplay.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = DisplayFontFamily,
                                    fontSize = if (compact) 18.sp else 24.sp,
                                    lineHeight = if (compact) 20.sp else 26.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = TabularFigures,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            Text(
                                text = unitLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (compact) 9.sp else 11.sp,
                                    lineHeight = if (compact) 11.sp else 13.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }

                HorizontalDivider(color = autoColors.cardBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(start = padH, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (hasArrived) route.destination.subtitle.ifEmpty { summaryLine } else summaryLine,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = if (compact) 12.sp else 14.sp,
                            fontFeatureSettings = TabularFigures,
                            textDirection = if (hasArrived) TextDirection.Content else TextDirection.Ltr,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (hasArrived) {
                        TextButton(
                            onClick = onClearRoute,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("nav_close_route_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.nav_route_done),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onClearRoute,
                            modifier = Modifier.testTag("nav_close_route_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_nav_close_route),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun serviceErrorMessage(error: NeshanServiceError): String = when (error) {
    NeshanServiceError.MissingKey -> stringResource(R.string.nav_service_key_missing_body)
    NeshanServiceError.InvalidKey -> stringResource(R.string.nav_service_key_invalid)
    NeshanServiceError.WrongKeyType -> stringResource(R.string.nav_service_key_wrong_type)
    NeshanServiceError.ScopeDenied -> stringResource(R.string.nav_service_key_scope)
    NeshanServiceError.ServiceDisabled -> stringResource(R.string.nav_service_disabled)
    is NeshanServiceError.QuotaOrRateLimit -> stringResource(R.string.nav_service_quota, error.code)
    NeshanServiceError.NoRouteFound -> stringResource(R.string.nav_route_no_result)
    NeshanServiceError.NoGpsFix -> stringResource(R.string.nav_route_no_gps)
    NeshanServiceError.NetworkError -> stringResource(R.string.nav_service_network_error)
}

@Composable
fun formatDistanceLabel(meters: Double, unit: SpeedUnit): String {
    val safeMeters = meters.coerceAtLeast(0.0)
    return when (unit) {
        SpeedUnit.KMH -> {
            if (safeMeters < 950.0) {
                val rounded = ((safeMeters / 10.0).roundToInt() * 10).coerceAtLeast(0)
                stringResource(R.string.nav_distance_m, rounded)
            } else {
                stringResource(R.string.nav_distance_km, safeMeters / 1000.0)
            }
        }
        SpeedUnit.MPH -> {
            val miles = safeMeters * METERS_TO_MILES
            if (miles < 0.2) {
                val feet = (((safeMeters * METERS_TO_FEET) / 50.0).roundToInt() * 50).coerceAtLeast(0)
                stringResource(R.string.nav_distance_ft, feet)
            } else {
                stringResource(R.string.nav_distance_mi, miles)
            }
        }
    }
}

@Composable
fun formatDurationLabel(seconds: Double): String {
    val safeSec = seconds.coerceAtLeast(0.0)
    if (safeSec < 60.0) return stringResource(R.string.nav_duration_less_than_min)
    val totalMinutes = ceil(safeSec / 60.0).toInt().coerceAtLeast(1)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours == 0 -> stringResource(R.string.nav_duration_min, minutes)
        minutes == 0 -> stringResource(R.string.nav_duration_hr, hours)
        else -> stringResource(R.string.nav_duration_hr_min, hours, minutes)
    }
}

private fun maneuverIcon(kind: ManeuverKind): ImageVector = when (kind) {
    ManeuverKind.DEPART -> Icons.Rounded.Navigation
    ManeuverKind.ARRIVE -> Icons.Rounded.Flag
    ManeuverKind.STRAIGHT -> Icons.Rounded.Straight
    ManeuverKind.TURN_RIGHT -> Icons.Rounded.TurnRight
    ManeuverKind.TURN_LEFT -> Icons.Rounded.TurnLeft
    ManeuverKind.SLIGHT_RIGHT -> Icons.Rounded.TurnSlightRight
    ManeuverKind.SLIGHT_LEFT -> Icons.Rounded.TurnSlightLeft
    ManeuverKind.SHARP_RIGHT -> Icons.Rounded.TurnSharpRight
    ManeuverKind.SHARP_LEFT -> Icons.Rounded.TurnSharpLeft
    ManeuverKind.UTURN -> Icons.Rounded.UTurnLeft
    ManeuverKind.ROUNDABOUT -> Icons.Rounded.RoundaboutRight
    ManeuverKind.FORK_RIGHT -> Icons.Rounded.ForkRight
    ManeuverKind.FORK_LEFT -> Icons.Rounded.ForkLeft
    ManeuverKind.MERGE -> Icons.AutoMirrored.Rounded.MergeType
}
