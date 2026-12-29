package com.quicklink.hyundai.data

import android.content.Context
import com.quicklink.hyundai.api.HyundaiApiException
import com.quicklink.hyundai.api.HyundaiUsaApiClient
import com.quicklink.hyundai.api.SessionExpiredException
import com.quicklink.hyundai.model.ActionPollStatus
import com.quicklink.hyundai.model.AuthToken
import com.quicklink.hyundai.model.ClimateOptions
import com.quicklink.hyundai.model.CommandResult
import com.quicklink.hyundai.model.Credentials
import com.quicklink.hyundai.model.EngineType
import com.quicklink.hyundai.model.FavoritePreset
import com.quicklink.hyundai.model.QuickActionType
import com.quicklink.hyundai.model.Vehicle
import com.quicklink.hyundai.model.VehicleStatus
import com.quicklink.hyundai.model.WidgetSlot
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Coordinates authentication, token refresh, vehicle commands (including auto-lock before remote start),
 * favorites, and Demo Mode. Shared by both the Compose UI and Android Home Screen Widgets.
 */
class BlueLinkRepository(
    private val context: Context,
    val store: SecurePreferencesStore,
    private val api: HyundaiUsaApiClient = HyundaiUsaApiClient()
) {
    private val authMutex = Mutex()

    fun isSignedIn(): Boolean = store.isDemoMode() || store.getCredentials() != null

    fun isDemoMode(): Boolean = store.isDemoMode()

    fun getVehicles(): List<Vehicle> = store.getVehicles()

    fun getSelectedVehicle(): Vehicle? {
        val vehicles = store.getVehicles()
        if (vehicles.isEmpty()) return null
        val selectedId = store.getSelectedVehicleId()
        return vehicles.firstOrNull { it.regId == selectedId } ?: vehicles.first()
    }

    fun selectVehicle(regId: String) {
        store.saveSelectedVehicleId(regId)
    }

    fun getCachedStatus(vehicle: Vehicle? = getSelectedVehicle()): VehicleStatus? {
        val v = vehicle ?: return null
        return store.getVehicleStatus(v.regId)
    }

    fun getDashboardBoxes(): List<com.quicklink.hyundai.model.DashboardBox> = store.getDashboardBoxes()

    fun saveDashboardBoxes(boxes: List<com.quicklink.hyundai.model.DashboardBox>) {
        store.saveDashboardBoxes(boxes)
    }

    fun resetDashboardBoxes(): List<com.quicklink.hyundai.model.DashboardBox> {
        val defaults = com.quicklink.hyundai.model.DefaultPresets.initialDashboardBoxes()
        store.saveDashboardBoxes(defaults)
        return defaults
    }

    fun getFavorites(): List<FavoritePreset> = store.getFavorites()

    fun saveFavorite(preset: FavoritePreset): List<FavoritePreset> {
        val current = store.getFavorites().toMutableList()
        val existingIdx = current.indexOfFirst { it.id == preset.id }
        if (existingIdx >= 0) {
            current[existingIdx] = preset
        } else {
            current.add(0, preset)
        }
        store.saveFavorites(current)
        return current
    }

    fun deleteFavorite(presetId: String): List<FavoritePreset> {
        val updated = store.getFavorites().filterNot { it.id == presetId }
        store.saveFavorites(updated)
        return updated
    }

    fun getActiveClimateOptions(): ClimateOptions = store.getActiveClimateOptions()

    fun saveActiveClimateOptions(options: ClimateOptions) {
        store.saveActiveClimateOptions(options)
    }

    fun startDemoMode(): Vehicle {
        store.clearSession()
        store.setDemoMode(true)
        val demoVehicle = Vehicle(
            regId = "DEMO-REG-001",
            vin = "5NMS3DAJ7PH000001",
            nickname = "2025 Tucson Hybrid",
            modelCode = "TUCSON HEV",
            generation = "3",
            engineType = EngineType.HYBRID,
            enrollmentStatus = "ACTIVE",
            odometerMiles = 14820.0
        )
        store.saveVehicles(listOf(demoVehicle))
        store.saveSelectedVehicleId(demoVehicle.regId)
        store.saveVehicleStatus(
            demoVehicle.regId,
            VehicleStatus(
                isLocked = true,
                engineRunning = false,
                climateOn = false,
                targetTempF = 72,
                defrostOn = false,
                rearDefrostOn = false,
                steeringWheelHeatOn = false,
                fuelLevelPercent = 78,
                fuelRangeMiles = 412,
                battery12vPercent = 88,
                odometerMiles = 14820.0,
                lastUpdatedIso = "Demo live"
            )
        )
        return demoVehicle
    }

    suspend fun signIn(email: String, password: String, pin: String): Result<List<Vehicle>> {
        val trimmedEmail = email.trim()
        val trimmedPin = pin.trim()
        if (trimmedEmail.isBlank() || password.isBlank() || trimmedPin.length < 4) {
            return Result.failure(IllegalArgumentException("Enter your MyHyundai email, password, and 4-digit Blue Link PIN."))
        }
        return runCatching {
            store.setDemoMode(false)
            val credentials = Credentials(trimmedEmail, password, trimmedPin)
            val token = api.login(trimmedEmail, password)
            val vehicles = api.getVehicles(credentials, token)
            if (vehicles.isEmpty()) {
                throw HyundaiApiException("No Blue Link vehicles were found on this MyHyundai account.")
            }
            store.saveCredentials(credentials)
            store.saveToken(token)
            store.saveVehicles(vehicles)
            val primary = vehicles.first()
            store.saveSelectedVehicleId(primary.regId)
            runCatching {
                val status = api.getVehicleStatus(credentials, token, primary, forceRefresh = false)
                store.saveVehicleStatus(primary.regId, status)
            }
            vehicles
        }
    }

    fun signOut() {
        store.clearSession()
    }

    suspend fun refreshStatus(forceRefresh: Boolean): Result<VehicleStatus> {
        val vehicle = getSelectedVehicle()
            ?: return Result.failure(IllegalStateException("No vehicle selected."))

        if (store.isDemoMode()) {
            delay(400)
            val existing = store.getVehicleStatus(vehicle.regId) ?: VehicleStatus(
                isLocked = true,
                engineRunning = false,
                fuelLevelPercent = 78,
                fuelRangeMiles = 412
            )
            val updated = existing.copy(
                fetchedAtEpochMs = System.currentTimeMillis(),
                lastUpdatedIso = if (forceRefresh) "Live synced" else "Cached sync"
            )
            store.saveVehicleStatus(vehicle.regId, updated)
            return Result.success(updated)
        }

        return runCatching {
            withValidSession { credentials, token ->
                val status = api.getVehicleStatus(credentials, token, vehicle, forceRefresh)
                store.saveVehicleStatus(vehicle.regId, status)
                status
            }
        }
    }

    suspend fun executeSlot(
        slot: WidgetSlot,
        onProgress: ((String) -> Unit)? = null
    ): CommandResult {
        val favorites = store.getFavorites()
        val activeClimate = store.getActiveClimateOptions()
        return when (slot.actionType) {
            QuickActionType.LOCK -> lockVehicle()
            QuickActionType.UNLOCK -> unlockVehicle()
            QuickActionType.START_HOT -> {
                val climate = slot.resolveClimate(activeClimate, favorites)
                startVehicle(climate, slot.resolveLabel(favorites), onProgress)
            }
            QuickActionType.START_COLD -> {
                val climate = slot.resolveClimate(activeClimate, favorites)
                startVehicle(climate, slot.resolveLabel(favorites), onProgress)
            }
            QuickActionType.START_DEFAULT -> {
                val climate = slot.customClimate ?: activeClimate
                startVehicle(climate, slot.customLabel?.takeIf { it.isNotBlank() } ?: "Engine", onProgress)
            }
            QuickActionType.START_FAVORITE -> {
                val preset = favorites.firstOrNull { it.id == slot.favoriteId }
                val climate = slot.customClimate ?: preset?.climate ?: activeClimate
                val label = slot.customLabel?.takeIf { it.isNotBlank() } ?: preset?.name ?: "Engine"
                startVehicle(climate, label, onProgress)
            }
            QuickActionType.STOP_ENGINE -> stopVehicle()
            QuickActionType.HORN_LIGHTS -> hornAndLights()
            QuickActionType.REFRESH -> {
                val res = refreshStatus(forceRefresh = true)
                if (res.isSuccess) {
                    CommandResult(true, "Status updated", confirmed = true)
                } else {
                    CommandResult(false, res.exceptionOrNull()?.message ?: "Refresh failed")
                }
            }
        }
    }

    suspend fun lockVehicle(): CommandResult {
        val vehicle = getSelectedVehicle()
            ?: return CommandResult(false, "Open QuickLink and sign in first.")

        if (store.isDemoMode()) {
            delay(500)
            updateLocalStatus(vehicle) { it.copy(isLocked = true) }
            return CommandResult(true, "Doors locked", confirmed = true)
        }

        return runCommand("Lock") { credentials, token ->
            val txId = api.lockDoors(credentials, token, vehicle)
            val confirmed = pollIfAvailable(credentials, token, vehicle, txId)
            updateLocalStatus(vehicle) { it.copy(isLocked = true) }
            CommandResult(
                success = true,
                message = if (confirmed) "Doors locked" else "Lock command sent",
                actionId = txId,
                confirmed = confirmed
            )
        }
    }

    suspend fun unlockVehicle(): CommandResult {
        val vehicle = getSelectedVehicle()
            ?: return CommandResult(false, "Open QuickLink and sign in first.")

        if (store.isDemoMode()) {
            delay(500)
            updateLocalStatus(vehicle) { it.copy(isLocked = false) }
            return CommandResult(true, "Doors unlocked", confirmed = true)
        }

        return runCommand("Unlock") { credentials, token ->
            val txId = api.unlockDoors(credentials, token, vehicle)
            val confirmed = pollIfAvailable(credentials, token, vehicle, txId)
            updateLocalStatus(vehicle) { it.copy(isLocked = false) }
            CommandResult(
                success = true,
                message = if (confirmed) "Doors unlocked" else "Unlock command sent",
                actionId = txId,
                confirmed = confirmed
            )
        }
    }

    /**
     * Starts the vehicle with the requested [options].
     * Hyundai requires doors to be locked before remote start succeeds, so if the car is
     * currently unlocked (or lock state is unknown), this automatically locks the car first,
     * waits for lock completion, and then sends the remote start command.
     */
    suspend fun startVehicle(
        options: ClimateOptions,
        label: String = "Engine",
        onProgress: ((String) -> Unit)? = null
    ): CommandResult {
        val vehicle = getSelectedVehicle()
            ?: return CommandResult(false, "Open QuickLink and sign in first.")
        val tempLabel = options.formattedTemp()

        if (store.isDemoMode()) {
            val wasUnlocked = store.getVehicleStatus(vehicle.regId)?.isLocked != true
            if (wasUnlocked) {
                onProgress?.invoke("Locking doors first...")
                delay(450)
                updateLocalStatus(vehicle) { it.copy(isLocked = true) }
            }
            onProgress?.invoke("Starting ($tempLabel • ${options.durationMinutes}m)...")
            delay(650)
            updateLocalStatus(vehicle) {
                it.copy(
                    isLocked = true,
                    engineRunning = true,
                    climateOn = options.climateOn,
                    targetTempF = options.temperatureF,
                    defrostOn = options.defrost,
                    rearDefrostOn = options.rearWindowAndMirrors,
                    steeringWheelHeatOn = options.steeringWheelHeat
                )
            }
            val msg = if (wasUnlocked) {
                "Locked & $label started ($tempLabel, ${options.durationMinutes}m)"
            } else {
                "$label started ($tempLabel, ${options.durationMinutes}m)"
            }
            return CommandResult(true, msg, confirmed = true)
        }

        return runCommand("Start") { credentials, token ->
            // 1. Always check the latest cloud door-lock status first (fast, does not wake 12V battery)
            onProgress?.invoke("Checking if doors are locked...")
            var currentStatus = store.getVehicleStatus(vehicle.regId)
            runCatching {
                val fetched = api.getVehicleStatus(credentials, token, vehicle, forceRefresh = false)
                store.saveVehicleStatus(vehicle.regId, fetched)
                currentStatus = fetched
            }

            // 2. If doors are unlocked (or lock state unknown), lock first; if already locked, start right away!
            var autoLocked = false
            if (currentStatus?.isLocked != true) {
                onProgress?.invoke("Doors unlocked — locking first...")
                val lockTxId = api.lockDoors(credentials, token, vehicle)
                if (!lockTxId.isNullOrBlank()) {
                    pollIfAvailable(credentials, token, vehicle, lockTxId, maxAttempts = 10)
                } else {
                    delay(3_000L)
                }
                updateLocalStatus(vehicle) { it.copy(isLocked = true) }
                autoLocked = true
            }

            // 3. Start engine immediately with this widget/preset's exact temperature & run timer
            onProgress?.invoke(
                if (autoLocked) "Locked — starting ($tempLabel • ${options.durationMinutes}m)..."
                else "Doors locked — starting ($tempLabel • ${options.durationMinutes}m)..."
            )
            val txId = api.startEngine(credentials, token, vehicle, options)
            val confirmed = pollIfAvailable(credentials, token, vehicle, txId)
            updateLocalStatus(vehicle) {
                it.copy(
                    isLocked = true,
                    engineRunning = true,
                    climateOn = options.climateOn,
                    targetTempF = options.temperatureF,
                    defrostOn = options.defrost,
                    rearDefrostOn = options.rearWindowAndMirrors,
                    steeringWheelHeatOn = options.steeringWheelHeat
                )
            }
            val prefix = if (autoLocked) "Locked & " else ""
            val verb = if (confirmed) "started" else "sent"
            CommandResult(
                success = true,
                message = "$prefix$label $verb ($tempLabel, ${options.durationMinutes}m)",
                actionId = txId,
                confirmed = confirmed
            )
        }
    }

    suspend fun stopVehicle(): CommandResult {
        val vehicle = getSelectedVehicle()
            ?: return CommandResult(false, "Open QuickLink and sign in first.")

        if (store.isDemoMode()) {
            delay(500)
            updateLocalStatus(vehicle) {
                it.copy(engineRunning = false, climateOn = false)
            }
            return CommandResult(true, "Engine stopped", confirmed = true)
        }

        return runCommand("Stop") { credentials, token ->
            val txId = api.stopEngine(credentials, token, vehicle)
            val confirmed = pollIfAvailable(credentials, token, vehicle, txId)
            updateLocalStatus(vehicle) {
                it.copy(engineRunning = false, climateOn = false)
            }
            CommandResult(
                success = true,
                message = if (confirmed) "Engine stopped" else "Stop command sent",
                actionId = txId,
                confirmed = confirmed
            )
        }
    }

    suspend fun hornAndLights(): CommandResult {
        val vehicle = getSelectedVehicle()
            ?: return CommandResult(false, "Open QuickLink and sign in first.")

        if (store.isDemoMode()) {
            delay(450)
            return CommandResult(true, "Horn & lights triggered", confirmed = true)
        }

        return runCommand("Horn & Lights") { credentials, token ->
            val txId = api.startHornAndLights(credentials, token, vehicle)
            val confirmed = pollIfAvailable(credentials, token, vehicle, txId, serviceType = "HORN_AND_LIGHTS")
            CommandResult(
                success = true,
                message = if (confirmed) "Horn & lights active" else "Horn & lights sent",
                actionId = txId,
                confirmed = confirmed,
                serviceType = "HORN_AND_LIGHTS"
            )
        }
    }

    private suspend fun pollIfAvailable(
        credentials: Credentials,
        token: AuthToken,
        vehicle: Vehicle,
        txId: String?,
        serviceType: String = "REMOTE_POLL",
        maxAttempts: Int = 15
    ): Boolean {
        if (txId.isNullOrBlank()) return false
        val status = api.pollActionStatus(
            credentials = credentials,
            token = token,
            vehicle = vehicle,
            transactionId = txId,
            serviceType = serviceType,
            maxAttempts = maxAttempts,
            pollIntervalMs = 2_000L
        )
        if (status == ActionPollStatus.FAILED) {
            throw HyundaiApiException("Vehicle rejected the remote command. Make sure doors/hood are closed and the car is parked.")
        }
        return status == ActionPollStatus.SUCCESS
    }

    private suspend fun runCommand(
        actionLabel: String,
        block: suspend (Credentials, AuthToken) -> CommandResult
    ): CommandResult {
        return try {
            withValidSession(block)
        } catch (e: Exception) {
            CommandResult(
                success = false,
                message = e.message ?: "$actionLabel failed"
            )
        }
    }

    private suspend fun <T> withValidSession(
        block: suspend (Credentials, AuthToken) -> T
    ): T {
        val credentials = store.getCredentials()
            ?: throw IllegalStateException("Please sign in with your MyHyundai account first.")
        var token = ensureFreshToken(credentials, forceRefresh = false)
        return try {
            block(credentials, token)
        } catch (_: SessionExpiredException) {
            token = ensureFreshToken(credentials, forceRefresh = true)
            block(credentials, token)
        }
    }

    private suspend fun ensureFreshToken(
        credentials: Credentials,
        forceRefresh: Boolean
    ): AuthToken = authMutex.withLock {
        val cached = store.getToken()
        if (!forceRefresh && cached != null && !cached.isExpired()) {
            return@withLock cached
        }
        val refreshed = api.refreshAccessToken(credentials, cached?.refreshToken)
        store.saveToken(refreshed)
        refreshed
    }

    private fun updateLocalStatus(vehicle: Vehicle, transform: (VehicleStatus) -> VehicleStatus) {
        val current = store.getVehicleStatus(vehicle.regId) ?: VehicleStatus()
        val updated = transform(current).copy(fetchedAtEpochMs = System.currentTimeMillis())
        store.saveVehicleStatus(vehicle.regId, updated)
    }

    companion object {
        @Volatile
        private var instance: BlueLinkRepository? = null

        fun getInstance(context: Context): BlueLinkRepository {
            return instance ?: synchronized(this) {
                instance ?: BlueLinkRepository(
                    context = context.applicationContext,
                    store = SecurePreferencesStore(context.applicationContext)
                ).also { instance = it }
            }
        }
    }
}
