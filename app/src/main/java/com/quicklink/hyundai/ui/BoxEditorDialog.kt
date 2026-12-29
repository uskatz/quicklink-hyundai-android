package com.quicklink.hyundai.ui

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
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.quicklink.hyundai.model.BoxActionType
import com.quicklink.hyundai.model.BoxColorPalette
import com.quicklink.hyundai.model.BoxFontStyle
import com.quicklink.hyundai.model.BoxSize
import com.quicklink.hyundai.model.ClimateOptions
import com.quicklink.hyundai.model.DashboardBox
import com.quicklink.hyundai.model.DefaultPresets
import com.quicklink.hyundai.model.SeatLevel
import com.quicklink.hyundai.model.TempScale
import com.quicklink.hyundai.ui.theme.BorderLight
import com.quicklink.hyundai.ui.theme.BrandBlue
import com.quicklink.hyundai.ui.theme.SurfaceWhite
import com.quicklink.hyundai.ui.theme.TextPrimary
import com.quicklink.hyundai.ui.theme.TextSecondary
import com.quicklink.hyundai.ui.theme.parseHexColor
import kotlin.math.roundToInt

fun boxActionIcon(action: BoxActionType): ImageVector = when (action) {
    BoxActionType.START_HOT -> Icons.Rounded.LocalFireDepartment
    BoxActionType.START_COLD -> Icons.Rounded.AcUnit
    BoxActionType.START_CUSTOM -> Icons.Rounded.PowerSettingsNew
    BoxActionType.STOP_ENGINE -> Icons.Rounded.StopCircle
    BoxActionType.LOCK -> Icons.Rounded.Lock
    BoxActionType.UNLOCK -> Icons.Rounded.LockOpen
    BoxActionType.HORN_LIGHTS -> Icons.Rounded.Campaign
    BoxActionType.CAR_STATUS -> Icons.Rounded.DirectionsCar
}

fun defaultPaletteFor(action: BoxActionType): BoxColorPalette = when (action) {
    BoxActionType.START_HOT -> BoxColorPalette.SUNSET_HOT
    BoxActionType.START_COLD -> BoxColorPalette.ARCTIC_COLD
    BoxActionType.START_CUSTOM -> BoxColorPalette.ROYAL_VIOLET
    BoxActionType.STOP_ENGINE -> BoxColorPalette.ROSE_STOP
    BoxActionType.LOCK -> BoxColorPalette.COBALT_BLUE
    BoxActionType.UNLOCK -> BoxColorPalette.MINT_EMERALD
    BoxActionType.HORN_LIGHTS -> BoxColorPalette.CHAMPAGNE_GOLD
    BoxActionType.CAR_STATUS -> BoxColorPalette.FROST_PEARL
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BoxEditorDialog(
    initial: DashboardBox,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (DashboardBox) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var actionType by remember { mutableStateOf(initial.actionType) }
    var size by remember { mutableStateOf(initial.size) }
    var palette by remember { mutableStateOf(initial.palette) }
    var fontStyle by remember { mutableStateOf(initial.fontStyle) }
    var secondaryAction by remember { mutableStateOf(initial.secondaryAction) }
    var showInlineControls by remember { mutableStateOf(initial.showInlineControls) }

    val startClimate = initial.resolvedClimate()
    var tempF by remember { mutableIntStateOf(TempScale.clamp(startClimate.temperatureF)) }
    var duration by remember { mutableIntStateOf(startClimate.durationMinutes.coerceIn(1, 10)) }
    var defrost by remember { mutableStateOf(startClimate.defrost) }
    var rearHeat by remember { mutableStateOf(startClimate.rearWindowAndMirrors) }
    var wheelHeat by remember { mutableStateOf(startClimate.steeringWheelHeat) }
    var driverSeat by remember { mutableStateOf(startClimate.driverSeat) }
    var passengerSeat by remember { mutableStateOf(startClimate.passengerSeat) }

    val primaryColor = parseHexColor(palette.primaryHex)
    val highlightColor = parseHexColor(palette.highlightHex)
    val deepColor = parseHexColor(palette.deepHex)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = {
            Text(
                text = if (isNew) "Add Dashboard Box" else "Customize Box",
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live Glassy 3D Preview
                GlassyBalloonCard(
                    palette = palette,
                    cornerRadius = 22.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            GlassyBalloonText(
                                text = title.ifBlank { actionType.defaultLabel },
                                fontStyle = fontStyle,
                                fontSize = if (fontStyle == BoxFontStyle.HELLO_SCRIPT) 24.sp else 21.sp,
                                primaryColor = primaryColor,
                                highlightColor = highlightColor,
                                deepColor = deepColor
                            )
                            Text(
                                text = buildString {
                                    append(size.label)
                                    if (actionType.isStartAction) {
                                        append(" • ${TempScale.format(tempF)} • ${duration}m")
                                    }
                                    if (secondaryAction != null && (size == BoxSize.BIG || size == BoxSize.WIDE)) {
                                        append(" + ${secondaryAction!!.defaultLabel}")
                                    }
                                },
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(primaryColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(boxActionIcon(actionType), null, tint = primaryColor, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // 1. Choose Function
                Text("1. Function", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BoxActionType.entries.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { candidate ->
                                val candPalette = defaultPaletteFor(candidate)
                                val candColor = parseHexColor(candPalette.primaryHex)
                                val chosen = actionType == candidate
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (chosen) candColor.copy(alpha = 0.12f) else Color(0xFFF8FAFC))
                                        .border(
                                            width = if (chosen) 1.6.dp else 1.dp,
                                            color = if (chosen) candColor else BorderLight,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            actionType = candidate
                                            if (title.isBlank() || BoxActionType.entries.any { it.defaultLabel == title }) {
                                                title = candidate.defaultLabel
                                            }
                                            palette = candPalette
                                            if (candidate == BoxActionType.START_HOT) {
                                                val h = DefaultPresets.hotClimate()
                                                tempF = h.temperatureF; duration = h.durationMinutes
                                                defrost = h.defrost; rearHeat = h.rearWindowAndMirrors
                                                wheelHeat = h.steeringWheelHeat; driverSeat = h.driverSeat
                                                if (isNew) size = BoxSize.BIG
                                            } else if (candidate == BoxActionType.START_COLD) {
                                                val c = DefaultPresets.coldClimate()
                                                tempF = c.temperatureF; duration = c.durationMinutes
                                                defrost = c.defrost; rearHeat = c.rearWindowAndMirrors
                                                wheelHeat = c.steeringWheelHeat; driverSeat = c.driverSeat
                                                if (isNew) size = BoxSize.BIG
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(boxActionIcon(candidate), null, tint = candColor, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = candidate.defaultLabel,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (chosen) {
                                        Icon(Icons.Rounded.CheckCircle, null, tint = candColor, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Box Size
                Text("2. Box Size", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BoxSize.entries.forEach { sz ->
                        FilterChip(
                            selected = size == sz,
                            onClick = { size = sz },
                            label = { Text(sz.label, fontSize = 12.sp) }
                        )
                    }
                }

                // 3. Title & 3D Balloon Font Style
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Box Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("3. Font Style", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BoxFontStyle.entries.forEach { st ->
                        FilterChip(
                            selected = fontStyle == st,
                            onClick = { fontStyle = st },
                            label = { Text(st.label, fontSize = 12.sp) }
                        )
                    }
                }

                // 4. Glass Color Palette
                Text("4. Glass Color", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BoxColorPalette.entries.forEach { pal ->
                        val c = parseHexColor(pal.primaryHex)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (palette == pal) 3.dp else 1.dp,
                                    color = if (palette == pal) TextPrimary else Color.White,
                                    shape = CircleShape
                                )
                                .clickable { palette = pal }
                        )
                    }
                }

                // 5. Climate & Timer Settings (for Start boxes)
                if (actionType.isStartAction) {
                    Text(
                        text = "5. Temperature: ${TempScale.format(tempF)} (${TempScale.describe(tempF)})",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Slider(
                        value = tempF.toFloat(),
                        onValueChange = { tempF = TempScale.clamp(it.roundToInt()) },
                        valueRange = TempScale.LO.toFloat()..TempScale.HI.toFloat(),
                        steps = 21,
                        colors = SliderDefaults.colors(thumbColor = primaryColor, activeTrackColor = primaryColor)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FilterChip(
                            selected = tempF <= TempScale.LO,
                            onClick = { tempF = TempScale.LO },
                            label = { Text("LO (Max Cold)", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = tempF >= TempScale.HI,
                            onClick = { tempF = TempScale.HI },
                            label = { Text("HI (Max Hot)", fontSize = 12.sp) }
                        )
                    }

                    Text("Run Timer: $duration min", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Slider(
                        value = duration.toFloat(),
                        onValueChange = { duration = it.roundToInt().coerceIn(1, 10) },
                        valueRange = 1f..10f,
                        steps = 8,
                        colors = SliderDefaults.colors(thumbColor = primaryColor, activeTrackColor = primaryColor)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 8, 10).forEach { mins ->
                            FilterChip(
                                selected = duration == mins,
                                onClick = { duration = mins },
                                label = { Text("${mins}m", fontSize = 12.sp) }
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = defrost, onClick = { defrost = !defrost }, label = { Text("Front Defrost") })
                        FilterChip(selected = rearHeat, onClick = { rearHeat = !rearHeat }, label = { Text("Rear & Mirrors") })
                        FilterChip(selected = wheelHeat, onClick = { wheelHeat = !wheelHeat }, label = { Text("Heated Wheel") })
                    }

                    Text("Driver Seat", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(SeatLevel.OFF, SeatLevel.LOW_COOL, SeatLevel.HIGH_COOL, SeatLevel.LOW_HEAT, SeatLevel.HIGH_HEAT).forEach { lvl ->
                            FilterChip(
                                selected = driverSeat == lvl,
                                onClick = { driverSeat = lvl },
                                label = { Text(lvl.label, fontSize = 11.sp) }
                            )
                        }
                    }

                    Text("Passenger Seat", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(SeatLevel.OFF, SeatLevel.LOW_COOL, SeatLevel.HIGH_COOL, SeatLevel.LOW_HEAT, SeatLevel.HIGH_HEAT).forEach { lvl ->
                            FilterChip(
                                selected = passengerSeat == lvl,
                                onClick = { passengerSeat = lvl },
                                label = { Text(lvl.label, fontSize = 11.sp) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show −/+ temp & timer on box", color = TextPrimary, fontSize = 13.sp)
                        Switch(checked = showInlineControls, onCheckedChange = { showInlineControls = it })
                    }
                }

                // 6. Optional Secondary Quick Button (for Big / Wide boxes — e.g. Hot Start + Unlock!)
                if (size == BoxSize.BIG || size == BoxSize.WIDE) {
                    Text(
                        text = "Corner Quick Button (optional)",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = secondaryAction == null,
                            onClick = { secondaryAction = null },
                            label = { Text("None", fontSize = 12.sp) }
                        )
                        listOf(
                            BoxActionType.UNLOCK,
                            BoxActionType.LOCK,
                            BoxActionType.STOP_ENGINE,
                            BoxActionType.HORN_LIGHTS
                        ).forEach { sec ->
                            FilterChip(
                                selected = secondaryAction == sec,
                                onClick = { secondaryAction = sec },
                                label = { Text(sec.defaultLabel, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val savedClimate = if (actionType.isStartAction) {
                        ClimateOptions(
                            temperatureF = tempF,
                            climateOn = true,
                            defrost = defrost,
                            rearWindowAndMirrors = rearHeat,
                            steeringWheelHeat = wheelHeat,
                            driverSeat = driverSeat,
                            passengerSeat = passengerSeat,
                            durationMinutes = duration
                        )
                    } else null

                    onSave(
                        initial.copy(
                            title = title.trim().ifBlank { actionType.defaultLabel },
                            actionType = actionType,
                            size = size,
                            palette = palette,
                            fontStyle = fontStyle,
                            climate = savedClimate,
                            secondaryAction = if (size == BoxSize.BIG || size == BoxSize.WIDE) secondaryAction else null,
                            showInlineControls = showInlineControls
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Color.White)
            ) {
                Text("Save Box", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
