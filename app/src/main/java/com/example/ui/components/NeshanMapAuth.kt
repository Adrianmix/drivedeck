package com.example.ui.components

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import org.maplibre.android.MapLibre
import org.maplibre.android.module.http.HttpRequestUtil
import java.util.Locale

/**
 * HTTP 480–485 error codes returned by Neshan basemap endpoints.
 * See https://li.neshan.org/docs/ for the official API error table.
 */
enum class NeshanTileError(
    val statusCode: Int,
    val isAuthFailure: Boolean,
) {
    INVALID_KEY(480, isAuthFailure = true),
    QUOTA_EXCEEDED(481, isAuthFailure = false),
    RATE_LIMITED(482, isAuthFailure = false),
    WRONG_KEY_TYPE(483, isAuthFailure = true),
    SCOPE_DENIED(484, isAuthFailure = true),
    SERVICE_NOT_ENABLED(485, isAuthFailure = true),
}

internal sealed interface TileResponseOutcome {
    data object Ignore : TileResponseOutcome
    data object ClearError : TileResponseOutcome
    data class Error(val error: NeshanTileError) : TileResponseOutcome
}

/**
 * Installs a read-only OkHttp interceptor on MapLibre's HTTP client so Neshan
 * basemap HTTP 480–485 failures (which MapLibre's OnDidFailLoadingMapListener
 * does not report) surface cleanly in the UI without capturing any Context.
 */
object NeshanTileErrorMonitor {
    private const val MAX_REQUESTS_PER_HOST = 20

    @Volatile
    private var installed = false
    private val _tileError = MutableStateFlow<NeshanTileError?>(null)
    val tileError: StateFlow<NeshanTileError?> = _tileError.asStateFlow()

    fun installIfNeeded(context: Context) {
        // MapLibre must be initialized on the main thread before touching HttpRequestUtil,
        // because HttpRequestImpl's static initializer calls MapLibre.getApplicationContext().
        val appContext = context.applicationContext
        if (!MapLibre.hasInstance()) {
            MapLibre.getInstance(appContext)
        }
        if (installed) return

        synchronized(this) {
            if (installed) return
            val dispatcher = Dispatcher().apply {
                maxRequestsPerHost = MAX_REQUESTS_PER_HOST
            }
            val client = OkHttpClient.Builder()
                .dispatcher(dispatcher)
                .addInterceptor { chain ->
                    val request = chain.request()
                    val response = chain.proceed(request)
                    recordResponse(
                        host = request.url.host,
                        encodedPath = request.url.encodedPath,
                        statusCode = response.code,
                    )
                    response
                }
                .build()

            // Avoid logging full request URLs (which contain the API key query parameter) on failure.
            HttpRequestUtil.setPrintRequestUrlOnFailure(false)
            HttpRequestUtil.setOkHttpClient(client)
            installed = true
        }
    }

    fun clear() {
        _tileError.value = null
    }

    internal fun recordResponse(host: String, encodedPath: String, statusCode: Int) {
        when (val outcome = classifyResponse(host, encodedPath, statusCode)) {
            TileResponseOutcome.Ignore -> Unit
            TileResponseOutcome.ClearError -> _tileError.value = null
            is TileResponseOutcome.Error -> _tileError.value = outcome.error
        }
    }

    internal fun classifyResponse(
        host: String,
        encodedPath: String,
        statusCode: Int,
    ): TileResponseOutcome {
        val normalizedHost = host.lowercase(Locale.ROOT)
        val isNeshanHost = normalizedHost == "neshan.org" || normalizedHost.endsWith(".neshan.org")
        if (!isNeshanHost) return TileResponseOutcome.Ignore

        // Only track basemap vector tiles so disabled optional layers (e.g., traffic/POI)
        // never obscure a functioning map.
        if (!encodedPath.contains("/basemap/", ignoreCase = true)) {
            return TileResponseOutcome.Ignore
        }

        return when (statusCode) {
            in 200..299, 304 -> TileResponseOutcome.ClearError
            480 -> TileResponseOutcome.Error(NeshanTileError.INVALID_KEY)
            481 -> TileResponseOutcome.Error(NeshanTileError.QUOTA_EXCEEDED)
            482 -> TileResponseOutcome.Error(NeshanTileError.RATE_LIMITED)
            483 -> TileResponseOutcome.Error(NeshanTileError.WRONG_KEY_TYPE)
            484 -> TileResponseOutcome.Error(NeshanTileError.SCOPE_DENIED)
            485 -> TileResponseOutcome.Error(NeshanTileError.SERVICE_NOT_ENABLED)
            else -> TileResponseOutcome.Ignore
        }
    }
}
