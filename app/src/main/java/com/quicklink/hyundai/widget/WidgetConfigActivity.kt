package com.quicklink.hyundai.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quicklink.hyundai.data.BlueLinkRepository
import com.quicklink.hyundai.model.DefaultPresets
import com.quicklink.hyundai.model.FavoritePreset
import com.quicklink.hyundai.model.QuickActionType
import com.quicklink.hyundai.model.WidgetConfig
import com.quicklink.hyundai.model.WidgetKind
import com.quicklink.hyundai.model.WidgetSlot
import com.quicklink.hyundai.ui.theme.IceBlue
import com.quicklink.hyundai.ui.theme.NavyCanvas
import com.quicklink.hyundai.ui.theme.NavyOutline
import com.quicklink.hyundai.ui.theme.NavySurface
import com.quicklink.hyundai.ui.theme.QuickLinkTheme
import com.quicklink.hyundai.ui.theme.TextPrimary
import com.quicklink.hyundai.ui.theme.TextSecondary
import com.quicklink.hyundai.ui.theme.parseHexColor

/**
 * Launched by the Android launcher whenever a user places or reconfigures a QuickLink widget.
 */
class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setResult(RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val appWidgetManager = AppWidgetManager.getInstance(this)
        val providerInfo = appWidgetManager.getAppWidgetInfo(appWidgetId)
        val kind = when (providerInfo?.provider?.className) {
            QuickControlBarWidgetProvider::class.java.name -> WidgetKind.CONTROL_BAR
            VehicleDashboardWidgetProvider::class.java.name -> WidgetKind.DASHBOARD_CARD
            else -> WidgetKind.SINGLE_BUTTON
        }

        val repo = BlueLinkRepository.getInstance(this)
        val existing = repo.store.getWidgetConfig(appWidgetId) ?: WidgetUpdater.defaultConfig(appWidgetId, kind)
        val favorites = repo.getFavorites()

        setContent {
            QuickLinkTheme {
                WidgetConfigureScreen(
                    kind = kind,
                    initialConfig = existing,
                    favorites = favorites,
                    onSave = { finalSlots ->
                        val config = existing.copy(
                            appWidgetId = appWidgetId,
                            kind = kind,
                            title = repo.getSelectedVehicle()?.nickname ?: "QuickLink",
                            slots = finalSlots
                        )
                        repo.store.saveWidgetConfig(config)
                        WidgetUpdater.updateWidget(this, appWidgetManager, appWidgetId, kind)

                        val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        setResult(RESULT_OK, resultValue)
                        finish()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WidgetConfigureScreen(
    kind: WidgetKind,
    initialConfig: WidgetConfig,
    favorites: List<FavoritePreset>,
    onSave: (List<WidgetSlot>) -> Unit
) {
    val isSingle = kind == WidgetKind.SINGLE_BUTTON
    val initialSlots = if (isSingle) {
        listOf(initialConfig.slots.firstOrNull() ?: WidgetSlot(QuickActionType.UNLOCK))
    } else {
        val base = initialConfig.slots.take(4).toMutableList()
        val defaults = DefaultPresets.defaultControlBarSlots()
        while (base.size < 4) base.add(defaults[base.size])
        base
    }

    val slots = remember { mutableStateListOf<WidgetSlot>().apply { addAll(initialSlots) } }
    var activeIndex by remember { mutableIntStateOf(0) }
    var labelInput by remember { mutableStateOf(slots[0].resolveLabel(favorites)) }
    val colorChoices = listOf("#3B82F6", "#10B981", "#F97316", "#8B5CF6", "#EF4444", "#EAB308", "#0EA5E9")

    Scaffold(containerColor = NavyCanvas) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = when (kind) {
                    WidgetKind.SINGLE_BUTTON -> "Configure 1-Tap Widget"
                    WidgetKind.CONTROL_BAR -> "Configure Control Bar"
                    WidgetKind.DASHBOARD_CARD -> "Configure Car Command Card"
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "Pick which Hyundai action or Favorite runs when you tap this widget.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            if (!isSingle) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    for (idx in 0 until 4) {
                        FilterChip(
                            selected = activeIndex == idx,
                            onClick = {
                                activeIndex = idx
                                labelInput = slots[idx].resolveLabel(favorites)
                            },
                            label = { Text("Btn ${idx + 1}", fontSize = 12.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NavySurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyOutline, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val current = slots[activeIndex]
                    Text(
                        text = if (isSingle) "Choose Action" else "Action for Button #${activeIndex + 1}",
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            QuickActionType.LOCK,
                            QuickActionType.UNLOCK,
                            QuickActionType.START_DEFAULT,
                            QuickActionType.STOP_ENGINE,
                            QuickActionType.HORN_LIGHTS,
                            QuickActionType.REFRESH
                        ).forEach { action ->
                            FilterChip(
                                selected = current.actionType == action,
                                onClick = {
                                    slots[activeIndex] = WidgetSlot(
                                        actionType = action,
                                        customLabel = action.defaultLabel,
                                        accentHex = action.defaultAccentHex
                                    )
                                    labelInput = action.defaultLabel
                                },
                                label = { Text(action.defaultLabel) }
                            )
                        }

                        favorites.forEach { fav ->
                            FilterChip(
                                selected = current.actionType == QuickActionType.START_FAVORITE && current.favoriteId == fav.id,
                                onClick = {
                                    slots[activeIndex] = WidgetSlot(
                                        actionType = QuickActionType.START_FAVORITE,
                                        favoriteId = fav.id,
                                        customLabel = fav.name,
                                        accentHex = fav.accentHex
                                    )
                                    labelInput = fav.name
                                },
                                label = { Text("★ ${fav.name}") }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = labelInput,
                        onValueChange = {
                            labelInput = it
                            slots[activeIndex] = slots[activeIndex].copy(customLabel = it)
                        },
                        label = { Text("Button Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Accent Color", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val activeHex = slots[activeIndex].resolveAccentHex(favorites)
                        colorChoices.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(
                                        width = if (activeHex.equals(hex, ignoreCase = true)) 3.dp else 0.dp,
                                        color = if (activeHex.equals(hex, ignoreCase = true)) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        slots[activeIndex] = slots[activeIndex].copy(accentHex = hex)
                                    }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = { onSave(slots.toList()) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IceBlue, contentColor = Color(0xFF041C2C)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text("Save Widget", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}
