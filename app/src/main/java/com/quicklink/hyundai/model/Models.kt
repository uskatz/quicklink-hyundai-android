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
        value <= LO -> "Max Cold"
        value >= HI -> "Max Hot"
        value <= 67 -> "Cool A/C"
        value >= 75 -> "Warm Heat"
        else -> "Comfort"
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
        if (rearWindowAndMirrors) parts += "Rear"
        if (steeringWheelHeat) parts += "Wheel"
        if (driverSeat != SeatLevel.OFF) parts += "Drv ${driverSeat.label}"
        if (passengerSeat != SeatLevel.OFF) parts += "Pass ${passengerSeat.label}"
        return parts.joinToString(" • ")
    }
}

@Serializable
enum class BoxSize(val label: String, val columns: Int, val minHeightDp: Int) {
    SMALL("Small 1×1", 1, 134),
    TALL("Tall 1×2", 1, 214),
    WIDE("Wide 2×1", 2, 128),
    BIG("Big 2×2", 2, 224);

    fun next(): BoxSize {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

@Serializable
enum class BoxFontStyle(val label: String) {
    BALLOON_3D("3D Balloon"),
    HELLO_SCRIPT("Hello Script"),
    CLEAN("Clean")
}

@Serializable
enum class BoxColorPalette(
    val label: String,
    val primaryHex: String,
    val highlightHex: String,
    val deepHex: String,
    val surfaceTopHex: String,
    val surfaceBottomHex: String,
    val borderHex: String
) {
    SUNSET_HOT("Hot Coral", "#F97316", "#FDBA74", "#C2410C", "#FFF9F4", "#FFEDE0", "#FDBA74"),
    ARCTIC_COLD("Cold Sky", "#0284C7", "#7DD3FC", "#0369A1", "#F4FBFF", "#E0F2FE", "#7DD3FC"),
    COBALT_BLUE("Hyundai Blue", "#2563EB", "#93C5FD", "#1D4ED8", "#F5F9FF", "#E2EEFF", "#93C5FD"),
    MINT_EMERALD("Mint Green", "#10B981", "#6EE7B7", "#047857", "#F2FDF9", "#DCFCE7", "#6EE7B7"),
    ROSE_STOP("Rose Red", "#EF4444", "#FCA5A5", "#B91C1C", "#FFF5F5", "#FEE2E2", "#FCA5A5"),
    ROYAL_VIOLET("Glass Violet", "#8B5CF6", "#C4B5FD", "#6D28D9", "#FAF8FF", "#EDE9FE", "#C4B5FD"),
    CHAMPAGNE_GOLD("Solar Gold", "#D97706", "#FDE047", "#92400E", "#FFFDF2", "#FEF3C7", "#FCD34D"),
    FROST_PEARL("Frosted Pearl", "#334155", "#94A3B8", "#0F172A", "#FFFFFF", "#F1F5F9", "#CBD5E1")
}

@Serializable
enum class BoxActionType(val defaultLabel: String, val isStartAction: Boolean = false) {
    START_HOT("Hot Start", isStartAction = true),
    START_COLD("Cold Start", isStartAction = true),
    START_CUSTOM("Start Car", isStartAction = true),
    STOP_ENGINE("Stop"),
    LOCK("Lock"),
    UNLOCK("Unlock"),
    HORN_LIGHTS("Horn & Lights"),
    CAR_STATUS("Car Status")
}

/**
 * A fully customizable in-app dashboard widget box.
 */
@Serializable
data class DashboardBox(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val actionType: BoxActionType,
    val size: BoxSize = BoxSize.SMALL,
    val palette: BoxColorPalette = BoxColorPalette.COBALT_BLUE,
    val fontStyle: BoxFontStyle = BoxFontStyle.BALLOON_3D,
    val climate: ClimateOptions? = null,
    val secondaryAction: BoxActionType? = null,
    val showInlineControls: Boolean = true
) {
    fun resolvedClimate(fallback: ClimateOptions = ClimateOptions()): ClimateOptions {
        return climate ?: when (actionType) {
            BoxActionType.START_HOT -> DefaultPresets.hotClimate()
            BoxActionType.START_COLD -> DefaultPresets.coldClimate()
            else -> fallback
        }
    }
}

// Legacy / shared enums kept for repository & tests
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

    fun initialDashboardBoxes(): List<DashboardBox> = listOf(
        DashboardBox(
            id = "box-hot-big",
            title = "Hot Start",
            actionType = BoxActionType.START_HOT,
            size = BoxSize.BIG,
            palette = BoxColorPalette.SUNSET_HOT,
            fontStyle = BoxFontStyle.HELLO_SCRIPT,
            climate = hotClimate(TempScale.HI, 10),
            secondaryAction = BoxActionType.UNLOCK,
            showInlineControls = true
        ),
        DashboardBox(
            id = "box-cold-big",
            title = "Cold Start",
            actionType = BoxActionType.START_COLD,
            size = BoxSize.BIG,
            palette = BoxColorPalette.ARCTIC_COLD,
            fontStyle = BoxFontStyle.HELLO_SCRIPT,
            climate = coldClimate(TempScale.LO, 10),
            secondaryAction = BoxActionType.UNLOCK,
            showInlineControls = true
        ),
        DashboardBox(
            id = "box-lock",
            title = "Lock",
            actionType = BoxActionType.LOCK,
            size = BoxSize.SMALL,
            palette = BoxColorPalette.COBALT_BLUE,
            fontStyle = BoxFontStyle.BALLOON_3D
        ),
        DashboardBox(
            id = "box-unlock",
            title = "Unlock",
            actionType = BoxActionType.UNLOCK,
            size = BoxSize.SMALL,
            palette = BoxColorPalette.MINT_EMERALD,
            fontStyle = BoxFontStyle.BALLOON_3D
        ),
        DashboardBox(
            id = "box-stop",
            title = "Stop",
            actionType = BoxActionType.STOP_ENGINE,
            size = BoxSize.SMALL,
            palette = BoxColorPalette.ROSE_STOP,
            fontStyle = BoxFontStyle.BALLOON_3D
        ),
        DashboardBox(
            id = "box-horn",
            title = "Horn",
            actionType = BoxActionType.HORN_LIGHTS,
            size = BoxSize.SMALL,
            palette = BoxColorPalette.CHAMPAGNE_GOLD,
            fontStyle = BoxFontStyle.BALLOON_3D
        ),
        DashboardBox(
            id = "box-status",
            title = "Car Status",
            actionType = BoxActionType.CAR_STATUS,
            size = BoxSize.WIDE,
            palette = BoxColorPalette.FROST_PEARL,
            fontStyle = BoxFontStyle.BALLOON_3D
        )
    )

    fun initialFavorites(): List<FavoritePreset> = listOf(
        FavoritePreset("preset-hot", "Hot Start", "flame", "#F97316", hotClimate()),
        FavoritePreset("preset-cold", "Cold Start", "snowflake", "#0284C7", coldClimate())
    )
}
