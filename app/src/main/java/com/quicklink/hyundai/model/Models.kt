package com.quicklink.hyundai.model

import kotlinx.serialization.Serializable
import java.util.UUID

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
    /**
     * Maps rear/mirror defroster + steering wheel heat toggles to Hyundai USA `heating1` code:
     * 0 = Off, 1 = Steering Wheel & Rear Window, 2 = Rear Window only, 3 = Steering Wheel only.
     */
    fun heating1Code(): Int = when {
        steeringWheelHeat && rearWindowAndMirrors -> 1
        rearWindowAndMirrors -> 2
        steeringWheelHeat -> 3
        else -> 0
    }

    fun summary(): String {
        val parts = mutableListOf("${temperatureF}°F", "${durationMinutes}m")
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
    val iconKey: String = "flame", // flame, snowflake, sun, bolt, car
    val accentHex: String = "#0EA5E9",
    val climate: ClimateOptions = ClimateOptions()
)

@Serializable
enum class QuickActionType(val defaultLabel: String, val iconKey: String, val defaultAccentHex: String) {
    LOCK("Lock", "lock", "#3B82F6"),
    UNLOCK("Unlock", "unlock", "#10B981"),
    START_DEFAULT("Start Car", "power", "#F97316"),
    START_FAVORITE("Favorite", "star", "#8B5CF6"),
    STOP_ENGINE("Stop Car", "stop", "#EF4444"),
    HORN_LIGHTS("Horn & Lights", "horn", "#EAB308"),
    REFRESH("Refresh", "refresh", "#06B6D4")
}

@Serializable
data class WidgetSlot(
    val actionType: QuickActionType,
    val favoriteId: String? = null,
    val customLabel: String? = null,
    val accentHex: String? = null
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
}

@Serializable
enum class WidgetKind {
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
    val confirmed: Boolean = false
)

enum class ActionPollStatus {
    SUCCESS,
    FAILED,
    PENDING,
    TIMEOUT,
    UNKNOWN
}

object DefaultPresets {
    fun initialFavorites(): List<FavoritePreset> = listOf(
        FavoritePreset(
            id = "preset-winter",
            name = "Winter Warm-Up",
            iconKey = "flame",
            accentHex = "#F97316",
            climate = ClimateOptions(
                temperatureF = 76,
                climateOn = true,
                defrost = true,
                rearWindowAndMirrors = true,
                steeringWheelHeat = true,
                driverSeat = SeatLevel.HIGH_HEAT,
                passengerSeat = SeatLevel.OFF,
                durationMinutes = 10
            )
        ),
        FavoritePreset(
            id = "preset-summer",
            name = "Summer Cool",
            iconKey = "snowflake",
            accentHex = "#0EA5E9",
            climate = ClimateOptions(
                temperatureF = 64,
                climateOn = true,
                defrost = false,
                rearWindowAndMirrors = false,
                steeringWheelHeat = false,
                driverSeat = SeatLevel.HIGH_COOL,
                passengerSeat = SeatLevel.OFF,
                durationMinutes = 10
            )
        ),
        FavoritePreset(
            id = "preset-quick",
            name = "Quick Start",
            iconKey = "bolt",
            accentHex = "#10B981",
            climate = ClimateOptions(
                temperatureF = 72,
                climateOn = true,
                defrost = false,
                rearWindowAndMirrors = false,
                steeringWheelHeat = false,
                driverSeat = SeatLevel.OFF,
                passengerSeat = SeatLevel.OFF,
                durationMinutes = 10
            )
        )
    )

    fun defaultControlBarSlots(): List<WidgetSlot> = listOf(
        WidgetSlot(QuickActionType.LOCK),
        WidgetSlot(QuickActionType.UNLOCK),
        WidgetSlot(QuickActionType.START_DEFAULT),
        WidgetSlot(QuickActionType.STOP_ENGINE)
    )
}
