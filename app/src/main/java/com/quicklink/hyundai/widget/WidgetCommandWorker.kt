package com.quicklink.hyundai.widget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.quicklink.hyundai.QuickLinkApplication
import com.quicklink.hyundai.R
import com.quicklink.hyundai.data.BlueLinkRepository
import com.quicklink.hyundai.model.QuickActionType
import com.quicklink.hyundai.model.WidgetKind
import com.quicklink.hyundai.model.WidgetSlot
import kotlinx.coroutines.delay

/**
 * Executes Blue Link remote commands triggered from Home Screen widgets reliably in the background.
 */
class WidgetCommandWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val appWidgetId = inputData.getInt(WidgetActionReceiver.EXTRA_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val kindName = inputData.getString(WidgetActionReceiver.EXTRA_WIDGET_KIND) ?: WidgetKind.SINGLE_BUTTON.name
        val actionName = inputData.getString(WidgetActionReceiver.EXTRA_ACTION_TYPE) ?: QuickActionType.UNLOCK.name
        val favoriteId = inputData.getString(WidgetActionReceiver.EXTRA_FAVORITE_ID)
        val customLabel = inputData.getString(WidgetActionReceiver.EXTRA_CUSTOM_LABEL)

        val kind = runCatching { WidgetKind.valueOf(kindName) }.getOrDefault(WidgetKind.SINGLE_BUTTON)
        val actionType = runCatching { QuickActionType.valueOf(actionName) }.getOrDefault(QuickActionType.UNLOCK)

        val repo = BlueLinkRepository.getInstance(applicationContext)
        val slot = WidgetSlot(
            actionType = actionType,
            favoriteId = favoriteId,
            customLabel = customLabel
        )

        val commandResult = repo.executeSlot(slot)
        val shortStatus = if (commandResult.success) "✓ ${commandResult.message}" else "✕ ${commandResult.message}"

        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val current = repo.store.getWidgetConfig(appWidgetId) ?: WidgetUpdater.defaultConfig(appWidgetId, kind)
            repo.store.saveWidgetConfig(
                current.copy(
                    isBusy = false,
                    lastStatusText = shortStatus,
                    lastStatusAtEpochMs = System.currentTimeMillis()
                )
            )
        }
        WidgetUpdater.refreshAllWidgets(applicationContext)
        postConfirmationNotification(
            title = repo.getSelectedVehicle()?.nickname ?: "QuickLink",
            message = commandResult.message
        )

        // Reset transient status text on the widget after a short display window
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            delay(8_000)
            val after = repo.store.getWidgetConfig(appWidgetId)
            if (after != null && !after.isBusy && after.lastStatusText == shortStatus) {
                repo.store.saveWidgetConfig(after.copy(lastStatusText = null))
                WidgetUpdater.updateWidget(
                    applicationContext,
                    AppWidgetManager.getInstance(applicationContext),
                    appWidgetId,
                    kind
                )
            }
        }

        return Result.success()
    }

    private fun postConfirmationNotification(title: String, message: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val notification = NotificationCompat.Builder(applicationContext, QuickLinkApplication.CHANNEL_WIDGET_STATUS)
            .setSmallIcon(R.drawable.ic_widget_car)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 4102
    }
}
