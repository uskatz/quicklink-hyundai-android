package com.quicklink.hyundai

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.quicklink.hyundai.ui.HomeScreen
import com.quicklink.hyundai.ui.LoginScreen
import com.quicklink.hyundai.ui.MainViewModel
import com.quicklink.hyundai.ui.theme.QuickLinkTheme
import com.quicklink.hyundai.widget.WidgetPinHelper

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        setContent {
            QuickLinkTheme {
                val state by viewModel.uiState.collectAsState()
                if (!state.isSignedIn) {
                    LoginScreen(
                        isSigningIn = state.isSigningIn,
                        authError = state.authError,
                        onSignIn = viewModel::signIn,
                        onDemoMode = viewModel::startDemoMode
                    )
                } else {
                    HomeScreen(
                        state = state,
                        onSelectVehicle = viewModel::selectVehicle,
                        onRefreshStatus = viewModel::refreshStatus,
                        onLock = viewModel::lockDoors,
                        onUnlock = viewModel::unlockDoors,
                        onStartCar = viewModel::startWithCurrentClimate,
                        onStopCar = viewModel::stopEngine,
                        onHornLights = viewModel::hornAndLights,
                        onRunFavorite = viewModel::runFavorite,
                        onUpdateClimate = viewModel::updateClimate,
                        onSaveFavorite = viewModel::saveFavorite,
                        onDeleteFavorite = viewModel::deleteFavorite,
                        onRequestPinWidget = { config ->
                            val result = WidgetPinHelper.requestPinWidget(this, config)
                            viewModel.showBanner(result.message, isError = !result.supported)
                            window.decorView.postDelayed(
                                { com.quicklink.hyundai.widget.WidgetUpdater.refreshAllWidgets(applicationContext) },
                                2_500L
                            )
                        },
                        onSignOut = viewModel::signOut
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.syncFromStorage()
        com.quicklink.hyundai.widget.WidgetUpdater.refreshAllWidgets(this)
    }
}
