package com.quicklink.hyundai.model

import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Hyundai USA climate temperature scale:
 *  - 61 -> "LO" (Max Cold)
 *  - 62..82 -> integer °F
 *  - 83 -> "HI" (Max Hot)
 */
object TempScale {
    const val LO = 61
    const val MIN_NUMERIC = 62
    const val MAX_NUMERIC = 82
    const val HI = 83

    fun clamp(value: Int): Int = value.coerceIn(LO, HI)

    fun format(value: Int): String = when {
        value <= LO -> "LO"
        value >= HI -> "HI"
        else -> "${value}°F"
    }

    fun formatShort(value: Int): String = when {
        value <= LO -> "LO"
        value >= HI -> "HI"
        else -> "${value}°"
    }

    fun describe(value: Int): String = when {
        value <= LO -> "Max Cold (LO)"
        value >= HI -> "Max Hot (HI)"
        value <= 67 -> "Cool A/C"
        value >= 75 -> "Warm Heat"
        else -> "Comfortable"
    }
}

@Serializable
data class Credentials(
    val email: String,
    val password: String,
    val pin: String
)

@Serializable
data class AuthToken(
    val accessToken: String,
    val refreshToken: String?,
    val expiresAtEpochMs: Long
) {
    fun isExpired(nowEpochMs: Long = System.currentTimeMillis(), bufferMs: Long = 60_000L): Boolean {
        return nowEpochMs >= (expiresAtEpochMs - bufferMs)
    }
}

@Serializable
enum class EngineType {
    ICE,
    HYBRID,
    PHEV,
    EV
}

@Serializable
data class Vehicle(
    val regId: String,
    val vin: String,
    val nickname: String,
    val modelCode: String = "",
    val generation: String = "2",
    val engineType: EngineType = EngineType.ICE,
    val enrollmentStatus: String = "ACTIVE",
    val odometerMiles: Double? = null
)

@Serializable
data class VehicleStatus(
    val isLocked: Boolean? = null,
    val engineRunning: Boolean? = null,
    val climateOn: Boolean? = null,
    val targetTempF: Int? = null,
    val defrostOn: Boolean? = null,
    val rearDefrostOn: Boolean? = null,
    val steeringWheelHeatOn: Boolean? = null,
    val fuelLevelPercent: Int? = null,
    val fuelRangeMiles: Int? = null,
    val battery12vPercent: Int? = null,
    val odometerMiles: Double? = null,
    val anyDoorOpen: Boolean = false,
    val trunkOpen: Boolean = false,
    val hoodOpen: Boolean = false,
    val lastUpdatedIso: String? = null,
    val fetchedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
enum class SeatLevel(val apiValue: Int, val label: String) {
    OFF(0, "Off"),
    LOW_COOL(3, "Cool 1"),
    MED_COOL(4, "Cool 2"),
    HIGH_COOL(5, "Cool 3"),
    LOW_HEAT(6, "Heat 1"),
    MED_HEAT(7, "Heat 2"),
    HIGH_HEAT(8, "Heat 3");

    companion object {
        fun fromApiValue(value: Int?): SeatLevel =
            entries.firstOrNull { it.apiValue == value } ?: OFF
    }
}

@Serializable
data class ClimateOptions(
    val temperatureF: Int = 72,
    val climateOn: Boolean = true,
    val defrost: Boolean = false,
    val rearWindowAndMirrors: Boolean = false,
    val steeringWheelHeat: Boolean = false,
    val driverSeat: SeatLevel = SeatLevel.OFF,
    val passengerSeat: SeatLevel = SeatLevel.OFF,
    val durationMinutes: Int = 10
) {
    fun heating1Code(): Int = when {
        steeringWheelHeat && rearWindowAndMirrors -> 1
        rearWindowAndMirrors -> 2
        steeringWheelHeat -> 3
        else -> 0
    }

    fun formattedTemp(): String = TempScale.format(temperatureF)

    fun summary(): String {
        val parts = mutableListOf(formattedTemp(), "${durationMinutes} min")
        if (defrost) parts += "Defrost"
        if (rearWindowAndMirrors) parts += "Rear Heat"
        if (steeringWheelHeat) parts += "Wheel"
        if (driverSeat != SeatLevel.OFF) parts += "Drv ${driverSeat.label}"
        if (passengerSeat != SeatLevel.OFF) parts += "Pass ${passengerSeat.label}"
        return parts.joinToString(" • ")
    }
}

@Serializable
data class FavoritePreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val iconKey: String = "flame",
    val accentHex: String = "#0066FF",
    val climate: ClimateOptions = ClimateOptions()
)

@Serializable
enum class QuickActionType(val defaultLabel: String, val iconKey: String, val defaultAccentHex: String) {
    LOCK("Lock", "lock", "#2563EB"),
    UNLOCK("Unlock", "unlock", "#059669"),
    START_HOT("Hot Start", "flame", "#EA580C"),
    START_COLD("Cold Start", "snowflake", "#0284C7"),
    START_DEFAULT("Start Car", "power", "#0066FF"),
    START_FAVORITE("Favorite", "star", "#7C3AED"),
    STOP_ENGINE("Stop", "stop", "#DC2626"),
    HORN_LIGHTS("Horn & Lights", "horn", "#D97706"),
    REFRESH("Refresh", "refresh", "#0891B2")
}

@Serializable
data class WidgetSlot(
    val actionType: QuickActionType,
    val favoriteId: String? = null,
    val customLabel: String? = null,
    val accentHex: String? = null,
    val customClimate: ClimateOptions? = null
) {
    fun resolveLabel(favorites: List<FavoritePreset>): String {
        if (!customLabel.isNullOrBlank()) return customLabel
        if (actionType == QuickActionType.START_FAVORITE && favoriteId != null) {
            return favorites.firstOrNull { it.id == favoriteId }?.name ?: "Start"
        }
        return actionType.defaultLabel
    }

    fun resolveAccentHex(favorites: List<FavoritePreset>): String {
        if (!accentHex.isNullOrBlank()) return accentHex
        if (actionType == QuickActionType.START_FAVORITE && favoriteId != null) {
            return favorites.firstOrNull { it.id == favoriteId }?.accentHex ?: actionType.defaultAccentHex
        }
        return actionType.defaultAccentHex
    }

    fun resolveClimate(defaultOptions: ClimateOptions, favorites: List<FavoritePreset>): ClimateOptions {
        if (customClimate != null) return customClimate
        return when (actionType) {
            QuickActionType.START_HOT -> DefaultPresets.hotClimate()
            QuickActionType.START_COLD -> DefaultPresets.coldClimate()
            QuickActionType.START_FAVORITE -> favorites.firstOrNull { it.id == favoriteId }?.climate ?: defaultOptions
            else -> defaultOptions
        }
    }
}

@Serializable
enum class WidgetKind {
    CLIMATE_HOT,
    CLIMATE_COLD,
    SINGLE_BUTTON,
    CONTROL_BAR,
    DASHBOARD_CARD
}

@Serializable
data class WidgetConfig(
    val appWidgetId: Int,
    val kind: WidgetKind,
    val title: String = "QuickLink",
    val slots: List<WidgetSlot>,
    val lastStatusText: String? = null,
    val lastStatusAtEpochMs: Long? = null,
    val isBusy: Boolean = false
)

@Serializable
data class CommandResult(
    val success: Boolean,
    val message: String,
    val actionId: String? = null,
    val confirmed: Boolean = false,
    val serviceType: String = "REMOTE_POLL"
)

enum class ActionPollStatus {
    SUCCESS,
    FAILED,
    PENDING,
    TIMEOUT,
    UNKNOWN
}

object DefaultPresets {
    fun hotClimate(tempF: Int = TempScale.HI, durationMinutes: Int = 10): ClimateOptions = ClimateOptions(
        temperatureF = TempScale.clamp(tempF),
        climateOn = true,
        defrost = true,
        rearWindowAndMirrors = true,
        steeringWheelHeat = true,
        driverSeat = SeatLevel.HIGH_HEAT,
        passengerSeat = SeatLevel.OFF,
        durationMinutes = durationMinutes.coerceIn(1, 10)
    )

    fun coldClimate(tempF: Int = TempScale.LO, durationMinutes: Int = 10): ClimateOptions = ClimateOptions(
        temperatureF = TempScale.clamp(tempF),
        climateOn = true,
        defrost = false,
        rearWindowAndMirrors = false,
        steeringWheelHeat = false,
        driverSeat = SeatLevel.HIGH_COOL,
        passengerSeat = SeatLevel.OFF,
        durationMinutes = durationMinutes.coerceIn(1, 10)
    )

    fun initialFavorites(): List<FavoritePreset> = listOf(
        FavoritePreset(
            id = "preset-hot",
            name = "Hot Start (HI)",
            iconKey = "flame",
            accentHex = "#EA580C",
            climate = hotClimate(TempScale.HI, 10)
        ),
        FavoritePreset(
            id = "preset-cold",
            name = "Cold Start (LO)",
            iconKey = "snowflake",
            accentHex = "#0284C7",
            climate = coldClimate(TempScale.LO, 10)
        ),
        FavoritePreset(
            id = "preset-quick",
            name = "Quick Start",
            iconKey = "bolt",
            accentHex = "#059669",
            climate = ClimateOptions(
                temperatureF = 72,
                climateOn = true,
                durationMinutes = 10
            )
        )
    )

    fun defaultControlBarSlots(): List<WidgetSlot> = listOf(
        WidgetSlot(QuickActionType.LOCK),
        WidgetSlot(QuickActionType.UNLOCK),
        WidgetSlot(QuickActionType.START_COLD, customLabel = "Cold", customClimate = coldClimate()),
        WidgetSlot(QuickActionType.START_HOT, customLabel = "Hot", customClimate = hotClimate())
    )
}
