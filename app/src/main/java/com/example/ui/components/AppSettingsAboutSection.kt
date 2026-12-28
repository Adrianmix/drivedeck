package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.DashboardTheme
import com.example.data.SpeedUnit
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures

private val LauncherIconBackdrop = Color(0xFF0D1117)

@Composable
internal fun AboutSettingsSection(
    dashboardTheme: DashboardTheme,
    speedUnit: SpeedUnit,
    hasNotificationAccess: Boolean,
    onOpenGitHubRepo: () -> Unit,
    onCopyGitHubRepo: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val primaryGlow = MaterialTheme.colorScheme.primary
    val repoUrl = stringResource(R.string.github_repo_url)
    val heroShape = RoundedCornerShape(autoColors.cardSmallCornerRadius.coerceIn(14.dp, 22.dp))

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Brief App Overview & Status Hero Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(heroShape)
                .background(
                    MaterialTheme.colorScheme.surfaceVariant.copy(
                        alpha = if (autoColors.isDark) 0.36f else 0.48f,
                    ),
                )
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryGlow.copy(alpha = if (autoColors.isDark) 0.16f else 0.09f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.10f, size.height * 0.18f),
                            radius = size.maxDimension * 0.55f,
                        ),
                        center = Offset(size.width * 0.10f, size.height * 0.18f),
                        radius = size.maxDimension * 0.55f,
                    )
                }
                .border(1.dp, autoColors.cardBorder, heroShape)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Match the actual adaptive launcher icon background (#0D1117) and artwork
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(LauncherIconBackdrop)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.32f),
                            RoundedCornerShape(14.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.drivedeck_launcher_art_1797414829461),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_settings_about_label),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.app_settings_about_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Text(
                    text = stringResource(
                        R.string.app_settings_about_version_full,
                        BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE,
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f))
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                            RoundedCornerShape(9.dp),
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }

            Text(
                text = stringResource(R.string.app_settings_about_overview),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DiagnosticPill(
                    label = stringResource(R.string.app_settings_diag_theme),
                    value = dashboardThemeLabel(dashboardTheme),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                DiagnosticPill(
                    label = stringResource(R.string.app_settings_diag_units),
                    value = stringResource(
                        if (speedUnit == SpeedUnit.KMH) R.string.unit_kmh else R.string.unit_mph,
                    ),
                    accent = autoColors.gaugeGlow,
                    modifier = Modifier.weight(1f),
                )
                DiagnosticPill(
                    label = stringResource(R.string.app_settings_diag_sync),
                    value = stringResource(
                        if (hasNotificationAccess) R.string.app_settings_diag_active
                        else R.string.app_settings_diag_off,
                    ),
                    accent = if (hasNotificationAccess) autoColors.statusSuccess else autoColors.statusWarning,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Open Source / GitHub Repository Card
        SettingsGroupCard(
            title = stringResource(R.string.app_settings_open_source_section),
            description = stringResource(R.string.app_settings_open_source_body),
        ) {
            SettingsRowItem(
                icon = Icons.Rounded.Code,
                title = stringResource(R.string.app_settings_open_source_title),
                subtitle = repoUrl,
                onClick = onOpenGitHubRepo,
                testTag = "settings_github_repo_button",
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = onCopyGitHubRepo,
                        modifier = Modifier.testTag("settings_copy_github_url_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, autoColors.cardBorder, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_github_url),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    ActionPillLabel(label = stringResource(R.string.app_settings_action_open))
                }
            }
        }

        // Map & Data Attribution Card
        SettingsGroupCard(title = stringResource(R.string.app_settings_attribution_section)) {
            SettingsRowItem(
                icon = Icons.Rounded.Map,
                title = stringResource(R.string.app_settings_attribution_osm_title),
                subtitle = stringResource(R.string.app_settings_attribution_osm_body),
                testTag = "settings_osm_attribution_row",
            ) {
                Text(
                    text = stringResource(R.string.app_settings_attribution_badge),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f))
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                            RoundedCornerShape(8.dp),
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}
