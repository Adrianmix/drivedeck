package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SpeedUnit
import com.example.system.LocationSpeedState
import com.example.system.WeatherState
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.PersianFontFamily
import com.example.ui.theme.PureObsidian
import com.example.ui.theme.TabularFigures
import com.example.ui.theme.containsPersianOrArabic

/**
 * Glare-free, dimmed night driving clock overlay with live speed readout.
 * Tap anywhere or press Back to return immediately to the dashboard.
 */
@Composable
fun NightClockOverlay(
    formattedTime: String,
    formattedDate: String,
    locationSpeed: LocationSpeedState,
    weather: WeatherState,
    speedUnit: SpeedUnit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = true, onBack = onDismiss)

    val useImperial = speedUnit == SpeedUnit.MPH
    val displaySpeed = if (useImperial) locationSpeed.speedMph else locationSpeed.speedKmh
    val unitLabel = stringResource(if (useImperial) R.string.unit_mph else R.string.unit_kmh)
    val temp = weather.temperatureIn(useImperial)
    val locationLine = weather.streetName.ifBlank { weather.cityName }
    val isPersianLoc = remember(locationLine) { containsPersianOrArabic(locationLine) }
    val exitCd = stringResource(R.string.cd_exit_night_clock)
    val dimTextPrimary = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f)
    val dimTextSecondary = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.36f)
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureObsidian)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onDismiss,
            )
            .semantics { contentDescription = exitCd }
            .padding(24.dp)
            .testTag("night_clock_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = DisplayFontFamily,
                        fontSize = 84.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-2).sp,
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = dimTextPrimary,
                    maxLines = 1,
                    modifier = Modifier.testTag("night_clock_time"),
                )
            }

            if (formattedDate.isNotBlank()) {
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = dimTextSecondary,
                    maxLines = 1,
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "$displaySpeed $unitLabel",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = TabularFigures,
                            ),
                            color = dimTextPrimary,
                            maxLines = 1,
                        )
                    }

                    if (temp != null) {
                        Text(
                            text = "$temp°",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = TabularFigures,
                            ),
                            color = dimTextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (locationLine.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Place,
                        contentDescription = null,
                        tint = dimTextSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = locationLine,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = if (isPersianLoc) PersianFontFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                            textDirection = TextDirection.Content,
                        ),
                        color = dimTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.night_clock_hint),
            style = MaterialTheme.typography.labelSmall,
            color = dimTextSecondary.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
        )
    }
}
