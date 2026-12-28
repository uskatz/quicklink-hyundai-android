package com.quicklink.hyundai.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.quicklink.hyundai.data.BlueLinkRepository
import com.quicklink.hyundai.model.WidgetKind

abstract class BaseQuickLinkWidgetProvider(private val kind: WidgetKind) : AppWidgetProvider() {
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
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return

        val kindName = intent.getStringExtra(EXTRA_WIDGET_KIND) ?: WidgetKind.SINGLE_BUTTON.name
        val kind = runCatching { WidgetKind.valueOf(kindName) }.getOrDefault(WidgetKind.SINGLE_BUTTON)

        val repo = BlueLinkRepository.getInstance(context)
        val pending = repo.store.consumePendingPinConfig()
        val finalConfig = if (pending != null && pending.kind == kind) {
            pending.copy(appWidgetId = appWidgetId)
        } else {
            repo.store.getWidgetConfig(appWidgetId) ?: WidgetUpdater.defaultConfig(appWidgetId, kind)
        }

        repo.store.saveWidgetConfig(finalConfig)
        WidgetUpdater.updateWidget(context, AppWidgetManager.getInstance(context), appWidgetId, kind)
    }

    companion object {
        const val ACTION_WIDGET_PINNED = "com.quicklink.hyundai.ACTION_WIDGET_PINNED"
        const val EXTRA_WIDGET_KIND = "extra_widget_kind"
    }
}
