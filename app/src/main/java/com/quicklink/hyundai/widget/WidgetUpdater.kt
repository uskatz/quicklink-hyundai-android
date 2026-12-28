package com.quicklink.hyundai.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.quicklink.hyundai.MainActivity
import com.quicklink.hyundai.R
import com.quicklink.hyundai.data.BlueLinkRepository
import com.quicklink.hyundai.model.DefaultPresets
import com.quicklink.hyundai.model.FavoritePreset
import com.quicklink.hyundai.model.QuickActionType
import com.quicklink.hyundai.model.WidgetConfig
import com.quicklink.hyundai.model.WidgetKind
import com.quicklink.hyundai.model.WidgetSlot

object WidgetUpdater {

    fun refreshAllWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val singleIds = manager.getAppWidgetIds(ComponentName(context, QuickActionButtonWidgetProvider::class.java))
        singleIds.forEach { updateWidget(context, manager, it, WidgetKind.SINGLE_BUTTON) }

        val barIds = manager.getAppWidgetIds(ComponentName(context, QuickControlBarWidgetProvider::class.java))
        barIds.forEach { updateWidget(context, manager, it, WidgetKind.CONTROL_BAR) }

        val cardIds = manager.getAppWidgetIds(ComponentName(context, VehicleDashboardWidgetProvider::class.java))
        cardIds.forEach { updateWidget(context, manager, it, WidgetKind.DASHBOARD_CARD) }
    }

    fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        kind: WidgetKind
    ) {
        val repo = BlueLinkRepository.getInstance(context)
        val favorites = repo.getFavorites()
        val config = repo.store.getWidgetConfig(appWidgetId) ?: defaultConfig(appWidgetId, kind)

        val views = when (kind) {
            WidgetKind.SINGLE_BUTTON -> buildSingleActionViews(context, appWidgetId, config, favorites)
            WidgetKind.CONTROL_BAR -> buildControlBarViews(context, appWidgetId, config, favorites)
            WidgetKind.DASHBOARD_CARD -> buildDashboardCardViews(context, appWidgetId, config, repo, favorites)
        }

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    fun defaultConfig(appWidgetId: Int, kind: WidgetKind): WidgetConfig {
        return when (kind) {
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
            config.isBusy -> "Sending..."
            !config.lastStatusText.isNullOrBlank() -> config.lastStatusText
            else -> "Tap to run"
        }
        views.setTextViewText(R.id.widget_single_status, statusText)
        views.setTextColor(
            R.id.widget_single_status,
            if (config.isBusy || !config.lastStatusText.isNullOrBlank()) accentColor else Color.parseColor("#94A3B8")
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
            config.isBusy -> "Sending command..."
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
            config.isBusy -> "Sending command..."
            !config.lastStatusText.isNullOrBlank() -> config.lastStatusText
            status != null -> {
                val parts = mutableListOf<String>()
                status.isLocked?.let { parts += if (it) "Locked" else "Unlocked" }
                if (status.engineRunning == true) {
                    val temp = status.targetTempF?.let { " ${it}°F" } ?: ""
                    parts += "Running$temp"
                }
                status.fuelRangeMiles?.let { parts += "${it} mi" }
                    ?: status.fuelLevelPercent?.let { parts += "${it}% fuel" }
                if (parts.isEmpty()) "Connected • Tap any button" else parts.joinToString(" • ")
            }
            else -> "Tap to control your Hyundai"
        }
        views.setTextViewText(R.id.widget_card_subtitle, subtitle)

        // Tap header opens the main app
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            appWidgetId * 100 + 99,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_card_header, openPending)

        // Tap refresh button refreshes live vehicle status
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

    private fun actionPendingIntent(
        context: Context,
        appWidgetId: Int,
        slotIndex: Int,
        slot: WidgetSlot,
        kind: WidgetKind
    ): PendingIntent {
        val intent = Intent(context, WidgetActionReceiver::class.java).apply {
            action = WidgetActionReceiver.ACTION_RUN_WIDGET_COMMAND
            putExtra(WidgetActionReceiver.EXTRA_WIDGET_ID, appWidgetId)
            putExtra(WidgetActionReceiver.EXTRA_WIDGET_KIND, kind.name)
            putExtra(WidgetActionReceiver.EXTRA_ACTION_TYPE, slot.actionType.name)
            putExtra(WidgetActionReceiver.EXTRA_FAVORITE_ID, slot.favoriteId)
            putExtra(WidgetActionReceiver.EXTRA_CUSTOM_LABEL, slot.customLabel)
        }
        val requestCode = (appWidgetId * 31) + slotIndex
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun iconResFor(actionType: QuickActionType): Int = when (actionType) {
        QuickActionType.LOCK -> R.drawable.ic_widget_lock
        QuickActionType.UNLOCK -> R.drawable.ic_widget_unlock
        QuickActionType.START_DEFAULT -> R.drawable.ic_widget_power
        QuickActionType.START_FAVORITE -> R.drawable.ic_widget_star
        QuickActionType.STOP_ENGINE -> R.drawable.ic_widget_stop
        QuickActionType.HORN_LIGHTS -> R.drawable.ic_widget_horn
        QuickActionType.REFRESH -> R.drawable.ic_widget_refresh
    }

    private fun parseColorSafe(hex: String): Int {
        return runCatching { Color.parseColor(hex) }.getOrDefault(Color.parseColor("#38BDF8"))
    }
}
