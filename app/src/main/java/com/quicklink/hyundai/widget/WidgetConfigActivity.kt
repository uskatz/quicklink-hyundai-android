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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import com.quicklink.hyundai.model.ClimateOptions
import com.quicklink.hyundai.model.DefaultPresets
import com.quicklink.hyundai.model.FavoritePreset
import com.quicklink.hyundai.model.QuickActionType
import com.quicklink.hyundai.model.SeatLevel
import com.quicklink.hyundai.model.WidgetConfig
import com.quicklink.hyundai.model.WidgetKind
import com.quicklink.hyundai.model.WidgetSlot
import com.quicklink.hyundai.ui.theme.BorderLight
import com.quicklink.hyundai.ui.theme.BrandBlue
import com.quicklink.hyundai.ui.theme.CanvasLight
import com.quicklink.hyundai.ui.theme.ColdAccent
import com.quicklink.hyundai.ui.theme.HotAccent
import com.quicklink.hyundai.ui.theme.QuickLinkTheme
import com.quicklink.hyundai.ui.theme.SurfaceWhite
import com.quicklink.hyundai.ui.theme.TextPrimary
import com.quicklink.hyundai.ui.theme.TextSecondary
import com.quicklink.hyundai.ui.theme.parseHexColor
import kotlin.math.roundToInt

/**
 * Launched by Android when placing or reconfiguring any QuickLink widget from the launcher.
 * Supports full per-widget temperature (62–82°F) and run timer (1–10 min) setup for Hot & Cold widgets.
 */
class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )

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
            HotStartWidgetProvider::class.java.name -> WidgetKind.CLIMATE_HOT
            ColdStartWidgetProvider::class.java.name -> WidgetKind.CLIMATE_COLD
            QuickControlBarWidgetProvider::class.java.name -> WidgetKind.CONTROL_BAR
            VehicleDashboardWidgetProvider::class.java.name -> WidgetKind.DASHBOARD_CARD
            else -> WidgetKind.SINGLE_BUTTON
        }

        val repo = BlueLinkRepository.getInstance(this)
        val existing = repo.store.getWidgetConfig(appWidgetId) ?: WidgetUpdater.defaultConfig(appWidgetId, kind)
        val favorites = repo.getFavorites()

        setContent {
            QuickLinkTheme {
                if (kind == WidgetKind.CLIMATE_HOT || kind == WidgetKind.CLIMATE_COLD) {
                    ClimateWidgetConfigureScreen(
                        isHot = kind == WidgetKind.CLIMATE_HOT,
                        initialSlot = existing.slots.firstOrNull()
                            ?: WidgetUpdater.defaultConfig(appWidgetId, kind).slots.first(),
                        onSave = { slot ->
                            val config = existing.copy(
                                appWidgetId = appWidgetId,
                                kind = kind,
                                title = slot.customLabel ?: if (kind == WidgetKind.CLIMATE_HOT) "Hot Start" else "Cold Start",
                                slots = listOf(slot)
                            )
                            repo.store.saveWidgetConfig(config)
                            WidgetUpdater.updateWidget(this, appWidgetManager, appWidgetId, kind)
                            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
                            finish()
                        }
                    )
                } else {
                    GeneralWidgetConfigureScreen(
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
                            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
                            finish()
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClimateWidgetConfigureScreen(
    isHot: Boolean,
    initialSlot: WidgetSlot,
    onSave: (WidgetSlot) -> Unit
) {
    val baseClimate = initialSlot.customClimate
        ?: if (isHot) DefaultPresets.hotClimate() else DefaultPresets.coldClimate()
    val accent = if (isHot) HotAccent else ColdAccent

    var label by remember { mutableStateOf(initialSlot.customLabel ?: if (isHot) "Hot Start" else "Cold Start") }
    var tempF by remember { mutableIntStateOf(baseClimate.temperatureF) }
    var duration by remember { mutableIntStateOf(baseClimate.durationMinutes) }
    var defrost by remember { mutableStateOf(baseClimate.defrost) }
    var rearHeat by remember { mutableStateOf(baseClimate.rearWindowAndMirrors) }
    var wheelHeat by remember { mutableStateOf(baseClimate.steeringWheelHeat) }
    var driverSeat by remember { mutableStateOf(baseClimate.driverSeat) }

    Scaffold(containerColor = CanvasLight) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (isHot) "Configure Hot Start Widget" else "Configure Cold Start Widget",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "Set the default temperature & run timer for this widget. You can also adjust °F and timer directly on the widget anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SurfaceWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderLight, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Widget Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Temperature: ${tempF}°F", color = TextPrimary, fontWeight = FontWeight.Bold)
                    Slider(
                        value = tempF.toFloat(),
                        onValueChange = { tempF = it.roundToInt().coerceIn(62, 82) },
                        valueRange = 62f..82f,
                        steps = 19,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                    )

                    Text("Engine Run Timer: $duration min", color = TextPrimary, fontWeight = FontWeight.Bold)
                    Slider(
                        value = duration.toFloat(),
                        onValueChange = { duration = it.roundToInt().coerceIn(1, 10) },
                        valueRange = 1f..10f,
                        steps = 8,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = defrost, onClick = { defrost = !defrost }, label = { Text("Front Defrost") })
                        FilterChip(selected = rearHeat, onClick = { rearHeat = !rearHeat }, label = { Text("Rear & Mirrors") })
                        FilterChip(selected = wheelHeat, onClick = { wheelHeat = !wheelHeat }, label = { Text("Heated Wheel") })
                    }

                    Text("Driver Seat", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(SeatLevel.OFF, SeatLevel.LOW_COOL, SeatLevel.HIGH_COOL, SeatLevel.LOW_HEAT, SeatLevel.HIGH_HEAT).forEach { lvl ->
                            FilterChip(
                                selected = driverSeat == lvl,
                                onClick = { driverSeat = lvl },
                                label = { Text(lvl.label, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val climate = ClimateOptions(
                        temperatureF = tempF,
                        climateOn = true,
                        defrost = defrost,
                        rearWindowAndMirrors = rearHeat,
                        steeringWheelHeat = wheelHeat,
                        driverSeat = driverSeat,
                        passengerSeat = SeatLevel.OFF,
                        durationMinutes = duration
                    )
                    onSave(
                        WidgetSlot(
                            actionType = if (isHot) QuickActionType.START_HOT else QuickActionType.START_COLD,
                            customLabel = label.trim().ifBlank { if (isHot) "Hot Start" else "Cold Start" },
                            accentHex = if (isHot) "#EA580C" else "#0284C7",
                            customClimate = climate
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text("Save Widget", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeneralWidgetConfigureScreen(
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
    val colorChoices = listOf("#0066FF", "#059669", "#EA580C", "#0284C7", "#7C3AED", "#DC2626", "#D97706")

    Scaffold(containerColor = CanvasLight) { padding ->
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
                    WidgetKind.SINGLE_BUTTON -> "Configure 1-Tap Button"
                    WidgetKind.CONTROL_BAR -> "Configure Control Bar"
                    else -> "Configure Car Card"
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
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
                color = SurfaceWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderLight, RoundedCornerShape(20.dp))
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
                            QuickActionType.START_COLD,
                            QuickActionType.START_HOT,
                            QuickActionType.START_DEFAULT,
                            QuickActionType.STOP_ENGINE,
                            QuickActionType.HORN_LIGHTS
                        ).forEach { action ->
                            FilterChip(
                                selected = current.actionType == action,
                                onClick = {
                                    slots[activeIndex] = WidgetSlot(
                                        actionType = action,
                                        customLabel = action.defaultLabel,
                                        accentHex = action.defaultAccentHex,
                                        customClimate = when (action) {
                                            QuickActionType.START_HOT -> DefaultPresets.hotClimate()
                                            QuickActionType.START_COLD -> DefaultPresets.coldClimate()
                                            else -> null
                                        }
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
                                        accentHex = fav.accentHex,
                                        customClimate = fav.climate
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
                                        color = if (activeHex.equals(hex, ignoreCase = true)) TextPrimary else Color.Transparent,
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

            Spacer(Modifier.height(6.dp))

            Button(
                onClick = { onSave(slots.toList()) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text("Save Widget", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}
