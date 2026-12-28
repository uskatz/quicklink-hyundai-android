package com.quicklink.hyundai.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.quicklink.hyundai.MainActivity
import com.quicklink.hyundai.R
import com.quicklink.hyundai.data.BlueLinkRepository
import com.quicklink.hyundai.model.DefaultPresets
import com.quicklink.hyundai.model.FavoritePreset
import com.quicklink.hyundai.model.QuickActionType
import com.quicklink.hyundai.model.TempScale
import com.quicklink.hyundai.model.WidgetConfig
import com.quicklink.hyundai.model.WidgetKind
import com.quicklink.hyundai.model.WidgetSlot

object WidgetUpdater {

    fun refreshAllWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)

        manager.getAppWidgetIds(ComponentName(context, HotStartWidgetProvider::class.java))
            .forEach { updateWidget(context, manager, it, WidgetKind.CLIMATE_HOT) }

        manager.getAppWidgetIds(ComponentName(context, ColdStartWidgetProvider::class.java))
            .forEach { updateWidget(context, manager, it, WidgetKind.CLIMATE_COLD) }

        manager.getAppWidgetIds(ComponentName(context, QuickActionButtonWidgetProvider::class.java))
            .forEach { updateWidget(context, manager, it, WidgetKind.SINGLE_BUTTON) }

        manager.getAppWidgetIds(ComponentName(context, QuickControlBarWidgetProvider::class.java))
            .forEach { updateWidget(context, manager, it, WidgetKind.CONTROL_BAR) }

        manager.getAppWidgetIds(ComponentName(context, VehicleDashboardWidgetProvider::class.java))
            .forEach { updateWidget(context, manager, it, WidgetKind.DASHBOARD_CARD) }
    }

    fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        kind: WidgetKind
    ) {
        val repo = BlueLinkRepository.getInstance(context)
        val favorites = repo.getFavorites()
        val config = repo.store.getWidgetConfig(appWidgetId) ?: defaultConfig(appWidgetId, kind).also {
            repo.store.saveWidgetConfig(it)
        }

        val views = when (kind) {
            WidgetKind.CLIMATE_HOT -> buildClimateStartViews(context, appWidgetId, config, isHot = true, repo = repo, favorites = favorites)
            WidgetKind.CLIMATE_COLD -> buildClimateStartViews(context, appWidgetId, config, isHot = false, repo = repo, favorites = favorites)
            WidgetKind.SINGLE_BUTTON -> buildSingleActionViews(context, appWidgetId, config, favorites)
            WidgetKind.CONTROL_BAR -> buildControlBarViews(context, appWidgetId, config, favorites)
            WidgetKind.DASHBOARD_CARD -> buildDashboardCardViews(context, appWidgetId, config, repo, favorites)
        }

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    fun defaultConfig(appWidgetId: Int, kind: WidgetKind): WidgetConfig {
        return when (kind) {
            WidgetKind.CLIMATE_HOT -> WidgetConfig(
                appWidgetId = appWidgetId,
                kind = WidgetKind.CLIMATE_HOT,
                title = "Hot Start",
                slots = listOf(
                    WidgetSlot(
                        actionType = QuickActionType.START_HOT,
                        customLabel = "Hot Start",
                        accentHex = "#EA580C",
                        customClimate = DefaultPresets.hotClimate()
                    )
                )
            )
            WidgetKind.CLIMATE_COLD -> WidgetConfig(
                appWidgetId = appWidgetId,
                kind = WidgetKind.CLIMATE_COLD,
                title = "Cold Start",
                slots = listOf(
                    WidgetSlot(
                        actionType = QuickActionType.START_COLD,
                        customLabel = "Cold Start",
                        accentHex = "#0284C7",
                        customClimate = DefaultPresets.coldClimate()
                    )
                )
            )
            WidgetKind.SINGLE_BUTTON -> WidgetConfig(
                appWidgetId = appWidgetId,
                kind = WidgetKind.SINGLE_BUTTON,
                title = "Unlock",
                slots = listOf(WidgetSlot(QuickActionType.UNLOCK, customLabel = "Unlock"))
            )
            WidgetKind.CONTROL_BAR -> WidgetConfig(
                appWidgetId = appWidgetId,
                kind = WidgetKind.CONTROL_BAR,
                title = "QuickLink",
                slots = DefaultPresets.defaultControlBarSlots()
            )
            WidgetKind.DASHBOARD_CARD -> WidgetConfig(
                appWidgetId = appWidgetId,
                kind = WidgetKind.DASHBOARD_CARD,
                title = "My Hyundai",
                slots = DefaultPresets.defaultControlBarSlots()
            )
        }
    }

    private fun buildClimateStartViews(
        context: Context,
        appWidgetId: Int,
        config: WidgetConfig,
        isHot: Boolean,
        repo: BlueLinkRepository,
        favorites: List<FavoritePreset>
    ): RemoteViews {
        val layoutRes = if (isHot) R.layout.widget_climate_start else R.layout.widget_climate_start_cold
        val views = RemoteViews(context.packageName, layoutRes)
        val kind = if (isHot) WidgetKind.CLIMATE_HOT else WidgetKind.CLIMATE_COLD
        val fallbackAction = if (isHot) QuickActionType.START_HOT else QuickActionType.START_COLD
        val slot = config.slots.firstOrNull() ?: WidgetSlot(
            actionType = fallbackAction,
            customClimate = if (isHot) DefaultPresets.hotClimate() else DefaultPresets.coldClimate()
        )
        val climate = slot.resolveClimate(repo.getActiveClimateOptions(), favorites)
        val accentHex = if (isHot) "#EA580C" else "#0284C7"
        val accentColor = parseColorSafe(slot.accentHex ?: accentHex)
        val tempLabel = TempScale.format(climate.temperatureF)

        views.setTextViewText(R.id.widget_climate_title, slot.resolveLabel(favorites))
        views.setTextViewText(R.id.widget_climate_temp, tempLabel)
        views.setTextViewText(R.id.widget_climate_timer, "${climate.durationMinutes} min")
        views.setTextViewText(R.id.widget_climate_start, if (config.isBusy) "..." else "Start")

        val statusText = when {
            config.isBusy -> config.lastStatusText ?: "Sending ($tempLabel • ${climate.durationMinutes}m)..."
            !config.lastStatusText.isNullOrBlank() -> config.lastStatusText
            else -> null
        }
        if (statusText != null) {
            views.setViewVisibility(R.id.widget_climate_status, View.VISIBLE)
            views.setTextViewText(R.id.widget_climate_status, statusText)
            views.setTextColor(R.id.widget_climate_status, accentColor)
        } else {
            views.setViewVisibility(R.id.widget_climate_status, View.GONE)
        }

        // Tap title/header to open this widget's full visual configurator
        views.setOnClickPendingIntent(
            R.id.widget_climate_header,
            openConfigPendingIntent(context, appWidgetId)
        )
        // Tap [-] to lower temperature (down to LO)
        views.setOnClickPendingIntent(
            R.id.widget_climate_minus,
            adjustTempPendingIntent(context, appWidgetId, kind, delta = -1, requestOffset = 11)
        )
        // Tap [+] to raise temperature (up to HI)
        views.setOnClickPendingIntent(
            R.id.widget_climate_plus,
            adjustTempPendingIntent(context, appWidgetId, kind, delta = +1, requestOffset = 12)
        )
        // Tap timer pill to cycle run duration (3m -> 5m -> 8m -> 10m)
        views.setOnClickPendingIntent(
            R.id.widget_climate_timer,
            cycleTimerPendingIntent(context, appWidgetId, kind, requestOffset = 13)
        )
        // Tap [Start] to auto-lock (if unlocked) & start car with this widget's temp & timer
        views.setOnClickPendingIntent(
            R.id.widget_climate_start,
            actionPendingIntent(context, appWidgetId, 0, slot, kind)
        )

        return views
    }

    private fun buildSingleActionViews(
        context: Context,
        appWidgetId: Int,
        config: WidgetConfig,
        favorites: List<FavoritePreset>
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_single_action)
        val slot = config.slots.firstOrNull() ?: WidgetSlot(QuickActionType.UNLOCK)
        val label = slot.resolveLabel(favorites)
        val accentColor = parseColorSafe(slot.resolveAccentHex(favorites))

        views.setImageViewResource(R.id.widget_single_icon, iconResFor(slot.actionType))
        views.setInt(R.id.widget_single_icon, "setColorFilter", accentColor)
        views.setTextViewText(R.id.widget_single_label, label)

        val statusText = when {
            config.isBusy -> config.lastStatusText ?: "Sending..."
            !config.lastStatusText.isNullOrBlank() -> config.lastStatusText
            slot.customClimate != null -> "${slot.customClimate.formattedTemp()} • ${slot.customClimate.durationMinutes}m"
            else -> "Tap to run"
        }
        views.setTextViewText(R.id.widget_single_status, statusText)
        views.setTextColor(
            R.id.widget_single_status,
            if (config.isBusy || !config.lastStatusText.isNullOrBlank()) accentColor else Color.parseColor("#64748B")
        )

        views.setOnClickPendingIntent(
            R.id.widget_single_root,
            actionPendingIntent(context, appWidgetId, 0, slot, WidgetKind.SINGLE_BUTTON)
        )
        return views
    }

    private fun buildControlBarViews(
        context: Context,
        appWidgetId: Int,
        config: WidgetConfig,
        favorites: List<FavoritePreset>
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_control_bar)
        val slots = config.slots.ifEmpty { DefaultPresets.defaultControlBarSlots() }

        bindFourSlotRow(context, views, appWidgetId, slots, favorites, WidgetKind.CONTROL_BAR)

        val statusLine = when {
            config.isBusy -> config.lastStatusText ?: "Sending command..."
            !config.lastStatusText.isNullOrBlank() -> config.lastStatusText
            else -> null
        }
        if (statusLine != null) {
            views.setViewVisibility(R.id.widget_bar_status, View.VISIBLE)
            views.setTextViewText(R.id.widget_bar_status, statusLine)
        } else {
            views.setViewVisibility(R.id.widget_bar_status, View.GONE)
        }

        return views
    }

    private fun buildDashboardCardViews(
        context: Context,
        appWidgetId: Int,
        config: WidgetConfig,
        repo: BlueLinkRepository,
        favorites: List<FavoritePreset>
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_dashboard_card)
        val vehicle = repo.getSelectedVehicle()
        val status = repo.getCachedStatus(vehicle)

        views.setTextViewText(R.id.widget_card_title, vehicle?.nickname ?: config.title)

        val subtitle = when {
            config.isBusy -> config.lastStatusText ?: "Sending command..."
            !config.lastStatusText.isNullOrBlank() -> config.lastStatusText
            status != null -> {
                val parts = mutableListOf<String>()
                status.isLocked?.let { parts += if (it) "Locked" else "Unlocked" }
                if (status.engineRunning == true) {
                    val temp = status.targetTempF?.let { " ${TempScale.format(it)}" } ?: ""
                    parts += "Running$temp"
                }
                status.fuelRangeMiles?.let { parts += "${it} mi" }
                    ?: status.fuelLevelPercent?.let { parts += "${it}% fuel" }
                if (parts.isEmpty()) "Ready • Tap any control" else parts.joinToString(" • ")
            }
            else -> "Tap to control your Hyundai"
        }
        views.setTextViewText(R.id.widget_card_subtitle, subtitle)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            data = Uri.parse("quicklink://open/$appWidgetId")
        }
        val openPending = PendingIntent.getActivity(
            context,
            appWidgetId * 100 + 99,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_card_header, openPending)

        views.setInt(R.id.widget_card_refresh, "setColorFilter", Color.parseColor("#0066FF"))
        val refreshSlot = WidgetSlot(QuickActionType.REFRESH, customLabel = "Refresh")
        views.setOnClickPendingIntent(
            R.id.widget_card_refresh,
            actionPendingIntent(context, appWidgetId, 9, refreshSlot, WidgetKind.DASHBOARD_CARD)
        )

        val slots = config.slots.ifEmpty { DefaultPresets.defaultControlBarSlots() }
        bindFourSlotRow(context, views, appWidgetId, slots, favorites, WidgetKind.DASHBOARD_CARD)

        return views
    }

    private fun bindFourSlotRow(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        slots: List<WidgetSlot>,
        favorites: List<FavoritePreset>,
        kind: WidgetKind
    ) {
        val btnIds = intArrayOf(R.id.slot_btn_0, R.id.slot_btn_1, R.id.slot_btn_2, R.id.slot_btn_3)
        val iconIds = intArrayOf(R.id.slot_icon_0, R.id.slot_icon_1, R.id.slot_icon_2, R.id.slot_icon_3)
        val labelIds = intArrayOf(R.id.slot_label_0, R.id.slot_label_1, R.id.slot_label_2, R.id.slot_label_3)

        for (i in 0 until 4) {
            val slot = slots.getOrNull(i)
            if (slot == null) {
                views.setViewVisibility(btnIds[i], View.GONE)
            } else {
                views.setViewVisibility(btnIds[i], View.VISIBLE)
                val accent = parseColorSafe(slot.resolveAccentHex(favorites))
                views.setImageViewResource(iconIds[i], iconResFor(slot.actionType))
                views.setInt(iconIds[i], "setColorFilter", accent)
                views.setTextViewText(labelIds[i], slot.resolveLabel(favorites))
                views.setOnClickPendingIntent(
                    btnIds[i],
                    actionPendingIntent(context, appWidgetId, i, slot, kind)
                )
            }
        }
    }

    private fun openConfigPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
        val intent = Intent(context, WidgetConfigActivity::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_CONFIGURE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            data = Uri.parse("quicklink://config/$appWidgetId")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            (appWidgetId * 31) + 19,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun adjustTempPendingIntent(
        context: Context,
        appWidgetId: Int,
        kind: WidgetKind,
        delta: Int,
        requestOffset: Int
    ): PendingIntent {
        val providerClass = if (kind == WidgetKind.CLIMATE_COLD) {
            ColdStartWidgetProvider::class.java
        } else {
            HotStartWidgetProvider::class.java
        }
        val intent = Intent(context, providerClass).apply {
            action = WidgetActionReceiver.ACTION_ADJUST_WIDGET_TEMP
            data = Uri.parse("quicklink://widget/$appWidgetId/temp/$delta")
            putExtra(WidgetActionReceiver.EXTRA_WIDGET_ID, appWidgetId)
            putExtra(WidgetActionReceiver.EXTRA_WIDGET_KIND, kind.name)
            putExtra(WidgetActionReceiver.EXTRA_TEMP_DELTA, delta)
        }
        return PendingIntent.getBroadcast(
            context,
            (appWidgetId * 31) + requestOffset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun cycleTimerPendingIntent(
        context: Context,
        appWidgetId: Int,
        kind: WidgetKind,
        requestOffset: Int
    ): PendingIntent {
        val providerClass = if (kind == WidgetKind.CLIMATE_COLD) {
            ColdStartWidgetProvider::class.java
        } else {
            HotStartWidgetProvider::class.java
        }
        val intent = Intent(context, providerClass).apply {
            action = WidgetActionReceiver.ACTION_CYCLE_WIDGET_TIMER
            data = Uri.parse("quicklink://widget/$appWidgetId/timer")
            putExtra(WidgetActionReceiver.EXTRA_WIDGET_ID, appWidgetId)
            putExtra(WidgetActionReceiver.EXTRA_WIDGET_KIND, kind.name)
        }
        return PendingIntent.getBroadcast(
            context,
            (appWidgetId * 31) + requestOffset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionPendingIntent(
        context: Context,
        appWidgetId: Int,
        slotIndex: Int,
        slot: WidgetSlot,
        kind: WidgetKind
    ): PendingIntent {
        // Launch translucent foreground WidgetRunActivity via getActivity so Android NEVER
        // throttles or blocks execution in the background, and the user sees live progress.
        val intent = Intent(context, WidgetRunActivity::class.java).apply {
            action = WidgetActionReceiver.ACTION_RUN_WIDGET_COMMAND
            data = Uri.parse("quicklink://widget/$appWidgetId/slot/$slotIndex/${slot.actionType.name}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TASK or
                Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            putExtra(WidgetActionReceiver.EXTRA_WIDGET_ID, appWidgetId)
            putExtra(WidgetActionReceiver.EXTRA_SLOT_INDEX, slotIndex)
            putExtra(WidgetActionReceiver.EXTRA_WIDGET_KIND, kind.name)
            putExtra(WidgetActionReceiver.EXTRA_ACTION_TYPE, slot.actionType.name)
            putExtra(WidgetActionReceiver.EXTRA_FAVORITE_ID, slot.favoriteId)
            putExtra(WidgetActionReceiver.EXTRA_CUSTOM_LABEL, slot.customLabel)
        }
        return PendingIntent.getActivity(
            context,
            (appWidgetId * 31) + slotIndex,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun iconResFor(actionType: QuickActionType): Int = when (actionType) {
        QuickActionType.LOCK -> R.drawable.ic_widget_lock
        QuickActionType.UNLOCK -> R.drawable.ic_widget_unlock
        QuickActionType.START_HOT -> R.drawable.ic_widget_flame
        QuickActionType.START_COLD -> R.drawable.ic_widget_snowflake
        QuickActionType.START_DEFAULT -> R.drawable.ic_widget_power
        QuickActionType.START_FAVORITE -> R.drawable.ic_widget_star
        QuickActionType.STOP_ENGINE -> R.drawable.ic_widget_stop
        QuickActionType.HORN_LIGHTS -> R.drawable.ic_widget_horn
        QuickActionType.REFRESH -> R.drawable.ic_widget_refresh
    }

    private fun parseColorSafe(hex: String): Int {
        return runCatching { Color.parseColor(hex) }.getOrDefault(Color.parseColor("#0066FF"))
    }
}
