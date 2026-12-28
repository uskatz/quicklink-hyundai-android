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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quicklink.hyundai.model.FavoritePreset
import com.quicklink.hyundai.model.QuickActionType
import com.quicklink.hyundai.model.SeatLevel
import com.quicklink.hyundai.model.WidgetConfig
import com.quicklink.hyundai.model.WidgetKind
import com.quicklink.hyundai.model.WidgetSlot
import com.quicklink.hyundai.ui.theme.AmberWarm
import com.quicklink.hyundai.ui.theme.Crimson
import com.quicklink.hyundai.ui.theme.ElectricBlue
import com.quicklink.hyundai.ui.theme.Emerald
import com.quicklink.hyundai.ui.theme.GoldAccent
import com.quicklink.hyundai.ui.theme.IceBlue
import com.quicklink.hyundai.ui.theme.NavyCanvas
import com.quicklink.hyundai.ui.theme.NavyOutline
import com.quicklink.hyundai.ui.theme.NavySurface
import com.quicklink.hyundai.ui.theme.NavySurfaceElevated
import com.quicklink.hyundai.ui.theme.TextPrimary
import com.quicklink.hyundai.ui.theme.TextSecondary
import com.quicklink.hyundai.ui.theme.parseHexColor
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: MainUiState,
    onSelectVehicle: (String) -> Unit,
    onRefreshStatus: (forceRefresh: Boolean) -> Unit,
    onLock: () -> Unit,
    onUnlock: () -> Unit,
    onStartCar: () -> Unit,
    onStopCar: () -> Unit,
    onHornLights: () -> Unit,
    onRunFavorite: (FavoritePreset) -> Unit,
    onUpdateClimate: ((com.quicklink.hyundai.model.ClimateOptions) -> com.quicklink.hyundai.model.ClimateOptions) -> Unit,
    onSaveFavorite: (FavoritePreset) -> Unit,
    onDeleteFavorite: (String) -> Unit,
    onRequestPinWidget: (WidgetConfig) -> Unit,
    onSignOut: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showSaveCurrentAsFavorite by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = NavyCanvas,
        bottomBar = {
            NavigationBar(
                containerColor = NavySurface,
                tonalElevation = 0.dp
            ) {
                val navColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = IceBlue,
                    selectedTextColor = IceBlue,
                    indicatorColor = IceBlue.copy(alpha = 0.16f),
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary
                )
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.DirectionsCar, contentDescription = "Controls") },
                    label = { Text("Controls") },
                    colors = navColors
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.Star, contentDescription = "Favorites") },
                    label = { Text("Favorites") },
                    colors = navColors
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.Widgets, contentDescription = "Widgets") },
                    label = { Text("Widgets") },
                    colors = navColors
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = state.selectedVehicle?.nickname ?: "QuickLink",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.isDemoMode) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                color = AmberWarm.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "DEMO",
                                    color = AmberWarm,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = state.selectedVehicle?.let { v ->
                            val suffix = v.vin.takeLast(6)
                            "${v.modelCode.ifBlank { "Hyundai" }} • VIN ...$suffix"
                        } ?: "Hyundai Blue Link USA",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                IconButton(
                    onClick = { onRefreshStatus(true) },
                    enabled = !state.isRefreshingStatus
                ) {
                    if (state.isRefreshingStatus) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = IceBlue
                        )
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh car", tint = IceBlue)
                    }
                }

                IconButton(onClick = { showSettingsDialog = true }) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = TextSecondary)
                }
            }

            // Live command / feedback banner
            val activeLabel = state.activeCommandLabel
            val bannerText = activeLabel ?: state.bannerMessage
            if (!bannerText.isNullOrBlank()) {
                val isBusy = activeLabel != null
                val bgColor = when {
                    isBusy -> IceBlue.copy(alpha = 0.16f)
                    state.bannerIsError -> Crimson.copy(alpha = 0.18f)
                    else -> Emerald.copy(alpha = 0.18f)
                }
                val fgColor = when {
                    isBusy -> IceBlue
                    state.bannerIsError -> Color(0xFFFCA5A5)
                    else -> Color(0xFF6EE7B7)
                }
                Surface(
                    color = bgColor,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = fgColor
                            )
                        } else {
                            Icon(
                                imageVector = if (state.bannerIsError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = fgColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = bannerText,
                            color = fgColor,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Tab body
            when (selectedTab) {
                0 -> ControlsDashboardTab(
                    state = state,
                    onLock = onLock,
                    onUnlock = onUnlock,
                    onStartCar = onStartCar,
                    onStopCar = onStopCar,
                    onHornLights = onHornLights,
                    onRunFavorite = onRunFavorite,
                    onUpdateClimate = onUpdateClimate,
                    onSaveCurrentAsFavorite = { showSaveCurrentAsFavorite = true },
                    onOpenWidgetsTab = { selectedTab = 2 }
                )

                1 -> FavoritesScreen(
                    favorites = state.favorites,
                    activeCommandId = state.activeCommandId,
                    onRunFavorite = onRunFavorite,
                    onSaveFavorite = onSaveFavorite,
                    onDeleteFavorite = onDeleteFavorite,
                    onPinFavoriteWidget = { preset ->
                        onRequestPinWidget(
                            WidgetConfig(
                                appWidgetId = -1,
                                kind = WidgetKind.SINGLE_BUTTON,
                                title = preset.name,
                                slots = listOf(
                                    WidgetSlot(
                                        actionType = QuickActionType.START_FAVORITE,
                                        favoriteId = preset.id,
                                        customLabel = preset.name,
                                        accentHex = preset.accentHex
                                    )
                                )
                            )
                        )
                    }
                )

                2 -> WidgetStudioScreen(
                    vehicle = state.selectedVehicle,
                    status = state.status,
                    favorites = state.favorites,
                    onRequestPinWidget = onRequestPinWidget
                )
            }
        }
    }

    if (showSaveCurrentAsFavorite) {
        FavoriteEditorDialog(
            initial = FavoritePreset(
                name = "${state.climateOptions.temperatureF}°F Preset",
                climate = state.climateOptions
            ),
            isNew = true,
            onDismiss = { showSaveCurrentAsFavorite = false },
            onSave = { preset ->
                onSaveFavorite(preset)
                showSaveCurrentAsFavorite = false
            }
        )
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = NavySurface,
            title = { Text("Account & Vehicle", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (state.vehicles.size > 1) {
                        Text("Switch Vehicle", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                        state.vehicles.forEach { v ->
                            val isSelected = v.regId == state.selectedVehicle?.regId
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) IceBlue.copy(alpha = 0.16f) else NavySurfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectVehicle(v.regId)
                                        showSettingsDialog = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.DirectionsCar, null, tint = if (isSelected) IceBlue else TextSecondary)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(v.nickname, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                        Text(v.vin, color = TextSecondary, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = if (state.isDemoMode) {
                            "You are currently in Demo Mode. Sign out to connect your real MyHyundai USA account."
                        } else {
                            "Connected to Hyundai Blue Link USA. Credentials and PIN are encrypted locally via Android Keystore."
                        },
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSettingsDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Crimson, contentColor = Color.White)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.isDemoMode) "Exit Demo & Sign In" else "Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControlsDashboardTab(
    state: MainUiState,
    onLock: () -> Unit,
    onUnlock: () -> Unit,
    onStartCar: () -> Unit,
    onStopCar: () -> Unit,
    onHornLights: () -> Unit,
    onRunFavorite: (FavoritePreset) -> Unit,
    onUpdateClimate: ((com.quicklink.hyundai.model.ClimateOptions) -> com.quicklink.hyundai.model.ClimateOptions) -> Unit,
    onSaveCurrentAsFavorite: () -> Unit,
    onOpenWidgetsTab: () -> Unit
) {
    val status = state.status
    val climate = state.climateOptions
    val busy = state.activeCommandId != null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live Status Strip
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NavySurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyOutline, RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val lockedText = when (status?.isLocked) {
                        true -> "Locked"
                        false -> "Unlocked"
                        null -> "Unknown"
                    }
                    val lockedColor = when (status?.isLocked) {
                        true -> ElectricBlue
                        false -> Emerald
                        null -> TextSecondary
                    }
                    StatusPill(
                        icon = if (status?.isLocked == false) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        label = "Doors",
                        value = lockedText,
                        tint = lockedColor
                    )

                    val engineOn = status?.engineRunning == true
                    StatusPill(
                        icon = Icons.Rounded.PowerSettingsNew,
                        label = "Engine",
                        value = if (engineOn) "Running" else "Off",
                        tint = if (engineOn) AmberWarm else TextSecondary
                    )

                    val fuelText = when {
                        status?.fuelRangeMiles != null -> "${status.fuelRangeMiles} mi"
                        status?.fuelLevelPercent != null -> "${status.fuelLevelPercent}%"
                        else -> "—"
                    }
                    StatusPill(
                        icon = Icons.Rounded.LocalGasStation,
                        label = "Fuel",
                        value = fuelText,
                        tint = IceBlue
                    )
                }
            }
        }

        // 2. Big 1-Tap Core Controls (2x2 Grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BigActionCard(
                        title = "Start Car",
                        subtitle = "${climate.temperatureF}°F • ${climate.durationMinutes} min",
                        icon = Icons.Rounded.PowerSettingsNew,
                        accent = AmberWarm,
                        enabled = !busy,
                        isLoading = state.activeCommandId == "start",
                        onClick = onStartCar,
                        modifier = Modifier.weight(1f)
                    )
                    BigActionCard(
                        title = "Stop Car",
                        subtitle = "Turn off engine",
                        icon = Icons.Rounded.StopCircle,
                        accent = Crimson,
                        enabled = !busy,
                        isLoading = state.activeCommandId == "stop",
                        onClick = onStopCar,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BigActionCard(
                        title = "Lock",
                        subtitle = "Secure doors",
                        icon = Icons.Rounded.Lock,
                        accent = ElectricBlue,
                        enabled = !busy,
                        isLoading = state.activeCommandId == "lock",
                        onClick = onLock,
                        modifier = Modifier.weight(1f)
                    )
                    BigActionCard(
                        title = "Unlock",
                        subtitle = "Open doors",
                        icon = Icons.Rounded.LockOpen,
                        accent = Emerald,
                        enabled = !busy,
                        isLoading = state.activeCommandId == "unlock",
                        onClick = onUnlock,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Favorites 1-Tap Strip
        if (state.favorites.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Quick Favorites",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.favorites, key = { it.id }) { preset ->
                            val accent = parseHexColor(preset.accentHex)
                            val isRunning = state.activeCommandId == "fav:${preset.id}"
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = NavySurface,
                                modifier = Modifier
                                    .width(156.dp)
                                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                    .clickable(enabled = !busy) { onRunFavorite(preset) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = favoriteIcon(preset.iconKey),
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        if (isRunning) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = accent
                                            )
                                        } else {
                                            Text(
                                                text = "${preset.climate.temperatureF}°F",
                                                color = accent,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = preset.name,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${preset.climate.durationMinutes} min start",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Temperature & Climate Control Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = NavySurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyOutline, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Thermostat, null, tint = IceBlue, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Cabin Temperature",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                        TextButton(onClick = onSaveCurrentAsFavorite) {
                            Icon(Icons.Rounded.BookmarkAdd, null, tint = IceBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save Favorite", color = IceBlue, fontSize = 13.sp)
                        }
                    }

                    // Big temperature stepper
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                onUpdateClimate { it.copy(temperatureF = (it.temperatureF - 1).coerceIn(62, 82)) }
                            },
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(NavySurfaceElevated)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Cooler", tint = IceBlue)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${climate.temperatureF}°F",
                                fontSize = 38.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary
                            )
                            Text(
                                text = when {
                                    climate.temperatureF <= 66 -> "Cool cabin"
                                    climate.temperatureF >= 75 -> "Warm cabin"
                                    else -> "Comfortable"
                                },
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }

                        IconButton(
                            onClick = {
                                onUpdateClimate { it.copy(temperatureF = (it.temperatureF + 1).coerceIn(62, 82)) }
                            },
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(NavySurfaceElevated)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Warmer", tint = AmberWarm)
                        }
                    }

                    Slider(
                        value = climate.temperatureF.toFloat(),
                        onValueChange = { value ->
                            onUpdateClimate { it.copy(temperatureF = value.roundToInt().coerceIn(62, 82)) }
                        },
                        valueRange = 62f..82f,
                        steps = 19,
                        colors = SliderDefaults.colors(
                            thumbColor = IceBlue,
                            activeTrackColor = IceBlue,
                            inactiveTrackColor = NavySurfaceElevated
                        )
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = climate.defrost,
                            onClick = { onUpdateClimate { it.copy(defrost = !it.defrost) } },
                            label = { Text("Front Defrost") }
                        )
                        FilterChip(
                            selected = climate.rearWindowAndMirrors,
                            onClick = { onUpdateClimate { it.copy(rearWindowAndMirrors = !it.rearWindowAndMirrors) } },
                            label = { Text("Rear & Mirrors") }
                        )
                        FilterChip(
                            selected = climate.steeringWheelHeat,
                            onClick = { onUpdateClimate { it.copy(steeringWheelHeat = !it.steeringWheelHeat) } },
                            label = { Text("Steering Wheel") }
                        )
                        FilterChip(
                            selected = climate.driverSeat != SeatLevel.OFF,
                            onClick = {
                                onUpdateClimate {
                                    val next = when (it.driverSeat) {
                                        SeatLevel.OFF -> SeatLevel.HIGH_HEAT
                                        SeatLevel.HIGH_HEAT -> SeatLevel.HIGH_COOL
                                        else -> SeatLevel.OFF
                                    }
                                    it.copy(driverSeat = next)
                                }
                            },
                            label = { Text("Driver Seat: ${climate.driverSeat.label}") }
                        )
                        FilterChip(
                            selected = climate.durationMinutes == 10,
                            onClick = {
                                onUpdateClimate {
                                    it.copy(durationMinutes = if (it.durationMinutes == 10) 5 else 10)
                                }
                            },
                            label = { Text("${climate.durationMinutes} min run") }
                        )
                    }
                }
            }
        }

        // 5. Extra Quick Actions Row (Horn & Lights + Jump to Widget Studio)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onHornLights,
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldAccent),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Horn & Lights", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onOpenWidgetsTab,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = IceBlue),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Make Widget", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun StatusPill(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Text(value, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(label, color = TextSecondary, fontSize = 11.sp)
    }
}

@Composable
private fun BigActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NavySurface,
        modifier = modifier
            .height(112.dp)
            .border(1.2.dp, accent.copy(alpha = if (enabled) 0.45f else 0.2f), RoundedCornerShape(22.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = accent
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
