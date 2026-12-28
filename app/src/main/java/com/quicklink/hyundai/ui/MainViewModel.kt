package com.quicklink.hyundai.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.quicklink.hyundai.data.BlueLinkRepository
import com.quicklink.hyundai.model.ClimateOptions
import com.quicklink.hyundai.model.CommandResult
import com.quicklink.hyundai.model.FavoritePreset
import com.quicklink.hyundai.model.Vehicle
import com.quicklink.hyundai.model.VehicleStatus
import com.quicklink.hyundai.widget.WidgetUpdater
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
    val climateOptions: ClimateOptions = ClimateOptions(),
    val favorites: List<FavoritePreset> = emptyList(),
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
            climateOptions = repo.getActiveClimateOptions(),
            favorites = repo.getFavorites()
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
                climateOptions = repo.getActiveClimateOptions(),
                favorites = repo.getFavorites()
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
                            favorites = repo.getFavorites(),
                            bannerMessage = "Connected to Hyundai Blue Link",
                            bannerIsError = false
                        )
                    }
                    WidgetUpdater.refreshAllWidgets(getApplication())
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
                favorites = repo.getFavorites(),
                bannerMessage = "Demo Mode active — tap any control or pin a widget to test!",
                bannerIsError = false
            )
        }
        WidgetUpdater.refreshAllWidgets(getApplication())
        autoClearBanner()
    }

    fun signOut() {
        repo.signOut()
        _uiState.update {
            MainUiState(
                isSignedIn = false,
                isDemoMode = false,
                climateOptions = repo.getActiveClimateOptions(),
                favorites = repo.getFavorites()
            )
        }
        WidgetUpdater.refreshAllWidgets(getApplication())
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
        WidgetUpdater.refreshAllWidgets(getApplication())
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
                    WidgetUpdater.refreshAllWidgets(getApplication())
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

    fun lockDoors() = runVehicleAction("lock", "Locking doors...") { repo.lockVehicle() }

    fun unlockDoors() = runVehicleAction("unlock", "Unlocking doors...") { repo.unlockVehicle() }

    fun startWithCurrentClimate() {
        val options = _uiState.value.climateOptions
        runVehicleAction("start", "Starting car (${options.formattedTemp()})...") { onProgress ->
            repo.startVehicle(options, "Engine", onProgress)
        }
    }

    fun stopEngine() = runVehicleAction("stop", "Stopping engine...") { repo.stopVehicle() }

    fun hornAndLights() = runVehicleAction("horn", "Triggering horn & lights...") { repo.hornAndLights() }

    fun runFavorite(preset: FavoritePreset) {
        runVehicleAction("fav:${preset.id}", "Starting ${preset.name}...") { onProgress ->
            repo.startVehicle(preset.climate, preset.name, onProgress)
        }
    }

    fun updateClimate(transform: (ClimateOptions) -> ClimateOptions) {
        val updated = transform(_uiState.value.climateOptions)
        repo.saveActiveClimateOptions(updated)
        _uiState.update { it.copy(climateOptions = updated) }
    }

    fun saveFavorite(preset: FavoritePreset) {
        val updated = repo.saveFavorite(preset)
        _uiState.update {
            it.copy(
                favorites = updated,
                bannerMessage = "Saved favorite \"${preset.name}\"",
                bannerIsError = false
            )
        }
        WidgetUpdater.refreshAllWidgets(getApplication())
        autoClearBanner()
    }

    fun deleteFavorite(presetId: String) {
        val updated = repo.deleteFavorite(presetId)
        _uiState.update {
            it.copy(
                favorites = updated,
                bannerMessage = "Favorite removed",
                bannerIsError = false
            )
        }
        WidgetUpdater.refreshAllWidgets(getApplication())
        autoClearBanner()
    }

    fun showBanner(message: String, isError: Boolean = false) {
        _uiState.update { it.copy(bannerMessage = message, bannerIsError = isError) }
        autoClearBanner()
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerMessage = null, bannerIsError = false) }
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
            WidgetUpdater.refreshAllWidgets(getApplication())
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
