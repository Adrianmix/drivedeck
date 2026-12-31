package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.data.NightClockConfig
import com.example.data.NightClockStyle
import com.example.data.SpeedUnit
import com.example.system.BluetoothStatus
import com.example.system.GpsStatus
import com.example.system.LocationSpeedState
import com.example.system.NetworkType
import com.example.system.ShamsiDate
import com.example.system.SpeedLimitAlert
import com.example.system.SpeedometerTracker
import com.example.system.SystemStatusState
import com.example.system.WeatherState
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.PersianFontFamily
import com.example.ui.theme.TabularFigures
import com.example.ui.theme.containsPersianOrArabic
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Glare-free, theme-independent dimmed night driving clock overlay.
 *
 * Layout uses a clean 3-zone landscape design so extras never crowd below the clock:
 * - Left: dimmed media control box that smoothly expands while shifting the clock right (auto-collapses after 6s).
 * - Center: auto-scaled clock face with optional pixel shift, HUD mirror, seconds, speed limit tint, and glanceable pills.
 * - Right: dimmed turn-by-turn navigation box when a built-in or external route is active.
 *
 * Long-pressing the clock opens a live swipeable HorizontalPager face picker.
 */
@Composable
fun NightClockOverlay(
    formattedTime: String,
    formattedDate: String,
    locationSpeed: LocationSpeedState,
    weather: WeatherState,
    systemStatus: SystemStatusState = SystemStatusState(),
    speedUnit: SpeedUnit,
    speedLimitValue: Int = 0,
    clockStyle: NightClockStyle = NightClockStyle.DIGITAL_CLEAN,
    config: NightClockConfig = NightClockConfig(),
    showShamsiDate: Boolean = false,
    shamsiOnlyDate: Boolean = false,
    mediaTitle: String = "",
    mediaArtist: String = "",
    mediaAlbumArt: ImageBitmap? = null,
    isMediaPlaying: Boolean = false,
    mediaPositionMs: Long = 0L,
    mediaDurationMs: Long = 0L,
    turnByTurn: NightClockTurnByTurn? = null,
    onSelectClockStyle: (NightClockStyle) -> Unit = {},
    onUpdateConfig: (NightClockConfig) -> Unit = {},
    onTogglePlayPause: () -> Unit = {},
    onSkipPrevious: () -> Unit = {},
    onSkipNext: () -> Unit = {},
    onOpenNav: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFacePickerOpen by remember { mutableStateOf(false) }
    var mediaExpanded by remember { mutableStateOf(false) }
    var mediaInteractionTick by remember { mutableIntStateOf(0) }
    var hintVisible by remember { mutableStateOf(true) }
    var brightnessDragActive by remember { mutableStateOf(false) }
    var brightnessLevel by remember(config.brightnessLevel) {
        mutableFloatStateOf(NightClockConfig.clampBrightness(config.brightnessLevel))
    }
    var pixelShiftStep by remember { mutableIntStateOf(0) }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val latestConfig by rememberUpdatedState(config)
    val latestOnUpdateConfig by rememberUpdatedState(onUpdateConfig)
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    BackHandler(enabled = true) {
        when {
            isFacePickerOpen -> isFacePickerOpen = false
            mediaExpanded -> mediaExpanded = false
            else -> onDismiss()
        }
    }

    // Real window brightness override scoped strictly to Night Clock lifetime
    val activity = remember(context) { context.findActivity() }
    val originalBrightness = remember(activity) {
        activity?.window?.attributes?.screenBrightness ?: -1f
    }
    DisposableEffect(activity) {
        onDispose {
            activity?.window?.let { win ->
                val attrs = win.attributes
                attrs.screenBrightness = originalBrightness
                win.attributes = attrs
            }
        }
    }
    LaunchedEffect(activity, config.useCustomBrightness, brightnessLevel, brightnessDragActive) {
        val win = activity?.window ?: return@LaunchedEffect
        val attrs = win.attributes
        attrs.screenBrightness = if (config.useCustomBrightness || brightnessDragActive) {
            NightClockConfig.clampBrightness(brightnessLevel)
        } else {
            originalBrightness
        }
        win.attributes = attrs
    }

    // Auto-collapse expanded media panel after 6s of inactivity
    val hasMedia = config.showMediaPanel && mediaTitle.isNotBlank()
    LaunchedEffect(hasMedia) {
        if (!hasMedia) mediaExpanded = false
    }
    LaunchedEffect(mediaExpanded, mediaInteractionTick) {
        if (mediaExpanded) {
            delay(6_000L)
            mediaExpanded = false
        }
    }

    // Auto-fade bottom hint after 5 seconds (and briefly re-show if config toggles)
    LaunchedEffect(config.autoFadeHint, config.doubleTapToExit, isFacePickerOpen) {
        hintVisible = true
        if (config.autoFadeHint && !isFacePickerOpen) {
            delay(5_000L)
            hintVisible = false
        }
    }

    // Subtle periodic pixel shift (~1x per minute) to guard OLED/IPS panels against image retention
    LaunchedEffect(config.pixelShiftEnabled, isFacePickerOpen) {
        if (!config.pixelShiftEnabled || isFacePickerOpen) {
            pixelShiftStep = 0
            return@LaunchedEffect
        }
        while (true) {
            delay(60_000L)
            pixelShiftStep += 1
        }
    }

    val isAnalog = clockStyle == NightClockStyle.ANALOG_CHRONO || clockStyle == NightClockStyle.ANALOG_MINIMAL
    val needsSecondTick = isAnalog || config.showSeconds || isFacePickerOpen

    // Adaptive ticker: 1s only when analog/seconds/picker is active, minute-aligned otherwise
    var calendarSnapshot by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(needsSecondTick) {
        while (true) {
            val now = Calendar.getInstance()
            calendarSnapshot = now
            val waitMs = if (needsSecondTick) {
                1_000L
            } else {
                val sec = now.get(Calendar.SECOND)
                ((60 - sec) * 1000L).coerceIn(1_000L, 60_000L)
            }
            delay(waitMs)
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
    val secondsText = if (config.showSeconds) String.format(Locale.US, "%02d", second) else null
    val amPmText = if (isAmPm) if (hour24 < 12) "AM" else "PM" else ""

    val palette = remember(clockStyle, config.tintMode) {
        nightClockPaletteFor(clockStyle, config.tintMode)
    }
    val useImperial = speedUnit == SpeedUnit.MPH
    val displaySpeed = if (useImperial) locationSpeed.speedMph else locationSpeed.speedKmh
    val unitLabel = stringResource(if (useImperial) R.string.unit_mph else R.string.unit_kmh)
    val temp = weather.temperatureIn(useImperial)
    val locationLine = weather.streetName.ifBlank { weather.cityName }
    val isPersianLoc = remember(locationLine) { containsPersianOrArabic(locationLine) }
    val exitCd = stringResource(R.string.cd_exit_night_clock)

    val shamsiText = remember(
        showShamsiDate,
        config.showDate,
        calendarSnapshot.get(Calendar.YEAR),
        calendarSnapshot.get(Calendar.DAY_OF_YEAR),
    ) {
        if (config.showDate && showShamsiDate) ShamsiDate.today().formatPersian() else ""
    }

    val speedLimitAlert = remember(config.showSpeedLimitAlert, displaySpeed, speedLimitValue, useImperial) {
        if (config.showSpeedLimitAlert) {
            SpeedometerTracker.evaluateSpeedLimitAlert(displaySpeed, speedLimitValue, useImperial)
        } else {
            SpeedLimitAlert.NONE
        }
    }
    val pulseTransition = rememberInfiniteTransition(label = "nc_speed_alert_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.62f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(620),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "nc_speed_alert_alpha",
    )
    val speedAlertColor: Color? = when (speedLimitAlert) {
        SpeedLimitAlert.EXCEEDED -> Color(0xFFE5484D).copy(alpha = pulseAlpha)
        SpeedLimitAlert.APPROACHING -> Color(0xFFE5A447).copy(alpha = 0.92f)
        SpeedLimitAlert.NONE -> null
    }

    val shiftTarget = remember(config.pixelShiftEnabled, pixelShiftStep) {
        if (config.pixelShiftEnabled) computeNightClockPixelShiftDp(pixelShiftStep) else 0f to 0f
    }
    val shiftX by animateDpAsState(
        targetValue = shiftTarget.first.dp,
        animationSpec = tween(durationMillis = 1200),
        label = "nc_shift_x",
    )
    val shiftY by animateDpAsState(
        targetValue = shiftTarget.second.dp,
        animationSpec = tween(durationMillis = 1200),
        label = "nc_shift_y",
    )

    val showNavBox = config.showTurnByTurnPanel && turnByTurn != null
    val hasBelowExtras = (config.showDate && (formattedDate.isNotBlank() || shamsiText.isNotBlank())) ||
        (config.showSpeed && clockStyle != NightClockStyle.DASH_HUD) ||
        (config.showWeather && temp != null) ||
        (config.showCompassHeading && locationSpeed.hasBearing) ||
        config.showTripInfo ||
        config.showStatusDots ||
        (config.showLocation && locationLine.isNotBlank())

    val hintAlpha by animateFloatAsState(
        targetValue = if (hintVisible && !isFacePickerOpen) 0.68f else 0f,
        animationSpec = tween(durationMillis = if (hintVisible) 240 else 700),
        label = "nc_hint_alpha",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .graphicsLayer {
                if (config.hudMirror && !isFacePickerOpen) {
                    scaleX = -1f
                }
            }
            .pointerInput(config.doubleTapToExit, isFacePickerOpen, mediaExpanded) {
                if (!isFacePickerOpen) {
                    detectTapGestures(
                        onTap = {
                            if (mediaExpanded) {
                                mediaExpanded = false
                            } else if (!latestConfig.doubleTapToExit) {
                                latestOnDismiss()
                            } else {
                                hintVisible = true
                            }
                        },
                        onDoubleTap = {
                            if (latestConfig.doubleTapToExit) {
                                latestOnDismiss()
                            }
                        },
                    )
                }
            }
            .pointerInput(isFacePickerOpen) {
                if (!isFacePickerOpen) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            brightnessDragActive = true
                        },
                        onDragEnd = {
                            brightnessDragActive = false
                            val clamped = NightClockConfig.clampBrightness(brightnessLevel)
                            if (!latestConfig.useCustomBrightness || latestConfig.brightnessLevel != clamped) {
                                latestOnUpdateConfig(
                                    latestConfig.copy(
                                        useCustomBrightness = true,
                                        brightnessLevel = clamped,
                                    ),
                                )
                            }
                        },
                        onDragCancel = {
                            brightnessDragActive = false
                        },
                        onVerticalDrag = { _, dragAmount ->
                            val delta = -dragAmount / size.height.coerceAtLeast(1) * 1.1f
                            brightnessLevel = NightClockConfig.clampBrightness(brightnessLevel + delta)
                        },
                    )
                }
            }
            .semantics { contentDescription = exitCd }
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("night_clock_overlay"),
    ) {
        val availableWidth = maxWidth
        val clockScale = remember(availableWidth, maxHeight) {
            val wFactor = availableWidth.value / 820f
            val hFactor = maxHeight.value / 430f
            minOf(wFactor, hFactor).coerceIn(0.76f, 1.30f)
        }
        val expandedClockShift by animateDpAsState(
            targetValue = if (mediaExpanded && hasMedia) {
                (availableWidth * 0.14f).coerceIn(48.dp, 128.dp)
            } else {
                0.dp
            },
            animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
            label = "nc_clock_slide_x",
        )

        AnimatedContent(
            targetState = isFacePickerOpen,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
            label = "nc_mode_transition",
            modifier = Modifier.fillMaxSize(),
        ) { pickerActive ->
            if (pickerActive) {
                NightClockFacePickerContent(
                    selectedStyle = clockStyle,
                    tintMode = config.tintMode,
                    formattedTime = formattedTime,
                    hour24 = hour24,
                    hourText = hourText,
                    minute = minute,
                    minuteText = minuteText,
                    second = second,
                    secondsText = secondsText,
                    amPmText = amPmText,
                    displaySpeed = displaySpeed,
                    unitLabel = unitLabel,
                    onSelectStyle = { picked ->
                        onSelectClockStyle(picked)
                        isFacePickerOpen = false
                    },
                    onClose = { isFacePickerOpen = false },
                )
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Subtle ultra-dim corner close button that fades smoothly with the bottom hint
                    if (hintAlpha > 0.01f) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .alpha(hintAlpha * 0.65f)
                                .testTag("night_clock_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = exitCd,
                                tint = palette.secondaryText,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    // CENTER: Clock face + optional extras with smooth slide offset & pixel shift
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .graphicsLayer {
                                translationX = (expandedClockShift + shiftX).toPx()
                                translationY = shiftY.toPx()
                                scaleX = clockScale
                                scaleY = clockScale
                            }
                            .pointerInput(config.doubleTapToExit) {
                                detectTapGestures(
                                    onLongPress = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        mediaExpanded = false
                                        isFacePickerOpen = true
                                    },
                                    onTap = {
                                        if (mediaExpanded) {
                                            mediaExpanded = false
                                        } else if (!latestConfig.doubleTapToExit) {
                                            latestOnDismiss()
                                        } else {
                                            hintVisible = true
                                        }
                                    },
                                    onDoubleTap = {
                                        if (latestConfig.doubleTapToExit) {
                                            latestOnDismiss()
                                        }
                                    },
                                )
                            }
                            .testTag("night_clock_center_stack"),
                    ) {
                        when (clockStyle) {
                            NightClockStyle.DIGITAL_CLEAN -> NightClockDigitalCleanFace(
                                formattedTime = formattedTime,
                                palette = palette,
                                secondsText = secondsText,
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
                                secondsText = secondsText,
                                showSpeedGauge = config.showSpeed,
                                speedAlertColor = speedAlertColor,
                            )

                            NightClockStyle.NIGHT_RED -> NightClockNightRedFace(
                                formattedTime = formattedTime,
                                palette = palette,
                                secondsText = secondsText,
                            )
                        }

                        if (isAnalog && config.showSeconds) {
                            Spacer(modifier = Modifier.height(6.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "$formattedTime:${secondsText.orEmpty()}",
                                    style = TextStyle(
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = TabularFigures,
                                    ),
                                    color = palette.secondaryText,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("night_clock_time"),
                                )
                            }
                        } else if (isAnalog && config.showDate) {
                            Spacer(modifier = Modifier.height(6.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = formattedTime,
                                    style = TextStyle(
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = TabularFigures,
                                    ),
                                    color = palette.secondaryText,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("night_clock_time"),
                                )
                            }
                        }

                        if (hasBelowExtras) {
                            if (config.showDate && (formattedDate.isNotBlank() || shamsiText.isNotBlank())) {
                                val showGregorian = !(showShamsiDate && shamsiOnlyDate && shamsiText.isNotBlank()) &&
                                    formattedDate.isNotBlank()
                                Spacer(modifier = Modifier.height(if (isAnalog) 4.dp else 8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (showGregorian) {
                                        Text(
                                            text = formattedDate,
                                            style = TextStyle(
                                                fontFamily = DisplayFontFamily,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Normal,
                                            ),
                                            color = palette.secondaryText,
                                            maxLines = 1,
                                        )
                                    }
                                    if (showGregorian && shamsiText.isNotBlank()) {
                                        Text(
                                            text = "·",
                                            style = TextStyle(fontSize = 15.sp),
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

                            val hasTelemetryRow = (config.showSpeed && clockStyle != NightClockStyle.DASH_HUD) ||
                                (config.showWeather && temp != null) ||
                                (config.showCompassHeading && locationSpeed.hasBearing) ||
                                config.showTripInfo ||
                                config.showStatusDots

                            if (hasTelemetryRow) {
                                Spacer(modifier = Modifier.height(14.dp))
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    ) {
                                        if (config.showSpeed && clockStyle != NightClockStyle.DASH_HUD) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                modifier = Modifier.testTag("night_clock_speed"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Speed,
                                                    contentDescription = null,
                                                    tint = speedAlertColor ?: palette.accent.copy(alpha = 0.78f),
                                                    modifier = Modifier.size(19.dp),
                                                )
                                                Text(
                                                    text = "$displaySpeed $unitLabel",
                                                    style = TextStyle(
                                                        fontFamily = DisplayFontFamily,
                                                        fontSize = 20.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        fontFeatureSettings = TabularFigures,
                                                    ),
                                                    color = speedAlertColor ?: palette.primaryText,
                                                    maxLines = 1,
                                                )
                                            }
                                        }

                                        if (config.showWeather && temp != null) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                modifier = Modifier.testTag("night_clock_weather"),
                                            ) {
                                                Icon(
                                                    imageVector = weatherConditionIcon(weather.condition, weather.isDay),
                                                    contentDescription = null,
                                                    tint = palette.accent.copy(alpha = 0.78f),
                                                    modifier = Modifier.size(20.dp),
                                                )
                                                Text(
                                                    text = "$temp°",
                                                    style = TextStyle(
                                                        fontFamily = DisplayFontFamily,
                                                        fontSize = 20.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        fontFeatureSettings = TabularFigures,
                                                    ),
                                                    color = palette.secondaryText,
                                                    maxLines = 1,
                                                )
                                            }
                                        }

                                        if (config.showCompassHeading && locationSpeed.hasBearing) {
                                            val heading = remember(locationSpeed.bearing) {
                                                formatCompassHeading(locationSpeed.bearing)
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.testTag("night_clock_compass"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Explore,
                                                    contentDescription = null,
                                                    tint = palette.accent.copy(alpha = 0.72f),
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Text(
                                                    text = heading,
                                                    style = TextStyle(
                                                        fontFamily = DisplayFontFamily,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        fontFeatureSettings = TabularFigures,
                                                    ),
                                                    color = palette.secondaryText,
                                                    maxLines = 1,
                                                )
                                            }
                                        }

                                        if (config.showTripInfo) {
                                            val (tripName, tripDist) = remember(
                                                locationSpeed.activeTrip,
                                                locationSpeed.tripDistanceMeters,
                                                speedUnit,
                                            ) {
                                                formatNightClockTripDistance(
                                                    locationSpeed.activeTrip,
                                                    locationSpeed.tripDistanceMeters,
                                                    speedUnit,
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.testTag("night_clock_trip"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Route,
                                                    contentDescription = null,
                                                    tint = palette.accent.copy(alpha = 0.7f),
                                                    modifier = Modifier.size(15.dp),
                                                )
                                                Text(
                                                    text = stringResource(R.string.night_clock_trip_format, tripName, tripDist),
                                                    style = TextStyle(
                                                        fontFamily = DisplayFontFamily,
                                                        fontSize = 14.sp,
                                                        fontFeatureSettings = TabularFigures,
                                                    ),
                                                    color = palette.secondaryText,
                                                    maxLines = 1,
                                                )
                                            }
                                        }

                                        if (config.showStatusDots) {
                                            NightClockStatusDots(
                                                gpsActive = locationSpeed.gpsStatus == GpsStatus.ACTIVE && locationSpeed.hasFix,
                                                btConnected = systemStatus.bluetoothStatus == BluetoothStatus.CONNECTED,
                                                netOnline = systemStatus.networkType != NetworkType.OFFLINE,
                                                palette = palette,
                                            )
                                        }
                                    }
                                }
                            }

                            if (config.showLocation && locationLine.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.testTag("night_clock_location"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Place,
                                        contentDescription = null,
                                        tint = palette.secondaryText.copy(alpha = 0.85f),
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = locationLine,
                                        style = TextStyle(
                                            fontFamily = if (isPersianLoc) PersianFontFamily else DisplayFontFamily,
                                            fontSize = 13.sp,
                                            textDirection = TextDirection.Content,
                                        ),
                                        color = palette.secondaryText.copy(alpha = 0.9f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    // LEFT SIDE: Dimmed media control box that expands smoothly while shifting clock right
                    if (hasMedia) {
                        NightClockMediaSideBox(
                            title = mediaTitle,
                            artist = mediaArtist,
                            albumArt = mediaAlbumArt,
                            isPlaying = isMediaPlaying,
                            positionMs = mediaPositionMs,
                            durationMs = mediaDurationMs,
                            expanded = mediaExpanded,
                            palette = palette,
                            onToggleExpand = {
                                mediaExpanded = !mediaExpanded
                                mediaInteractionTick += 1
                            },
                            onTogglePlayPause = {
                                mediaInteractionTick += 1
                                onTogglePlayPause()
                            },
                            onSkipPrevious = {
                                mediaInteractionTick += 1
                                onSkipPrevious()
                            },
                            onSkipNext = {
                                mediaInteractionTick += 1
                                onSkipNext()
                            },
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 4.dp),
                        )
                    }

                    // RIGHT SIDE: Dimmed turn-by-turn navigation box (display only)
                    if (showNavBox && turnByTurn != null) {
                        NightClockTurnByTurnSideBox(
                            turnByTurn = turnByTurn,
                            palette = palette,
                            dimmedForMedia = mediaExpanded && hasMedia,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 4.dp),
                        )
                    }

                    // Brightness pill overlay while dragging vertically
                    AnimatedVisibility(
                        visible = brightnessDragActive,
                        enter = fadeIn(tween(120)),
                        exit = fadeOut(tween(240)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(palette.dialSurface.copy(alpha = 0.92f))
                                .border(1.dp, palette.dialStroke, RoundedCornerShape(50))
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .testTag("night_clock_brightness_pill"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BrightnessMedium,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(
                                    R.string.night_clock_brightness_label,
                                    (brightnessLevel * 100f).roundToInt(),
                                ),
                                style = TextStyle(
                                    fontFamily = DisplayFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = TabularFigures,
                                ),
                                color = palette.primaryText,
                            )
                        }
                    }

                    // Auto-fading bottom hint
                    if (hintAlpha > 0.01f) {
                        Text(
                            text = stringResource(
                                if (config.doubleTapToExit) R.string.night_clock_hint_double_tap
                                else R.string.night_clock_hint_with_hold,
                            ),
                            style = TextStyle(
                                fontFamily = DisplayFontFamily,
                                fontSize = 12.sp,
                            ),
                            color = palette.secondaryText,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 4.dp)
                                .alpha(hintAlpha),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NightClockStatusDots(
    gpsActive: Boolean,
    btConnected: Boolean,
    netOnline: Boolean,
    palette: NightClockPalette,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.testTag("night_clock_status_dots"),
    ) {
        StatusDotChip(label = "GPS", active = gpsActive, palette = palette)
        StatusDotChip(label = "BT", active = btConnected, palette = palette)
        StatusDotChip(label = "NET", active = netOnline, palette = palette)
    }
}

@Composable
private fun StatusDotChip(
    label: String,
    active: Boolean,
    palette: NightClockPalette,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (active) palette.accent else palette.dialStroke),
        )
        Text(
            text = label,
            style = TextStyle(
                fontFamily = DisplayFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.5.sp,
            ),
            color = if (active) palette.secondaryText else palette.secondaryText.copy(alpha = 0.45f),
            maxLines = 1,
        )
    }
}

@Composable
private fun NightClockFacePickerContent(
    selectedStyle: NightClockStyle,
    tintMode: com.example.data.NightClockTint,
    formattedTime: String,
    hour24: Int,
    hourText: String,
    minute: Int,
    minuteText: String,
    second: Int,
    secondsText: String?,
    amPmText: String,
    displaySpeed: Int,
    unitLabel: String,
    onSelectStyle: (NightClockStyle) -> Unit,
    onClose: () -> Unit,
) {
    val styles = NightClockStyle.entries
    val initialIndex = remember(selectedStyle) { styles.indexOf(selectedStyle).coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = initialIndex) { styles.size }
    val currentStyle = styles[pagerState.currentPage]
    val activePalette = remember(currentStyle, tintMode) { nightClockPaletteFor(currentStyle, tintMode) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("night_clock_face_picker"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.night_clock_faces_title),
                style = TextStyle(
                    fontFamily = DisplayFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = activePalette.secondaryText,
            )
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(activePalette.dialSurface)
                    .border(1.dp, activePalette.accent.copy(alpha = 0.6f), RoundedCornerShape(50))
                    .clickable { onSelectStyle(currentStyle) }
                    .padding(horizontal = 22.dp)
                    .testTag("night_clock_face_picker_done"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.night_clock_faces_done),
                    style = TextStyle(
                        fontFamily = DisplayFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = activePalette.primaryText,
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 32.dp),
            pageSpacing = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("night_clock_face_pager"),
        ) { page ->
            val style = styles[page]
            val pagePalette = remember(style, tintMode) { nightClockPaletteFor(style, tintMode) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onSelectStyle(style) },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier.graphicsLayer {
                        scaleX = 0.86f
                        scaleY = 0.86f
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    when (style) {
                        NightClockStyle.DIGITAL_CLEAN -> NightClockDigitalCleanFace(
                            formattedTime = formattedTime,
                            palette = pagePalette,
                            secondsText = secondsText,
                        )
                        NightClockStyle.ANALOG_CHRONO -> NightClockAnalogFace(
                            hour = hour24,
                            minute = minute,
                            second = second,
                            minimal = false,
                            palette = pagePalette,
                        )
                        NightClockStyle.ANALOG_MINIMAL -> NightClockAnalogFace(
                            hour = hour24,
                            minute = minute,
                            second = second,
                            minimal = true,
                            palette = pagePalette,
                        )
                        NightClockStyle.FLIP_RETRO -> NightClockFlipRetroFace(
                            hourText = hourText,
                            minuteText = minuteText,
                            amPmText = amPmText,
                            palette = pagePalette,
                        )
                        NightClockStyle.DASH_HUD -> NightClockDashHudFace(
                            formattedTime = formattedTime,
                            displaySpeed = displaySpeed,
                            unitLabel = unitLabel,
                            palette = pagePalette,
                            secondsText = secondsText,
                        )
                        NightClockStyle.NIGHT_RED -> NightClockNightRedFace(
                            formattedTime = formattedTime,
                            palette = pagePalette,
                            secondsText = secondsText,
                        )
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp),
        ) {
            Text(
                text = nightClockStyleLabel(currentStyle),
                style = TextStyle(
                    fontFamily = DisplayFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = activePalette.primaryText,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                styles.forEachIndexed { idx, _ ->
                    val selected = idx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .size(width = if (selected) 20.dp else 7.dp, height = 7.dp)
                            .clip(CircleShape)
                            .background(if (selected) activePalette.accent else activePalette.dialStroke),
                    )
                }
            }
            // Extra safe tap-away fallback
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clickable(onClick = onClose)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.cd_exit_night_clock),
                    style = TextStyle(
                        fontFamily = DisplayFontFamily,
                        fontSize = 11.sp,
                    ),
                    color = activePalette.secondaryText.copy(alpha = 0.72f),
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun formatNightClockTrackLine(title: String, artist: String): String {
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) return ""
    val cleanArtist = artist.trim()
    return if (cleanArtist.isNotEmpty()) "$cleanTitle - $cleanArtist" else cleanTitle
}
