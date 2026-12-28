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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quicklink.hyundai.data.BlueLinkRepository
import com.quicklink.hyundai.model.ClimateOptions
import com.quicklink.hyundai.model.DefaultPresets
import com.quicklink.hyundai.model.FavoritePreset
import com.quicklink.hyundai.model.QuickActionType
import com.quicklink.hyundai.model.SeatLevel
import com.quicklink.hyundai.model.TempScale
import com.quicklink.hyundai.model.WidgetConfig
import com.quicklink.hyundai.model.WidgetKind
import com.quicklink.hyundai.model.WidgetSlot
import com.quicklink.hyundai.ui.WidgetFunctionPickerTile
import com.quicklink.hyundai.ui.actionIcon
import com.quicklink.hyundai.ui.favoriteIcon
import com.quicklink.hyundai.ui.theme.BorderLight
import com.quicklink.hyundai.ui.theme.BrandBlue
import com.quicklink.hyundai.ui.theme.BrandBlueSoft
import com.quicklink.hyundai.ui.theme.CanvasLight
import com.quicklink.hyundai.ui.theme.ColdAccent
import com.quicklink.hyundai.ui.theme.ColdBorder
import com.quicklink.hyundai.ui.theme.ColdSoft
import com.quicklink.hyundai.ui.theme.Crimson
import com.quicklink.hyundai.ui.theme.CrimsonSoft
import com.quicklink.hyundai.ui.theme.Emerald
import com.quicklink.hyundai.ui.theme.EmeraldSoft
import com.quicklink.hyundai.ui.theme.GoldAccent
import com.quicklink.hyundai.ui.theme.GoldSoft
import com.quicklink.hyundai.ui.theme.HotAccent
import com.quicklink.hyundai.ui.theme.HotBorder
import com.quicklink.hyundai.ui.theme.HotSoft
import com.quicklink.hyundai.ui.theme.QuickLinkTheme
import com.quicklink.hyundai.ui.theme.SurfaceSubtle
import com.quicklink.hyundai.ui.theme.SurfaceWhite
import com.quicklink.hyundai.ui.theme.TextPrimary
import com.quicklink.hyundai.ui.theme.TextSecondary
import com.quicklink.hyundai.ui.theme.parseHexColor
import kotlin.math.roundToInt

/**
 * Visual, app-matching widget configurator opened when placing a widget from Android's widget picker
 * or tapping a climate widget's header on the home screen.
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
                    VisualWidgetConfigureScreen(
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
    val softBg = if (isHot) HotSoft else ColdSoft
    val borderColor = if (isHot) HotBorder else ColdBorder

    var label by remember { mutableStateOf(initialSlot.customLabel ?: if (isHot) "Hot Start" else "Cold Start") }
    var tempF by remember { mutableIntStateOf(TempScale.clamp(baseClimate.temperatureF)) }
    var duration by remember { mutableIntStateOf(baseClimate.durationMinutes.coerceIn(1, 10)) }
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
                text = if (isHot) "Hot Start Widget" else "Cold Start Widget",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "Choose any temperature from LO (Max Cold) to HI (Max Hot) and engine timer. Auto-locks your car first if unlocked.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            // Live Widget Preview
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = softBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.2.dp, borderColor, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isHot) Icons.Rounded.LocalFireDepartment else Icons.Rounded.AcUnit,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = label.ifBlank { if (isHot) "Hot Start" else "Cold Start" },
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceWhite,
                            modifier = Modifier.border(1.dp, borderColor, RoundedCornerShape(10.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Timer, null, tint = accent, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("$duration min", color = accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(
                                onClick = { tempF = TempScale.clamp(tempF - 1) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(SurfaceWhite)
                                    .border(1.dp, borderColor, CircleShape)
                            ) {
                                Icon(Icons.Rounded.Remove, null, tint = accent, modifier = Modifier.size(17.dp))
                            }
                            Text(
                                text = TempScale.format(tempF),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary
                            )
                            IconButton(
                                onClick = { tempF = TempScale.clamp(tempF + 1) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(SurfaceWhite)
                                    .border(1.dp, borderColor, CircleShape)
                            ) {
                                Icon(Icons.Rounded.Add, null, tint = accent, modifier = Modifier.size(17.dp))
                            }
                        }
                        Surface(shape = RoundedCornerShape(12.dp), color = accent) {
                            Text(
                                text = "Start",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Temperature: ${TempScale.format(tempF)}", color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text(TempScale.describe(tempF), color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Slider(
                        value = tempF.toFloat(),
                        onValueChange = { tempF = TempScale.clamp(it.roundToInt()) },
                        valueRange = TempScale.LO.toFloat()..TempScale.HI.toFloat(),
                        steps = 21,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = SurfaceSubtle)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FilterChip(
                            selected = tempF <= TempScale.LO,
                            onClick = { tempF = TempScale.LO },
                            label = { Text("LO (Max Cold)") }
                        )
                        FilterChip(
                            selected = tempF >= TempScale.HI,
                            onClick = { tempF = TempScale.HI },
                            label = { Text("HI (Max Hot)") }
                        )
                    }

                    Text("Engine Run Timer: $duration min", color = TextPrimary, fontWeight = FontWeight.Bold)
                    Slider(
                        value = duration.toFloat(),
                        onValueChange = { duration = it.roundToInt().coerceIn(1, 10) },
                        valueRange = 1f..10f,
                        steps = 8,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = SurfaceSubtle)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 8, 10).forEach { mins ->
                            FilterChip(
                                selected = duration == mins,
                                onClick = { duration = mins },
                                label = { Text("${mins}m") }
                            )
                        }
                    }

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

@Composable
private fun VisualWidgetConfigureScreen(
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
    val currentSlot = slots[activeIndex]
    var labelInput by remember { mutableStateOf(currentSlot.resolveLabel(favorites)) }

    val isStartAction = currentSlot.actionType in setOf(
        QuickActionType.START_HOT,
        QuickActionType.START_COLD,
        QuickActionType.START_DEFAULT,
        QuickActionType.START_FAVORITE
    )

    fun selectSlot(newSlot: WidgetSlot) {
        slots[activeIndex] = newSlot
        labelInput = newSlot.resolveLabel(favorites)
    }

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
                    WidgetKind.SINGLE_BUTTON -> "Choose Widget Function"
                    WidgetKind.CONTROL_BAR -> "Customize Control Bar"
                    else -> "Customize Car Card"
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = if (isSingle) {
                    "Pick any Hyundai control below — looks and works just like inside QuickLink."
                } else {
                    "Tap any of the 4 widget slots below, then choose which function it runs."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            // Live Visual Preview at the top
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceSubtle,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderLight, RoundedCornerShape(20.dp))
            ) {
                if (isSingle) {
                    val slot = slots[0]
                    val accent = parseHexColor(slot.resolveAccentHex(favorites))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = SurfaceWhite,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .size(width = 148.dp, height = 98.dp)
                                .border(1.2.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(actionIcon(slot.actionType), null, tint = accent, modifier = Modifier.size(26.dp))
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = slot.resolveLabel(favorites),
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = slot.customClimate?.let { "${it.formattedTemp()} • ${it.durationMinutes}m" } ?: "Tap to run",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        slots.forEachIndexed { idx, slot ->
                            val accent = parseHexColor(slot.resolveAccentHex(favorites))
                            val selected = idx == activeIndex
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(SurfaceWhite)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) accent else BorderLight,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        activeIndex = idx
                                        labelInput = slot.resolveLabel(favorites)
                                    }
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(actionIcon(slot.actionType), null, tint = accent, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = slot.resolveLabel(favorites),
                                    color = TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // App-Style Visual Function Picker Cards
            Text(
                text = if (isSingle) "Select Function" else "Select Function for Button #${activeIndex + 1}",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    WidgetFunctionPickerTile(
                        title = "Hot Start",
                        subtitle = "Auto-lock & heat",
                        icon = Icons.Rounded.LocalFireDepartment,
                        accent = HotAccent,
                        softBg = HotSoft,
                        selected = currentSlot.actionType == QuickActionType.START_HOT,
                        onClick = {
                            selectSlot(
                                WidgetSlot(
                                    actionType = QuickActionType.START_HOT,
                                    customLabel = "Hot Start",
                                    accentHex = "#EA580C",
                                    customClimate = DefaultPresets.hotClimate()
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    WidgetFunctionPickerTile(
                        title = "Cold Start",
                        subtitle = "Auto-lock & A/C",
                        icon = Icons.Rounded.AcUnit,
                        accent = ColdAccent,
                        softBg = ColdSoft,
                        selected = currentSlot.actionType == QuickActionType.START_COLD,
                        onClick = {
                            selectSlot(
                                WidgetSlot(
                                    actionType = QuickActionType.START_COLD,
                                    customLabel = "Cold Start",
                                    accentHex = "#0284C7",
                                    customClimate = DefaultPresets.coldClimate()
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    WidgetFunctionPickerTile(
                        title = "Lock Doors",
                        subtitle = "Secure car",
                        icon = Icons.Rounded.Lock,
                        accent = BrandBlue,
                        softBg = BrandBlueSoft,
                        selected = currentSlot.actionType == QuickActionType.LOCK,
                        onClick = {
                            selectSlot(WidgetSlot(QuickActionType.LOCK, customLabel = "Lock", accentHex = "#2563EB"))
                        },
                        modifier = Modifier.weight(1f)
                    )
                    WidgetFunctionPickerTile(
                        title = "Unlock Doors",
                        subtitle = "Open car",
                        icon = Icons.Rounded.LockOpen,
                        accent = Emerald,
                        softBg = EmeraldSoft,
                        selected = currentSlot.actionType == QuickActionType.UNLOCK,
                        onClick = {
                            selectSlot(WidgetSlot(QuickActionType.UNLOCK, customLabel = "Unlock", accentHex = "#059669"))
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    WidgetFunctionPickerTile(
                        title = "Stop Engine",
                        subtitle = "Turn car off",
                        icon = Icons.Rounded.StopCircle,
                        accent = Crimson,
                        softBg = CrimsonSoft,
                        selected = currentSlot.actionType == QuickActionType.STOP_ENGINE,
                        onClick = {
                            selectSlot(WidgetSlot(QuickActionType.STOP_ENGINE, customLabel = "Stop", accentHex = "#DC2626"))
                        },
                        modifier = Modifier.weight(1f)
                    )
                    WidgetFunctionPickerTile(
                        title = "Horn & Lights",
                        subtitle = "Find my car",
                        icon = Icons.Rounded.Campaign,
                        accent = GoldAccent,
                        softBg = GoldSoft,
                        selected = currentSlot.actionType == QuickActionType.HORN_LIGHTS,
                        onClick = {
                            selectSlot(WidgetSlot(QuickActionType.HORN_LIGHTS, customLabel = "Horn", accentHex = "#D97706"))
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // User Favorites as visual cards too
                if (favorites.isNotEmpty()) {
                    Text("Your Favorites", color = TextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    favorites.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { fav ->
                                val accent = parseHexColor(fav.accentHex)
                                WidgetFunctionPickerTile(
                                    title = fav.name,
                                    subtitle = "${fav.climate.formattedTemp()} • ${fav.climate.durationMinutes}m",
                                    icon = favoriteIcon(fav.iconKey),
                                    accent = accent,
                                    softBg = accent.copy(alpha = 0.12f),
                                    selected = currentSlot.actionType == QuickActionType.START_FAVORITE && currentSlot.favoriteId == fav.id,
                                    onClick = {
                                        selectSlot(
                                            WidgetSlot(
                                                actionType = QuickActionType.START_FAVORITE,
                                                favoriteId = fav.id,
                                                customLabel = fav.name,
                                                accentHex = fav.accentHex,
                                                customClimate = fav.climate
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // If a Start function is selected, show full LO..HI temperature & timer right here!
            if (isStartAction) {
                val baseClimate = currentSlot.customClimate
                    ?: if (currentSlot.actionType == QuickActionType.START_COLD) DefaultPresets.coldClimate() else DefaultPresets.hotClimate()
                val accent = parseHexColor(currentSlot.resolveAccentHex(favorites))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceWhite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderLight, RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Temperature: ${baseClimate.formattedTemp()}", color = TextPrimary, fontWeight = FontWeight.Bold)
                            Text("Timer: ${baseClimate.durationMinutes} min", color = accent, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = TempScale.clamp(baseClimate.temperatureF).toFloat(),
                            onValueChange = { v ->
                                slots[activeIndex] = currentSlot.copy(
                                    customClimate = baseClimate.copy(temperatureF = TempScale.clamp(v.roundToInt()))
                                )
                            },
                            valueRange = TempScale.LO.toFloat()..TempScale.HI.toFloat(),
                            steps = 21,
                            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            FilterChip(
                                selected = baseClimate.temperatureF <= TempScale.LO,
                                onClick = {
                                    slots[activeIndex] = currentSlot.copy(customClimate = baseClimate.copy(temperatureF = TempScale.LO))
                                },
                                label = { Text("LO (Max Cold)") }
                            )
                            FilterChip(
                                selected = baseClimate.temperatureF >= TempScale.HI,
                                onClick = {
                                    slots[activeIndex] = currentSlot.copy(customClimate = baseClimate.copy(temperatureF = TempScale.HI))
                                },
                                label = { Text("HI (Max Hot)") }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3, 5, 8, 10).forEach { mins ->
                                FilterChip(
                                    selected = baseClimate.durationMinutes == mins,
                                    onClick = {
                                        slots[activeIndex] = currentSlot.copy(customClimate = baseClimate.copy(durationMinutes = mins))
                                    },
                                    label = { Text("${mins}m") }
                                )
                            }
                        }
                    }
                }
            }

            // Optional label customization
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderLight, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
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
                }
            }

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
