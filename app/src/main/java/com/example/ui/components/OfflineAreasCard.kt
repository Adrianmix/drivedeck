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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.navigation.OsmTilePrefetchState
import com.example.system.OfflineAreaUtils
import com.example.system.OfflineCityPack
import com.example.system.OfflineDownloadState
import com.example.system.OfflineWeatherCache
import com.example.system.WeatherTracker
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures

/**
 * Offline Areas management card displayed under App Settings → Driving.
 * Shows cached 12–24 hour weather status, download radius controls, downloaded city packs,
 * total storage usage, and auto-cached driven streets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OfflineAreasCard(
    cityPacks: List<OfflineCityPack>,
    weatherCache: OfflineWeatherCache,
    autoCachedStreetCount: Int,
    downloadState: OfflineDownloadState,
    tilePrefetchState: OsmTilePrefetchState,
    use24HourClock: Boolean,
    onSelectRadius: (Int) -> Unit,
    onDownloadCurrentArea: () -> Unit,
    onPrecacheAreaTiles: () -> Unit,
    onCancelTilePrefetch: () -> Unit,
    onRefreshCity: (String) -> Unit,
    onDeleteCity: (String) -> Unit,
    onClearAutoCachedStreets: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val nowMs = System.currentTimeMillis()
    val remainingHours = remember(weatherCache.points, nowMs / 60_000L) {
        OfflineAreaUtils.countRemainingForecastHours(weatherCache.points, nowMs)
    }
    val totalStorageBytes = remember(cityPacks) {
        cityPacks.sumOf { it.storageBytes }
    }

    SettingsGroupCard(
        title = stringResource(R.string.offline_areas_title),
        description = stringResource(R.string.offline_areas_desc),
        modifier = modifier.testTag("offline_areas_card"),
    ) {
        // 12-Hour Weather Cache summary row
        SettingsRowItem(
            icon = if (remainingHours > 0) Icons.Rounded.CloudDone else Icons.Rounded.WbSunny,
            title = stringResource(R.string.offline_weather_cache_title),
            subtitle = if (remainingHours > 0) {
                val updatedTime = WeatherTracker.formatClockTime(weatherCache.updatedAtMs, use24HourClock)
                val cityLabel = weatherCache.cityName.ifBlank {
                    stringResource(R.string.offline_current_location)
                }
                stringResource(
                    R.string.offline_weather_cache_status,
                    cityLabel,
                    remainingHours,
                    updatedTime,
                )
            } else {
                stringResource(R.string.offline_weather_cache_empty)
            },
        ) {
            if (remainingHours > 0) {
                Text(
                    text = stringResource(R.string.offline_hours_badge, remainingHours),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = autoColors.statusSuccess,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(autoColors.statusSuccess.copy(alpha = 0.14f))
                        .border(1.dp, autoColors.statusSuccess.copy(alpha = 0.30f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }

        SettingsHairlineDivider()

        // Radius chips + Download Current Area action
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.offline_radius_label),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .padding(end = 4.dp),
                )

                OfflineAreaUtils.RADIUS_OPTIONS_KM.forEach { radiusKm ->
                    val isSelected = downloadState.radiusKm == radiusKm
                    val isPerfMode = DriveDeckTheme.isPerformanceMode
                    val bg by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surface,
                        animationSpec = tween(if (isPerfMode) 0 else 150),
                        label = "offline_radius_bg_$radiusKm",
                    )
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .widthIn(min = 66.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else autoColors.cardBorder,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(bounded = true),
                                enabled = !downloadState.isDownloading,
                                onClick = { onSelectRadius(radiusKm) },
                            )
                            .padding(horizontal = 14.dp)
                            .testTag("offline_radius_${radiusKm}km"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.offline_radius_option, radiusKm),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                fontFeatureSettings = TabularFigures,
                            ),
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Button(
                    onClick = onDownloadCurrentArea,
                    enabled = !downloadState.isDownloading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("offline_download_current_button"),
                ) {
                    if (downloadState.isDownloading) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = downloadState.activeLabel.ifBlank {
                                stringResource(R.string.offline_downloading_label)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.offline_download_current_action),
                            maxLines = 1,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }

            if (downloadState.lastError.isNotBlank()) {
                Text(
                    text = downloadState.lastError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.10f))
                        .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("offline_download_error"),
                )
            }

            // Bounded offline map tile prefetch controls (zoom 12–14, max 96 tiles)
            if (tilePrefetchState.isDownloading) {
                val progress = if (tilePrefetchState.totalCount > 0) {
                    (tilePrefetchState.downloadedCount.toFloat() / tilePrefetchState.totalCount.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_tile_prefetch_progress_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(
                                R.string.offline_cache_tiles_progress,
                                tilePrefetchState.downloadedCount,
                                tilePrefetchState.totalCount,
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularFigures),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    TextButton(
                        onClick = onCancelTilePrefetch,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("offline_cancel_tile_prefetch_button"),
                    ) {
                        Text(stringResource(R.string.offline_cache_tiles_cancel))
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onPrecacheAreaTiles,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("offline_cache_tiles_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Map,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.offline_cache_tiles_button),
                            maxLines = 1,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                    if (tilePrefetchState.lastMessage.isNotBlank()) {
                        Text(
                            text = tilePrefetchState.lastMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = autoColors.cardBorder)

        // Downloaded Cities Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.offline_downloaded_cities_header),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (cityPacks.isNotEmpty()) {
                Text(
                    text = stringResource(
                        R.string.offline_downloaded_cities_count,
                        cityPacks.size,
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = DisplayFontFamily,
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        if (cityPacks.isEmpty()) {
            // Empty state
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 2.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
                    .border(1.dp, autoColors.cardBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .testTag("offline_cities_empty_state"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.offline_empty_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.offline_empty_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                cityPacks.forEachIndexed { index, pack ->
                    if (index > 0) {
                        SettingsHairlineDivider()
                    }
                    OfflineCityPackRow(
                        pack = pack,
                        isRefreshingThisPack = downloadState.isDownloading &&
                            downloadState.activeCityId == pack.id,
                        isAnyDownloading = downloadState.isDownloading,
                        use24HourClock = use24HourClock,
                        onRefresh = { onRefreshCity(pack.id) },
                        onDelete = { onDeleteCity(pack.id) },
                    )
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = autoColors.cardBorder)

        // Footer: total storage + auto-cached driven streets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Route,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        R.string.offline_footer_summary,
                        OfflineAreaUtils.formatStorageSize(totalStorageBytes),
                        autoCachedStreetCount,
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (autoCachedStreetCount > 0) {
                TextButton(
                    onClick = onClearAutoCachedStreets,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("offline_clear_auto_cache_button"),
                ) {
                    Text(
                        text = stringResource(R.string.offline_clear_auto_action),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun OfflineCityPackRow(
    pack: OfflineCityPack,
    isRefreshingThisPack: Boolean,
    isAnyDownloading: Boolean,
    use24HourClock: Boolean,
    onRefresh: () -> Unit,
    onDelete: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val updatedText = WeatherTracker.formatClockTime(pack.downloadedAtMs, use24HourClock)
    val sizeText = OfflineAreaUtils.formatStorageSize(pack.storageBytes)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
            .testTag("offline_city_row_${pack.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationCity,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = pack.cityName,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = stringResource(R.string.offline_radius_option, pack.radiusKm),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = TabularFigures,
                        fontSize = 10.sp,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            Text(
                text = if (pack.forecastCount > 0) {
                    stringResource(
                        R.string.offline_city_meta_with_weather,
                        pack.streetCount,
                        sizeText,
                        pack.forecastCount,
                        updatedText,
                    )
                } else {
                    stringResource(
                        R.string.offline_city_meta,
                        pack.streetCount,
                        sizeText,
                        updatedText,
                    )
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFeatureSettings = TabularFigures,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        IconButton(
            onClick = onRefresh,
            enabled = !isAnyDownloading,
            modifier = Modifier.testTag("offline_city_refresh_${pack.id}"),
        ) {
            if (isRefreshingThisPack) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh_offline_city, pack.cityName),
                    tint = if (!isAnyDownloading) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        IconButton(
            onClick = onDelete,
            enabled = !isRefreshingThisPack,
            modifier = Modifier.testTag("offline_city_delete_${pack.id}"),
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.cd_delete_offline_city, pack.cityName),
                tint = if (!isRefreshingThisPack) autoColors.speedWarning
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
