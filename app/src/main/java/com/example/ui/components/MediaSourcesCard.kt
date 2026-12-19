package com.example.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.apps.InstalledApp
import com.example.ui.theme.DriveDeckTheme

@Composable
fun MediaSourcesCard(
    quickApps: List<InstalledApp>,
    activeSourcePackage: String,
    isPlaying: Boolean,
    onLaunchApp: (InstalledApp) -> Unit,
    onAddQuickAppClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoColors = DriveDeckTheme.colors
    val cardShape = RoundedCornerShape(20.dp)

    BoxWithConstraints(
        modifier = modifier
            .clip(cardShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(autoColors.cardSurfaceTop, autoColors.cardSurfaceBottom),
                ),
            )
            .border(1.dp, autoColors.cardBorder, cardShape)
            .testTag("quick_apps_card"),
        contentAlignment = Alignment.Center,
    ) {
        val compact = maxHeight < 150.dp
        val padH = if (compact) 12.dp else 14.dp
        val padV = if (compact) 8.dp else 12.dp
        val itemGap = if (compact) 8.dp else 10.dp
        // Fixed tile & square icon dimensions prevent horizontal cropping/squishing on narrow screens
        val fixedIconSize = if (compact) 46.dp else 52.dp
        val fixedTileWidth = if (compact) 68.dp else 76.dp

        LazyRow(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = padH, vertical = padV)
                .testTag("quick_apps_row"),
            horizontalArrangement = Arrangement.spacedBy(itemGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(items = quickApps, key = { it.id }) { app ->
                QuickAppTile(
                    app = app,
                    tileWidth = fixedTileWidth,
                    iconSize = fixedIconSize,
                    compact = compact,
                    isActive = app.packageName == activeSourcePackage,
                    isPlaying = isPlaying && app.packageName == activeSourcePackage,
                    onClick = { onLaunchApp(app) },
                )
            }

            item(key = "add_quick_app") {
                AddQuickAppTile(
                    tileWidth = fixedTileWidth,
                    iconSize = fixedIconSize,
                    compact = compact,
                    showHint = quickApps.isEmpty(),
                    onClick = onAddQuickAppClick,
                )
            }
        }
    }
}

@Composable
private fun QuickAppTile(
    app: InstalledApp,
    tileWidth: Dp,
    iconSize: Dp,
    compact: Boolean,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    val tileShape = RoundedCornerShape(14.dp)
    val cd = stringResource(R.string.cd_open_quick_app, app.label)
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .width(tileWidth)
            .clip(tileShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .semantics(mergeDescendants = true) { contentDescription = cd }
            .testTag("quick_app_tile_${app.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(modifier = Modifier.size(iconSize)) {
            QuickAppIcon(app = app, size = iconSize)
            if (isPlaying) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(autoColors.statusSuccess)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                )
            }
        }
        Spacer(modifier = Modifier.height(if (compact) 4.dp else 6.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (compact) 10.sp else 11.sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (isActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AddQuickAppTile(
    tileWidth: Dp,
    iconSize: Dp,
    compact: Boolean,
    showHint: Boolean,
    onClick: () -> Unit,
) {
    val tileShape = RoundedCornerShape(14.dp)
    val cd = stringResource(R.string.cd_add_quick_app)
    val interaction = remember { MutableInteractionSource() }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier
                .width(tileWidth)
                .clip(tileShape)
                .clickable(
                    interactionSource = interaction,
                    indication = ripple(bounded = true),
                    onClick = onClick,
                )
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .semantics(mergeDescendants = true) { contentDescription = cd }
                .testTag("quick_apps_add_button"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(iconSize * 0.56f),
                )
            }
            // Reserve label height so the '+' icon stays vertically aligned with app icons
            Spacer(modifier = Modifier.height(if (compact) 4.dp else 6.dp))
            Text(
                text = "",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.sp else 11.sp,
                ),
                maxLines = 1,
            )
        }

        if (showHint) {
            Text(
                text = stringResource(R.string.quick_apps_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickAppIcon(
    app: InstalledApp,
    size: Dp,
) {
    val shape = RoundedCornerShape(12.dp)
    if (app.icon != null) {
        Image(
            bitmap = app.icon,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(size)
                .clip(shape),
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(size * 0.55f),
            )
        }
    }
}
