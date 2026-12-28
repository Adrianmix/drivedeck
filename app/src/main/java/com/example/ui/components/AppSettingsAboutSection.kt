package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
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

private enum class ChangelogTagType(val labelRes: Int) {
    ADDED(R.string.app_settings_changelog_v1_1_tag_added),
    CHANGED(R.string.app_settings_changelog_v1_1_tag_changed),
    FIXED(R.string.app_settings_changelog_v1_1_tag_fixed),
}

private data class ChangelogBullet(
    val tag: ChangelogTagType,
    val textRes: Int,
)

private data class ChangelogRelease(
    val version: String,
    val buildNumber: Int,
    val dateRes: Int,
    val isLatest: Boolean,
    val bullets: List<ChangelogBullet>,
)

private val DRIVE_DECK_CHANGELOG = listOf(
    ChangelogRelease(
        version = "3.26",
        buildNumber = 38,
        dateRes = R.string.app_settings_changelog_v3_26_date,
        isLatest = true,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_26_item_1),
        ),
    ),
    ChangelogRelease(
        version = "3.25",
        buildNumber = 37,
        dateRes = R.string.app_settings_changelog_v3_25_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_25_item_1),
        ),
    ),
    ChangelogRelease(
        version = "3.24",
        buildNumber = 36,
        dateRes = R.string.app_settings_changelog_v3_24_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_24_item_1),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_24_item_2),
        ),
    ),
    ChangelogRelease(
        version = "3.23",
        buildNumber = 35,
        dateRes = R.string.app_settings_changelog_v3_23_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_23_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_23_item_2),
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_23_item_3),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_23_item_4),
        ),
    ),
    ChangelogRelease(
        version = "3.22",
        buildNumber = 34,
        dateRes = R.string.app_settings_changelog_v3_22_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_22_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_22_item_2),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_22_item_3),
        ),
    ),
    ChangelogRelease(
        version = "3.21",
        buildNumber = 33,
        dateRes = R.string.app_settings_changelog_v3_21_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_21_item_1),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_21_item_2),
        ),
    ),
    ChangelogRelease(
        version = "3.20",
        buildNumber = 32,
        dateRes = R.string.app_settings_changelog_v3_20_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_20_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_20_item_2),
        ),
    ),
    ChangelogRelease(
        version = "3.19",
        buildNumber = 31,
        dateRes = R.string.app_settings_changelog_v3_19_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_19_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_19_item_2),
        ),
    ),
    ChangelogRelease(
        version = "3.18",
        buildNumber = 30,
        dateRes = R.string.app_settings_changelog_v3_18_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_18_item_1),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_18_item_2),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_18_item_3),
        ),
    ),
    ChangelogRelease(
        version = "3.17",
        buildNumber = 29,
        dateRes = R.string.app_settings_changelog_v3_17_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_17_item_1),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_17_item_2),
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_17_item_3),
        ),
    ),
    ChangelogRelease(
        version = "3.16",
        buildNumber = 28,
        dateRes = R.string.app_settings_changelog_v3_16_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_16_item_1),
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_16_item_2),
        ),
    ),
    ChangelogRelease(
        version = "3.15",
        buildNumber = 27,
        dateRes = R.string.app_settings_changelog_v3_15_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_15_item_1),
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_15_item_2),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_15_item_3),
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_15_item_4),
        ),
    ),
    ChangelogRelease(
        version = "3.14",
        buildNumber = 26,
        dateRes = R.string.app_settings_changelog_v3_14_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_14_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_14_item_2),
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_14_item_3),
        ),
    ),
    ChangelogRelease(
        version = "3.13",
        buildNumber = 25,
        dateRes = R.string.app_settings_changelog_v3_13_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_13_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_13_item_2),
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_13_item_3),
        ),
    ),
    ChangelogRelease(
        version = "3.12",
        buildNumber = 24,
        dateRes = R.string.app_settings_changelog_v3_12_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_12_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_12_item_2),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_12_item_3),
        ),
    ),
    ChangelogRelease(
        version = "3.11",
        buildNumber = 23,
        dateRes = R.string.app_settings_changelog_v3_11_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_11_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_11_item_2),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_11_item_3),
        ),
    ),
    ChangelogRelease(
        version = "3.10",
        buildNumber = 22,
        dateRes = R.string.app_settings_changelog_v3_10_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_10_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_10_item_2),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_10_item_3),
        ),
    ),
    ChangelogRelease(
        version = "3.9",
        buildNumber = 21,
        dateRes = R.string.app_settings_changelog_v3_9_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_9_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_9_item_2),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_9_item_3),
        ),
    ),
    ChangelogRelease(
        version = "3.8",
        buildNumber = 20,
        dateRes = R.string.app_settings_changelog_v3_8_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_8_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_8_item_2),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_8_item_3),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_8_item_4),
        ),
    ),
    ChangelogRelease(
        version = "3.7",
        buildNumber = 19,
        dateRes = R.string.app_settings_changelog_v3_7_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_7_item_1),
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_7_item_2),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_7_item_3),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_7_item_4),
        ),
    ),
    ChangelogRelease(
        version = "3.6",
        buildNumber = 18,
        dateRes = R.string.app_settings_changelog_v3_6_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_6_item_1),
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_6_item_2),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_6_item_3),
        ),
    ),
    ChangelogRelease(
        version = "3.5",
        buildNumber = 17,
        dateRes = R.string.app_settings_changelog_v3_5_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_5_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_5_item_2),
        ),
    ),
    ChangelogRelease(
        version = "3.4",
        buildNumber = 16,
        dateRes = R.string.app_settings_changelog_v3_4_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_4_item_1),
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_4_item_2),
        ),
    ),
    ChangelogRelease(
        version = "3.3",
        buildNumber = 15,
        dateRes = R.string.app_settings_changelog_v3_3_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_3_item_1),
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_3_item_2),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_3_item_3),
        ),
    ),
    ChangelogRelease(
        version = "3.2",
        buildNumber = 14,
        dateRes = R.string.app_settings_changelog_v3_2_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_2_item_1),
        ),
    ),
    ChangelogRelease(
        version = "3.1",
        buildNumber = 13,
        dateRes = R.string.app_settings_changelog_v3_1_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_1_item_1),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_1_item_2),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_1_item_3),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_1_item_4),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_1_item_5),
        ),
    ),
    ChangelogRelease(
        version = "3.0",
        buildNumber = 12,
        dateRes = R.string.app_settings_changelog_v3_0_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_0_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_0_item_2),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v3_0_item_3),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_0_item_4),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_0_item_5),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_0_item_6),
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_0_item_7),
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v3_0_item_8),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_0_item_9),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v3_0_item_10),
        ),
    ),
    ChangelogRelease(
        version = "2.6",
        buildNumber = 11,
        dateRes = R.string.app_settings_changelog_v2_6_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v2_6_item_1),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v2_6_item_2),
        ),
    ),
    ChangelogRelease(
        version = "2.5",
        buildNumber = 10,
        dateRes = R.string.app_settings_changelog_v2_5_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v2_5_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v2_5_item_2),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v2_5_item_3),
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v2_5_item_4),
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v2_5_item_5),
        ),
    ),
    ChangelogRelease(
        version = "2.4",
        buildNumber = 9,
        dateRes = R.string.app_settings_changelog_v2_4_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v2_4_item_1),
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v2_4_item_2),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v2_4_item_3),
        ),
    ),
    ChangelogRelease(
        version = "2.3",
        buildNumber = 8,
        dateRes = R.string.app_settings_changelog_v2_3_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v2_3_item_1),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v2_3_item_2),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v2_3_item_3),
        ),
    ),
    ChangelogRelease(
        version = "2.2",
        buildNumber = 7,
        dateRes = R.string.app_settings_changelog_v2_2_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v2_2_item_1),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v2_2_item_2),
        ),
    ),
    ChangelogRelease(
        version = "2.1",
        buildNumber = 6,
        dateRes = R.string.app_settings_changelog_v2_1_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v2_1_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v2_1_item_2),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v2_1_item_3),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v2_1_item_4),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v2_1_item_5),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v2_1_item_6),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v2_1_item_7),
        ),
    ),
    ChangelogRelease(
        version = "2.0",
        buildNumber = 5,
        dateRes = R.string.app_settings_changelog_v2_0_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v2_0_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v2_0_item_2),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v2_0_item_3),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v2_0_item_4),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v2_0_item_5),
        ),
    ),
    ChangelogRelease(
        version = "1.3",
        buildNumber = 4,
        dateRes = R.string.app_settings_changelog_v1_3_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v1_3_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v1_3_item_2),
        ),
    ),
    ChangelogRelease(
        version = "1.2",
        buildNumber = 3,
        dateRes = R.string.app_settings_changelog_v1_2_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v1_2_item_1),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v1_2_item_2),
        ),
    ),
    ChangelogRelease(
        version = "1.1",
        buildNumber = 2,
        dateRes = R.string.app_settings_changelog_v1_1_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v1_1_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v1_1_item_2),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v1_1_item_3),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v1_1_item_4),
            ChangelogBullet(ChangelogTagType.CHANGED, R.string.app_settings_changelog_v1_1_item_5),
            ChangelogBullet(ChangelogTagType.FIXED, R.string.app_settings_changelog_v1_1_item_6),
        ),
    ),
    ChangelogRelease(
        version = "1.0",
        buildNumber = 1,
        dateRes = R.string.app_settings_changelog_v1_0_date,
        isLatest = false,
        bullets = listOf(
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v1_0_item_1),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v1_0_item_2),
            ChangelogBullet(ChangelogTagType.ADDED, R.string.app_settings_changelog_v1_0_item_3),
        ),
    ),
)

@Composable
internal fun AboutSettingsSection(
    dashboardTheme: DashboardTheme,
    speedUnit: SpeedUnit,
    hasNotificationAccess: Boolean,
    onContactSupport: () -> Unit,
    onCopySupportEmail: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val primaryGlow = MaterialTheme.colorScheme.primary
    val supportEmail = stringResource(R.string.support_email)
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
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                    MaterialTheme.colorScheme.primaryContainer,
                                ),
                            ),
                        )
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
                            RoundedCornerShape(14.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsCar,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp),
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

        // Support Contact Card
        SettingsGroupCard(title = stringResource(R.string.app_settings_support_section)) {
            SettingsRowItem(
                icon = Icons.Rounded.Email,
                title = stringResource(R.string.app_settings_support_label),
                subtitle = supportEmail,
                onClick = onContactSupport,
                testTag = "settings_support_email_button",
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = onCopySupportEmail,
                        modifier = Modifier.testTag("settings_copy_support_email_button"),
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
                                contentDescription = stringResource(R.string.cd_copy_support_email),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    ActionPillLabel(label = stringResource(R.string.app_settings_support_action_email))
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

        // In-App Changelog Card
        SettingsGroupCard(title = stringResource(R.string.app_settings_changelog_section)) {
            DRIVE_DECK_CHANGELOG.forEachIndexed { index, release ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = autoColors.cardBorder,
                    )
                }
                ChangelogReleaseBlock(release = release)
            }
        }
    }
}

@Composable
private fun ChangelogReleaseBlock(release: ChangelogRelease) {
    val autoColors = DriveDeckTheme.colors
    val versionBg = if (release.isLatest) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surface
    }
    val versionFg = if (release.isLatest) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("changelog_release_v${release.version}"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(versionBg)
                    .then(
                        if (release.isLatest) {
                            Modifier
                        } else {
                            Modifier.border(1.dp, autoColors.cardBorder, RoundedCornerShape(8.dp))
                        },
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_settings_version, release.version),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = versionFg,
                )
            }

            if (release.isLatest) {
                Text(
                    text = stringResource(R.string.app_settings_changelog_latest),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                    ),
                    color = autoColors.statusSuccess,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(autoColors.statusSuccess.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = stringResource(
                    R.string.app_settings_changelog_release_meta,
                    stringResource(release.dateRes),
                    release.buildNumber,
                ),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = DisplayFontFamily,
                    fontFeatureSettings = TabularFigures,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            release.bullets.forEach { bullet ->
                val tagColor = when (bullet.tag) {
                    ChangelogTagType.ADDED -> autoColors.statusSuccess
                    ChangelogTagType.CHANGED -> MaterialTheme.colorScheme.primary
                    ChangelogTagType.FIXED -> autoColors.statusWarning
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(tagColor.copy(alpha = if (autoColors.isDark) 0.18f else 0.13f))
                            .border(1.dp, tagColor.copy(alpha = 0.30f), RoundedCornerShape(5.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(bullet.tag.labelRes),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = tagColor,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = stringResource(bullet.textRes),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        if (release.isLatest) {
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
