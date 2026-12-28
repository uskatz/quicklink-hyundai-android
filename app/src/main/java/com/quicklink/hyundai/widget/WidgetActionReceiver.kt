package com.quicklink.hyundai.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.quicklink.hyundai.data.BlueLinkRepository
import com.quicklink.hyundai.model.DefaultPresets
import com.quicklink.hyundai.model.QuickActionType
import com.quicklink.hyundai.model.TempScale
import com.quicklink.hyundai.model.WidgetKind
import com.quicklink.hyundai.model.WidgetSlot

/**
 * Handles 1-tap widget clicks AND instant on-widget temperature (LO..62..82..HI) and timer changes.
 */
class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appWidgetId = intent.getIntExtra(EXTRA_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val kindName = intent.getStringExtra(EXTRA_WIDGET_KIND) ?: WidgetKind.SINGLE_BUTTON.name
        val kind = runCatching { WidgetKind.valueOf(kindName) }.getOrDefault(WidgetKind.SINGLE_BUTTON)

        when (intent.action) {
            ACTION_ADJUST_WIDGET_TEMP -> {
                val delta = intent.getIntExtra(EXTRA_TEMP_DELTA, 0)
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID && delta != 0) {
                    updateClimateSlot(context, appWidgetId, kind) { climate ->
                        climate.copy(temperatureF = TempScale.clamp(climate.temperatureF + delta))
                    }
                }
            }

            ACTION_CYCLE_WIDGET_TIMER -> {
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val steps = listOf(3, 5, 8, 10)
                    updateClimateSlot(context, appWidgetId, kind) { climate ->
                        val next = steps.firstOrNull { it > climate.durationMinutes } ?: steps.first()
                        climate.copy(durationMinutes = next)
                    }
                }
            }

            ACTION_RUN_WIDGET_COMMAND -> {
                val slotIndex = intent.getIntExtra(EXTRA_SLOT_INDEX, 0)
                val actionTypeName = intent.getStringExtra(EXTRA_ACTION_TYPE) ?: QuickActionType.UNLOCK.name
                val favoriteId = intent.getStringExtra(EXTRA_FAVORITE_ID)
                val customLabel = intent.getStringExtra(EXTRA_CUSTOM_LABEL)

                val actionType = runCatching { QuickActionType.valueOf(actionTypeName) }
                    .getOrDefault(QuickActionType.UNLOCK)
                val label = customLabel?.takeIf { it.isNotBlank() } ?: actionType.defaultLabel

                // Immediate visual + toast confirmation that the tap registered
                Toast.makeText(context.applicationContext, "QuickLink: $label...", Toast.LENGTH_SHORT).show()

                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val repo = BlueLinkRepository.getInstance(context)
                    val existing = repo.store.getWidgetConfig(appWidgetId) ?: WidgetUpdater.defaultConfig(appWidgetId, kind)
                    repo.store.saveWidgetConfig(existing.copy(isBusy = true, lastStatusText = "Sending..."))
                    WidgetUpdater.updateWidget(context, AppWidgetManager.getInstance(context), appWidgetId, kind)
                }

                val inputData = Data.Builder()
                    .putInt(EXTRA_WIDGET_ID, appWidgetId)
                    .putInt(EXTRA_SLOT_INDEX, slotIndex)
                    .putString(EXTRA_WIDGET_KIND, kind.name)
                    .putString(EXTRA_ACTION_TYPE, actionTypeName)
                    .putString(EXTRA_FAVORITE_ID, favoriteId)
                    .putString(EXTRA_CUSTOM_LABEL, customLabel)
                    .build()

                // Use standard OneTimeWorkRequest (avoid setExpedited crashes on OEMs/Android <12)
                val workRequest = OneTimeWorkRequestBuilder<WidgetCommandWorker>()
                    .setInputData(inputData)
                    .build()

                runCatching {
                    WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                        "quicklink_widget_cmd_$appWidgetId",
                        ExistingWorkPolicy.REPLACE,
                        workRequest
                    )
                }.onFailure { err ->
                    Toast.makeText(
                        context.applicationContext,
                        "QuickLink error: ${err.message ?: "Could not start command"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun updateClimateSlot(
        context: Context,
        appWidgetId: Int,
        kind: WidgetKind,
        transform: (com.quicklink.hyundai.model.ClimateOptions) -> com.quicklink.hyundai.model.ClimateOptions
    ) {
        val repo = BlueLinkRepository.getInstance(context)
        val existing = repo.store.getWidgetConfig(appWidgetId) ?: WidgetUpdater.defaultConfig(appWidgetId, kind)
        val defaultSlot = if (kind == WidgetKind.CLIMATE_COLD) {
            WidgetSlot(QuickActionType.START_COLD, customLabel = "Cold Start", customClimate = DefaultPresets.coldClimate())
        } else {
            WidgetSlot(QuickActionType.START_HOT, customLabel = "Hot Start", customClimate = DefaultPresets.hotClimate())
        }
        val firstSlot = existing.slots.firstOrNull() ?: defaultSlot
        val baseClimate = firstSlot.resolveClimate(repo.getActiveClimateOptions(), repo.getFavorites())
        val updatedSlot = firstSlot.copy(customClimate = transform(baseClimate))
        val updatedSlots = if (existing.slots.isEmpty()) {
            listOf(updatedSlot)
        } else {
            existing.slots.toMutableList().apply { this[0] = updatedSlot }
        }
        repo.store.saveWidgetConfig(existing.copy(slots = updatedSlots, lastStatusText = null))
        WidgetUpdater.updateWidget(context, AppWidgetManager.getInstance(context), appWidgetId, kind)
    }

    companion object {
        const val ACTION_RUN_WIDGET_COMMAND = "com.quicklink.hyundai.ACTION_RUN_WIDGET_COMMAND"
        const val ACTION_ADJUST_WIDGET_TEMP = "com.quicklink.hyundai.ACTION_ADJUST_WIDGET_TEMP"
        const val ACTION_CYCLE_WIDGET_TIMER = "com.quicklink.hyundai.ACTION_CYCLE_WIDGET_TIMER"

        const val EXTRA_WIDGET_ID = "extra_widget_id"
        const val EXTRA_SLOT_INDEX = "extra_slot_index"
        const val EXTRA_WIDGET_KIND = "extra_widget_kind"
        const val EXTRA_ACTION_TYPE = "extra_action_type"
        const val EXTRA_FAVORITE_ID = "extra_favorite_id"
        const val EXTRA_CUSTOM_LABEL = "extra_custom_label"
        const val EXTRA_TEMP_DELTA = "extra_temp_delta"
    }
}
