package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.example.system.AboutDeviceInfo
import com.example.system.AppUpdateChecker
import com.example.system.AppUpdateDownloadState
import com.example.system.AppUpdateManager
import com.example.system.AppUpdateStatus
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures
import kotlin.math.roundToInt

private val LauncherIconBackdrop = Color(0xFF0D1117)

@Composable
internal fun AboutSettingsSection(
    dashboardTheme: DashboardTheme,
    speedUnit: SpeedUnit,
    hasNotificationAccess: Boolean,
    onOpenGitHubRepo: () -> Unit,
    onCopyGitHubRepo: () -> Unit,
) {
    val context = LocalContext.current
    val autoColors = DriveDeckTheme.colors
    val primaryGlow = MaterialTheme.colorScheme.primary
    val heroShape = RoundedCornerShape(autoColors.cardSmallCornerRadius.coerceIn(14.dp, 22.dp))

    val deviceInfo = remember(context) { AboutDeviceInfo.read(context) }
    val themeName = dashboardThemeLabel(dashboardTheme)
    val unitLabel = stringResource(if (speedUnit == SpeedUnit.KMH) R.string.unit_kmh else R.string.unit_mph)
    val releasesUrl = stringResource(R.string.github_releases_url)
    val issuesUrl = stringResource(R.string.github_issues_url)
    val websiteUrl = stringResource(R.string.project_website_url)
    val debugCopiedMsg = stringResource(R.string.about_debug_copied)
    val linkCopiedMsg = stringResource(R.string.about_link_copied)

    val updateState by AppUpdateManager.state.collectAsStateWithLifecycle()
    val updateStatus = updateState.status
    val downloadState = updateState.downloadState
    var showQrDialog by remember { mutableStateOf(false) }
    var qrInitialTab by remember { mutableStateOf(AboutQrLink.GITHUB) }
    var showOlderReleases by remember { mutableStateOf(false) }
    var expandedCreditName by remember { mutableStateOf<String?>(null) }

    val openUrl: (String) -> Unit = { url ->
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            copyText(context, "Link", url, linkCopiedMsg)
        }
    }

    val runUpdateCheck: () -> Unit = {
        AppUpdateManager.checkNow(context, BuildConfig.VERSION_NAME)
    }

    if (showQrDialog) {
        AboutQrCodeDialog(
            initialLink = qrInitialTab,
            onCopyUrl = { url -> copyText(context, "DriveDeck Link", url, linkCopiedMsg) },
            onDismiss = { showQrDialog = false },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Two-column landscape Hero Card: Brand + Update Checker on left, Device & Status on right
        BoxWithConstraints(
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
        ) {
            val wide = maxWidth >= 620.dp

            val brandPane: @Composable (Modifier) -> Unit = { mod ->
                Column(
                    modifier = mod,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(LauncherIconBackdrop)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                    RoundedCornerShape(15.dp),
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
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 20.sp,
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
                            Spacer(modifier = Modifier.height(6.dp))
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
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f))
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                        RoundedCornerShape(8.dp),
                                    )
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.app_settings_about_overview),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    )

                    // Inline Check / Download / Install button + live status
                    val isChecking = updateStatus is AppUpdateStatus.Checking
                    val isAvailable = updateStatus is AppUpdateStatus.UpdateAvailable
                    val isDownloading = downloadState is AppUpdateDownloadState.Downloading
                    val isReady = downloadState is AppUpdateDownloadState.ReadyToInstall
                    val isDlError = downloadState is AppUpdateDownloadState.Error
                    val primaryHighlight = isAvailable && !isDownloading

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val pillShape = RoundedCornerShape(12.dp)
                        val buttonColor = when {
                            isReady -> autoColors.statusSuccess
                            isDownloading -> MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                            primaryHighlight -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                        }
                        val borderColor = when {
                            isReady -> autoColors.statusSuccess
                            primaryHighlight -> MaterialTheme.colorScheme.primary
                            else -> autoColors.cardBorder
                        }
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(pillShape)
                                .background(buttonColor)
                                .border(1.dp, borderColor, pillShape)
                                .clickable(
                                    enabled = !isChecking,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true),
                                    onClick = {
                                        when {
                                            isDownloading -> AppUpdateManager.cancelDownload()
                                            isAvailable -> AppUpdateManager.startDownloadOrInstall(context)
                                            else -> runUpdateCheck()
                                        }
                                    },
                                )
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("about_check_updates_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            when {
                                isChecking || isDownloading -> CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                isReady -> Icon(
                                    imageVector = Icons.Rounded.InstallMobile,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                                isAvailable -> Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                                else -> Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = when {
                                    isChecking -> stringResource(R.string.about_checking_updates)
                                    isDownloading -> stringResource(R.string.update_action_cancel)
                                    isReady -> stringResource(R.string.update_action_install)
                                    isDlError -> stringResource(R.string.update_action_retry)
                                    isAvailable -> stringResource(R.string.about_download_update)
                                    else -> stringResource(R.string.about_check_updates)
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (primaryHighlight || isReady) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                            )
                        }

                        // Status text readout beside button
                        when (val st = updateStatus) {
                            is AppUpdateStatus.UpToDate -> Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = autoColors.statusSuccess,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(R.string.about_up_to_date, st.latestVersion),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = autoColors.statusSuccess,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            is AppUpdateStatus.UpdateAvailable -> Text(
                                text = when (downloadState) {
                                    is AppUpdateDownloadState.Downloading -> {
                                        val pct = downloadState.progress?.let { " ${(it * 100f).roundToInt()}%" } ?: ""
                                        stringResource(R.string.update_banner_downloading, downloadState.version) + pct
                                    }
                                    is AppUpdateDownloadState.ReadyToInstall ->
                                        stringResource(R.string.update_banner_ready, downloadState.version)
                                    is AppUpdateDownloadState.Error -> downloadState.message
                                    is AppUpdateDownloadState.Idle -> {
                                        val size = AppUpdateChecker.formatBytes(st.apkSizeBytes)
                                        if (size.isNotBlank()) {
                                            stringResource(R.string.about_update_available, st.latestVersion) + " ($size)"
                                        } else {
                                            stringResource(R.string.about_update_available, st.latestVersion)
                                        }
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = TabularFigures,
                                ),
                                color = when (downloadState) {
                                    is AppUpdateDownloadState.ReadyToInstall -> autoColors.statusSuccess
                                    is AppUpdateDownloadState.Error -> autoColors.statusWarning
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            is AppUpdateStatus.Error -> Text(
                                text = st.message,
                                style = MaterialTheme.typography.labelSmall,
                                color = autoColors.statusWarning,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            else -> Unit
                        }
                    }

                    if (downloadState is AppUpdateDownloadState.Downloading) {
                        if (downloadState.progress != null) {
                            LinearProgressIndicator(
                                progress = { downloadState.progress },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50)),
                            )
                        } else {
                            LinearProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50)),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true),
                                onClick = {
                                    AppUpdateManager.setAutoCheckEnabled(
                                        context,
                                        !updateState.autoCheckEnabled,
                                    )
                                },
                            )
                            .padding(horizontal = 2.dp)
                            .testTag("about_auto_check_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.about_auto_check_updates),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Switch(
                            checked = updateState.autoCheckEnabled,
                            onCheckedChange = { enabled ->
                                AppUpdateManager.setAutoCheckEnabled(context, enabled)
                            },
                        )
                    }
                }
            }

            val specsPane: @Composable (Modifier) -> Unit = { mod ->
                Column(
                    modifier = mod
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = if (autoColors.isDark) 0.55f else 0.78f))
                        .border(1.dp, autoColors.cardBorder, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.about_device_info_title).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            fontSize = 10.sp,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    AboutSpecLine(stringResource(R.string.about_label_device), deviceInfo.deviceModel)
                    AboutSpecLine(
                        stringResource(R.string.about_label_android),
                        "${deviceInfo.androidVersion} (API ${deviceInfo.apiLevel})",
                    )
                    AboutSpecLine(stringResource(R.string.about_label_display), deviceInfo.screenResolution)
                    AboutSpecLine(stringResource(R.string.about_label_ram), deviceInfo.totalRamGb)
                }
            }

            if (wide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    brandPane(Modifier.weight(1.35f))
                    specsPane(Modifier.weight(1f))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    brandPane(Modifier.fillMaxWidth())
                    specsPane(Modifier.fillMaxWidth())
                }
            }
        }

        // 2. Quick Links Grid (3 cols wide, 2 cols compact)
        SettingsGroupCard(title = stringResource(R.string.about_quick_links_section)) {
            val tiles = listOf(
                AboutQuickTileData(
                    icon = Icons.Rounded.Code,
                    title = stringResource(R.string.about_link_github),
                    subtitle = stringResource(R.string.about_link_github_sub),
                    tag = "about_tile_github",
                    onClick = onOpenGitHubRepo,
                ),
                AboutQuickTileData(
                    icon = Icons.Rounded.Download,
                    title = stringResource(R.string.about_link_releases),
                    subtitle = stringResource(R.string.about_link_releases_sub),
                    tag = "about_tile_releases",
                    onClick = { openUrl(releasesUrl) },
                ),
                AboutQuickTileData(
                    icon = Icons.Rounded.BugReport,
                    title = stringResource(R.string.about_link_report_bug),
                    subtitle = stringResource(R.string.about_link_report_bug_sub),
                    tag = "about_tile_report_bug",
                    onClick = { openUrl(issuesUrl) },
                ),
                AboutQuickTileData(
                    icon = Icons.Rounded.Language,
                    title = stringResource(R.string.about_link_website),
                    subtitle = stringResource(R.string.about_link_website_sub),
                    tag = "about_tile_website",
                    onClick = { openUrl(websiteUrl) },
                ),
                AboutQuickTileData(
                    icon = Icons.Rounded.QrCode2,
                    title = stringResource(R.string.about_link_qr),
                    subtitle = stringResource(R.string.about_link_qr_sub),
                    tag = "about_tile_qr",
                    onClick = {
                        qrInitialTab = AboutQrLink.GITHUB
                        showQrDialog = true
                    },
                ),
                AboutQuickTileData(
                    icon = Icons.Rounded.ContentCopy,
                    title = stringResource(R.string.about_link_copy_debug),
                    subtitle = stringResource(R.string.about_link_copy_debug_sub),
                    tag = "about_tile_copy_debug",
                    onClick = {
                        val report = AboutDeviceInfo.formatDebugReport(
                            appVersion = BuildConfig.VERSION_NAME,
                            versionCode = BuildConfig.VERSION_CODE,
                            device = deviceInfo,
                            themeName = themeName,
                            speedUnitLabel = unitLabel,
                            notificationSyncActive = hasNotificationAccess,
                        )
                        copyText(context, "DriveDeck Debug Info", report, debugCopiedMsg)
                    },
                ),
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            ) {
                val cols = if (maxWidth >= 560.dp) 3 else 2
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tiles.chunked(cols).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { tile ->
                                AboutQuickTile(
                                    data = tile,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(cols - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // 3. What's New / Recent Release Notes Card
        SettingsGroupCard(title = stringResource(R.string.about_whats_new_section)) {
            val latest = RECENT_RELEASE_HIGHLIGHTS.first()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AboutReleaseBlock(release = latest, isLatest = true)

                AnimatedVisibility(
                    visible = showOlderReleases,
                    enter = fadeIn(tween(160)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(120)) + shrinkVertically(tween(160)),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 6.dp),
                    ) {
                        RECENT_RELEASE_HIGHLIGHTS.drop(1).forEach { release ->
                            SettingsHairlineDivider()
                            AboutReleaseBlock(release = release, isLatest = false)
                        }
                    }
                }

                if (RECENT_RELEASE_HIGHLIGHTS.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true),
                                onClick = { showOlderReleases = !showOlderReleases },
                            )
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = if (showOlderReleases) "Hide earlier releases" else "Show earlier releases",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Icon(
                            imageVector = if (showOlderReleases) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // 4. Credits & Open-Source Libraries (expandable rows)
        SettingsGroupCard(title = stringResource(R.string.about_credits_section)) {
            OPEN_SOURCE_CREDITS.forEachIndexed { index, credit ->
                if (index > 0) SettingsHairlineDivider()
                ExpandableCreditRow(
                    credit = credit,
                    expanded = expandedCreditName == credit.name,
                    onToggle = {
                        expandedCreditName = if (expandedCreditName == credit.name) null else credit.name
                    },
                )
            }
        }

        // 5. Compact Creator & Privacy Footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (autoColors.isDark) 0.24f else 0.36f))
                .border(1.dp, autoColors.cardBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PrivacyTip,
                    contentDescription = null,
                    tint = autoColors.statusSuccess,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.about_footer_privacy),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(R.string.about_footer_creator),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 10.dp),
            )
        }
    }
}

private data class AboutQuickTileData(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val tag: String,
    val onClick: () -> Unit,
)

@Composable
private fun AboutQuickTile(
    data: AboutQuickTileData,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .heightIn(min = 58.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = if (autoColors.isDark) 0.65f else 0.90f))
            .border(1.dp, autoColors.cardBorder, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = data.onClick,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(data.tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.60f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = data.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = data.title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = data.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AboutSpecLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = TabularFigures,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 10.dp),
        )
    }
}

@Composable
private fun AboutReleaseBlock(
    release: AboutReleaseHighlight,
    isLatest: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.NewReleases,
                contentDescription = null,
                tint = if (isLatest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "v${release.version}",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = TabularFigures,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = release.date,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TabularFigures),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        release.bullets.forEach { bullet ->
            Text(
                text = "• $bullet",
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
}

private fun copyText(context: Context, label: String, text: String, toastMessage: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}
