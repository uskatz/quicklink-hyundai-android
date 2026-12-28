package com.quicklink.hyundai.ui

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quicklink.hyundai.R
import com.quicklink.hyundai.model.ClimateOptions
import com.quicklink.hyundai.model.FavoritePreset
import com.quicklink.hyundai.model.QuickActionType
import com.quicklink.hyundai.model.SeatLevel
import com.quicklink.hyundai.model.WidgetConfig
import com.quicklink.hyundai.model.WidgetKind
import com.quicklink.hyundai.model.WidgetSlot
import com.quicklink.hyundai.ui.theme.BorderLight
import com.quicklink.hyundai.ui.theme.BrandBlue
import com.quicklink.hyundai.ui.theme.BrandBlueSoft
import com.quicklink.hyundai.ui.theme.CanvasLight
import com.quicklink.hyundai.ui.theme.ColdAccent
import com.quicklink.hyundai.ui.theme.ColdSoft
import com.quicklink.hyundai.ui.theme.Crimson
import com.quicklink.hyundai.ui.theme.CrimsonSoft
import com.quicklink.hyundai.ui.theme.Emerald
import com.quicklink.hyundai.ui.theme.EmeraldSoft
import com.quicklink.hyundai.ui.theme.GoldAccent
import com.quicklink.hyundai.ui.theme.HotAccent
import com.quicklink.hyundai.ui.theme.HotSoft
import com.quicklink.hyundai.ui.theme.SurfaceSubtle
import com.quicklink.hyundai.ui.theme.SurfaceWhite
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
    onUpdateClimate: ((ClimateOptions) -> ClimateOptions) -> Unit,
    onSaveFavorite: (FavoritePreset) -> Unit,
    onDeleteFavorite: (String) -> Unit,
    onRequestPinWidget: (WidgetConfig) -> Unit,
    onSignOut: () -> Unit
) {
    // Simple 2-tab navigation: 0 = My Car, 1 = Widgets
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var editingFavorite by remember { mutableStateOf<FavoritePreset?>(null) }
    var creatingFavorite by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = CanvasLight,
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceWhite,
                tonalElevation = 0.dp,
                modifier = Modifier.border(0.5.dp, BorderLight)
            ) {
                val navColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = BrandBlue,
                    selectedTextColor = BrandBlue,
                    indicatorColor = BrandBlueSoft,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary
                )
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.DirectionsCar, contentDescription = "My Car") },
                    label = { Text("My Car", fontWeight = FontWeight.SemiBold) },
                    colors = navColors
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.Widgets, contentDescription = "Widgets") },
                    label = { Text("Widgets", fontWeight = FontWeight.SemiBold) },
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
            // Crisp light header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, BorderLight, RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = state.selectedVehicle?.nickname ?: "QuickLink",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (state.isDemoMode) {
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    color = HotSoft,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "DEMO",
                                        color = HotAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = state.selectedVehicle?.let { v ->
                                "${v.modelCode.ifBlank { "Hyundai" }} • ...${v.vin.takeLast(6)}"
                            } ?: "Hyundai Blue Link",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                IconButton(
                    onClick = { onRefreshStatus(true) },
                    enabled = !state.isRefreshingStatus
                ) {
                    if (state.isRefreshingStatus) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = BrandBlue
                        )
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh car", tint = BrandBlue)
                    }
                }

                IconButton(onClick = { showSettingsDialog = true }) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = TextSecondary)
                }
            }

            // Clean status/feedback banner
            val activeLabel = state.activeCommandLabel
            val bannerText = activeLabel ?: state.bannerMessage
            if (!bannerText.isNullOrBlank()) {
                val isBusy = activeLabel != null
                val bgColor = when {
                    isBusy -> BrandBlueSoft
                    state.bannerIsError -> CrimsonSoft
                    else -> EmeraldSoft
                }
                val fgColor = when {
                    isBusy -> BrandBlue
                    state.bannerIsError -> Crimson
                    else -> Emerald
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

            when (selectedTab) {
                0 -> MyCarTab(
                    state = state,
                    onLock = onLock,
                    onUnlock = onUnlock,
                    onStartCar = onStartCar,
                    onStopCar = onStopCar,
                    onHornLights = onHornLights,
                    onRunFavorite = onRunFavorite,
                    onUpdateClimate = onUpdateClimate,
                    onNewFavorite = { creatingFavorite = true },
                    onEditFavorite = { editingFavorite = it },
                    onDeleteFavorite = onDeleteFavorite,
                    onPinFavoriteWidget = { preset ->
                        val isCold = preset.climate.temperatureF <= 69 || preset.iconKey == "snowflake"
                        onRequestPinWidget(
                            WidgetConfig(
                                appWidgetId = -1,
                                kind = if (isCold) WidgetKind.CLIMATE_COLD else WidgetKind.CLIMATE_HOT,
                                title = preset.name,
                                slots = listOf(
                                    WidgetSlot(
                                        actionType = if (isCold) QuickActionType.START_COLD else QuickActionType.START_HOT,
                                        favoriteId = preset.id,
                                        customLabel = preset.name,
                                        accentHex = preset.accentHex,
                                        customClimate = preset.climate
                                    )
                                )
                            )
                        )
                    },
                    onOpenWidgetsTab = { selectedTab = 1 }
                )

                1 -> WidgetStudioScreen(
                    vehicle = state.selectedVehicle,
                    status = state.status,
                    favorites = state.favorites,
                    onRequestPinWidget = onRequestPinWidget
                )
            }
        }
    }

    if (creatingFavorite) {
        FavoriteEditorDialog(
            initial = FavoritePreset(
                name = "",
                iconKey = if (state.climateOptions.temperatureF <= 69) "snowflake" else "flame",
                accentHex = if (state.climateOptions.temperatureF <= 69) "#0284C7" else "#EA580C",
                climate = state.climateOptions
            ),
            isNew = true,
            onDismiss = { creatingFavorite = false },
            onSave = {
                onSaveFavorite(it)
                creatingFavorite = false
            }
        )
    }

    editingFavorite?.let { preset ->
        FavoriteEditorDialog(
            initial = preset,
            isNew = false,
            onDismiss = { editingFavorite = null },
            onSave = {
                onSaveFavorite(it)
                editingFavorite = null
            }
        )
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = SurfaceWhite,
            title = { Text("Account & Vehicle", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (state.vehicles.size > 1) {
                        Text("Switch Vehicle", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                        state.vehicles.forEach { v ->
                            val isSelected = v.regId == state.selectedVehicle?.regId
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) BrandBlueSoft else SurfaceSubtle,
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
                                    Icon(Icons.Rounded.DirectionsCar, null, tint = if (isSelected) BrandBlue else TextSecondary)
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
                            "Demo Mode is active. Sign out whenever you're ready to connect your real MyHyundai account."
                        } else {
                            "Connected to Hyundai Blue Link USA. Credentials & PIN are encrypted on this phone."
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
private fun MyCarTab(
    state: MainUiState,
    onLock: () -> Unit,
    onUnlock: () -> Unit,
    onStartCar: () -> Unit,
    onStopCar: () -> Unit,
    onHornLights: () -> Unit,
    onRunFavorite: (FavoritePreset) -> Unit,
    onUpdateClimate: ((ClimateOptions) -> ClimateOptions) -> Unit,
    onNewFavorite: () -> Unit,
    onEditFavorite: (FavoritePreset) -> Unit,
    onDeleteFavorite: (String) -> Unit,
    onPinFavoriteWidget: (FavoritePreset) -> Unit,
    onOpenWidgetsTab: () -> Unit
) {
    val status = state.status
    val climate = state.climateOptions
    val busy = state.activeCommandId != null
    val isHotTemp = climate.temperatureF >= 72

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Compact Light Status Bar
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceWhite,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderLight, RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val lockedText = when (status?.isLocked) {
                        true -> "Locked"
                        false -> "Unlocked"
                        null -> "Ready"
                    }
                    StatusBadge(
                        icon = if (status?.isLocked == false) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        label = "Doors",
                        value = lockedText,
                        tint = if (status?.isLocked == false) Emerald else BrandBlue
                    )

                    val running = status?.engineRunning == true
                    StatusBadge(
                        icon = Icons.Rounded.PowerSettingsNew,
                        label = "Engine",
                        value = if (running) "Running" else "Off",
                        tint = if (running) HotAccent else TextSecondary
                    )

                    val fuelText = when {
                        status?.fuelRangeMiles != null -> "${status.fuelRangeMiles} mi"
                        status?.fuelLevelPercent != null -> "${status.fuelLevelPercent}%"
                        else -> "—"
                    }
                    StatusBadge(
                        icon = Icons.Rounded.LocalGasStation,
                        label = "Fuel",
                        value = fuelText,
                        tint = ColdAccent
                    )
                }
            }
        }

        // 2. Simple 2x2 Big Action Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LightActionTile(
                        title = "Start Car",
                        subtitle = "${climate.formattedTemp()} • ${climate.durationMinutes} min",
                        icon = Icons.Rounded.PowerSettingsNew,
                        accent = if (isHotTemp) HotAccent else ColdAccent,
                        softBg = if (isHotTemp) HotSoft else ColdSoft,
                        enabled = !busy,
                        isLoading = state.activeCommandId == "start",
                        onClick = onStartCar,
                        modifier = Modifier.weight(1f)
                    )
                    LightActionTile(
                        title = "Stop Car",
                        subtitle = "Turn off engine",
                        icon = Icons.Rounded.StopCircle,
                        accent = Crimson,
                        softBg = CrimsonSoft,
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
                    LightActionTile(
                        title = "Lock",
                        subtitle = "Secure doors",
                        icon = Icons.Rounded.Lock,
                        accent = BrandBlue,
                        softBg = BrandBlueSoft,
                        enabled = !busy,
                        isLoading = state.activeCommandId == "lock",
                        onClick = onLock,
                        modifier = Modifier.weight(1f)
                    )
                    LightActionTile(
                        title = "Unlock",
                        subtitle = "Open doors",
                        icon = Icons.Rounded.LockOpen,
                        accent = Emerald,
                        softBg = EmeraldSoft,
                        enabled = !busy,
                        isLoading = state.activeCommandId == "unlock",
                        onClick = onUnlock,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Clean Temperature & Timing Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SurfaceWhite,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderLight, RoundedCornerShape(22.dp))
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
                            Icon(
                                Icons.Rounded.Thermostat,
                                null,
                                tint = if (isHotTemp) HotAccent else ColdAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Temperature & Timer",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Timer, null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${climate.durationMinutes} min",
                                color = BrandBlue,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                onUpdateClimate {
                                    it.copy(temperatureF = com.quicklink.hyundai.model.TempScale.clamp(it.temperatureF - 1))
                                }
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(ColdSoft)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Cooler", tint = ColdAccent)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = climate.formattedTemp(),
                                fontSize = 36.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary
                            )
                            Text(
                                text = com.quicklink.hyundai.model.TempScale.describe(climate.temperatureF),
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }

                        IconButton(
                            onClick = {
                                onUpdateClimate {
                                    it.copy(temperatureF = com.quicklink.hyundai.model.TempScale.clamp(it.temperatureF + 1))
                                }
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(HotSoft)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Warmer", tint = HotAccent)
                        }
                    }

                    Slider(
                        value = com.quicklink.hyundai.model.TempScale.clamp(climate.temperatureF).toFloat(),
                        onValueChange = { v ->
                            onUpdateClimate {
                                it.copy(temperatureF = com.quicklink.hyundai.model.TempScale.clamp(v.roundToInt()))
                            }
                        },
                        valueRange = com.quicklink.hyundai.model.TempScale.LO.toFloat()..com.quicklink.hyundai.model.TempScale.HI.toFloat(),
                        steps = 21,
                        colors = SliderDefaults.colors(
                            thumbColor = if (isHotTemp) HotAccent else ColdAccent,
                            activeTrackColor = if (isHotTemp) HotAccent else ColdAccent,
                            inactiveTrackColor = SurfaceSubtle
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FilterChip(
                            selected = climate.temperatureF <= com.quicklink.hyundai.model.TempScale.LO,
                            onClick = { onUpdateClimate { it.copy(temperatureF = com.quicklink.hyundai.model.TempScale.LO) } },
                            label = { Text("LO (Max Cold)", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = climate.temperatureF >= com.quicklink.hyundai.model.TempScale.HI,
                            onClick = { onUpdateClimate { it.copy(temperatureF = com.quicklink.hyundai.model.TempScale.HI) } },
                            label = { Text("HI (Max Hot)", fontSize = 12.sp) }
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(5, 8, 10).forEach { mins ->
                            FilterChip(
                                selected = climate.durationMinutes == mins,
                                onClick = { onUpdateClimate { it.copy(durationMinutes = mins) } },
                                label = { Text("${mins}m") }
                            )
                        }
                        FilterChip(
                            selected = climate.defrost,
                            onClick = { onUpdateClimate { it.copy(defrost = !it.defrost) } },
                            label = { Text("Defrost") }
                        )
                        FilterChip(
                            selected = climate.steeringWheelHeat,
                            onClick = { onUpdateClimate { it.copy(steeringWheelHeat = !it.steeringWheelHeat) } },
                            label = { Text("Wheel Heat") }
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
                            label = { Text("Seat: ${climate.driverSeat.label}") }
                        )
                    }
                }
            }
        }

        // 4. Favorites right on the main screen (no extra tab needed!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Favorites",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                TextButton(onClick = onNewFavorite) {
                    Icon(Icons.Rounded.Add, null, tint = BrandBlue, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Favorite", color = BrandBlue, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        items(state.favorites, key = { it.id }) { preset ->
            val accent = parseHexColor(preset.accentHex)
            val isRunning = state.activeCommandId == "fav:${preset.id}"

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceWhite,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderLight, RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !busy) { onRunFavorite(preset) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(accent.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = accent
                            )
                        } else {
                            Icon(
                                imageVector = favoriteIcon(preset.iconKey),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = preset.name,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = preset.climate.summary(),
                            color = TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onPinFavoriteWidget(preset) }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.AddToHomeScreen,
                            contentDescription = "Pin as widget",
                            tint = BrandBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = { onEditFavorite(preset) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = TextSecondary, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { onDeleteFavorite(preset.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Crimson.copy(alpha = 0.8f), modifier = Modifier.size(19.dp))
                    }
                }
            }
        }

        // 5. Compact bottom row for Horn & Lights + Quick Jump to Widgets
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onHornLights,
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = SurfaceWhite,
                        contentColor = GoldAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Horn & Lights", fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onOpenWidgetsTab,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(Icons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Widgets", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun StatusBadge(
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
private fun LightActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    softBg: Color,
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SurfaceWhite,
        shadowElevation = 1.dp,
        modifier = modifier
            .height(110.dp)
            .border(1.dp, BorderLight, RoundedCornerShape(22.dp))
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
                    .background(softBg),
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
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
