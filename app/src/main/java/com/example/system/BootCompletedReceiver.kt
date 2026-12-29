package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserManager
import com.example.MainActivity

/**
 * Stores boot-launch preference in device-protected storage so [BootCompletedReceiver] can safely
 * read it right after power-on even before credential-encrypted DataStore is unlocked.
 */
object BootPrefs {
    private const val PREFS_NAME = "drivedeck_boot"
    private const val KEY_LAUNCH_ON_BOOT = "launch_on_boot"

    fun setLaunchOnBoot(context: Context, enabled: Boolean) {
        runCatching {
            val storageContext = context.applicationContext.createDeviceProtectedStorageContext()
            storageContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_LAUNCH_ON_BOOT, enabled)
                .apply()
        }
    }

    fun isLaunchOnBootEnabled(context: Context): Boolean = runCatching {
        val storageContext = context.applicationContext.createDeviceProtectedStorageContext()
        storageContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_LAUNCH_ON_BOOT, true)
    }.getOrDefault(true)
}

/**
 * Brings DriveDeck to the foreground automatically when the car head unit finishes booting or
 * resumes from quick-boot (common on Alps / MediaTek units whose firmware opens a vendor launcher first).
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in SUPPORTED_ACTIONS) return
        if (!BootPrefs.isLaunchOnBootEnabled(context)) return

        val userManager = context.getSystemService(UserManager::class.java)
        if (userManager != null && !userManager.isUserUnlocked) return

        runCatching {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                setAction(Intent.ACTION_MAIN)
                addCategory(Intent.CATEGORY_HOME)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP,
                )
            }
            context.startActivity(launchIntent)
        }
    }

    companion object {
        internal val SUPPORTED_ACTIONS: Set<String> = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            "com.htc.intent.action.QUICKBOOT_POWERON",
        )
    }
}
