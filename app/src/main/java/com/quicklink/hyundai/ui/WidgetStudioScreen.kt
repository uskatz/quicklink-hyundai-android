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
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.quicklink.hyundai.model.DefaultPresets
import com.quicklink.hyundai.model.FavoritePreset
import com.quicklink.hyundai.model.QuickActionType
import com.quicklink.hyundai.model.Vehicle
import com.quicklink.hyundai.model.VehicleStatus
import com.quicklink.hyundai.model.WidgetConfig
import com.quicklink.hyundai.model.WidgetKind
import com.quicklink.hyundai.model.WidgetSlot
import com.quicklink.hyundai.ui.theme.IceBlue
import com.quicklink.hyundai.ui.theme.NavyOutline
import com.quicklink.hyundai.ui.theme.NavySurface
import com.quicklink.hyundai.ui.theme.NavySurfaceElevated
import com.quicklink.hyundai.ui.theme.TextPrimary
import com.quicklink.hyundai.ui.theme.TextSecondary
import com.quicklink.hyundai.ui.theme.parseHexColor

fun actionIcon(actionType: QuickActionType): ImageVector = when (actionType) {
    QuickActionType.LOCK -> Icons.Rounded.Lock
    QuickActionType.UNLOCK -> Icons.Rounded.LockOpen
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
    var selectedKind by remember { mutableStateOf(WidgetKind.SINGLE_BUTTON) }
    var singleSlot by remember { mutableStateOf(WidgetSlot(QuickActionType.UNLOCK, customLabel = "Unlock Car")) }
    val multiSlots = remember {
        mutableStateListOf<WidgetSlot>().apply { addAll(DefaultPresets.defaultControlBarSlots()) }
    }
    var editingSlotIndex by remember { mutableIntStateOf(0) }
    var customLabel by remember { mutableStateOf("Unlock Car") }

    val activeSlot = if (selectedKind == WidgetKind.SINGLE_BUTTON) singleSlot else multiSlots[editingSlotIndex]

    fun updateActiveSlot(newSlot: WidgetSlot) {
        if (selectedKind == WidgetKind.SINGLE_BUTTON) {
            singleSlot = newSlot
        } else {
            multiSlots[editingSlotIndex] = newSlot
        }
        customLabel = newSlot.resolveLabel(favorites)
    }

    val colorChoices = listOf("#3B82F6", "#10B981", "#F97316", "#8B5CF6", "#EF4444", "#EAB308", "#0EA5E9")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Quick Widgets",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Build 1-tap home screen buttons — lock, unlock, or start without opening the app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Instant 1-tap presets row for fastest creation
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NavySurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyOutline, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Instant 1-Tap Widgets",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Tap any tile below to immediately pin a ready-to-use home screen button:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val quickTemplates = listOf(
                            WidgetSlot(QuickActionType.LOCK, customLabel = "Lock Car"),
                            WidgetSlot(QuickActionType.UNLOCK, customLabel = "Unlock Car"),
                            WidgetSlot(QuickActionType.START_DEFAULT, customLabel = "Start Car"),
                            WidgetSlot(QuickActionType.STOP_ENGINE, customLabel = "Stop Car")
                        ) + favorites.take(3).map { fav ->
                            WidgetSlot(
                                actionType = QuickActionType.START_FAVORITE,
                                favoriteId = fav.id,
                                customLabel = fav.name,
                                accentHex = fav.accentHex
                            )
                        }

                        quickTemplates.forEach { slot ->
                            val accent = parseHexColor(slot.resolveAccentHex(favorites))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = accent.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        onRequestPinWidget(
                                            WidgetConfig(
                                                appWidgetId = -1,
                                                kind = WidgetKind.SINGLE_BUTTON,
                                                title = slot.resolveLabel(favorites),
                                                slots = listOf(slot)
                                            )
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = actionIcon(slot.actionType),
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = slot.resolveLabel(favorites),
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom Widget Builder
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NavySurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyOutline, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Custom Widget Builder",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    // Step 1: Choose widget layout
                    Text("1. Choose Widget Style", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            WidgetKind.SINGLE_BUTTON to "1-Tap Tile",
                            WidgetKind.CONTROL_BAR to "4-Button Bar",
                            WidgetKind.DASHBOARD_CARD to "Car Card"
                        ).forEach { (kind, label) ->
                            FilterChip(
                                selected = selectedKind == kind,
                                onClick = {
                                    selectedKind = kind
                                    customLabel = if (kind == WidgetKind.SINGLE_BUTTON) {
                                        singleSlot.resolveLabel(favorites)
                                    } else {
                                        multiSlots[editingSlotIndex].resolveLabel(favorites)
                                    }
                                },
                                label = { Text(label, fontSize = 12.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Live Widget Preview
                    Text("Live Preview", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                    WidgetLivePreview(
                        kind = selectedKind,
                        vehicleName = vehicle?.nickname ?: "My Hyundai",
                        status = status,
                        slots = if (selectedKind == WidgetKind.SINGLE_BUTTON) listOf(singleSlot) else multiSlots,
                        favorites = favorites,
                        selectedSlotIndex = if (selectedKind == WidgetKind.SINGLE_BUTTON) 0 else editingSlotIndex,
                        onSelectSlot = { idx ->
                            editingSlotIndex = idx
                            customLabel = multiSlots[idx].resolveLabel(favorites)
                        }
                    )

                    if (selectedKind != WidgetKind.SINGLE_BUTTON) {
                        Text(
                            text = "Tap any of the 4 buttons in the preview above to customize Button #${editingSlotIndex + 1}:",
                            style = MaterialTheme.typography.bodySmall,
                            color = IceBlue
                        )
                    }

                    // Step 2: Pick Action
                    Text(
                        text = if (selectedKind == WidgetKind.SINGLE_BUTTON) "2. Pick Action" else "2. Pick Action for Button #${editingSlotIndex + 1}",
                        color = TextSecondary,
                        style = MaterialTheme.typography.labelMedium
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
                            val selected = activeSlot.actionType == action
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    updateActiveSlot(
                                        WidgetSlot(
                                            actionType = action,
                                            customLabel = action.defaultLabel,
                                            accentHex = action.defaultAccentHex
                                        )
                                    )
                                },
                                label = { Text(action.defaultLabel, fontSize = 12.sp) }
                            )
                        }

                        favorites.forEach { fav ->
                            val selected = activeSlot.actionType == QuickActionType.START_FAVORITE &&
                                activeSlot.favoriteId == fav.id
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    updateActiveSlot(
                                        WidgetSlot(
                                            actionType = QuickActionType.START_FAVORITE,
                                            favoriteId = fav.id,
                                            customLabel = fav.name,
                                            accentHex = fav.accentHex
                                        )
                                    )
                                },
                                label = { Text("★ ${fav.name}", fontSize = 12.sp) }
                            )
                        }
                    }

                    // Step 3: Label & Color
                    OutlinedTextField(
                        value = customLabel,
                        onValueChange = { text ->
                            customLabel = text
                            val updated = activeSlot.copy(customLabel = text)
                            if (selectedKind == WidgetKind.SINGLE_BUTTON) {
                                singleSlot = updated
                            } else {
                                multiSlots[editingSlotIndex] = updated
                            }
                        },
                        label = { Text("Button Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val currentHex = activeSlot.resolveAccentHex(favorites)
                        colorChoices.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(
                                        width = if (currentHex.equals(hex, ignoreCase = true)) 3.dp else 0.dp,
                                        color = if (currentHex.equals(hex, ignoreCase = true)) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        val updated = activeSlot.copy(accentHex = hex)
                                        if (selectedKind == WidgetKind.SINGLE_BUTTON) {
                                            singleSlot = updated
                                        } else {
                                            multiSlots[editingSlotIndex] = updated
                                        }
                                    }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val config = WidgetConfig(
                                appWidgetId = -1,
                                kind = selectedKind,
                                title = vehicle?.nickname ?: "QuickLink",
                                slots = if (selectedKind == WidgetKind.SINGLE_BUTTON) {
                                    listOf(singleSlot)
                                } else {
                                    multiSlots.toList()
                                }
                            )
                            onRequestPinWidget(config)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IceBlue,
                            contentColor = Color(0xFF041C2C)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add Widget to Home Screen", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun WidgetLivePreview(
    kind: WidgetKind,
    vehicleName: String,
    status: VehicleStatus?,
    slots: List<WidgetSlot>,
    favorites: List<FavoritePreset>,
    selectedSlotIndex: Int,
    onSelectSlot: (Int) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF070E1A))
            .border(1.dp, NavyOutline, RoundedCornerShape(18.dp))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        when (kind) {
            WidgetKind.SINGLE_BUTTON -> {
                val slot = slots.first()
                val accent = parseHexColor(slot.resolveAccentHex(favorites))
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF122238),
                    modifier = Modifier
                        .size(width = 132.dp, height = 104.dp)
                        .border(1.5.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = actionIcon(slot.actionType),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = slot.resolveLabel(favorites),
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            WidgetKind.CONTROL_BAR -> {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF122238),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NavyOutline, RoundedCornerShape(22.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        slots.take(4).forEachIndexed { index, slot ->
                            val accent = parseHexColor(slot.resolveAccentHex(favorites))
                            val isSelected = index == selectedSlotIndex
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) accent.copy(alpha = 0.22f) else NavySurfaceElevated)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.dp,
                                        color = if (isSelected) accent else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectSlot(index) }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = actionIcon(slot.actionType),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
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

            WidgetKind.DASHBOARD_CARD -> {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF122238),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NavyOutline, RoundedCornerShape(22.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.DirectionsCar, null, tint = IceBlue, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(vehicleName, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            val lockLabel = when (status?.isLocked) {
                                true -> "Locked"
                                false -> "Unlocked"
                                null -> "Ready"
                            }
                            val fuelLabel = status?.fuelLevelPercent?.let { " • $it%" } ?: ""
                            Text("$lockLabel$fuelLabel", color = TextSecondary, fontSize = 11.sp)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            slots.take(4).forEachIndexed { index, slot ->
                                val accent = parseHexColor(slot.resolveAccentHex(favorites))
                                val isSelected = index == selectedSlotIndex
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isSelected) accent.copy(alpha = 0.22f) else NavySurfaceElevated)
                                        .border(
                                            width = if (isSelected) 1.5.dp else 0.dp,
                                            color = if (isSelected) accent else Color.Transparent,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onSelectSlot(index) }
                                        .padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = actionIcon(slot.actionType),
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(19.dp)
                                    )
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
            }
        }
    }
}
