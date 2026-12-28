package com.quicklink.hyundai.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import com.quicklink.hyundai.data.BlueLinkRepository
import com.quicklink.hyundai.model.QuickActionType
import com.quicklink.hyundai.model.WidgetKind

/**
 * Handles 1-tap clicks from any QuickLink home screen widget without opening the app.
 */
class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_RUN_WIDGET_COMMAND) return

        val appWidgetId = intent.getIntExtra(EXTRA_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val kindName = intent.getStringExtra(EXTRA_WIDGET_KIND) ?: WidgetKind.SINGLE_BUTTON.name
        val actionTypeName = intent.getStringExtra(EXTRA_ACTION_TYPE) ?: QuickActionType.UNLOCK.name
        val favoriteId = intent.getStringExtra(EXTRA_FAVORITE_ID)
        val customLabel = intent.getStringExtra(EXTRA_CUSTOM_LABEL)

        val kind = runCatching { WidgetKind.valueOf(kindName) }.getOrDefault(WidgetKind.SINGLE_BUTTON)

        // Immediately show "Sending..." on the tapped widget for snappy visual feedback
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val repo = BlueLinkRepository.getInstance(context)
            val existing = repo.store.getWidgetConfig(appWidgetId) ?: WidgetUpdater.defaultConfig(appWidgetId, kind)
            repo.store.saveWidgetConfig(existing.copy(isBusy = true, lastStatusText = "Sending..."))
            WidgetUpdater.updateWidget(context, AppWidgetManager.getInstance(context), appWidgetId, kind)
        }

        val inputData = Data.Builder()
            .putInt(EXTRA_WIDGET_ID, appWidgetId)
            .putString(EXTRA_WIDGET_KIND, kind.name)
            .putString(EXTRA_ACTION_TYPE, actionTypeName)
            .putString(EXTRA_FAVORITE_ID, favoriteId)
            .putString(EXTRA_CUSTOM_LABEL, customLabel)
            .build()

        val workRequest = OneTimeWorkRequestBuilder<WidgetCommandWorker>()
            .setInputData(inputData)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "quicklink_widget_cmd_$appWidgetId",
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
    }

    companion object {
        const val ACTION_RUN_WIDGET_COMMAND = "com.quicklink.hyundai.ACTION_RUN_WIDGET_COMMAND"
        const val EXTRA_WIDGET_ID = "extra_widget_id"
        const val EXTRA_WIDGET_KIND = "extra_widget_kind"
        const val EXTRA_ACTION_TYPE = "extra_action_type"
        const val EXTRA_FAVORITE_ID = "extra_favorite_id"
        const val EXTRA_CUSTOM_LABEL = "extra_custom_label"
    }
}
