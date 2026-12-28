package com.quicklink.hyundai.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quicklink.hyundai.MainActivity
import com.quicklink.hyundai.data.BlueLinkRepository
import com.quicklink.hyundai.model.CommandResult
import com.quicklink.hyundai.model.QuickActionType
import com.quicklink.hyundai.model.WidgetKind
import com.quicklink.hyundai.model.WidgetSlot
import com.quicklink.hyundai.ui.actionIcon
import com.quicklink.hyundai.ui.theme.BorderLight
import com.quicklink.hyundai.ui.theme.BrandBlue
import com.quicklink.hyundai.ui.theme.Crimson
import com.quicklink.hyundai.ui.theme.CrimsonSoft
import com.quicklink.hyundai.ui.theme.Emerald
import com.quicklink.hyundai.ui.theme.EmeraldSoft
import com.quicklink.hyundai.ui.theme.QuickLinkTheme
import com.quicklink.hyundai.ui.theme.SurfaceWhite
import com.quicklink.hyundai.ui.theme.TextPrimary
import com.quicklink.hyundai.ui.theme.TextSecondary
import com.quicklink.hyundai.ui.theme.parseHexColor
import kotlinx.coroutines.delay

/**
 * Lightweight translucent bottom-sheet overlay launched directly by Home Screen widget taps
 * via [PendingIntent.getActivity]. Running in foreground guarantees immediate network execution
 * on every Android version/OEM (no Doze, no background broadcast/WorkManager blocks), displays
 * live step-by-step status (e.g. "Checking doors..." -> "Locking doors..." -> "Starting..."),
 * and auto-dismisses cleanly back to the home screen once finished.
 */
class WidgetRunActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )

        val appWidgetId = intent.getIntExtra(
            WidgetActionReceiver.EXTRA_WIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val slotIndex = intent.getIntExtra(WidgetActionReceiver.EXTRA_SLOT_INDEX, 0)
        val kindName = intent.getStringExtra(WidgetActionReceiver.EXTRA_WIDGET_KIND)
            ?: WidgetKind.SINGLE_BUTTON.name
        val actionName = intent.getStringExtra(WidgetActionReceiver.EXTRA_ACTION_TYPE)
            ?: QuickActionType.UNLOCK.name
        val favoriteId = intent.getStringExtra(WidgetActionReceiver.EXTRA_FAVORITE_ID)
        val customLabel = intent.getStringExtra(WidgetActionReceiver.EXTRA_CUSTOM_LABEL)

        val kind = runCatching { WidgetKind.valueOf(kindName) }.getOrDefault(WidgetKind.SINGLE_BUTTON)
        val actionType = runCatching { QuickActionType.valueOf(actionName) }.getOrDefault(QuickActionType.UNLOCK)

        val repo = BlueLinkRepository.getInstance(this)
        val savedSlot = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID && slotIndex in 0..3) {
            repo.store.getWidgetConfig(appWidgetId)?.slots?.getOrNull(slotIndex)
        } else {
            null
        }
        val slot = savedSlot ?: WidgetSlot(
            actionType = actionType,
            favoriteId = favoriteId,
            customLabel = customLabel
        )
        val favorites = repo.getFavorites()
        val displayTitle = slot.resolveLabel(favorites)
        val accentHex = slot.resolveAccentHex(favorites)

        setContent {
            QuickLinkTheme {
                WidgetRunOverlay(
                    title = displayTitle,
                    actionType = slot.actionType,
                    accentColor = parseHexColor(accentHex),
                    subtitle = slot.customClimate?.let { "${it.formattedTemp()} • ${it.durationMinutes} min" },
                    isSignedIn = repo.isSignedIn(),
                    executeCommand = { onProgress ->
                        updateWidgetStatus(repo, appWidgetId, kind, isBusy = true, statusText = "Running...")
                        val result = try {
                            repo.executeSlot(slot) { step ->
                                onProgress(step)
                                updateWidgetStatus(repo, appWidgetId, kind, isBusy = true, statusText = step)
                            }
                        } catch (e: Exception) {
                            CommandResult(false, e.message ?: "Command failed")
                        }
                        val badge = if (result.success) "✓ ${result.message}" else "✕ ${result.message}"
                        updateWidgetStatus(repo, appWidgetId, kind, isBusy = false, statusText = badge)
                        WidgetUpdater.refreshAllWidgets(this@WidgetRunActivity)
                        result
                    },
                    onOpenApp = {
                        startActivity(
                            Intent(this, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            }
                        )
                        finish()
                    },
                    onDismiss = {
                        // Clear transient widget text once user dismisses or finishes
                        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            val current = repo.store.getWidgetConfig(appWidgetId)
                            if (current != null && !current.isBusy) {
                                repo.store.saveWidgetConfig(current.copy(lastStatusText = null))
                                WidgetUpdater.updateWidget(
                                    this@WidgetRunActivity,
                                    AppWidgetManager.getInstance(this@WidgetRunActivity),
                                    appWidgetId,
                                    kind
                                )
                            }
                        }
                        finish()
                    }
                )
            }
        }
    }

    private fun updateWidgetStatus(
        repo: BlueLinkRepository,
        appWidgetId: Int,
        kind: WidgetKind,
        isBusy: Boolean,
        statusText: String?
    ) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val current = repo.store.getWidgetConfig(appWidgetId) ?: WidgetUpdater.defaultConfig(appWidgetId, kind)
        repo.store.saveWidgetConfig(
            current.copy(
                isBusy = isBusy,
                lastStatusText = statusText,
                lastStatusAtEpochMs = System.currentTimeMillis()
            )
        )
        WidgetUpdater.updateWidget(this, AppWidgetManager.getInstance(this), appWidgetId, kind)
    }
}

@Composable
private fun WidgetRunOverlay(
    title: String,
    actionType: QuickActionType,
    accentColor: Color,
    subtitle: String?,
    isSignedIn: Boolean,
    executeCommand: suspend ((String) -> Unit) -> CommandResult,
    onOpenApp: () -> Unit,
    onDismiss: () -> Unit
) {
    var retryKey by remember { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(true) }
    var statusText by remember { mutableStateOf("Connecting to Hyundai...") }
    var result by remember { mutableStateOf<CommandResult?>(null) }

    LaunchedEffect(retryKey) {
        if (!isSignedIn) {
            isRunning = false
            result = CommandResult(false, "Please open QuickLink and sign in (or enable Demo Mode) first.")
            return@LaunchedEffect
        }
        isRunning = true
        result = null
        statusText = "Connecting to Hyundai..."
        val res = executeCommand { step -> statusText = step }
        result = res
        isRunning = false
        if (res.success) {
            delay(1_800L)
            onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = { if (!isRunning) onDismiss() }
            )
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SurfaceWhite,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BorderLight, RoundedCornerShape(24.dp))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val iconBg = when {
                        isRunning -> accentColor.copy(alpha = 0.14f)
                        result?.success == true -> EmeraldSoft
                        else -> CrimsonSoft
                    }
                    val iconTint = when {
                        isRunning -> accentColor
                        result?.success == true -> Emerald
                        else -> Crimson
                    }

                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(iconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            isRunning -> CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = accentColor
                            )
                            result?.success == true -> Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Emerald,
                                modifier = Modifier.size(26.dp)
                            )
                            else -> Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = Crimson,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = actionIcon(actionType),
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (subtitle != null) "$title • $subtitle" else title,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (isRunning) statusText else (result?.message ?: ""),
                            color = when {
                                isRunning -> accentColor
                                result?.success == true -> Emerald
                                else -> Crimson
                            },
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        )
                    }
                }

                if (!isRunning && result?.success != true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Close", color = TextSecondary)
                        }
                        if (isSignedIn) {
                            Button(
                                onClick = { retryKey++ },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Color.White),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Retry", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = onOpenApp,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Color.White),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Open QuickLink", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
