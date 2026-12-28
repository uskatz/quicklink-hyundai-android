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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quicklink.hyundai.model.ClimateOptions
import com.quicklink.hyundai.model.FavoritePreset
import com.quicklink.hyundai.model.SeatLevel
import com.quicklink.hyundai.ui.theme.BrandBlue
import com.quicklink.hyundai.ui.theme.SurfaceWhite
import com.quicklink.hyundai.ui.theme.TextPrimary
import com.quicklink.hyundai.ui.theme.TextSecondary
import com.quicklink.hyundai.ui.theme.parseHexColor
import kotlin.math.roundToInt

fun favoriteIcon(iconKey: String): ImageVector = when (iconKey) {
    "flame" -> Icons.Rounded.LocalFireDepartment
    "snowflake" -> Icons.Rounded.AcUnit
    "sun" -> Icons.Rounded.WbSunny
    "bolt" -> Icons.Rounded.Bolt
    else -> Icons.Rounded.DirectionsCar
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FavoriteEditorDialog(
    initial: FavoritePreset,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (FavoritePreset) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var iconKey by remember { mutableStateOf(initial.iconKey) }
    var accentHex by remember { mutableStateOf(initial.accentHex) }
    var tempF by remember { mutableIntStateOf(initial.climate.temperatureF) }
    var duration by remember { mutableIntStateOf(initial.climate.durationMinutes) }
    var defrost by remember { mutableStateOf(initial.climate.defrost) }
    var rearHeat by remember { mutableStateOf(initial.climate.rearWindowAndMirrors) }
    var wheelHeat by remember { mutableStateOf(initial.climate.steeringWheelHeat) }
    var driverSeat by remember { mutableStateOf(initial.climate.driverSeat) }
    var passengerSeat by remember { mutableStateOf(initial.climate.passengerSeat) }

    val colorChoices = listOf("#EA580C", "#0284C7", "#059669", "#0066FF", "#7C3AED", "#DC2626")
    val iconChoices = listOf("flame" to "Hot", "snowflake" to "Cold", "bolt" to "Quick", "sun" to "Warm", "car" to "Car")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = {
            Text(
                text = if (isNew) "New Favorite" else "Edit Favorite",
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    placeholder = { Text("e.g. Hot Morning or Cold AC") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    "Temperature: ${com.quicklink.hyundai.model.TempScale.format(tempF)}",
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Slider(
                    value = com.quicklink.hyundai.model.TempScale.clamp(tempF).toFloat(),
                    onValueChange = { tempF = com.quicklink.hyundai.model.TempScale.clamp(it.roundToInt()) },
                    valueRange = com.quicklink.hyundai.model.TempScale.LO.toFloat()..com.quicklink.hyundai.model.TempScale.HI.toFloat(),
                    steps = 21,
                    colors = SliderDefaults.colors(thumbColor = BrandBlue, activeTrackColor = BrandBlue)
                )

                Text("Run Time: $duration min", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 5, 8, 10).forEach { mins ->
                        FilterChip(
                            selected = duration == mins,
                            onClick = { duration = mins },
                            label = { Text("${mins}m") }
                        )
                    }
                }

                Text("Climate Options", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = defrost,
                        onClick = { defrost = !defrost },
                        label = { Text("Front Defrost") }
                    )
                    FilterChip(
                        selected = rearHeat,
                        onClick = { rearHeat = !rearHeat },
                        label = { Text("Rear & Mirrors") }
                    )
                    FilterChip(
                        selected = wheelHeat,
                        onClick = { wheelHeat = !wheelHeat },
                        label = { Text("Heated Wheel") }
                    )
                }

                Text("Driver Seat", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(SeatLevel.OFF, SeatLevel.LOW_COOL, SeatLevel.HIGH_COOL, SeatLevel.LOW_HEAT, SeatLevel.HIGH_HEAT).forEach { level ->
                        FilterChip(
                            selected = driverSeat == level,
                            onClick = { driverSeat = level },
                            label = { Text(level.label, fontSize = 12.sp) }
                        )
                    }
                }

                Text("Passenger Seat", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(SeatLevel.OFF, SeatLevel.LOW_COOL, SeatLevel.HIGH_COOL, SeatLevel.LOW_HEAT, SeatLevel.HIGH_HEAT).forEach { level ->
                        FilterChip(
                            selected = passengerSeat == level,
                            onClick = { passengerSeat = level },
                            label = { Text(level.label, fontSize = 12.sp) }
                        )
                    }
                }

                Text("Style", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    iconChoices.forEach { (key, label) ->
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    colorChoices.forEach { hex ->
                        val c = parseHexColor(hex)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (accentHex.equals(hex, ignoreCase = true)) 3.dp else 0.dp,
                                    color = if (accentHex.equals(hex, ignoreCase = true)) TextPrimary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { accentHex = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim().ifBlank { "${tempF}°F Start" }
                    onSave(
                        initial.copy(
                            name = cleanName,
                            iconKey = iconKey,
                            accentHex = accentHex,
                            climate = ClimateOptions(
                                temperatureF = tempF,
                                climateOn = true,
                                defrost = defrost,
                                rearWindowAndMirrors = rearHeat,
                                steeringWheelHeat = wheelHeat,
                                driverSeat = driverSeat,
                                passengerSeat = passengerSeat,
                                durationMinutes = duration
                            )
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Color.White)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
