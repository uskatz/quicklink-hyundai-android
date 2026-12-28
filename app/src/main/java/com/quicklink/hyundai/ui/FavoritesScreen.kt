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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quicklink.hyundai.model.ClimateOptions
import com.quicklink.hyundai.model.FavoritePreset
import com.quicklink.hyundai.model.SeatLevel
import com.quicklink.hyundai.ui.theme.AmberWarm
import com.quicklink.hyundai.ui.theme.Crimson
import com.quicklink.hyundai.ui.theme.Emerald
import com.quicklink.hyundai.ui.theme.IceBlue
import com.quicklink.hyundai.ui.theme.NavyOutline
import com.quicklink.hyundai.ui.theme.NavySurface
import com.quicklink.hyundai.ui.theme.NavySurfaceElevated
import com.quicklink.hyundai.ui.theme.TextPrimary
import com.quicklink.hyundai.ui.theme.TextSecondary
import com.quicklink.hyundai.ui.theme.VioletAccent
import com.quicklink.hyundai.ui.theme.parseHexColor
import kotlin.math.roundToInt

fun favoriteIcon(iconKey: String): ImageVector = when (iconKey) {
    "flame" -> Icons.Rounded.LocalFireDepartment
    "snowflake" -> Icons.Rounded.AcUnit
    "sun" -> Icons.Rounded.WbSunny
    "bolt" -> Icons.Rounded.Bolt
    else -> Icons.Rounded.DirectionsCar
}

@Composable
fun FavoritesScreen(
    favorites: List<FavoritePreset>,
    activeCommandId: String?,
    onRunFavorite: (FavoritePreset) -> Unit,
    onSaveFavorite: (FavoritePreset) -> Unit,
    onDeleteFavorite: (String) -> Unit,
    onPinFavoriteWidget: (FavoritePreset) -> Unit
) {
    var editingPreset by remember { mutableStateOf<FavoritePreset?>(null) }
    var creatingNew by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Favorites",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "1-tap remote start presets & home screen buttons",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Button(
                    onClick = { creatingNew = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IceBlue,
                        contentColor = Color(0xFF041C2C)
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (favorites.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = NavySurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NavyOutline, RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No favorites yet", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Create a preset like \"Winter Warm-Up\" or \"Summer Cool\" for 1-tap start.",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        items(favorites, key = { it.id }) { preset ->
            val accent = parseHexColor(preset.accentHex)
            val isRunningThis = activeCommandId == "fav:${preset.id}"

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NavySurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = favoriteIcon(preset.iconKey),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = preset.climate.summary(),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        IconButton(onClick = { editingPreset = preset }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = TextSecondary)
                        }
                        IconButton(onClick = { onDeleteFavorite(preset.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Crimson.copy(alpha = 0.85f))
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onRunFavorite(preset) },
                            enabled = activeCommandId == null,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = Color(0xFF041422)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isRunningThis) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF041422)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Starting...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Start Now", fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = { onPinFavoriteWidget(preset) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Widget")
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }

    if (creatingNew) {
        FavoriteEditorDialog(
            initial = FavoritePreset(name = "", climate = ClimateOptions()),
            isNew = true,
            onDismiss = { creatingNew = false },
            onSave = {
                onSaveFavorite(it)
                creatingNew = false
            }
        )
    }

    editingPreset?.let { preset ->
        FavoriteEditorDialog(
            initial = preset,
            isNew = false,
            onDismiss = { editingPreset = null },
            onSave = {
                onSaveFavorite(it)
                editingPreset = null
            }
        )
    }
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

    val colorChoices = listOf("#F97316", "#0EA5E9", "#10B981", "#8B5CF6", "#EAB308", "#EF4444")
    val iconChoices = listOf("flame" to "Heat", "snowflake" to "Cool", "bolt" to "Quick", "sun" to "Warm", "car" to "Car")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavySurface,
        title = {
            Text(
                text = if (isNew) "New Favorite Preset" else "Edit Favorite",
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
                    label = { Text("Preset Name") },
                    placeholder = { Text("e.g. Morning Warm-Up") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Temperature: ${tempF}°F", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Slider(
                    value = tempF.toFloat(),
                    onValueChange = { tempF = it.roundToInt() },
                    valueRange = 62f..82f,
                    steps = 19,
                    colors = SliderDefaults.colors(thumbColor = IceBlue, activeTrackColor = IceBlue)
                )

                Text("Engine Run Time", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10).forEach { mins ->
                        FilterChip(
                            selected = duration == mins,
                            onClick = { duration = mins },
                            label = { Text("$mins min") }
                        )
                    }
                }

                Text("Climate Toggles", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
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
                        label = { Text("Steering Wheel") }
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

                Text("Icon & Color", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    iconChoices.forEach { (key, label) ->
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavySurfaceElevated
                            )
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
                                    width = if (accentHex == hex) 3.dp else 0.dp,
                                    color = if (accentHex == hex) Color.White else Color.Transparent,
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
                colors = ButtonDefaults.buttonColors(containerColor = IceBlue, contentColor = Color(0xFF041C2C))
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
