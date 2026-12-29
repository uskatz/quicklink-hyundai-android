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
import com.quicklink.hyundai.widget.QuickLinkLauncherWidgetProvider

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
                        onRunBoxAction = viewModel::runBoxAction,
                        onAdjustBoxTemp = viewModel::adjustBoxTemp,
                        onCycleBoxTimer = viewModel::cycleBoxTimer,
                        onSaveBox = viewModel::saveBox,
                        onDeleteBox = viewModel::deleteBox,
                        onMoveBox = viewModel::moveBox,
                        onCycleBoxSize = viewModel::cycleBoxSize,
                        onResetDashboard = viewModel::resetDashboard,
                        onPinLauncherWidget = {
                            val (ok, msg) = QuickLinkLauncherWidgetProvider.requestPin(this)
                            viewModel.showBanner(msg, isError = !ok)
                            window.decorView.postDelayed(
                                { QuickLinkLauncherWidgetProvider.refreshAll(applicationContext) },
                                2_000L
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
        QuickLinkLauncherWidgetProvider.refreshAll(this)
    }
}
