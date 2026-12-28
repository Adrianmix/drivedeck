package com.example.system

import com.example.BuildConfig

/**
 * Shared network identity constants so every keyless HTTP client uses the live app version
 * without embedding personal contact emails in public source code.
 */
object AppNetworkConstants {
    val USER_AGENT: String
        get() = "DriveDeck/${BuildConfig.VERSION_NAME} (Android; ${BuildConfig.APPLICATION_ID})"
}
