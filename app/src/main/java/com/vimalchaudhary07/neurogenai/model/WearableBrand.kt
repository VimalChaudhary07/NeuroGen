package com.vimalchaudhary07.neurogenai.model

enum class WearableBrand(
    val id: String,
    val displayName: String,
    val description: String,
) {
    GOOGLE_HEALTH(
        id = "google_health",
        displayName = "Google / Pixel Watch",
        description = "Sync via Google Health Connect",
    ),
    SAMSUNG(
        id = "samsung",
        displayName = "Samsung Galaxy Watch",
        description = "Sync via Samsung Health + Health Connect",
    ),
    XIAOMI(
        id = "xiaomi",
        displayName = "Xiaomi / Mi Band",
        description = "Sync via Zepp / Mi Fitness + Health Connect",
    ),
    GARMIN(
        id = "garmin",
        displayName = "Garmin",
        description = "Sync via Garmin Connect + Health Connect",
    ),
    FITBIT(
        id = "fitbit",
        displayName = "Fitbit / Google Fitbit",
        description = "Sync via Fitbit app + Health Connect",
    ),
    WHOOP(
        id = "whoop",
        displayName = "WHOOP",
        description = "Sync via WHOOP app + Health Connect",
    ),
    POLAR(
        id = "polar",
        displayName = "Polar",
        description = "Sync via Polar Flow + Health Connect",
    ),
    OTHER(
        id = "other",
        displayName = "Other / Unknown",
        description = "Any wearable that syncs to Health Connect",
    ),
}
