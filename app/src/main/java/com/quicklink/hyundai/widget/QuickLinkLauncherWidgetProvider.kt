package com.quicklink.hyundai.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import com.quicklink.hyundai.MainActivity
import com.quicklink.hyundai.R
import com.quicklink.hyundai.data.BlueLinkRepository

/**
 * Simple, 100%-reliable Home Screen Widget whose sole job is opening QuickLink instantaneously
 * so all controls run smoothly inside the customizable dashboard.
 */
class QuickLinkLauncherWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, QuickLinkLauncherWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val repo = BlueLinkRepository.getInstance(context)
            val vehicle = repo.getSelectedVehicle()
            val status = repo.getCachedStatus(vehicle)

            val views = RemoteViews(context.packageName, R.layout.widget_quick_open)
            views.setTextViewText(R.id.widget_quick_open_title, vehicle?.nickname ?: "QuickLink")

            val subtitle = buildString {
                when (status?.isLocked) {
                    true -> append("Locked")
                    false -> append("Unlocked")
                    null -> append("Tap to open")
                }
                if (status?.engineRunning == true) append(" • Running")
                status?.fuelRangeMiles?.let { append(" • $it mi") }
            }
            views.setTextViewText(R.id.widget_quick_open_subtitle, subtitle)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_quick_open_root, pending)
            manager.updateAppWidget(appWidgetId, views)
        }

        fun requestPin(context: Context): Pair<Boolean, String> {
            val manager = AppWidgetManager.getInstance(context)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !manager.isRequestPinAppWidgetSupported) {
                return false to "Long-press your home screen -> Widgets -> QuickLink to add it."
            }
            val provider = ComponentName(context, QuickLinkLauncherWidgetProvider::class.java)
            val accepted = manager.requestPinAppWidget(provider, null, null)
            return if (accepted) {
                true to "Confirm Add in Android's popup to place the QuickLink widget!"
            } else {
                false to "Long-press your home screen -> Widgets -> QuickLink to add it."
            }
        }
    }
}
