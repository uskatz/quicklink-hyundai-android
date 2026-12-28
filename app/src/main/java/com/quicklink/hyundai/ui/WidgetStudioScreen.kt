package com.quicklink.hyundai.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quicklink.hyundai.model.ClimateOptions
import com.quicklink.hyundai.model.DefaultPresets
import com.quicklink.hyundai.model.FavoritePreset
import com.quicklink.hyundai.model.QuickActionType
import com.quicklink.hyundai.model.SeatLevel
import com.quicklink.hyundai.model.TempScale
import com.quicklink.hyundai.model.Vehicle
import com.quicklink.hyundai.model.VehicleStatus
import com.quicklink.hyundai.model.WidgetConfig
import com.quicklink.hyundai.model.WidgetKind
import com.quicklink.hyundai.model.WidgetSlot
import com.quicklink.hyundai.ui.theme.BorderLight
import com.quicklink.hyundai.ui.theme.BrandBlue
import com.quicklink.hyundai.ui.theme.BrandBlueSoft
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
import com.quicklink.hyundai.ui.theme.SurfaceSubtle
import com.quicklink.hyundai.ui.theme.SurfaceWhite
import com.quicklink.hyundai.ui.theme.TextPrimary
import com.quicklink.hyundai.ui.theme.TextSecondary
import com.quicklink.hyundai.ui.theme.parseHexColor
import kotlin.math.roundToInt

fun actionIcon(actionType: QuickActionType): ImageVector = when (actionType) {
    QuickActionType.LOCK -> Icons.Rounded.Lock
    QuickActionType.UNLOCK -> Icons.Rounded.LockOpen
    QuickActionType.START_HOT -> Icons.Rounded.LocalFireDepartment
    QuickActionType.START_COLD -> Icons.Rounded.AcUnit
    QuickActionType.START_DEFAULT -> Icons.Rounded.PowerSettingsNew
    QuickActionType.START_FAVORITE -> Icons.Rounded.Star
    QuickActionType.STOP_ENGINE -> Icons.Rounded.StopCircle
    QuickActionType.HORN_LIGHTS -> Icons.Rounded.Campaign
    QuickActionType.REFRESH -> Icons.Rounded.Refresh
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetStudioScreen(
    vehicle: Vehicle?,
    status: VehicleStatus?,
    favorites: List<FavoritePreset>,
    onRequestPinWidget: (WidgetConfig) -> Unit
) {
    // Full LO (61) -> 62..82 -> HI (83) range for Cold & Hot widgets
    var coldTemp by remember { mutableIntStateOf(TempScale.LO) }
    var coldMinutes by remember { mutableIntStateOf(10) }
    var coldSeatCool by remember { mutableStateOf(true) }

    var hotTemp by remember { mutableIntStateOf(TempScale.HI) }
    var hotMinutes by remember { mutableIntStateOf(10) }
    var hotDefrost by remember { mutableStateOf(true) }
    var hotWheelAndSeat by remember { mutableStateOf(true) }

    // 4-Button Bar / Car Card customization
    var multiKind by remember { mutableStateOf(WidgetKind.CONTROL_BAR) }
    val multiSlots = remember {
        mutableStateListOf<WidgetSlot>().apply {
            addAll(DefaultPresets.defaultControlBarSlots())
        }
    }
    var selectedSlotIndex by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Home Screen Widgets",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Set any temperature from LO (Max Cold) to HI (Max Hot) and run time. Start widgets automatically lock your car first if unlocked.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // 1. Cold Start Widget Builder Card (Full LO..HI range)
        item {
            ClimateWidgetBuilderCard(
                title = "Cold Start Widget",
                subtitle = "Auto-locks if unlocked • adjust LO–HI & timer right on the widget",
                icon = Icons.Rounded.AcUnit,
                accent = ColdAccent,
                softBg = ColdSoft,
                borderColor = ColdBorder,
                tempF = coldTemp,
                onTempChange = { coldTemp = TempScale.clamp(it) },
                durationMinutes = coldMinutes,
                onDurationChange = { coldMinutes = it.coerceIn(1, 10) },
                extraChips = {
                    FilterChip(
                        selected = coldSeatCool,
                        onClick = { coldSeatCool = !coldSeatCool },
                        label = { Text("Cooled Driver Seat") }
                    )
                },
                pinButtonText = "Add Cold Widget to Home Screen",
                onPin = {
                    val climate = ClimateOptions(
                        temperatureF = coldTemp,
                        climateOn = true,
                        defrost = false,
                        rearWindowAndMirrors = false,
                        steeringWheelHeat = false,
                        driverSeat = if (coldSeatCool) SeatLevel.HIGH_COOL else SeatLevel.OFF,
                        passengerSeat = SeatLevel.OFF,
                        durationMinutes = coldMinutes
                    )
                    onRequestPinWidget(
                        WidgetConfig(
                            appWidgetId = -1,
                            kind = WidgetKind.CLIMATE_COLD,
                            title = "Cold Start",
                            slots = listOf(
                                WidgetSlot(
                                    actionType = QuickActionType.START_COLD,
                                    customLabel = "Cold Start",
                                    accentHex = "#0284C7",
                                    customClimate = climate
                                )
                            )
                        )
                    )
                }
            )
        }

        // 2. Hot Start Widget Builder Card (Full LO..HI range)
        item {
            ClimateWidgetBuilderCard(
                title = "Hot Start Widget",
                subtitle = "Auto-locks if unlocked • adjust LO–HI & timer right on the widget",
                icon = Icons.Rounded.LocalFireDepartment,
                accent = HotAccent,
                softBg = HotSoft,
                borderColor = HotBorder,
                tempF = hotTemp,
                onTempChange = { hotTemp = TempScale.clamp(it) },
                durationMinutes = hotMinutes,
                onDurationChange = { hotMinutes = it.coerceIn(1, 10) },
                extraChips = {
                    FilterChip(
                        selected = hotDefrost,
                        onClick = { hotDefrost = !hotDefrost },
                        label = { Text("Front & Rear Defrost") }
                    )
                    FilterChip(
                        selected = hotWheelAndSeat,
                        onClick = { hotWheelAndSeat = !hotWheelAndSeat },
                        label = { Text("Wheel & Seat Heat") }
                    )
                },
                pinButtonText = "Add Hot Widget to Home Screen",
                onPin = {
                    val climate = ClimateOptions(
                        temperatureF = hotTemp,
                        climateOn = true,
                        defrost = hotDefrost,
                        rearWindowAndMirrors = hotDefrost,
                        steeringWheelHeat = hotWheelAndSeat,
                        driverSeat = if (hotWheelAndSeat) SeatLevel.HIGH_HEAT else SeatLevel.OFF,
                        passengerSeat = SeatLevel.OFF,
                        durationMinutes = hotMinutes
                    )
                    onRequestPinWidget(
                        WidgetConfig(
                            appWidgetId = -1,
                            kind = WidgetKind.CLIMATE_HOT,
                            title = "Hot Start",
                            slots = listOf(
                                WidgetSlot(
                                    actionType = QuickActionType.START_HOT,
                                    customLabel = "Hot Start",
                                    accentHex = "#EA580C",
                                    customClimate = climate
                                )
                            )
                        )
                    )
                }
            )
        }

        // 3. Visual App-Style 1-Tap Action Widget Cards (Lock, Unlock, Stop, Horn)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SurfaceWhite,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderLight, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "1-Tap Function Widgets",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Tap any function card below to add it as a 1-tap home screen widget:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        WidgetFunctionPickerTile(
                            title = "Lock Car",
                            subtitle = "1-tap lock doors",
                            icon = Icons.Rounded.Lock,
                            accent = BrandBlue,
                            softBg = BrandBlueSoft,
                            selected = false,
                            onClick = {
                                onRequestPinWidget(
                                    WidgetConfig(
                                        appWidgetId = -1,
                                        kind = WidgetKind.SINGLE_BUTTON,
                                        title = "Lock",
                                        slots = listOf(WidgetSlot(QuickActionType.LOCK, customLabel = "Lock"))
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        WidgetFunctionPickerTile(
                            title = "Unlock Car",
                            subtitle = "1-tap unlock doors",
                            icon = Icons.Rounded.LockOpen,
                            accent = Emerald,
                            softBg = EmeraldSoft,
                            selected = false,
                            onClick = {
                                onRequestPinWidget(
                                    WidgetConfig(
                                        appWidgetId = -1,
                                        kind = WidgetKind.SINGLE_BUTTON,
                                        title = "Unlock",
                                        slots = listOf(WidgetSlot(QuickActionType.UNLOCK, customLabel = "Unlock"))
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        WidgetFunctionPickerTile(
                            title = "Stop Car",
                            subtitle = "Turn off engine",
                            icon = Icons.Rounded.StopCircle,
                            accent = Crimson,
                            softBg = CrimsonSoft,
                            selected = false,
                            onClick = {
                                onRequestPinWidget(
                                    WidgetConfig(
                                        appWidgetId = -1,
                                        kind = WidgetKind.SINGLE_BUTTON,
                                        title = "Stop Car",
                                        slots = listOf(WidgetSlot(QuickActionType.STOP_ENGINE, customLabel = "Stop Car"))
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        WidgetFunctionPickerTile(
                            title = "Horn & Lights",
                            subtitle = "Find parked car",
                            icon = Icons.Rounded.Campaign,
                            accent = GoldAccent,
                            softBg = GoldSoft,
                            selected = false,
                            onClick = {
                                onRequestPinWidget(
                                    WidgetConfig(
                                        appWidgetId = -1,
                                        kind = WidgetKind.SINGLE_BUTTON,
                                        title = "Horn & Lights",
                                        slots = listOf(WidgetSlot(QuickActionType.HORN_LIGHTS, customLabel = "Horn"))
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 4. Multi-Button Control Bar & Car Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SurfaceWhite,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderLight, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "4-Button Bar & Car Card",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = multiKind == WidgetKind.CONTROL_BAR,
                            onClick = { multiKind = WidgetKind.CONTROL_BAR },
                            label = { Text("4-Button Bar (4×1)") }
                        )
                        FilterChip(
                            selected = multiKind == WidgetKind.DASHBOARD_CARD,
                            onClick = { multiKind = WidgetKind.DASHBOARD_CARD },
                            label = { Text("Car Card (4×2)") }
                        )
                    }

                    // Live preview of the 4-slot widget
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceSubtle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BorderLight, RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (multiKind == WidgetKind.DASHBOARD_CARD) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.DirectionsCar, null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            vehicle?.nickname ?: "My Hyundai",
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                    val lockLabel = if (status?.isLocked == false) "Unlocked" else "Locked"
                                    Text(lockLabel, color = TextSecondary, fontSize = 11.sp)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                multiSlots.forEachIndexed { idx, slot ->
                                    val accent = parseHexColor(slot.resolveAccentHex(favorites))
                                    val selected = idx == selectedSlotIndex
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(SurfaceWhite)
                                            .border(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) accent else BorderLight,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable { selectedSlotIndex = idx }
                                            .padding(vertical = 10.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(actionIcon(slot.actionType), null, tint = accent, modifier = Modifier.size(19.dp))
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = slot.resolveLabel(favorites),
                                            color = TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Tap a button above, then choose what Slot #${selectedSlotIndex + 1} does:",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandBlue
                    )

                    val slotOptions = listOf(
                        WidgetSlot(QuickActionType.LOCK),
                        WidgetSlot(QuickActionType.UNLOCK),
                        WidgetSlot(
                            QuickActionType.START_COLD,
                            customLabel = "Cold ${TempScale.formatShort(coldTemp)}",
                            customClimate = DefaultPresets.coldClimate(coldTemp, coldMinutes)
                        ),
                        WidgetSlot(
                            QuickActionType.START_HOT,
                            customLabel = "Hot ${TempScale.formatShort(hotTemp)}",
                            customClimate = DefaultPresets.hotClimate(hotTemp, hotMinutes)
                        ),
                        WidgetSlot(QuickActionType.STOP_ENGINE),
                        WidgetSlot(QuickActionType.HORN_LIGHTS)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        slotOptions.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { candidate ->
                                    val accent = parseHexColor(candidate.resolveAccentHex(favorites))
                                    val isChosen = multiSlots[selectedSlotIndex].actionType == candidate.actionType
                                    WidgetFunctionPickerTile(
                                        title = candidate.resolveLabel(favorites),
                                        subtitle = when (candidate.actionType) {
                                            QuickActionType.START_COLD -> "${TempScale.format(coldTemp)} • ${coldMinutes}m"
                                            QuickActionType.START_HOT -> "${TempScale.format(hotTemp)} • ${hotMinutes}m"
                                            QuickActionType.LOCK -> "Lock doors"
                                            QuickActionType.UNLOCK -> "Unlock doors"
                                            QuickActionType.STOP_ENGINE -> "Turn off engine"
                                            else -> "Find my car"
                                        },
                                        icon = actionIcon(candidate.actionType),
                                        accent = accent,
                                        softBg = accent.copy(alpha = 0.12f),
                                        selected = isChosen,
                                        onClick = { multiSlots[selectedSlotIndex] = candidate },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onRequestPinWidget(
                                WidgetConfig(
                                    appWidgetId = -1,
                                    kind = multiKind,
                                    title = vehicle?.nickname ?: "QuickLink",
                                    slots = multiSlots.toList()
                                )
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add to Home Screen", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
fun WidgetFunctionPickerTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    softBg: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) softBg.copy(alpha = 0.7f) else SurfaceWhite,
        modifier = modifier
            .border(
                width = if (selected) 1.8.dp else 1.dp,
                color = if (selected) accent else BorderLight,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) SurfaceWhite else softBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(Icons.Rounded.CheckCircle, null, tint = accent, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClimateWidgetBuilderCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    softBg: Color,
    borderColor: Color,
    tempF: Int,
    onTempChange: (Int) -> Unit,
    durationMinutes: Int,
    onDurationChange: (Int) -> Unit,
    extraChips: @Composable () -> Unit,
    pinButtonText: String,
    onPin: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SurfaceWhite,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, borderColor, RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(softBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(23.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(subtitle, color = TextSecondary, fontSize = 12.sp)
                }
            }

            // Live Home Screen Widget Preview
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = softBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceWhite,
                            modifier = Modifier.border(1.dp, borderColor, RoundedCornerShape(10.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Timer, null, tint = accent, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${durationMinutes} min", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = { onTempChange(tempF - 1) },
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(SurfaceWhite)
                                    .border(1.dp, borderColor, CircleShape)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Cooler", tint = accent, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = TempScale.format(tempF),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary
                            )
                            IconButton(
                                onClick = { onTempChange(tempF + 1) },
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(SurfaceWhite)
                                    .border(1.dp, borderColor, CircleShape)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Warmer", tint = accent, modifier = Modifier.size(16.dp))
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accent
                        ) {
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

            // Full Temperature Range Slider (LO -> 62..82 -> HI) + Quick LO / HI buttons
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Temperature: ${TempScale.format(tempF)}",
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = TempScale.describe(tempF),
                        color = accent,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
                Slider(
                    value = TempScale.clamp(tempF).toFloat(),
                    onValueChange = { onTempChange(it.roundToInt()) },
                    valueRange = TempScale.LO.toFloat()..TempScale.HI.toFloat(),
                    steps = 21,
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = SurfaceSubtle
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FilterChip(
                        selected = tempF <= TempScale.LO,
                        onClick = { onTempChange(TempScale.LO) },
                        label = { Text("LO (Max Cold)", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = tempF >= TempScale.HI,
                        onClick = { onTempChange(TempScale.HI) },
                        label = { Text("HI (Max Hot)", fontSize = 12.sp) }
                    )
                }
            }

            // Per-widget run duration chips
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Timer:", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                listOf(3, 5, 8, 10).forEach { mins ->
                    FilterChip(
                        selected = durationMinutes == mins,
                        onClick = { onDurationChange(mins) },
                        label = { Text("${mins}m", fontSize = 12.sp) }
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                extraChips()
            }

            Button(
                onClick = onPin,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text(pinButtonText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}
