package com.example.ui.components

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DriveDeckTheme

internal enum class AboutQrLink(val labelRes: Int, val urlRes: Int) {
    GITHUB(R.string.about_qr_tab_github, R.string.github_repo_url),
    RELEASES(R.string.about_qr_tab_releases, R.string.github_releases_url),
    WEBSITE(R.string.about_qr_tab_website, R.string.project_website_url),
}

internal data class AboutReleaseHighlight(
    val version: String,
    val date: String,
    val bullets: List<String>,
)

internal data class AboutCreditItem(
    val icon: ImageVector,
    val name: String,
    val licenseBadge: String,
    val summary: String,
)

internal val RECENT_RELEASE_HIGHLIGHTS: List<AboutReleaseHighlight> = listOf(
    AboutReleaseHighlight(
        version = "3.45",
        date = "2026-12-31",
        bullets = listOf(
            "Rebuilt all 6 Dashboard Clock faces natively so Flip Retro and digital clocks fit cleanly with no clipping",
            "Moved Dashboard Clock toggle and 2×3 face picker into Settings → Themes (removed main-screen chip)",
            "All Dashboard Clock faces now match the active DriveDeck theme palette uniformly",
            "Added Show Shamsi Calendar Only toggle in Settings → System to hide the Gregorian date when Shamsi is enabled",
        ),
    ),
    AboutReleaseHighlight(
        version = "3.44",
        date = "2026-12-31",
        bullets = listOf(
            "Tap the speedometer card to switch the whole panel to Clock, Date & Weather mode",
            "Reuses all 6 Night Clock face styles with its own independent style selector chip",
            "Shows live speed, Gregorian/Shamsi date, weather, and location — tap again to return to the gauge",
        ),
    ),
    AboutReleaseHighlight(
        version = "3.43",
        date = "2026-12-30",
        bullets = listOf(
            "Automatic startup update check with a toggle in Settings → About",
            "Floating new-version banner on the dashboard when a newer release is published",
            "In-app signed APK downloader with live progress bar, cancel/retry, and one-tap install",
        ),
    ),
    AboutReleaseHighlight(
        version = "3.42",
        date = "2026-12-30",
        bullets = listOf(
            "Redesigned About page with 2-column hero, live device readout, and Quick Links grid",
            "Built-in GitHub Releases update checker with direct download links",
            "Phone-scannable QR codes for GitHub, Releases, and Website",
            "Expandable What's New notes, open-source credits, and one-tap debug info copy",
        ),
    ),
    AboutReleaseHighlight(
        version = "3.41",
        date = "2026-12-30",
        bullets = listOf(
            "Night Clock side boxes are borderless, turn-by-turn card is display-only, and close button fades with the hint",
            "First launch opens directly into the built-in player with a compact bottom permission banner",
            "Automatic local music scanning and preloading on start when permission is granted",
        ),
    ),
    AboutReleaseHighlight(
        version = "3.40",
        date = "2026-12-30",
        bullets = listOf(
            "3-zone Night Clock with expandable left media box and right turn-by-turn box",
            "Long-press the clock to swipe between all 6 live clock faces",
            "Full per-element visibility toggles, Clock Only / All Visible presets, custom brightness, HUD mirror, and automations",
        ),
    ),
)

internal val OPEN_SOURCE_CREDITS: List<AboutCreditItem> = listOf(
    AboutCreditItem(
        icon = Icons.Rounded.Map,
        name = "OpenStreetMap",
        licenseBadge = "ODbL",
        summary = "© OpenStreetMap contributors. Map tiles, place search, and offline street packs use OpenStreetMap data.",
    ),
    AboutCreditItem(
        icon = Icons.Rounded.Route,
        name = "OSRM / Valhalla / BRouter / Photon",
        licenseBadge = "Open Data",
        summary = "Multi-engine keyless routing and geocoding fallbacks powering built-in directions and address search.",
    ),
    AboutCreditItem(
        icon = Icons.Rounded.WbSunny,
        name = "Open-Meteo",
        licenseBadge = "CC BY 4.0",
        summary = "Keyless weather forecast, sunrise/sunset timing, and day/night detection.",
    ),
    AboutCreditItem(
        icon = Icons.Rounded.MusicNote,
        name = "AndroidX Media3 / ExoPlayer",
        licenseBadge = "Apache 2.0",
        summary = "Built-in DriveDeck Music playback engine with prebuffered dual-player crossfade and MediaSession support.",
    ),
    AboutCreditItem(
        icon = Icons.Rounded.Code,
        name = "Jetpack Compose & Material 3",
        licenseBadge = "Apache 2.0",
        summary = "Modern declarative Android UI toolkit, adaptive layouts, and Material Design 3 components.",
    ),
    AboutCreditItem(
        icon = Icons.Rounded.QrCode2,
        name = "ZXing Core",
        licenseBadge = "Apache 2.0",
        summary = "Pure Java barcode/QR matrix generation used for phone-scannable links.",
    ),
    AboutCreditItem(
        icon = Icons.Rounded.FontDownload,
        name = "Bundled Display & Persian Fonts",
        licenseBadge = "SIL OFL",
        summary = "Locally bundled typography with tabular numerals and crisp RTL Persian/Arabic rendering.",
    ),
)

@Composable
internal fun AboutQrCodeDialog(
    initialLink: AboutQrLink = AboutQrLink.GITHUB,
    onCopyUrl: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember(initialLink) { mutableStateOf(initialLink) }
    val url = stringResource(selected.urlRes)
    val qrBitmap = remember(url) { generateQrCodeBitmap(url, sizePx = 520) }
    val autoColors = DriveDeckTheme.colors
    val shape = RoundedCornerShape(24.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 300.dp, max = 440.dp)
                .padding(16.dp)
                .border(1.dp, autoColors.overlayBorder, shape)
                .testTag("about_qr_dialog"),
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.about_qr_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.about_qr_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                // Selector chips for GitHub / Releases / Website
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AboutQrLink.entries.forEach { tab ->
                        val isSelected = tab == selected
                        val chipShape = RoundedCornerShape(12.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(chipShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else autoColors.cardBorder,
                                    chipShape,
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true),
                                    onClick = { selected = tab },
                                )
                                .testTag("about_qr_tab_${tab.name.lowercase()}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(tab.labelRes),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // High-contrast white quiet-zone card so any phone camera reads the QR reliably in dark mode
                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = url,
                            modifier = Modifier.size(190.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(72.dp),
                        )
                    }
                }

                Text(
                    text = url,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { onCopyUrl(url) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("about_qr_copy_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(16.dp),
                        )
                        Text(text = stringResource(R.string.about_qr_copy_link), maxLines = 1)
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("about_qr_close_button"),
                    ) {
                        Text(text = stringResource(R.string.about_qr_close), maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExpandableCreditRow(
    credit: AboutCreditItem,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val autoColors = DriveDeckTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onToggle,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .heightIn(min = 48.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = credit.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = credit.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = credit.licenseBadge,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        RoundedCornerShape(8.dp),
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(150)) + expandVertically(tween(180)),
            exit = fadeOut(tween(120)) + shrinkVertically(tween(160)),
        ) {
            Text(
                text = credit.summary,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 46.dp, top = 6.dp, end = 8.dp, bottom = 2.dp),
            )
        }
    }
}
