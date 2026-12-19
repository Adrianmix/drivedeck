package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DashboardTheme
import com.example.data.ThemeMode
import com.example.ui.theme.AmberDarkCanvas
import com.example.ui.theme.AmberLightCanvas
import com.example.ui.theme.DarkCanvas
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.EmeraldDarkCanvas
import com.example.ui.theme.EmeraldLightCanvas
import com.example.ui.theme.LightCanvas
import com.example.ui.theme.NordicDarkCanvas
import com.example.ui.theme.NordicLightCanvas
import com.example.ui.theme.SportDarkCanvas
import com.example.ui.theme.SportLightCanvas
import com.example.ui.theme.resolveAutomotiveColors

@Composable
internal fun dashboardThemeLabel(theme: DashboardTheme): String = when (theme) {
    DashboardTheme.CLASSIC -> stringResource(R.string.dashboard_theme_classic)
    DashboardTheme.PERFORMANCE -> stringResource(R.string.dashboard_theme_sport)
    DashboardTheme.EMERALD_EV -> stringResource(R.string.dashboard_theme_emerald)
    DashboardTheme.AMBER_RETRO -> stringResource(R.string.dashboard_theme_amber)
    DashboardTheme.POLESTAR -> stringResource(R.string.dashboard_theme_nordic)
}

@Composable
internal fun dashboardThemeSubtitle(theme: DashboardTheme): String = when (theme) {
    DashboardTheme.CLASSIC -> stringResource(R.string.dashboard_theme_classic_sub)
    DashboardTheme.PERFORMANCE -> stringResource(R.string.dashboard_theme_sport_sub)
    DashboardTheme.EMERALD_EV -> stringResource(R.string.dashboard_theme_emerald_sub)
    DashboardTheme.AMBER_RETRO -> stringResource(R.string.dashboard_theme_amber_sub)
    DashboardTheme.POLESTAR -> stringResource(R.string.dashboard_theme_nordic_sub)
}

@Composable
internal fun dashboardRailPositionLabel(theme: DashboardTheme): String = when (theme) {
    DashboardTheme.EMERALD_EV -> stringResource(R.string.app_settings_rail_right)
    DashboardTheme.AMBER_RETRO -> stringResource(R.string.app_settings_rail_bottom)
    else -> stringResource(R.string.app_settings_rail_left)
}

internal fun resolveThemeCanvasColor(theme: DashboardTheme, darkTheme: Boolean): Color = when (theme) {
    DashboardTheme.CLASSIC -> if (darkTheme) DarkCanvas else LightCanvas
    DashboardTheme.PERFORMANCE -> if (darkTheme) SportDarkCanvas else SportLightCanvas
    DashboardTheme.EMERALD_EV -> if (darkTheme) EmeraldDarkCanvas else EmeraldLightCanvas
    DashboardTheme.AMBER_RETRO -> if (darkTheme) AmberDarkCanvas else AmberLightCanvas
    DashboardTheme.POLESTAR -> if (darkTheme) NordicDarkCanvas else NordicLightCanvas
}

@Composable
internal fun ThemesSettingsSection(
    themeMode: ThemeMode,
    dashboardTheme: DashboardTheme,
    compactHeight: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectDashboardTheme: (DashboardTheme) -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val classicTitle = stringResource(R.string.dashboard_theme_classic)
    val classicSub = stringResource(R.string.dashboard_theme_classic_sub)
    val sportTitle = stringResource(R.string.dashboard_theme_sport)
    val sportSub = stringResource(R.string.dashboard_theme_sport_sub)
    val emeraldTitle = stringResource(R.string.dashboard_theme_emerald)
    val emeraldSub = stringResource(R.string.dashboard_theme_emerald_sub)
    val amberTitle = stringResource(R.string.dashboard_theme_amber)
    val amberSub = stringResource(R.string.dashboard_theme_amber_sub)
    val nordicTitle = stringResource(R.string.dashboard_theme_nordic)
    val nordicSub = stringResource(R.string.dashboard_theme_nordic_sub)

    val themes = remember(
        classicTitle, classicSub,
        sportTitle, sportSub,
        emeraldTitle, emeraldSub,
        amberTitle, amberSub,
        nordicTitle, nordicSub,
    ) {
        listOf(
            Triple(DashboardTheme.CLASSIC, classicTitle, classicSub),
            Triple(DashboardTheme.PERFORMANCE, sportTitle, sportSub),
            Triple(DashboardTheme.EMERALD_EV, emeraldTitle, emeraldSub),
            Triple(DashboardTheme.AMBER_RETRO, amberTitle, amberSub),
            Triple(DashboardTheme.POLESTAR, nordicTitle, nordicSub),
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(if (compactHeight) 10.dp else 14.dp)) {
        // Live Hero Preview Card with inline Auto / Light / Dark switcher
        HeroCockpitPreviewCard(
            activeTheme = dashboardTheme,
            themeMode = themeMode,
            previewDark = autoColors.isDark,
            compactHeight = compactHeight,
            onSelectThemeMode = onSelectThemeMode,
        )

        // Adaptive 5-Theme Gallery (5-across on wide head units, 3+2 on medium, 2-up on narrow)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            when {
                maxWidth >= 760.dp -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        themes.forEach { (theme, title, subtitle) ->
                            CockpitThemePreviewCard(
                                theme = theme,
                                title = title,
                                subtitle = subtitle,
                                previewDark = autoColors.isDark,
                                selected = theme == dashboardTheme,
                                previewHeight = if (compactHeight) 68.dp else 80.dp,
                                onClick = { onSelectDashboardTheme(theme) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                maxWidth >= 480.dp -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            themes.take(3).forEach { (theme, title, subtitle) ->
                                CockpitThemePreviewCard(
                                    theme = theme,
                                    title = title,
                                    subtitle = subtitle,
                                    previewDark = autoColors.isDark,
                                    selected = theme == dashboardTheme,
                                    previewHeight = 76.dp,
                                    onClick = { onSelectDashboardTheme(theme) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            themes.drop(3).forEach { (theme, title, subtitle) ->
                                CockpitThemePreviewCard(
                                    theme = theme,
                                    title = title,
                                    subtitle = subtitle,
                                    previewDark = autoColors.isDark,
                                    selected = theme == dashboardTheme,
                                    previewHeight = 76.dp,
                                    onClick = { onSelectDashboardTheme(theme) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        themes.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                rowItems.forEach { (theme, title, subtitle) ->
                                    CockpitThemePreviewCard(
                                        theme = theme,
                                        title = title,
                                        subtitle = subtitle,
                                        previewDark = autoColors.isDark,
                                        selected = theme == dashboardTheme,
                                        previewHeight = 72.dp,
                                        onClick = { onSelectDashboardTheme(theme) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCockpitPreviewCard(
    activeTheme: DashboardTheme,
    themeMode: ThemeMode,
    previewDark: Boolean,
    compactHeight: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val previewColors = remember(activeTheme, previewDark) {
        resolveAutomotiveColors(activeTheme, previewDark)
    }
    val previewCanvas = remember(activeTheme, previewDark) {
        resolveThemeCanvasColor(activeTheme, previewDark)
    }
    val cardShape = RoundedCornerShape(autoColors.cardSmallCornerRadius.coerceIn(12.dp, 22.dp))

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (autoColors.isDark) 0.42f else 0.55f),
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (autoColors.isDark) 0.35f else 0.50f),
                    ),
                ),
            )
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), cardShape)
            .padding(if (compactHeight) 12.dp else 16.dp),
    ) {
        val horizontal = maxWidth >= 560.dp
        val detailsBlock: @Composable (Modifier) -> Unit = { mod ->
            Column(
                modifier = mod,
                verticalArrangement = Arrangement.spacedBy(if (compactHeight) 6.dp else 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.app_settings_active_theme_badge).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            fontSize = 10.sp,
                        ),
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                    Text(
                        text = dashboardRailPositionLabel(activeTheme),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                            .border(1.dp, autoColors.cardBorder, RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = dashboardThemeLabel(activeTheme),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = if (compactHeight) 20.sp else 24.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = dashboardThemeSubtitle(activeTheme),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                // Palette swatch dots + quick day/night/auto switcher
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(
                            previewCanvas,
                            previewColors.cardSurfaceTop,
                            previewColors.gaugeGlow,
                            previewColors.gaugeArcStart,
                        ).forEach { swatch ->
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(1.dp, autoColors.overlayBorder, CircleShape),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                            .border(1.dp, autoColors.cardBorder, RoundedCornerShape(50))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val modes = listOf(
                            Triple(ThemeMode.SYSTEM, Icons.Rounded.AutoMode, R.string.theme_label_auto),
                            Triple(ThemeMode.LIGHT, Icons.Rounded.LightMode, R.string.theme_label_light),
                            Triple(ThemeMode.DARK, Icons.Rounded.DarkMode, R.string.theme_label_dark),
                        )
                        modes.forEach { (mode, icon, labelRes) ->
                            val selected = mode == themeMode
                            val interaction = remember { MutableInteractionSource() }
                            val cd = stringResource(labelRes)
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else Color.Transparent,
                                    )
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = ripple(bounded = true),
                                        onClick = { onSelectThemeMode(mode) },
                                    )
                                    .semantics { contentDescription = cd }
                                    .testTag("themes_hero_mode_${mode.name.lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        val previewFrame: @Composable (Modifier) -> Unit = { mod ->
            Box(
                modifier = mod
                    .height(if (compactHeight) 114.dp else 138.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.5.dp, previewColors.gaugeGlow.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
            ) {
                CockpitMiniCanvas(
                    theme = activeTheme,
                    previewDark = previewDark,
                    detailed = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        if (horizontal) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                detailsBlock(Modifier.weight(1f))
                previewFrame(Modifier.weight(1.05f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                previewFrame(Modifier.fillMaxWidth())
                detailsBlock(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
internal fun ActiveThemeSpotlightCard(
    dashboardTheme: DashboardTheme,
    previewDark: Boolean,
    onBrowseThemes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val previewColors = remember(dashboardTheme, previewDark) {
        resolveAutomotiveColors(dashboardTheme, previewDark)
    }
    val shape = RoundedCornerShape(autoColors.cardSmallCornerRadius.coerceIn(12.dp, 20.dp))
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (autoColors.isDark) 0.34f else 0.45f),
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (autoColors.isDark) 0.30f else 0.45f),
                    ),
                ),
            )
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f), shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onBrowseThemes,
            )
            .padding(14.dp)
            .testTag("display_active_theme_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.app_settings_cockpit_theme),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.app_settings_active_theme_badge),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(11.dp))
                .border(1.dp, previewColors.gaugeGlow.copy(alpha = 0.35f), RoundedCornerShape(11.dp)),
        ) {
            CockpitMiniCanvas(
                theme = dashboardTheme,
                previewDark = previewDark,
                detailed = true,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dashboardThemeLabel(dashboardTheme),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = dashboardThemeSubtitle(dashboardTheme),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, autoColors.cardBorder, RoundedCornerShape(50))
                    .padding(start = 11.dp, end = 5.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_settings_browse_themes),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
internal fun CockpitThemePreviewCard(
    theme: DashboardTheme,
    title: String,
    subtitle: String,
    previewDark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    previewHeight: androidx.compose.ui.unit.Dp = 74.dp,
) {
    val autoColors = DriveDeckTheme.colors
    val previewColors = remember(theme, previewDark) {
        resolveAutomotiveColors(theme, previewDark)
    }
    val shape = RoundedCornerShape(16.dp)
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else autoColors.cardBorder,
        animationSpec = tween(160),
        label = "cockpit_theme_border_${theme.name}",
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.015f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cockpit_theme_scale_${theme.name}",
    )
    val cd = stringResource(R.string.cd_select_cockpit_theme, title)
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.40f)
                else MaterialTheme.colorScheme.surface.copy(alpha = if (autoColors.isDark) 0.72f else 0.92f),
            )
            .border(if (selected) 2.dp else 1.dp, borderColor, shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .semantics { contentDescription = cd }
            .padding(9.dp)
            .testTag("settings_cockpit_theme_${theme.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(previewHeight)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, previewColors.cardBorder, RoundedCornerShape(10.dp)),
        ) {
            CockpitMiniCanvas(
                theme = theme,
                previewDark = previewDark,
                detailed = false,
                modifier = Modifier.fillMaxSize(),
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(17.dp)
                        .background(MaterialTheme.colorScheme.surface, CircleShape),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(previewColors.gaugeGlow)
                    .border(1.dp, autoColors.overlayBorder, CircleShape),
            )
        }
    }
}

@Composable
internal fun CockpitMiniCanvas(
    theme: DashboardTheme,
    previewDark: Boolean,
    detailed: Boolean,
    modifier: Modifier = Modifier,
) {
    val previewColors = remember(theme, previewDark) {
        resolveAutomotiveColors(theme, previewDark)
    }
    val previewCanvas = remember(theme, previewDark) {
        resolveThemeCanvasColor(theme, previewDark)
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cardBg = previewColors.cardSurfaceTop
        val cardBorder = previewColors.cardBorder
        val accent = previewColors.gaugeGlow
        val accentSoft = previewColors.gaugeArcStart
        val railBg = previewColors.railBackground
        val muted = previewColors.gaugeTick
        val r = when (theme) {
            DashboardTheme.CLASSIC -> if (detailed) 12f else 8f
            DashboardTheme.PERFORMANCE -> if (detailed) 5f else 3.5f
            DashboardTheme.EMERALD_EV -> if (detailed) 15f else 10f
            DashboardTheme.AMBER_RETRO -> if (detailed) 7f else 5f
            DashboardTheme.POLESTAR -> if (detailed) 3f else 2f
        }
        val cr = CornerRadius(r, r)

        drawRect(color = previewCanvas)

        fun drawCard(x: Float, y: Float, cw: Float, ch: Float) {
            drawRoundRect(color = cardBg, topLeft = Offset(x, y), size = Size(cw, ch), cornerRadius = cr)
            drawRoundRect(
                color = cardBorder,
                topLeft = Offset(x, y),
                size = Size(cw, ch),
                cornerRadius = cr,
                style = Stroke(width = if (detailed) 1.5f else 1f),
            )
        }

        fun drawDial(cx: Float, cy: Float, radius: Float) {
            drawArc(
                color = previewColors.gaugeTrack,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(cx - radius, cy - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = if (detailed) 5f else 3f, cap = StrokeCap.Round),
            )
            drawArc(
                color = accent,
                startAngle = 140f,
                sweepAngle = 175f,
                useCenter = false,
                topLeft = Offset(cx - radius, cy - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = if (detailed) 5f else 3f, cap = StrokeCap.Round),
            )
            if (detailed) {
                drawLine(
                    color = accentSoft,
                    start = Offset(cx - radius * 0.35f, cy + radius * 0.38f),
                    end = Offset(cx + radius * 0.35f, cy + radius * 0.38f),
                    strokeWidth = 2.5f,
                    cap = StrokeCap.Round,
                )
            }
        }

        fun drawMediaDetail(x: Float, y: Float, cw: Float, ch: Float) {
            val artR = minOf(cw * 0.16f, ch * 0.25f)
            val artCx = x + cw * 0.24f
            val artCy = y + ch * 0.44f
            drawCircle(color = accent.copy(alpha = 0.22f), radius = artR * 1.25f, center = Offset(artCx, artCy))
            drawCircle(
                color = accent,
                radius = artR,
                center = Offset(artCx, artCy),
                style = Stroke(width = if (detailed) 3f else 2f),
            )
            val barX = x + cw * 0.48f
            val barW = cw * 0.38f
            drawRoundRect(
                color = muted,
                topLeft = Offset(barX, y + ch * 0.34f),
                size = Size(barW, ch * 0.08f),
                cornerRadius = CornerRadius(4f, 4f),
            )
            drawRoundRect(
                color = accentSoft.copy(alpha = 0.85f),
                topLeft = Offset(barX, y + ch * 0.49f),
                size = Size(barW * 0.65f, ch * 0.06f),
                cornerRadius = CornerRadius(4f, 4f),
            )
            // Seek bar
            drawLine(
                color = previewColors.seekTrack,
                start = Offset(x + cw * 0.12f, y + ch * 0.80f),
                end = Offset(x + cw * 0.88f, y + ch * 0.80f),
                strokeWidth = if (detailed) 3f else 2f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = accent,
                start = Offset(x + cw * 0.12f, y + ch * 0.80f),
                end = Offset(x + cw * 0.54f, y + ch * 0.80f),
                strokeWidth = if (detailed) 3f else 2f,
                cap = StrokeCap.Round,
            )
        }

        fun drawQuickDots(x: Float, y: Float, cw: Float, ch: Float, count: Int = 3) {
            val dotR = minOf(ch * 0.24f, cw * 0.08f)
            val spacing = cw / (count + 1)
            for (i in 1..count) {
                drawCircle(
                    color = if (i == 1) accent else muted.copy(alpha = 0.7f),
                    radius = dotR,
                    center = Offset(x + spacing * i, y + ch * 0.5f),
                )
            }
        }

        fun drawRailIcons(isRight: Boolean) {
            val rx = if (isRight) w * 0.88f else 0f
            val rw = w * 0.12f
            drawRect(color = railBg, topLeft = Offset(rx, 0f), size = Size(rw, h))
            for (i in 0..3) {
                val cy = h * (0.22f + i * 0.19f)
                drawRoundRect(
                    color = if (i == 1) accent else muted.copy(alpha = 0.55f),
                    topLeft = Offset(rx + rw * 0.26f, cy - h * 0.045f),
                    size = Size(rw * 0.48f, h * 0.09f),
                    cornerRadius = CornerRadius(4f, 4f),
                )
            }
        }

        val topBarY = if (detailed) h * 0.09f else 0f
        if (detailed) {
            val barStart = if (theme == DashboardTheme.EMERALD_EV || theme == DashboardTheme.AMBER_RETRO) w * 0.05f else w * 0.16f
            val barEnd = if (theme == DashboardTheme.EMERALD_EV) w * 0.83f else w * 0.95f
            drawRoundRect(
                color = muted.copy(alpha = 0.65f),
                topLeft = Offset(barStart, h * 0.04f),
                size = Size(w * 0.10f, h * 0.04f),
                cornerRadius = CornerRadius(3f, 3f),
            )
            drawCircle(
                color = accent,
                radius = h * 0.025f,
                center = Offset(barEnd - h * 0.03f, h * 0.06f),
            )
        }

        val areaTop = topBarY + h * 0.09f
        val areaH = h - areaTop - h * 0.10f

        when (theme) {
            DashboardTheme.CLASSIC -> {
                drawRailIcons(isRight = false)
                val mx = w * 0.16f
                val mw = w * 0.45f
                drawCard(mx, areaTop, mw, areaH)
                drawMediaDetail(mx, areaTop, mw, areaH)
                val sx = w * 0.65f
                val sw = w * 0.30f
                val sh = areaH * 0.57f
                drawCard(sx, areaTop, sw, sh)
                drawDial(sx + sw * 0.5f, areaTop + sh * 0.52f, minOf(sw, sh) * 0.34f)
                val qy = areaTop + sh + areaH * 0.07f
                val qh = areaH * 0.36f
                drawCard(sx, qy, sw, qh)
                drawQuickDots(sx, qy, sw, qh, count = 3)
            }

            DashboardTheme.PERFORMANCE -> {
                drawRailIcons(isRight = false)
                val sx = w * 0.16f
                val sw = w * 0.36f
                drawCard(sx, areaTop, sw, areaH)
                drawDial(sx + sw * 0.5f, areaTop + areaH * 0.52f, minOf(sw, areaH) * 0.35f)
                val mx = w * 0.56f
                val mw = w * 0.39f
                val mh = areaH * 0.60f
                drawCard(mx, areaTop, mw, mh)
                drawMediaDetail(mx, areaTop, mw, mh)
                val qy = areaTop + mh + areaH * 0.07f
                val qh = areaH * 0.33f
                drawCard(mx, qy, mw, qh)
                drawQuickDots(mx, qy, mw, qh, count = 3)
            }

            DashboardTheme.EMERALD_EV -> {
                drawRailIcons(isRight = true)
                val lx = w * 0.05f
                val lw = w * 0.44f
                val qh = areaH * 0.33f
                drawCard(lx, areaTop, lw, qh)
                drawQuickDots(lx, areaTop, lw, qh, count = 3)
                val my = areaTop + qh + areaH * 0.07f
                val mh = areaH * 0.60f
                drawCard(lx, my, lw, mh)
                drawMediaDetail(lx, my, lw, mh)
                val sx = w * 0.53f
                val sw = w * 0.31f
                drawCard(sx, areaTop, sw, areaH)
                drawDial(sx + sw * 0.5f, areaTop + areaH * 0.52f, minOf(sw, areaH) * 0.35f)
            }

            DashboardTheme.AMBER_RETRO -> {
                val dockH = h * 0.17f
                drawRect(color = railBg, topLeft = Offset(0f, h - dockH), size = Size(w, dockH))
                for (i in 0..4) {
                    val cx = w * (0.24f + i * 0.13f)
                    drawRoundRect(
                        color = if (i == 2) accent else muted.copy(alpha = 0.55f),
                        topLeft = Offset(cx - w * 0.03f, h - dockH * 0.68f),
                        size = Size(w * 0.06f, dockH * 0.36f),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                }
                val ch = areaH - dockH * 0.72f
                val mx = w * 0.05f
                val mw = w * 0.51f
                drawCard(mx, areaTop, mw, ch)
                drawMediaDetail(mx, areaTop, mw, ch)
                val sx = w * 0.60f
                val sw = w * 0.35f
                val sh = ch * 0.56f
                drawCard(sx, areaTop, sw, sh)
                drawDial(sx + sw * 0.5f, areaTop + sh * 0.52f, minOf(sw, sh) * 0.34f)
                val qy = areaTop + sh + ch * 0.08f
                val qh = ch * 0.36f
                drawCard(sx, qy, sw, qh)
                drawQuickDots(sx, qy, sw, qh, count = 3)
            }

            DashboardTheme.POLESTAR -> {
                drawRailIcons(isRight = false)
                val topH = areaH * 0.64f
                val mx = w * 0.16f
                val mw = w * 0.49f
                drawCard(mx, areaTop, mw, topH)
                drawMediaDetail(mx, areaTop, mw, topH)
                val sx = w * 0.69f
                val sw = w * 0.26f
                drawCard(sx, areaTop, sw, topH)
                drawDial(sx + sw * 0.5f, areaTop + topH * 0.52f, minOf(sw, topH) * 0.34f)
                val qy = areaTop + topH + areaH * 0.08f
                val qh = areaH * 0.28f
                drawCard(mx, qy, w * 0.79f, qh)
                drawQuickDots(mx, qy, w * 0.79f, qh, count = 5)
            }
        }
    }
}

@Composable
internal fun ThemeSwatchCard(
    mode: ThemeMode,
    dashboardTheme: DashboardTheme,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val darkPalette = remember(dashboardTheme) { resolveAutomotiveColors(dashboardTheme, darkTheme = true) }
    val lightPalette = remember(dashboardTheme) { resolveAutomotiveColors(dashboardTheme, darkTheme = false) }
    val darkBg = remember(dashboardTheme) { resolveThemeCanvasColor(dashboardTheme, darkTheme = true) }
    val lightBg = remember(dashboardTheme) { resolveThemeCanvasColor(dashboardTheme, darkTheme = false) }
    val shape = RoundedCornerShape(14.dp)
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else autoColors.cardBorder,
        animationSpec = tween(160),
        label = "theme_border",
    )
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
                else MaterialTheme.colorScheme.surface,
            )
            .border(if (selected) 2.dp else 1.dp, borderColor, shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(8.dp)
            .testTag("settings_theme_${mode.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(9.dp))
                .border(1.dp, autoColors.cardBorder, RoundedCornerShape(9.dp)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                when (mode) {
                    ThemeMode.DARK -> {
                        drawRect(color = darkBg)
                        drawRoundRect(
                            color = darkPalette.cardSurfaceTop,
                            topLeft = Offset(w * 0.10f, h * 0.18f),
                            size = Size(w * 0.38f, h * 0.64f),
                            cornerRadius = CornerRadius(6f, 6f),
                        )
                        drawRoundRect(
                            color = darkPalette.cardSurfaceTop,
                            topLeft = Offset(w * 0.54f, h * 0.18f),
                            size = Size(w * 0.36f, h * 0.64f),
                            cornerRadius = CornerRadius(6f, 6f),
                        )
                        drawCircle(
                            color = darkPalette.gaugeGlow,
                            radius = h * 0.18f,
                            center = Offset(w * 0.29f, h * 0.50f),
                            style = Stroke(width = 3f),
                        )
                        drawRoundRect(
                            color = darkPalette.gaugeGlow,
                            topLeft = Offset(w * 0.61f, h * 0.45f),
                            size = Size(w * 0.22f, h * 0.11f),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                    }

                    ThemeMode.LIGHT -> {
                        drawRect(color = lightBg)
                        drawRoundRect(
                            color = lightPalette.cardSurfaceTop,
                            topLeft = Offset(w * 0.10f, h * 0.18f),
                            size = Size(w * 0.38f, h * 0.64f),
                            cornerRadius = CornerRadius(6f, 6f),
                        )
                        drawRoundRect(
                            color = lightPalette.cardSurfaceTop,
                            topLeft = Offset(w * 0.54f, h * 0.18f),
                            size = Size(w * 0.36f, h * 0.64f),
                            cornerRadius = CornerRadius(6f, 6f),
                        )
                        drawCircle(
                            color = lightPalette.gaugeGlow,
                            radius = h * 0.18f,
                            center = Offset(w * 0.29f, h * 0.50f),
                            style = Stroke(width = 3f),
                        )
                        drawRoundRect(
                            color = lightPalette.gaugeGlow,
                            topLeft = Offset(w * 0.61f, h * 0.45f),
                            size = Size(w * 0.22f, h * 0.11f),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                    }

                    ThemeMode.SYSTEM -> {
                        drawRect(color = lightBg, size = Size(w * 0.5f, h))
                        drawRect(color = darkBg, topLeft = Offset(w * 0.5f, 0f), size = Size(w * 0.5f, h))
                        drawRoundRect(
                            color = lightPalette.cardSurfaceTop,
                            topLeft = Offset(w * 0.10f, h * 0.22f),
                            size = Size(w * 0.32f, h * 0.56f),
                            cornerRadius = CornerRadius(5f, 5f),
                        )
                        drawCircle(
                            color = lightPalette.gaugeGlow,
                            radius = h * 0.15f,
                            center = Offset(w * 0.26f, h * 0.50f),
                            style = Stroke(width = 2.6f),
                        )
                        drawRoundRect(
                            color = darkPalette.cardSurfaceTop,
                            topLeft = Offset(w * 0.58f, h * 0.22f),
                            size = Size(w * 0.32f, h * 0.56f),
                            cornerRadius = CornerRadius(5f, 5f),
                        )
                        drawCircle(
                            color = darkPalette.gaugeGlow,
                            radius = h * 0.15f,
                            center = Offset(w * 0.74f, h * 0.50f),
                            style = Stroke(width = 2.6f),
                        )
                    }
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(16.dp)
                        .background(MaterialTheme.colorScheme.surface, CircleShape),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun ScreenFramePreview(fullscreenEnabled: Boolean, modifier: Modifier = Modifier) {
    val autoColors = DriveDeckTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(
        modifier = modifier
            .width(44.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.5.dp, if (fullscreenEnabled) primary else autoColors.railDivider, RoundedCornerShape(6.dp)),
    ) {
        val w = size.width
        val h = size.height
        if (!fullscreenEnabled) {
            // Visible top status bar + bottom nav bar
            drawRect(color = muted.copy(alpha = 0.28f), size = Size(w, h * 0.20f))
            drawRect(color = muted.copy(alpha = 0.28f), topLeft = Offset(0f, h * 0.80f), size = Size(w, h * 0.20f))
            drawRoundRect(
                color = muted.copy(alpha = 0.45f),
                topLeft = Offset(w * 0.14f, h * 0.30f),
                size = Size(w * 0.72f, h * 0.40f),
                cornerRadius = CornerRadius(4f, 4f),
            )
        } else {
            drawRoundRect(
                color = primary.copy(alpha = 0.25f),
                topLeft = Offset(w * 0.08f, h * 0.12f),
                size = Size(w * 0.84f, h * 0.76f),
                cornerRadius = CornerRadius(5f, 5f),
            )
        }
    }
}
