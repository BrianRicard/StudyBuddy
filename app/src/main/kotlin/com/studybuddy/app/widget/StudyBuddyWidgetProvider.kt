package com.studybuddy.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.studybuddy.app.MainActivity
import com.studybuddy.app.R
import com.studybuddy.core.domain.repository.HomeWidgetUpdater
import com.studybuddy.core.ui.R as CoreUiR
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class WidgetSnapshot(
    val profileName: String = "",
    val dayStreak: Int = 0,
    val totalStars: Long = 0L,
    val dueCardsCount: Int = 0,
)

object WidgetSnapshotStore {
    private const val PREFS_NAME = "studybuddy_widget_snapshot"
    private const val KEY_NAME = "profile_name"
    private const val KEY_STREAK = "day_streak"
    private const val KEY_STARS = "total_stars"
    private const val KEY_DUE = "due_cards"

    fun save(
        context: Context,
        snapshot: WidgetSnapshot,
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_NAME, snapshot.profileName)
            .putInt(KEY_STREAK, snapshot.dayStreak)
            .putLong(KEY_STARS, snapshot.totalStars)
            .putInt(KEY_DUE, snapshot.dueCardsCount)
            .apply()
    }

    fun read(context: Context): WidgetSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return WidgetSnapshot(
            profileName = prefs.getString(KEY_NAME, "").orEmpty(),
            dayStreak = prefs.getInt(KEY_STREAK, 0),
            totalStars = prefs.getLong(KEY_STARS, 0L),
            dueCardsCount = prefs.getInt(KEY_DUE, 0),
        )
    }
}

/**
 * Android Home-Screen AppWidget displaying the active child's name, streak flame,
 * star count, and due garden count with 1-tap launch into StudyBuddy.
 */
class StudyBuddyWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val snapshot = WidgetSnapshotStore.read(context)
        appWidgetIds.forEach { widgetId ->
            val views = buildRemoteViews(context, snapshot)
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        fun buildRemoteViews(
            context: Context,
            snapshot: WidgetSnapshot,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_study_buddy)
            val header = if (snapshot.profileName.isNotBlank()) {
                "StudyBuddy • ${snapshot.profileName}"
            } else {
                "StudyBuddy"
            }
            views.setTextViewText(R.id.widget_title, header)
            views.setTextViewText(R.id.widget_streak, "🔥 ${snapshot.dayStreak}")
            views.setTextViewText(R.id.widget_stars, "⭐ ${snapshot.totalStars}")
            val dueText = if (snapshot.dueCardsCount > 0) {
                context.getString(CoreUiR.string.widget_due_cards, snapshot.dueCardsCount)
            } else {
                context.getString(CoreUiR.string.widget_all_caught_up)
            }
            views.setTextViewText(R.id.widget_due, dueText)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            return views
        }
    }
}

@Singleton
class AndroidHomeWidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
) : HomeWidgetUpdater {

    override fun updateSnapshot(
        profileName: String,
        dayStreak: Int,
        totalStars: Long,
        dueCardsCount: Int,
    ) {
        val snapshot = WidgetSnapshot(
            profileName = profileName,
            dayStreak = dayStreak,
            totalStars = totalStars,
            dueCardsCount = dueCardsCount,
        )
        WidgetSnapshotStore.save(context, snapshot)
        runCatching {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, StudyBuddyWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val views = StudyBuddyWidgetProvider.buildRemoteViews(context, snapshot)
                ids.forEach { manager.updateAppWidget(it, views) }
            }
        }
    }
}
