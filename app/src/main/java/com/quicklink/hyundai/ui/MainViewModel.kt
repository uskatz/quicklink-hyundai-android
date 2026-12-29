package com.quicklink.hyundai.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.quicklink.hyundai.data.BlueLinkRepository
import com.quicklink.hyundai.model.BoxActionType
import com.quicklink.hyundai.model.CommandResult
import com.quicklink.hyundai.model.DashboardBox
import com.quicklink.hyundai.model.TempScale
import com.quicklink.hyundai.model.Vehicle
import com.quicklink.hyundai.model.VehicleStatus
import com.quicklink.hyundai.widget.QuickLinkLauncherWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val isSignedIn: Boolean = false,
    val isDemoMode: Boolean = false,
    val vehicles: List<Vehicle> = emptyList(),
    val selectedVehicle: Vehicle? = null,
    val status: VehicleStatus? = null,
    val dashboardBoxes: List<DashboardBox> = emptyList(),
    val isSigningIn: Boolean = false,
    val authError: String? = null,
    val isRefreshingStatus: Boolean = false,
    val activeCommandId: String? = null,
    val activeCommandLabel: String? = null,
    val bannerMessage: String? = null,
    val bannerIsError: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = BlueLinkRepository.getInstance(application)
    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        if (_uiState.value.isSignedIn) {
            refreshStatus(forceRefresh = false)
        }
    }

    private fun loadInitialState(): MainUiState {
        val selected = repo.getSelectedVehicle()
        return MainUiState(
            isSignedIn = repo.isSignedIn(),
            isDemoMode = repo.isDemoMode(),
            vehicles = repo.getVehicles(),
            selectedVehicle = selected,
            status = repo.getCachedStatus(selected),
            dashboardBoxes = repo.getDashboardBoxes()
        )
    }

    fun syncFromStorage() {
        val selected = repo.getSelectedVehicle()
        _uiState.update {
            it.copy(
                isSignedIn = repo.isSignedIn(),
                isDemoMode = repo.isDemoMode(),
                vehicles = repo.getVehicles(),
                selectedVehicle = selected,
                status = repo.getCachedStatus(selected),
                dashboardBoxes = repo.getDashboardBoxes()
            )
        }
    }

    fun signIn(email: String, password: String, pin: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSigningIn = true, authError = null) }
            val result = repo.signIn(email, password, pin)
            result.fold(
                onSuccess = { vehicles ->
                    val primary = repo.getSelectedVehicle() ?: vehicles.firstOrNull()
                    _uiState.update {
                        it.copy(
                            isSigningIn = false,
                            isSignedIn = true,
                            isDemoMode = false,
                            vehicles = vehicles,
                            selectedVehicle = primary,
                            status = repo.getCachedStatus(primary),
                            dashboardBoxes = repo.getDashboardBoxes(),
                            bannerMessage = "Connected to Hyundai Blue Link",
                            bannerIsError = false
                        )
                    }
                    QuickLinkLauncherWidgetProvider.refreshAll(getApplication())
                    autoClearBanner()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSigningIn = false,
                            authError = error.message ?: "Sign in failed. Check your email, password, and PIN."
                        )
                    }
                }
            )
        }
    }

    fun startDemoMode() {
        val vehicle = repo.startDemoMode()
        _uiState.update {
            it.copy(
                isSignedIn = true,
                isDemoMode = true,
                authError = null,
                vehicles = listOf(vehicle),
                selectedVehicle = vehicle,
                status = repo.getCachedStatus(vehicle),
                dashboardBoxes = repo.getDashboardBoxes(),
                bannerMessage = "Demo Mode ready — customize any box or tap to test!",
                bannerIsError = false
            )
        }
        QuickLinkLauncherWidgetProvider.refreshAll(getApplication())
        autoClearBanner()
    }

    fun signOut() {
        repo.signOut()
        _uiState.update {
            MainUiState(
                isSignedIn = false,
                isDemoMode = false,
                dashboardBoxes = repo.getDashboardBoxes()
            )
        }
        QuickLinkLauncherWidgetProvider.refreshAll(getApplication())
    }

    fun selectVehicle(regId: String) {
        repo.selectVehicle(regId)
        val selected = repo.getSelectedVehicle()
        _uiState.update {
            it.copy(
                selectedVehicle = selected,
                status = repo.getCachedStatus(selected)
            )
        }
        QuickLinkLauncherWidgetProvider.refreshAll(getApplication())
        refreshStatus(forceRefresh = false)
    }

    fun refreshStatus(forceRefresh: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingStatus = true) }
            val result = repo.refreshStatus(forceRefresh)
            result.fold(
                onSuccess = { status ->
                    _uiState.update {
                        it.copy(
                            isRefreshingStatus = false,
                            status = status,
                            bannerMessage = if (forceRefresh) "Live car status updated" else it.bannerMessage,
                            bannerIsError = false
                        )
                    }
                    QuickLinkLauncherWidgetProvider.refreshAll(getApplication())
                    if (forceRefresh) autoClearBanner()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isRefreshingStatus = false,
                            bannerMessage = if (forceRefresh) err.message ?: "Could not refresh status" else it.bannerMessage,
                            bannerIsError = forceRefresh
                        )
                    }
                    if (forceRefresh) autoClearBanner()
                }
            )
        }
    }

    fun runBoxAction(box: DashboardBox, runSecondary: Boolean = false) {
        val action = if (runSecondary && box.secondaryAction != null) box.secondaryAction else box.actionType
        val commandKey = if (runSecondary) "${box.id}:sec" else box.id

        when (action) {
            BoxActionType.CAR_STATUS -> refreshStatus(forceRefresh = true)
            BoxActionType.LOCK -> runVehicleAction(commandKey, "Locking doors...") { repo.lockVehicle() }
            BoxActionType.UNLOCK -> runVehicleAction(commandKey, "Unlocking doors...") { repo.unlockVehicle() }
            BoxActionType.STOP_ENGINE -> runVehicleAction(commandKey, "Stopping engine...") { repo.stopVehicle() }
            BoxActionType.HORN_LIGHTS -> runVehicleAction(commandKey, "Triggering horn & lights...") { repo.hornAndLights() }
            BoxActionType.START_HOT,
            BoxActionType.START_COLD,
            BoxActionType.START_CUSTOM -> {
                val climate = box.resolvedClimate(repo.getActiveClimateOptions())
                val label = box.title.ifBlank { action.defaultLabel }
                runVehicleAction(commandKey, "Starting $label (${climate.formattedTemp()})...") { onProgress ->
                    repo.startVehicle(climate, label, onProgress)
                }
            }
        }
    }

    fun adjustBoxTemp(boxId: String, delta: Int) {
        val updated = _uiState.value.dashboardBoxes.map { box ->
            if (box.id == boxId) {
                val base = box.resolvedClimate(repo.getActiveClimateOptions())
                box.copy(climate = base.copy(temperatureF = TempScale.clamp(base.temperatureF + delta)))
            } else {
                box
            }
        }
        persistBoxes(updated)
    }

    fun cycleBoxTimer(boxId: String) {
        val steps = listOf(3, 5, 8, 10)
        val updated = _uiState.value.dashboardBoxes.map { box ->
            if (box.id == boxId) {
                val base = box.resolvedClimate(repo.getActiveClimateOptions())
                val next = steps.firstOrNull { it > base.durationMinutes } ?: steps.first()
                box.copy(climate = base.copy(durationMinutes = next))
            } else {
                box
            }
        }
        persistBoxes(updated)
    }

    fun saveBox(box: DashboardBox) {
        val current = _uiState.value.dashboardBoxes.toMutableList()
        val existingIdx = current.indexOfFirst { it.id == box.id }
        if (existingIdx >= 0) {
            current[existingIdx] = box
        } else {
            current.add(0, box)
        }
        persistBoxes(current)
        showBanner("Saved \"${box.title}\"")
    }

    fun deleteBox(boxId: String) {
        val updated = _uiState.value.dashboardBoxes.filterNot { it.id == boxId }
        persistBoxes(updated)
        showBanner("Box removed")
    }

    fun moveBox(boxId: String, delta: Int) {
        val list = _uiState.value.dashboardBoxes.toMutableList()
        val idx = list.indexOfFirst { it.id == boxId }
        if (idx < 0) return
        val target = (idx + delta).coerceIn(0, list.lastIndex)
        if (target == idx) return
        val item = list.removeAt(idx)
        list.add(target, item)
        persistBoxes(list)
    }

    fun cycleBoxSize(boxId: String) {
        val updated = _uiState.value.dashboardBoxes.map { box ->
            if (box.id == boxId) box.copy(size = box.size.next()) else box
        }
        persistBoxes(updated)
    }

    fun resetDashboard() {
        val defaults = repo.resetDashboardBoxes()
        _uiState.update { it.copy(dashboardBoxes = defaults) }
        showBanner("Dashboard reset to default boxes")
    }

    fun showBanner(message: String, isError: Boolean = false) {
        _uiState.update { it.copy(bannerMessage = message, bannerIsError = isError) }
        autoClearBanner()
    }

    private fun persistBoxes(boxes: List<DashboardBox>) {
        repo.saveDashboardBoxes(boxes)
        _uiState.update { it.copy(dashboardBoxes = boxes) }
    }

    private fun runVehicleAction(
        commandId: String,
        progressLabel: String,
        action: suspend ((String) -> Unit) -> CommandResult
    ) {
        if (_uiState.value.activeCommandId != null) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    activeCommandId = commandId,
                    activeCommandLabel = progressLabel,
                    bannerMessage = null
                )
            }
            val result = action { stepMessage ->
                _uiState.update { it.copy(activeCommandLabel = stepMessage) }
            }
            _uiState.update {
                it.copy(
                    activeCommandId = null,
                    activeCommandLabel = null,
                    status = repo.getCachedStatus(it.selectedVehicle),
                    bannerMessage = result.message,
                    bannerIsError = !result.success
                )
            }
            QuickLinkLauncherWidgetProvider.refreshAll(getApplication())
            autoClearBanner()
        }
    }

    private fun autoClearBanner() {
        viewModelScope.launch {
            delay(4_500)
            _uiState.update { it.copy(bannerMessage = null) }
        }
    }
}
