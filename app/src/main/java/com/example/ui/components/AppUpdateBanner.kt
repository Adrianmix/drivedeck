package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.system.AppUpdateChecker
import com.example.system.AppUpdateDownloadState
import com.example.system.AppUpdateUiState
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme
import com.example.ui.theme.TabularFigures
import kotlin.math.roundToInt

/**
 * Compact floating top banner shown on the dashboard when a newer DriveDeck release is found.
 * Supports downloading the signed APK and launching the Android installer straight in-app.
 */
@Composable
internal fun AppUpdateBanner(
    updateState: AppUpdateUiState,
    onActionClick: () -> Unit,
    onCancelClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val update = updateState.availableUpdate ?: return
    val dl = updateState.downloadState
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(16.dp)

    val isDownloading = dl is AppUpdateDownloadState.Downloading
    val isReady = dl is AppUpdateDownloadState.ReadyToInstall
    val isError = dl is AppUpdateDownloadState.Error
    val sizeText = AppUpdateChecker.formatBytes(update.apkSizeBytes)

    val titleText = when (dl) {
        is AppUpdateDownloadState.Downloading -> {
            val pct = dl.progress?.let { "${(it * 100f).roundToInt()}%" }
            if (pct != null) stringResource(R.string.update_banner_downloading_pct, dl.version, pct)
            else stringResource(R.string.update_banner_downloading, dl.version)
        }
        is AppUpdateDownloadState.ReadyToInstall ->
            stringResource(R.string.update_banner_ready, dl.version)
        is AppUpdateDownloadState.Error ->
            stringResource(R.string.update_banner_failed, dl.version)
        is AppUpdateDownloadState.Idle ->
            stringResource(R.string.update_banner_title, update.latestVersion)
    }

    val subtitleText = when (dl) {
        is AppUpdateDownloadState.Downloading -> {
            val done = AppUpdateChecker.formatBytes(dl.downloadedBytes).ifBlank { "0 KB" }
            val total = AppUpdateChecker.formatBytes(dl.totalBytes)
            if (total.isNotBlank()) "$done / $total" else done
        }
        is AppUpdateDownloadState.ReadyToInstall ->
            stringResource(R.string.update_banner_ready_sub)
        is AppUpdateDownloadState.Error -> dl.message
        is AppUpdateDownloadState.Idle -> {
            if (!update.apkDownloadUrl.isNullOrBlank() && sizeText.isNotBlank()) {
                stringResource(R.string.update_banner_sub_size, sizeText)
            } else {
                stringResource(R.string.update_banner_sub_default)
            }
        }
    }

    val actionLabel = when {
        isDownloading -> stringResource(R.string.update_action_cancel)
        isReady -> stringResource(R.string.update_action_install)
        isError -> stringResource(R.string.update_action_retry)
        !update.apkDownloadUrl.isNullOrBlank() -> stringResource(R.string.about_download_update)
        else -> stringResource(R.string.update_action_open)
    }

    val accentColor = when {
        isReady -> autoColors.statusSuccess
        isError -> autoColors.statusWarning
        else -> MaterialTheme.colorScheme.primary
    }

    Column(
        modifier = modifier
            .widthIn(max = 620.dp)
            .fillMaxWidth()
            .shadow(elevation = 10.dp, shape = shape, clip = false)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
            .border(1.dp, accentColor.copy(alpha = 0.45f), shape)
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = if (isDownloading) 8.dp else 8.dp)
            .testTag("app_update_banner"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    isDownloading -> CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.2.dp,
                        color = accentColor,
                    )
                    isReady -> Icon(
                        imageVector = Icons.Rounded.InstallMobile,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                    isError -> Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                    !update.apkDownloadUrl.isNullOrBlank() -> Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                    else -> Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = TabularFigures,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isDownloading) MaterialTheme.colorScheme.surfaceVariant else accentColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        onClick = { if (isDownloading) onCancelClick() else onActionClick() },
                    )
                    .padding(horizontal = 14.dp)
                    .testTag("app_update_banner_action"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isDownloading) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    },
                    maxLines = 1,
                )
            }

            IconButton(
                onClick = onDismissClick,
                modifier = Modifier.testTag("app_update_banner_dismiss"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.update_banner_dismiss_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (dl is AppUpdateDownloadState.Downloading) {
            if (dl.progress != null) {
                LinearProgressIndicator(
                    progress = { dl.progress },
                    color = accentColor,
                    trackColor = accentColor.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50)),
                )
            } else {
                LinearProgressIndicator(
                    color = accentColor,
                    trackColor = accentColor.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50)),
                )
            }
        }
    }
}
