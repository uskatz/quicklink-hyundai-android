package com.quicklink.hyundai.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.quicklink.hyundai.data.BlueLinkRepository
import com.quicklink.hyundai.model.WidgetKind

abstract class BaseQuickLinkWidgetProvider(private val kind: WidgetKind) : AppWidgetProvider() {
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdater.refreshAllWidgets(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val repo = BlueLinkRepository.getInstance(context)
        appWidgetIds.forEach { widgetId ->
            if (repo.store.getWidgetConfig(widgetId) == null) {
                val pending = repo.store.consumePendingPinConfig()
                if (pending != null && pending.kind == kind) {
                    repo.store.saveWidgetConfig(pending.copy(appWidgetId = widgetId))
                }
            }
            WidgetUpdater.updateWidget(context, appWidgetManager, widgetId, kind)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        WidgetUpdater.updateWidget(context, appWidgetManager, appWidgetId, kind)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val store = BlueLinkRepository.getInstance(context).store
        appWidgetIds.forEach { store.deleteWidgetConfig(it) }
    }
}

class HotStartWidgetProvider : BaseQuickLinkWidgetProvider(WidgetKind.CLIMATE_HOT)

class ColdStartWidgetProvider : BaseQuickLinkWidgetProvider(WidgetKind.CLIMATE_COLD)

class QuickActionButtonWidgetProvider : BaseQuickLinkWidgetProvider(WidgetKind.SINGLE_BUTTON)

class QuickControlBarWidgetProvider : BaseQuickLinkWidgetProvider(WidgetKind.CONTROL_BAR)

class VehicleDashboardWidgetProvider : BaseQuickLinkWidgetProvider(WidgetKind.DASHBOARD_CARD)

class WidgetPinReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_WIDGET_PINNED) return

        val kindName = intent.getStringExtra(EXTRA_WIDGET_KIND) ?: WidgetKind.SINGLE_BUTTON.name
        val kind = runCatching { WidgetKind.valueOf(kindName) }.getOrDefault(WidgetKind.SINGLE_BUTTON)
        val manager = AppWidgetManager.getInstance(context)
        val repo = BlueLinkRepository.getInstance(context)

        var appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )

        // Fallback for launchers (e.g. Samsung One UI) that don't include EXTRA_APPWIDGET_ID on pin callback
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            val providerClass = when (kind) {
                WidgetKind.CLIMATE_HOT -> HotStartWidgetProvider::class.java
                WidgetKind.CLIMATE_COLD -> ColdStartWidgetProvider::class.java
                WidgetKind.SINGLE_BUTTON -> QuickActionButtonWidgetProvider::class.java
                WidgetKind.CONTROL_BAR -> QuickControlBarWidgetProvider::class.java
                WidgetKind.DASHBOARD_CARD -> VehicleDashboardWidgetProvider::class.java
            }
            val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
            appWidgetId = ids.lastOrNull { repo.store.getWidgetConfig(it) == null }
                ?: ids.lastOrNull()
                ?: AppWidgetManager.INVALID_APPWIDGET_ID
        }

        val pending = repo.store.consumePendingPinConfig()
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val finalConfig = if (pending != null && pending.kind == kind) {
                pending.copy(appWidgetId = appWidgetId)
            } else {
                repo.store.getWidgetConfig(appWidgetId) ?: WidgetUpdater.defaultConfig(appWidgetId, kind)
            }
            repo.store.saveWidgetConfig(finalConfig)
        }

        // Refresh all active widgets so every PendingIntent is guaranteed bound
        WidgetUpdater.refreshAllWidgets(context)
    }

    companion object {
        const val ACTION_WIDGET_PINNED = "com.quicklink.hyundai.ACTION_WIDGET_PINNED"
        const val EXTRA_WIDGET_KIND = "extra_widget_kind"
    }
}
