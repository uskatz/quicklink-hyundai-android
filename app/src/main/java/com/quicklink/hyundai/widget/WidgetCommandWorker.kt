package com.quicklink.hyundai.widget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.quicklink.hyundai.QuickLinkApplication
import com.quicklink.hyundai.R
import com.quicklink.hyundai.data.BlueLinkRepository
import com.quicklink.hyundai.model.CommandResult
import com.quicklink.hyundai.model.QuickActionType
import com.quicklink.hyundai.model.WidgetKind
import com.quicklink.hyundai.model.WidgetSlot
import kotlinx.coroutines.delay

/**
 * Executes Blue Link remote commands triggered from Home Screen widgets in the background,
 * including auto-locking unlocked cars before starting and showing live progress on the widget.
 */
class WidgetCommandWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val notification = NotificationCompat.Builder(applicationContext, QuickLinkApplication.CHANNEL_WIDGET_STATUS)
            .setSmallIcon(R.drawable.ic_widget_car)
            .setContentTitle("QuickLink")
            .setContentText("Sending command to your Hyundai...")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        return ForegroundInfo(FOREGROUND_NOTIFICATION_ID, notification)
    }

    override suspend fun doWork(): Result {
        val appWidgetId = inputData.getInt(WidgetActionReceiver.EXTRA_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val slotIndex = inputData.getInt(WidgetActionReceiver.EXTRA_SLOT_INDEX, 0)
        val kindName = inputData.getString(WidgetActionReceiver.EXTRA_WIDGET_KIND) ?: WidgetKind.SINGLE_BUTTON.name
        val actionName = inputData.getString(WidgetActionReceiver.EXTRA_ACTION_TYPE) ?: QuickActionType.UNLOCK.name
        val favoriteId = inputData.getString(WidgetActionReceiver.EXTRA_FAVORITE_ID)
        val customLabel = inputData.getString(WidgetActionReceiver.EXTRA_CUSTOM_LABEL)

        val kind = runCatching { WidgetKind.valueOf(kindName) }.getOrDefault(WidgetKind.SINGLE_BUTTON)
        val actionType = runCatching { QuickActionType.valueOf(actionName) }.getOrDefault(QuickActionType.UNLOCK)

        val repo = BlueLinkRepository.getInstance(applicationContext)

        val savedSlot = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID && slotIndex in 0..3) {
            repo.store.getWidgetConfig(appWidgetId)?.slots?.getOrNull(slotIndex)
        } else {
            null
        }
        val slot = savedSlot ?: WidgetSlot(
            actionType = actionType,
            favoriteId = favoriteId,
            customLabel = customLabel
        )

        val commandResult = try {
            repo.executeSlot(slot) { progressText ->
                updateWidgetBanner(repo, appWidgetId, kind, isBusy = true, statusText = progressText)
            }
        } catch (e: Exception) {
            CommandResult(false, e.message ?: "Command failed")
        }

        val shortStatus = if (commandResult.success) "✓ ${commandResult.message}" else "✕ ${commandResult.message}"
        updateWidgetBanner(repo, appWidgetId, kind, isBusy = false, statusText = shortStatus)
        WidgetUpdater.refreshAllWidgets(applicationContext)

        showToastOnMain(if (commandResult.success) commandResult.message else "QuickLink: ${commandResult.message}")
        postConfirmationNotification(
            title = repo.getSelectedVehicle()?.nickname ?: "QuickLink",
            message = commandResult.message
        )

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

    private fun updateWidgetBanner(
        repo: BlueLinkRepository,
        appWidgetId: Int,
        kind: WidgetKind,
        isBusy: Boolean,
        statusText: String
    ) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val current = repo.store.getWidgetConfig(appWidgetId) ?: WidgetUpdater.defaultConfig(appWidgetId, kind)
        repo.store.saveWidgetConfig(
            current.copy(
                isBusy = isBusy,
                lastStatusText = statusText,
                lastStatusAtEpochMs = System.currentTimeMillis()
            )
        )
        WidgetUpdater.updateWidget(
            applicationContext,
            AppWidgetManager.getInstance(applicationContext),
            appWidgetId,
            kind
        )
    }

    private fun showToastOnMain(message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
        }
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
        private const val FOREGROUND_NOTIFICATION_ID = 4103
    }
}
