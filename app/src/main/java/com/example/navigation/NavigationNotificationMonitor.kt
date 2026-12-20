package com.example.navigation

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.service.notification.StatusBarNotification
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NavigationNotificationState(
    val isActive: Boolean = false,
    val key: String = "",
    val packageName: String = "",
    val appName: String = "",
    val title: String = "",
    val text: String = "",
    val subText: String = "",
    val accentColorArgb: Int? = null,
    val icon: ImageBitmap? = null,
    val contentIntent: PendingIntent? = null,
    val postedTimeMs: Long = 0L,
)

data class PhoneNotificationState(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val icon: ImageBitmap? = null,
    val contentIntent: PendingIntent? = null,
    val postedTimeMs: Long = 0L,
)

internal data class NavigationNotificationCandidate(
    val key: String,
    val packageName: String,
    val category: String?,
    val isOngoing: Boolean,
    val hasContent: Boolean,
    val postedTimeMs: Long,
)

/**
 * Tracks active turn-by-turn navigation notifications reported by [com.example.media.HeadUnitNotificationListenerService].
 * Supports standard notification extras (including Google Maps' subtext/title/text layout) as well
 * as a safe RemoteViews text fallback for custom layouts (such as Neshan, Balad, or head-unit navigators).
 */
object NavigationNotificationRepository {

    private val KNOWN_NAV_KEYWORDS = listOf(
        "neshan",
        "balad",
        "waze",
        "osmand",
        "sygic",
        "tomtom",
        "here.app",
        "yandex.navi",
        "yandex.maps",
        "organicmaps",
        "petalmaps",
        "magicearth",
        "google.android.apps.maps",
        "maps.me",
        "mapswithme",
        "navitel",
        "copilot",
        "komoot",
    )

    private val ACTION_NOISE_PHRASES = setOf(
        "exit navigation",
        "stop navigation",
        "end navigation",
        "dismiss",
        "توقف مسیریابی",
        "خروج از مسیریابی",
    )

    private val lock = Any()
    private val activeNotifications = LinkedHashMap<String, NavigationNotificationState>()
    private val rawCandidateMeta = LinkedHashMap<String, NavigationNotificationCandidate>()
    private val phoneNotificationsMap = LinkedHashMap<String, PhoneNotificationState>()

    @Volatile
    private var preferredPackage: String = ""

    @Volatile
    private var showPhoneNotifications: Boolean = false

    private val _state = MutableStateFlow(NavigationNotificationState())
    val state: StateFlow<NavigationNotificationState> = _state.asStateFlow()

    private val _phoneNotifications = MutableStateFlow<List<PhoneNotificationState>>(emptyList())
    val phoneNotifications: StateFlow<List<PhoneNotificationState>> = _phoneNotifications.asStateFlow()

    fun setPreferredPackage(packageName: String) {
        val trimmed = packageName.trim()
        synchronized(lock) {
            if (preferredPackage == trimmed) return
            preferredPackage = trimmed
            publishLocked()
        }
    }

    fun setShowPhoneNotifications(enabled: Boolean) {
        synchronized(lock) {
            if (showPhoneNotifications == enabled) return
            showPhoneNotifications = enabled
            publishPhoneNotificationsLocked()
        }
    }

    fun onListenerConnected(context: Context, notifications: Array<StatusBarNotification>?) {
        val appContext = context.applicationContext
        synchronized(lock) {
            activeNotifications.clear()
            rawCandidateMeta.clear()
            phoneNotificationsMap.clear()
            notifications?.forEach { sbn ->
                ingestLocked(appContext, sbn)
            }
            publishLocked()
            publishPhoneNotificationsLocked()
        }
    }

    fun onListenerDisconnected() {
        synchronized(lock) {
            activeNotifications.clear()
            rawCandidateMeta.clear()
            phoneNotificationsMap.clear()
            _state.value = NavigationNotificationState()
            _phoneNotifications.value = emptyList()
        }
    }

    fun onNotificationPosted(context: Context, sbn: StatusBarNotification) {
        val appContext = context.applicationContext
        synchronized(lock) {
            ingestLocked(appContext, sbn)
            publishLocked()
            publishPhoneNotificationsLocked()
        }
    }

    fun onNotificationRemoved(sbn: StatusBarNotification) {
        synchronized(lock) {
            val key = sbn.key ?: return
            val removedState = activeNotifications.remove(key)
            rawCandidateMeta.remove(key)
            val removedPhone = phoneNotificationsMap.remove(key)
            if (removedState != null) {
                publishLocked()
            }
            if (removedPhone != null) {
                publishPhoneNotificationsLocked()
            }
        }
    }

    fun reevaluateFromSystem(context: Context, notifications: Array<StatusBarNotification>?) {
        onListenerConnected(context, notifications)
    }

    internal fun isPhoneNotificationCandidate(
        packageName: String,
        ownPackageName: String,
        category: String?,
        isOngoing: Boolean,
        isGroupSummary: Boolean,
        hasMediaSession: Boolean,
        isNavCandidate: Boolean,
    ): Boolean {
        if (packageName.isBlank() || packageName == ownPackageName) return false
        if (isOngoing || isGroupSummary || hasMediaSession || isNavCandidate) return false
        if (category == Notification.CATEGORY_TRANSPORT || category == Notification.CATEGORY_NAVIGATION) {
            return false
        }
        return true
    }

    internal fun isNavigationCandidate(
        packageName: String,
        category: String?,
        preferredNavPackage: String,
    ): Boolean {
        val pkg = packageName.lowercase()
        if (preferredNavPackage.isNotBlank() && packageName == preferredNavPackage) {
            return true
        }
        if (category == Notification.CATEGORY_NAVIGATION) {
            return true
        }
        return KNOWN_NAV_KEYWORDS.any { pkg.contains(it) }
    }

    internal fun selectBestCandidateKey(
        candidates: Collection<NavigationNotificationCandidate>,
        preferredNavPackage: String,
    ): String? = candidates
        .filter { it.hasContent }
        .maxWithOrNull(
            compareBy<NavigationNotificationCandidate>(
                { preferredNavPackage.isNotBlank() && it.packageName == preferredNavPackage },
                { it.category == Notification.CATEGORY_NAVIGATION },
                { it.isOngoing },
                { it.postedTimeMs },
            ),
        )?.key

    private fun ingestLocked(context: Context, sbn: StatusBarNotification) {
        val notification = sbn.notification ?: return
        val pkg = sbn.packageName ?: return
        val key = sbn.key ?: return

        // Ignore own app notifications and group summary headers without turn content.
        if (pkg == context.packageName) return
        val isSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        val isNav = isNavigationCandidate(pkg, notification.category, preferredPackage)
        val hasMediaSession = notification.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true

        if (!isNav) {
            activeNotifications.remove(key)
            rawCandidateMeta.remove(key)
            if (isPhoneNotificationCandidate(
                    packageName = pkg,
                    ownPackageName = context.packageName,
                    category = notification.category,
                    isOngoing = sbn.isOngoing,
                    isGroupSummary = isSummary,
                    hasMediaSession = hasMediaSession,
                    isNavCandidate = false,
                )
            ) {
                val extracted = extractTextFields(context, pkg, notification)
                val title = extracted.title
                val text = extracted.text.ifBlank { extracted.subText }
                if (title.isNotBlank() || text.isNotBlank()) {
                    phoneNotificationsMap[key] = PhoneNotificationState(
                        key = key,
                        packageName = pkg,
                        appName = resolveAppName(context, pkg),
                        title = title.ifBlank { resolveAppName(context, pkg) },
                        text = text,
                        icon = extractIcon(context, pkg, notification),
                        contentIntent = notification.contentIntent,
                        postedTimeMs = sbn.postTime,
                    )
                } else {
                    phoneNotificationsMap.remove(key)
                }
            } else {
                phoneNotificationsMap.remove(key)
            }
            return
        } else {
            phoneNotificationsMap.remove(key)
        }

        val extracted = extractTextFields(context, pkg, notification)
        val hasContent = extracted.title.isNotBlank() ||
            extracted.text.isNotBlank() ||
            extracted.subText.isNotBlank()

        if (!hasContent || isSummary) {
            if (isSummary) return
            activeNotifications.remove(key)
            rawCandidateMeta.remove(key)
            return
        }

        val appName = resolveAppName(context, pkg)
        val icon = extractIcon(context, pkg, notification)
        val accentColor = notification.color.takeIf { it != Notification.COLOR_DEFAULT }

        activeNotifications[key] = NavigationNotificationState(
            isActive = true,
            key = key,
            packageName = pkg,
            appName = appName,
            title = extracted.title,
            text = extracted.text,
            subText = extracted.subText,
            accentColorArgb = accentColor,
            icon = icon,
            contentIntent = notification.contentIntent,
            postedTimeMs = sbn.postTime,
        )
        rawCandidateMeta[key] = NavigationNotificationCandidate(
            key = key,
            packageName = pkg,
            category = notification.category,
            isOngoing = sbn.isOngoing,
            hasContent = true,
            postedTimeMs = sbn.postTime,
        )
    }

    private fun publishLocked() {
        val bestKey = selectBestCandidateKey(rawCandidateMeta.values, preferredPackage)
        _state.value = bestKey?.let { activeNotifications[it] } ?: NavigationNotificationState()
    }

    private fun publishPhoneNotificationsLocked() {
        _phoneNotifications.value = if (showPhoneNotifications) {
            phoneNotificationsMap.values
                .sortedByDescending { it.postedTimeMs }
                .take(MAX_PHONE_NOTIFICATIONS)
        } else {
            emptyList()
        }
    }

    private const val MAX_PHONE_NOTIFICATIONS = 10

    private data class ExtractedText(
        val title: String,
        val text: String,
        val subText: String,
    )

    private fun extractTextFields(
        context: Context,
        packageName: String,
        notification: Notification,
    ): ExtractedText {
        val extras = notification.extras
        var title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigTitle = extras?.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()?.trim().orEmpty()
        if (title.isBlank() && bigTitle.isNotBlank()) {
            title = bigTitle
        }

        val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val plainText = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        var text = when {
            bigText.isNotBlank() && bigText.length >= plainText.length -> bigText
            else -> plainText
        }

        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        val infoText = extras?.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString()?.trim().orEmpty()
        var extraMeta = subText.ifBlank { infoText }

        if (text.isBlank()) {
            val lines = extras?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotBlank) }
                .orEmpty()
            if (lines.isNotEmpty()) {
                text = lines.joinToString(" · ")
            }
        }

        // Fallback for custom RemoteViews layouts (common in Google Maps / Neshan / Balad)
        if (title.isBlank() || text.isBlank()) {
            val rvTexts = extractTextsFromRemoteViews(context, packageName, notification)
                .filterNot { it.lowercase() in ACTION_NOISE_PHRASES }
                .filterNot { it.equals(title, ignoreCase = true) || it.equals(extraMeta, ignoreCase = true) }
            if (rvTexts.isNotEmpty()) {
                var idx = 0
                if (title.isBlank()) {
                    title = rvTexts[idx++]
                }
                if (text.isBlank() && idx < rvTexts.size) {
                    text = rvTexts[idx++]
                }
                if (extraMeta.isBlank() && idx < rvTexts.size) {
                    extraMeta = rvTexts.drop(idx).take(2).joinToString(" · ")
                }
            }
        }

        // Strip trailing action noise if present
        if (title.lowercase() in ACTION_NOISE_PHRASES) title = ""
        if (text.lowercase() in ACTION_NOISE_PHRASES) text = ""

        return ExtractedText(
            title = title,
            text = if (text.equals(title, ignoreCase = true)) "" else text,
            subText = if (extraMeta.equals(title, ignoreCase = true) || extraMeta.equals(text, ignoreCase = true)) {
                ""
            } else {
                extraMeta
            },
        )
    }

    @Suppress("DEPRECATION")
    private fun extractTextsFromRemoteViews(
        context: Context,
        packageName: String,
        notification: Notification,
    ): List<String> {
        val remoteViews: RemoteViews = notification.bigContentView ?: notification.contentView ?: return emptyList()
        return runCatching {
            val remoteContext = context.createPackageContext(packageName, 0)
            val parent = FrameLayout(remoteContext)
            val view = remoteViews.apply(remoteContext, parent)
            val collected = LinkedHashSet<String>()
            collectTextViews(view, collected)
            collected.toList()
        }.getOrDefault(emptyList())
    }

    private fun collectTextViews(view: View, out: MutableSet<String>) {
        if (view is TextView && view.visibility == View.VISIBLE) {
            val value = view.text?.toString()?.trim().orEmpty()
            if (value.isNotEmpty()) {
                out.add(value)
            }
        } else if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                collectTextViews(view.getChildAt(i), out)
            }
        }
    }

    private fun resolveAppName(context: Context, packageName: String): String = runCatching {
        val pm = context.packageManager
        val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getApplicationInfo(packageName, 0)
        }
        pm.getApplicationLabel(appInfo).toString()
    }.getOrDefault(packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() })

    private fun extractIcon(
        context: Context,
        packageName: String,
        notification: Notification,
    ): ImageBitmap? {
        val largeBitmap = runCatching {
            val drawable = notification.getLargeIcon()?.loadDrawable(context)
            drawable?.toBoundedBitmap(96)?.asImageBitmap()
        }.getOrNull()
        if (largeBitmap != null) return largeBitmap

        return runCatching {
            context.packageManager.getApplicationIcon(packageName).toBoundedBitmap(96)?.asImageBitmap()
        }.getOrNull()
    }

    private fun Drawable.toBoundedBitmap(maxPx: Int): Bitmap? {
        if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
            return if (bitmap.width <= maxPx && bitmap.height <= maxPx) {
                bitmap
            } else {
                Bitmap.createScaledBitmap(bitmap, maxPx, maxPx, true)
            }
        }
        val width = intrinsicWidth.takeIf { it > 0 } ?: maxPx
        val height = intrinsicHeight.takeIf { it > 0 } ?: maxPx
        val targetW = width.coerceIn(1, maxPx)
        val targetH = height.coerceIn(1, maxPx)
        val bmp = createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, targetW, targetH)
        draw(canvas)
        return bmp
    }
}
