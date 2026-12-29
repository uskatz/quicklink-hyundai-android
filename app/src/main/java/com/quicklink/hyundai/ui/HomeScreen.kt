package com.quicklink.hyundai.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quicklink.hyundai.R
import com.quicklink.hyundai.model.BoxActionType
import com.quicklink.hyundai.model.BoxColorPalette
import com.quicklink.hyundai.model.BoxFontStyle
import com.quicklink.hyundai.model.BoxSize
import com.quicklink.hyundai.model.DashboardBox
import com.quicklink.hyundai.model.DefaultPresets
import com.quicklink.hyundai.model.TempScale
import com.quicklink.hyundai.model.VehicleStatus
import com.quicklink.hyundai.ui.theme.BorderLight
import com.quicklink.hyundai.ui.theme.BrandBlue
import com.quicklink.hyundai.ui.theme.BrandBlueSoft
import com.quicklink.hyundai.ui.theme.CanvasLight
import com.quicklink.hyundai.ui.theme.Crimson
import com.quicklink.hyundai.ui.theme.CrimsonSoft
import com.quicklink.hyundai.ui.theme.Emerald
import com.quicklink.hyundai.ui.theme.EmeraldSoft
import com.quicklink.hyundai.ui.theme.HotAccent
import com.quicklink.hyundai.ui.theme.HotSoft
import com.quicklink.hyundai.ui.theme.SurfaceSubtle
import com.quicklink.hyundai.ui.theme.SurfaceWhite
import com.quicklink.hyundai.ui.theme.TextPrimary
import com.quicklink.hyundai.ui.theme.TextSecondary
import com.quicklink.hyundai.ui.theme.parseHexColor

private sealed interface BentoRow {
    data class Full(val box: DashboardBox, val index: Int) : BentoRow
    data class Pair(val left: DashboardBox, val leftIdx: Int, val right: DashboardBox?, val rightIdx: Int?) : BentoRow
}

private fun packIntoBentoRows(boxes: List<DashboardBox>): List<BentoRow> {
    val rows = mutableListOf<BentoRow>()
    var i = 0
    while (i < boxes.size) {
        val current = boxes[i]
        if (current.size.columns == 2) {
            rows += BentoRow.Full(current, i)
            i += 1
        } else {
            val next = boxes.getOrNull(i + 1)
            if (next != null && next.size.columns == 1) {
                rows += BentoRow.Pair(current, i, next, i + 1)
                i += 2
            } else {
                rows += BentoRow.Pair(current, i, null, null)
                i += 1
            }
        }
    }
    return rows
}

@Composable
fun HomeScreen(
    state: MainUiState,
    onSelectVehicle: (String) -> Unit,
    onRefreshStatus: (forceRefresh: Boolean) -> Unit,
    onRunBoxAction: (DashboardBox, Boolean) -> Unit,
    onAdjustBoxTemp: (String, Int) -> Unit,
    onCycleBoxTimer: (String) -> Unit,
    onSaveBox: (DashboardBox) -> Unit,
    onDeleteBox: (String) -> Unit,
    onMoveBox: (String, Int) -> Unit,
    onCycleBoxSize: (String) -> Unit,
    onResetDashboard: () -> Unit,
    onPinLauncherWidget: () -> Unit,
    onSignOut: () -> Unit
) {
    var editMode by remember { mutableStateOf(false) }
    var editingBox by remember { mutableStateOf<DashboardBox?>(null) }
    var creatingBox by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val bentoRows = remember(state.dashboardBoxes) { packIntoBentoRows(state.dashboardBoxes) }
    val totalBoxes = state.dashboardBoxes.size
    val busy = state.activeCommandId != null

    Scaffold(
        containerColor = Color.Transparent
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFFEAF3FF), CanvasLight, Color(0xFFF8FAFC))
                    )
                )
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Glassy Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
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
                                .clip(RoundedCornerShape(13.dp))
                                .border(1.dp, Color.White, RoundedCornerShape(13.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = state.selectedVehicle?.nickname ?: "QuickLink",
                                    fontFamily = BalloonDisplayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (state.isDemoMode) {
                                    Spacer(Modifier.width(6.dp))
                                    Surface(color = HotSoft, shape = RoundedCornerShape(7.dp)) {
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
                            val statusMini = buildString {
                                when (state.status?.isLocked) {
                                    true -> append("Locked")
                                    false -> append("Unlocked")
                                    null -> append("Ready")
                                }
                                if (state.status?.engineRunning == true) append(" • Running")
                                state.status?.fuelRangeMiles?.let { append(" • $it mi") }
                            }
                            Text(
                                text = statusMini,
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Customize Toggle Pill
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (editMode) BrandBlue else SurfaceWhite,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .border(1.dp, if (editMode) BrandBlue else BorderLight, RoundedCornerShape(14.dp))
                            .clickable { editMode = !editMode }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (editMode) Icons.Rounded.Check else Icons.Rounded.Tune,
                                contentDescription = "Customize dashboard",
                                tint = if (editMode) Color.White else BrandBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (editMode) "Done" else "Customize",
                                color = if (editMode) Color.White else TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    IconButton(onClick = { showSettingsDialog = true }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = TextSecondary)
                    }
                }

                // Edit Mode Helpful Toolbar
                if (editMode) {
                    Surface(
                        color = BrandBlueSoft,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .border(1.dp, BrandBlue.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Move, resize, edit or add boxes",
                                color = BrandBlue,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BrandBlue,
                                    modifier = Modifier.clickable { creatingBox = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("Add Box", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Progress / Status Feedback Banner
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
                        shape = RoundedCornerShape(16.dp),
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

                // Customizable Bento Grid Dashboard
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = bentoRows,
                        key = { row ->
                            when (row) {
                                is BentoRow.Full -> "full_${row.box.id}"
                                is BentoRow.Pair -> "pair_${row.left.id}_${row.right?.id ?: "none"}"
                            }
                        }
                    ) { row ->
                        when (row) {
                            is BentoRow.Full -> {
                                DashboardBoxTile(
                                    box = row.box,
                                    index = row.index,
                                    totalCount = totalBoxes,
                                    status = state.status,
                                    activeCommandId = state.activeCommandId,
                                    isRefreshingStatus = state.isRefreshingStatus,
                                    editMode = editMode,
                                    onLongPress = { editMode = true },
                                    onRunPrimary = { if (!busy) onRunBoxAction(row.box, false) },
                                    onRunSecondary = { if (!busy) onRunBoxAction(row.box, true) },
                                    onAdjustTemp = { delta -> onAdjustBoxTemp(row.box.id, delta) },
                                    onCycleTimer = { onCycleBoxTimer(row.box.id) },
                                    onMoveLeft = { onMoveBox(row.box.id, -1) },
                                    onMoveRight = { onMoveBox(row.box.id, +1) },
                                    onCycleSize = { onCycleBoxSize(row.box.id) },
                                    onEdit = { editingBox = row.box },
                                    onDelete = { onDeleteBox(row.box.id) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            is BentoRow.Pair -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    DashboardBoxTile(
                                        box = row.left,
                                        index = row.leftIdx,
                                        totalCount = totalBoxes,
                                        status = state.status,
                                        activeCommandId = state.activeCommandId,
                                        isRefreshingStatus = state.isRefreshingStatus,
                                        editMode = editMode,
                                        onLongPress = { editMode = true },
                                        onRunPrimary = { if (!busy) onRunBoxAction(row.left, false) },
                                        onRunSecondary = { if (!busy) onRunBoxAction(row.left, true) },
                                        onAdjustTemp = { delta -> onAdjustBoxTemp(row.left.id, delta) },
                                        onCycleTimer = { onCycleBoxTimer(row.left.id) },
                                        onMoveLeft = { onMoveBox(row.left.id, -1) },
                                        onMoveRight = { onMoveBox(row.left.id, +1) },
                                        onCycleSize = { onCycleBoxSize(row.left.id) },
                                        onEdit = { editingBox = row.left },
                                        onDelete = { onDeleteBox(row.left.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (row.right != null && row.rightIdx != null) {
                                        DashboardBoxTile(
                                            box = row.right,
                                            index = row.rightIdx,
                                            totalCount = totalBoxes,
                                            status = state.status,
                                            activeCommandId = state.activeCommandId,
                                            isRefreshingStatus = state.isRefreshingStatus,
                                            editMode = editMode,
                                            onLongPress = { editMode = true },
                                            onRunPrimary = { if (!busy) onRunBoxAction(row.right, false) },
                                            onRunSecondary = { if (!busy) onRunBoxAction(row.right, true) },
                                            onAdjustTemp = { delta -> onAdjustBoxTemp(row.right.id, delta) },
                                            onCycleTimer = { onCycleBoxTimer(row.right.id) },
                                            onMoveLeft = { onMoveBox(row.right.id, -1) },
                                            onMoveRight = { onMoveBox(row.right.id, +1) },
                                            onCycleSize = { onCycleBoxSize(row.right.id) },
                                            onEdit = { editingBox = row.right },
                                            onDelete = { onDeleteBox(row.right.id) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Action Strip: Add Box + Pin Simple Quick-Open Home Widget
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { creatingBox = true },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = SurfaceWhite,
                                    contentColor = BrandBlue
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Add Box", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            OutlinedButton(
                                onClick = onPinLauncherWidget,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = SurfaceWhite,
                                    contentColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Home Widget", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }

                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }

    if (creatingBox) {
        BoxEditorDialog(
            initial = DashboardBox(
                title = "Hot Start",
                actionType = BoxActionType.START_HOT,
                size = BoxSize.BIG,
                palette = BoxColorPalette.SUNSET_HOT,
                fontStyle = BoxFontStyle.HELLO_SCRIPT,
                climate = DefaultPresets.hotClimate(),
                secondaryAction = BoxActionType.UNLOCK
            ),
            isNew = true,
            onDismiss = { creatingBox = false },
            onSave = {
                onSaveBox(it)
                creatingBox = false
            }
        )
    }

    editingBox?.let { target ->
        BoxEditorDialog(
            initial = target,
            isNew = false,
            onDismiss = { editingBox = null },
            onSave = {
                onSaveBox(it)
                editingBox = null
            }
        )
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = SurfaceWhite,
            title = { Text("QuickLink Settings", color = TextPrimary, fontWeight = FontWeight.Bold) },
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

                    OutlinedButton(
                        onClick = {
                            onPinLauncherWidget()
                            showSettingsDialog = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Quick-Open Home Screen Widget")
                    }

                    OutlinedButton(
                        onClick = {
                            onResetDashboard()
                            showSettingsDialog = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset Dashboard Layout")
                    }

                    Text(
                        text = if (state.isDemoMode) {
                            "Demo Mode is active. Sign out whenever you want to connect your real MyHyundai USA account."
                        } else {
                            "Connected directly to Hyundai Blue Link USA. Credentials & PIN stay encrypted on-device."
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

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun DashboardBoxTile(
    box: DashboardBox,
    index: Int,
    totalCount: Int,
    status: VehicleStatus?,
    activeCommandId: String?,
    isRefreshingStatus: Boolean,
    editMode: Boolean,
    onLongPress: () -> Unit,
    onRunPrimary: () -> Unit,
    onRunSecondary: () -> Unit,
    onAdjustTemp: (Int) -> Unit,
    onCycleTimer: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onCycleSize: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = parseHexColor(box.palette.primaryHex)
    val highlight = parseHexColor(box.palette.highlightHex)
    val deep = parseHexColor(box.palette.deepHex)
    val isRunningThis = activeCommandId == box.id || (box.actionType == BoxActionType.CAR_STATUS && isRefreshingStatus)
    val isRunningSec = activeCommandId == "${box.id}:sec"
    val anyBusy = activeCommandId != null

    val isBigOrWideStart = box.actionType.isStartAction && (box.size == BoxSize.BIG || box.size == BoxSize.WIDE)

    GlassyBalloonCard(
        palette = box.palette,
        isSelected = editMode,
        modifier = modifier
            .height(
                when {
                    editMode && box.size == BoxSize.SMALL -> 166.dp
                    editMode && box.size == BoxSize.WIDE -> 160.dp
                    editMode && box.size == BoxSize.BIG -> 252.dp
                    else -> box.size.minHeightDp.dp
                }
            )
            .combinedClickable(
                onClick = {
                    if (editMode) {
                        onEdit()
                    } else if (!isBigOrWideStart) {
                        onRunPrimary()
                    }
                },
                onLongClick = onLongPress
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Optional Edit Controls Strip when Customize Mode is on
            if (editMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MiniEditIcon(Icons.AutoMirrored.Rounded.ArrowBack, enabled = index > 0, onClick = onMoveLeft)
                        MiniEditIcon(Icons.AutoMirrored.Rounded.ArrowForward, enabled = index < totalCount - 1, onClick = onMoveRight)
                        MiniEditIcon(Icons.Rounded.AspectRatio, enabled = true, onClick = onCycleSize)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MiniEditIcon(Icons.Rounded.Edit, enabled = true, tint = BrandBlue, onClick = onEdit)
                        MiniEditIcon(Icons.Rounded.Delete, enabled = true, tint = Crimson, onClick = onDelete)
                    }
                }
            }

            when {
                // === CAR STATUS BOX ===
                box.actionType == BoxActionType.CAR_STATUS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassyBalloonText(
                            text = box.title,
                            fontStyle = box.fontStyle,
                            fontSize = if (box.fontStyle == BoxFontStyle.HELLO_SCRIPT) 23.sp else 19.sp,
                            primaryColor = primary,
                            highlightColor = highlight,
                            deepColor = deep
                        )
                        if (isRunningThis) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = primary)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = primary, modifier = Modifier.size(19.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val doorText = when (status?.isLocked) {
                            true -> "Locked"
                            false -> "Unlocked"
                            null -> "Ready"
                        }
                        StatusMiniStat(
                            icon = if (status?.isLocked == false) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            label = "Doors",
                            value = doorText,
                            tint = if (status?.isLocked == false) Emerald else BrandBlue
                        )
                        StatusMiniStat(
                            icon = Icons.Rounded.PowerSettingsNew,
                            label = "Engine",
                            value = if (status?.engineRunning == true) "Running" else "Off",
                            tint = if (status?.engineRunning == true) HotAccent else TextSecondary
                        )
                        StatusMiniStat(
                            icon = Icons.Rounded.LocalGasStation,
                            label = "Fuel",
                            value = status?.fuelRangeMiles?.let { "$it mi" }
                                ?: status?.fuelLevelPercent?.let { "$it%" }
                                ?: "—",
                            tint = primary
                        )
                    }
                }

                // === BIG (2x2) START BOX: Rich info + inline temp/timer + optional Unlock corner pill + balanced Start button ===
                box.actionType.isStartAction && box.size == BoxSize.BIG -> {
                    val climate = box.resolvedClimate()

                    // Header row: Glassy 3D Title + Optional Secondary Pill (e.g. Unlock!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(boxActionIcon(box.actionType), null, tint = primary, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            GlassyBalloonText(
                                text = box.title,
                                fontStyle = box.fontStyle,
                                fontSize = if (box.fontStyle == BoxFontStyle.HELLO_SCRIPT) 28.sp else 24.sp,
                                primaryColor = primary,
                                highlightColor = highlight,
                                deepColor = deep
                            )
                        }

                        box.secondaryAction?.let { sec ->
                            val secColor = parseHexColor(defaultPaletteFor(sec).primaryHex)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.9f),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .border(1.dp, secColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                    .clickable(enabled = !anyBusy && !editMode) { onRunSecondary() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isRunningSec) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = secColor)
                                    } else {
                                        Icon(boxActionIcon(sec), null, tint = secColor, modifier = Modifier.size(15.dp))
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Text(sec.defaultLabel, color = secColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // Middle Info & Live Temp/Timer Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (box.showInlineControls && !editMode) {
                                GlassStepButton("−", primary) { onAdjustTemp(-1) }
                            }
                            GlassyBalloonText(
                                text = climate.formattedTemp(),
                                fontStyle = BoxFontStyle.BALLOON_3D,
                                fontSize = 34.sp,
                                primaryColor = primary,
                                highlightColor = highlight,
                                deepColor = deep
                            )
                            if (box.showInlineControls && !editMode) {
                                GlassStepButton("+", primary) { onAdjustTemp(+1) }
                            }
                        }

                        // Tappable Timer Pill
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier
                                .border(1.dp, primary.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                .clickable(enabled = box.showInlineControls && !editMode) { onCycleTimer() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Timer, null, tint = primary, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${climate.durationMinutes} min",
                                    color = deep,
                                    fontFamily = BalloonDisplayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    // Bottom Bar: Compact Info Pills on Left + Balanced Glossy Start Button on Right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val extras = buildList {
                                if (climate.defrost) add("Defrost")
                                if (climate.steeringWheelHeat) add("Wheel")
                                if (climate.driverSeat.apiValue != 0) add("Seat ${climate.driverSeat.label}")
                            }
                            Text(
                                text = if (extras.isEmpty()) TempScale.describe(climate.temperatureF) else extras.joinToString(" • "),
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (status?.isLocked == false) "Unlocked • Auto-locks first" else "Locked • Ready to start",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        GlossyBalloonButton(
                            text = "Start",
                            icon = Icons.Rounded.PowerSettingsNew,
                            palette = box.palette,
                            enabled = !anyBusy && !editMode,
                            isLoading = isRunningThis,
                            onClick = onRunPrimary,
                            height = 46.dp,
                            modifier = Modifier.width(126.dp)
                        )
                    }
                }

                // === WIDE (2x1) BOX ===
                box.size == BoxSize.WIDE -> {
                    val climate = if (box.actionType.isStartAction) box.resolvedClimate() else null
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            GlassyBalloonText(
                                text = box.title,
                                fontStyle = box.fontStyle,
                                fontSize = if (box.fontStyle == BoxFontStyle.HELLO_SCRIPT) 26.sp else 22.sp,
                                primaryColor = primary,
                                highlightColor = highlight,
                                deepColor = deep
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = climate?.summary() ?: defaultSubtitleFor(box.actionType, status),
                                color = TextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        GlossyBalloonButton(
                            text = if (box.actionType.isStartAction) "Start" else box.actionType.defaultLabel,
                            icon = boxActionIcon(box.actionType),
                            palette = box.palette,
                            enabled = !anyBusy && !editMode,
                            isLoading = isRunningThis,
                            onClick = onRunPrimary,
                            height = 44.dp
                        )
                    }
                }

                // === SMALL (1x1) & TALL (1x2) BOXES ===
                else -> {
                    val climate = if (box.actionType.isStartAction) box.resolvedClimate() else null
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isRunningThis) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.4.dp,
                                    color = primary
                                )
                            } else {
                                Icon(boxActionIcon(box.actionType), null, tint = primary, modifier = Modifier.size(22.dp))
                            }
                        }

                        if (climate != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = climate.formattedTemp(),
                                    color = deep,
                                    fontFamily = BalloonDisplayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Column {
                        GlassyBalloonText(
                            text = box.title,
                            fontStyle = box.fontStyle,
                            fontSize = if (box.fontStyle == BoxFontStyle.HELLO_SCRIPT) 24.sp else 21.sp,
                            primaryColor = primary,
                            highlightColor = highlight,
                            deepColor = deep
                        )
                        Text(
                            text = climate?.let { "${it.durationMinutes} min • tap to start" }
                                ?: defaultSubtitleFor(box.actionType, status),
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun defaultSubtitleFor(action: BoxActionType, status: VehicleStatus?): String = when (action) {
    BoxActionType.LOCK -> if (status?.isLocked == true) "Doors locked" else "Tap to lock"
    BoxActionType.UNLOCK -> if (status?.isLocked == false) "Doors unlocked" else "Tap to unlock"
    BoxActionType.STOP_ENGINE -> if (status?.engineRunning == true) "Engine running" else "Turn off car"
    BoxActionType.HORN_LIGHTS -> "Find parked car"
    BoxActionType.CAR_STATUS -> "Tap to refresh"
    else -> "Tap to start"
}

@Composable
private fun GlassStepButton(
    symbol: String,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.9f))
            .border(1.dp, accent.copy(alpha = 0.35f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            color = accent,
            fontFamily = BalloonDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp
        )
    }
}

@Composable
private fun MiniEditIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    tint: Color = TextPrimary,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (enabled) 0.92f else 0.45f))
            .border(1.dp, BorderLight, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) tint else TextSecondary.copy(alpha = 0.4f),
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun StatusMiniStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    tint: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(2.dp))
        Text(value, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(label, color = TextSecondary, fontSize = 10.sp)
    }
}
