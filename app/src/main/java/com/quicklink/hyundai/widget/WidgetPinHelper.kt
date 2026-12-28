package com.quicklink.hyundai.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import com.quicklink.hyundai.data.BlueLinkRepository
import com.quicklink.hyundai.model.WidgetConfig
import com.quicklink.hyundai.model.WidgetKind

data class PinWidgetResult(
    val supported: Boolean,
    val message: String
)

object WidgetPinHelper {
    fun requestPinWidget(context: Context, config: WidgetConfig): PinWidgetResult {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !appWidgetManager.isRequestPinAppWidgetSupported) {
            return PinWidgetResult(
                supported = false,
                message = "Long-press your home screen -> Widgets -> QuickLink to place this widget."
            )
        }

        val repo = BlueLinkRepository.getInstance(context)
        repo.store.savePendingPinConfig(config)

        val providerClass = when (config.kind) {
            WidgetKind.CLIMATE_HOT -> HotStartWidgetProvider::class.java
            WidgetKind.CLIMATE_COLD -> ColdStartWidgetProvider::class.java
            WidgetKind.SINGLE_BUTTON -> QuickActionButtonWidgetProvider::class.java
            WidgetKind.CONTROL_BAR -> QuickControlBarWidgetProvider::class.java
            WidgetKind.DASHBOARD_CARD -> VehicleDashboardWidgetProvider::class.java
        }
        val provider = ComponentName(context, providerClass)

        val callbackIntent = Intent(context, WidgetPinReceiver::class.java).apply {
            action = WidgetPinReceiver.ACTION_WIDGET_PINNED
            putExtra(WidgetPinReceiver.EXTRA_WIDGET_KIND, config.kind.name)
        }
        val successCallback = PendingIntent.getBroadcast(
            context,
            (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
            callbackIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )

        val accepted = appWidgetManager.requestPinAppWidget(provider, null, successCallback)
        return if (accepted) {
            PinWidgetResult(
                supported = true,
                message = "Tap Add in Android's popup to place your widget on the home screen!"
            )
        } else {
            PinWidgetResult(
                supported = false,
                message = "Could not pin automatically. Long-press your home screen -> Widgets -> QuickLink."
            )
        }
    }
}
