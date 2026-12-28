package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.NightClockStyle
import com.example.data.SpeedUnit
import com.example.system.LocationSpeedState
import com.example.system.ShamsiDate
import com.example.system.WeatherState
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.PersianFontFamily
import com.example.ui.theme.TabularFigures
import com.example.ui.theme.containsPersianOrArabic
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

/**
 * Glare-free, theme-independent dimmed night driving clock overlay with 5 styles,
 * live analog hands, weather condition icon, optional Shamsi date, and speed readout.
 * Tap anywhere or press Back to return immediately to the dashboard.
 */
@Composable
fun NightClockOverlay(
    formattedTime: String,
    formattedDate: String,
    locationSpeed: LocationSpeedState,
    weather: WeatherState,
    speedUnit: SpeedUnit,
    clockStyle: NightClockStyle = NightClockStyle.DIGITAL_CLEAN,
    showShamsiDate: Boolean = false,
    mediaTitle: String = "",
    mediaArtist: String = "",
    isMediaPlaying: Boolean = false,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = true, onBack = onDismiss)

    val palette = remember(clockStyle) { nightClockPaletteFor(clockStyle) }
    val useImperial = speedUnit == SpeedUnit.MPH
    val displaySpeed = if (useImperial) locationSpeed.speedMph else locationSpeed.speedKmh
    val unitLabel = stringResource(if (useImperial) R.string.unit_mph else R.string.unit_kmh)
    val temp = weather.temperatureIn(useImperial)
    val locationLine = weather.streetName.ifBlank { weather.cityName }
    val isPersianLoc = remember(locationLine) { containsPersianOrArabic(locationLine) }
    val trackLine = remember(mediaTitle, mediaArtist) {
        formatNightClockTrackLine(mediaTitle, mediaArtist)
    }
    val isPersianTrack = remember(trackLine) { containsPersianOrArabic(trackLine) }
    val exitCd = stringResource(R.string.cd_exit_night_clock)
    val interaction = remember { MutableInteractionSource() }

    // Live ticking clock fields so analog hands & flip tiles stay accurate to the second
    var calendarSnapshot by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(Unit) {
        while (true) {
            calendarSnapshot = Calendar.getInstance()
            delay(1_000L)
        }
    }
    val hour24 = calendarSnapshot.get(Calendar.HOUR_OF_DAY)
    val minute = calendarSnapshot.get(Calendar.MINUTE)
    val second = calendarSnapshot.get(Calendar.SECOND)
    val isAmPm = remember(formattedTime) {
        formattedTime.contains("AM", ignoreCase = true) || formattedTime.contains("PM", ignoreCase = true)
    }
    val hourText = remember(hour24, isAmPm) {
        if (isAmPm) {
            val h12 = if (hour24 % 12 == 0) 12 else hour24 % 12
            String.format(Locale.US, "%02d", h12)
        } else {
            String.format(Locale.US, "%02d", hour24)
        }
    }
    val minuteText = remember(minute) { String.format(Locale.US, "%02d", minute) }
    val amPmText = if (isAmPm) if (hour24 < 12) "AM" else "PM" else ""

    val shamsiText = remember(
        showShamsiDate,
        calendarSnapshot.get(Calendar.YEAR),
        calendarSnapshot.get(Calendar.DAY_OF_YEAR),
    ) {
        if (showShamsiDate) ShamsiDate.today().formatPersian() else ""
    }

    val isAnalog = clockStyle == NightClockStyle.ANALOG_CHRONO || clockStyle == NightClockStyle.ANALOG_MINIMAL

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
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
            when (clockStyle) {
                NightClockStyle.DIGITAL_CLEAN -> NightClockDigitalCleanFace(
                    formattedTime = formattedTime,
                    palette = palette,
                )

                NightClockStyle.ANALOG_CHRONO -> NightClockAnalogFace(
                    hour = hour24,
                    minute = minute,
                    second = second,
                    minimal = false,
                    palette = palette,
                )

                NightClockStyle.ANALOG_MINIMAL -> NightClockAnalogFace(
                    hour = hour24,
                    minute = minute,
                    second = second,
                    minimal = true,
                    palette = palette,
                )

                NightClockStyle.FLIP_RETRO -> NightClockFlipRetroFace(
                    hourText = hourText,
                    minuteText = minuteText,
                    amPmText = amPmText,
                    palette = palette,
                )

                NightClockStyle.DASH_HUD -> NightClockDashHudFace(
                    formattedTime = formattedTime,
                    displaySpeed = displaySpeed,
                    unitLabel = unitLabel,
                    palette = palette,
                )

                NightClockStyle.NIGHT_RED -> NightClockNightRedFace(
                    formattedTime = formattedTime,
                    palette = palette,
                )
            }

            if (isAnalog) {
                Spacer(modifier = Modifier.height(10.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = formattedTime,
                        style = TextStyle(
                            fontFamily = DisplayFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = TabularFigures,
                        ),
                        color = palette.secondaryText,
                        maxLines = 1,
                        modifier = Modifier.testTag("night_clock_time"),
                    )
                }
            }

            if (formattedDate.isNotBlank() || shamsiText.isNotBlank()) {
                Spacer(modifier = Modifier.height(if (isAnalog) 4.dp else 8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (formattedDate.isNotBlank()) {
                        Text(
                            text = formattedDate,
                            style = TextStyle(
                                fontFamily = DisplayFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = palette.secondaryText,
                            maxLines = 1,
                        )
                    }
                    if (formattedDate.isNotBlank() && shamsiText.isNotBlank()) {
                        Text(
                            text = "·",
                            style = TextStyle(fontSize = 16.sp),
                            color = palette.secondaryText.copy(alpha = 0.6f),
                        )
                    }
                    if (shamsiText.isNotBlank()) {
                        Text(
                            text = shamsiText,
                            style = TextStyle(
                                fontFamily = PersianFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                textDirection = TextDirection.Rtl,
                            ),
                            color = palette.accent.copy(alpha = 0.85f),
                            maxLines = 1,
                            modifier = Modifier.testTag("night_clock_shamsi_date"),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    if (clockStyle != NightClockStyle.DASH_HUD) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = palette.accent.copy(alpha = 0.78f),
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "$displaySpeed $unitLabel",
                                style = TextStyle(
                                    fontFamily = DisplayFontFamily,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = TabularFigures,
                                ),
                                color = palette.primaryText,
                                maxLines = 1,
                            )
                        }
                    }

                    if (temp != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.testTag("night_clock_weather"),
                        ) {
                            Icon(
                                imageVector = weatherConditionIcon(weather.condition, weather.isDay),
                                contentDescription = null,
                                tint = palette.accent.copy(alpha = 0.78f),
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "$temp°",
                                style = TextStyle(
                                    fontFamily = DisplayFontFamily,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = TabularFigures,
                                ),
                                color = palette.secondaryText,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (locationLine.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Place,
                        contentDescription = null,
                        tint = palette.secondaryText,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = locationLine,
                        style = TextStyle(
                            fontFamily = if (isPersianLoc) PersianFontFamily else DisplayFontFamily,
                            fontSize = 14.sp,
                            textDirection = TextDirection.Content,
                        ),
                        color = palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trackLine.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .testTag("night_clock_now_playing"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = if (isMediaPlaying) {
                            palette.accent.copy(alpha = 0.85f)
                        } else {
                            palette.secondaryText.copy(alpha = 0.72f)
                        },
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = trackLine,
                        style = TextStyle(
                            fontFamily = if (isPersianTrack) PersianFontFamily else DisplayFontFamily,
                            fontSize = 14.sp,
                            fontWeight = if (isMediaPlaying) FontWeight.Medium else FontWeight.Normal,
                            textDirection = TextDirection.Content,
                        ),
                        color = palette.secondaryText.copy(alpha = if (isMediaPlaying) 0.92f else 0.72f),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            repeatDelayMillis = 2200,
                            initialDelayMillis = 1200,
                            velocity = 26.dp,
                        ),
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.night_clock_hint),
            style = TextStyle(
                fontFamily = DisplayFontFamily,
                fontSize = 12.sp,
            ),
            color = palette.secondaryText.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
        )
    }
}

internal fun formatNightClockTrackLine(title: String, artist: String): String {
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) return ""
    val cleanArtist = artist.trim()
    return if (cleanArtist.isNotEmpty()) "$cleanTitle - $cleanArtist" else cleanTitle
}
