package com.example.navigation

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
)

data class SearchPlace(
    val title: String,
    val subtitle: String,
    val location: GeoPoint,
)

enum class ManeuverKind {
    DEPART,
    ARRIVE,
    STRAIGHT,
    TURN_RIGHT,
    TURN_LEFT,
    SLIGHT_RIGHT,
    SLIGHT_LEFT,
    SHARP_RIGHT,
    SHARP_LEFT,
    UTURN,
    ROUNDABOUT,
    FORK_RIGHT,
    FORK_LEFT,
    MERGE,
}

data class RouteStep(
    val name: String,
    val instruction: String,
    val maneuver: ManeuverKind,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val startLocation: GeoPoint,
    val points: List<GeoPoint>,
)

data class NavigationRoute(
    val destination: SearchPlace,
    val summary: String,
    val totalDistanceMeters: Double,
    val totalDurationSeconds: Double,
    val points: List<GeoPoint>,
    val steps: List<RouteStep>,
    val isTrafficAware: Boolean,
)

data class RouteProgress(
    val activeSegmentIndex: Int,
    val upcomingStepIndex: Int,
    val distanceToNextManeuverMeters: Double,
    val remainingDistanceMeters: Double,
    val remainingDurationSeconds: Double,
    val distanceFromRouteMeters: Double,
    val hasArrived: Boolean,
)

sealed interface NeshanServiceError {
    data object MissingKey : NeshanServiceError
    data object InvalidKey : NeshanServiceError
    data object WrongKeyType : NeshanServiceError
    data object ScopeDenied : NeshanServiceError
    data object ServiceDisabled : NeshanServiceError
    data class QuotaOrRateLimit(val code: Int) : NeshanServiceError
    data object NoRouteFound : NeshanServiceError
    data object NoGpsFix : NeshanServiceError
    data object NetworkError : NeshanServiceError
}

sealed interface ServiceResult<out T> {
    data class Success<T>(val data: T) : ServiceResult<T>
    data class Failure(val error: NeshanServiceError) : ServiceResult<Nothing>
}

data class NavigationUiState(
    val isServiceKeyConfigured: Boolean = false,
    val isSearching: Boolean = false,
    val searchResults: List<SearchPlace> = emptyList(),
    val hasSearched: Boolean = false,
    val searchError: NeshanServiceError? = null,
    val isCalculatingRoute: Boolean = false,
    val isRerouting: Boolean = false,
    val routeError: NeshanServiceError? = null,
    val pendingDestination: SearchPlace? = null,
    val activeRoute: NavigationRoute? = null,
    val progress: RouteProgress? = null,
    val isNavigating: Boolean = false,
    val routeFitNonce: Int = 0,
)
