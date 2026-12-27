package com.barcelonafc.tracker

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class BarcelonaWidgetProvider : AppWidgetProvider() {

    companion object {
        private const val TAG = "BarcelonaFCWidget"
        const val ACTION_WIDGET_REFRESH = "com.barcelonafc.tracker.ACTION_WIDGET_REFRESH"
        const val EXTRA_MATCH_ID = "extra_match_id"
        private const val MINUTE_MILLIS = 60_000L

        private fun istFormat(): SimpleDateFormat =
            SimpleDateFormat("EEE, dd MMM · h:mm a 'IST'", Locale.ENGLISH).apply {
                timeZone = TimeZone.getTimeZone("Asia/Kolkata")
            }

        private fun istDateOnly(): SimpleDateFormat =
            SimpleDateFormat("EEE, dd MMM · Time TBC", Locale.ENGLISH).apply {
                timeZone = TimeZone.getTimeZone("Asia/Kolkata")
            }

        private fun crestResForTeam(name: String): Int {
            val n = name.lowercase(Locale.ENGLISH)
            return when {
                n.contains("barcelona") -> R.drawable.crest_barcelona
                n.contains("espanyol") -> R.drawable.crest_espanyol
                n.contains("real madrid") -> R.drawable.crest_real_madrid
                n.contains("atlético") || n.contains("atletico") -> R.drawable.crest_atletico_madrid
                n.contains("sociedad") -> R.drawable.crest_real_sociedad
                n.contains("osasuna") -> R.drawable.crest_osasuna
                n.contains("valencia") -> R.drawable.crest_valencia
                n.contains("sevilla") -> R.drawable.crest_sevilla
                n.contains("athletic") -> R.drawable.crest_athletic_club
                n.contains("villarreal") -> R.drawable.crest_villarreal
                n.contains("betis") -> R.drawable.crest_real_betis
                n.contains("celta") -> R.drawable.crest_celta_vigo
                n.contains("alavés") || n.contains("alaves") -> R.drawable.crest_alaves
                n.contains("getafe") -> R.drawable.crest_getafe
                n.contains("rayo") -> R.drawable.crest_rayo_vallecano
                n.contains("elche") -> R.drawable.crest_elche
                n.contains("levante") -> R.drawable.crest_levante
                n.contains("málaga") || n.contains("malaga") -> R.drawable.crest_malaga
                n.contains("deportivo") -> R.drawable.crest_deportivo
                n.contains("racing") -> R.drawable.crest_racing_santander
                n.contains("zaragoza") -> R.drawable.crest_real_zaragoza
                n.contains("city") -> R.drawable.crest_man_city
                n.contains("psg") || n.contains("paris") -> R.drawable.crest_psg
                n.contains("sporting") -> R.drawable.crest_sporting_cp
                n.contains("villa") -> R.drawable.crest_aston_villa
                n.contains("feyenoord") -> R.drawable.crest_feyenoord
                n.contains("galatasaray") -> R.drawable.crest_galatasaray
                n.contains("como") -> R.drawable.crest_como
                n.contains("sabah") -> R.drawable.crest_sabah
                else -> R.drawable.crest_barcelona
            }
        }

        private fun shortTeamName(name: String): String {
            return when {
                name.contains("Barcelona", true) -> "BARCELONA"
                name.contains("Atlético", true) || name.contains("Atletico", true) -> "ATLÉTICO"
                name.contains("Real Sociedad", true) -> "SOCIEDAD"
                name.contains("Real Madrid", true) -> "R. MADRID"
                name.contains("Real Zaragoza", true) -> "ZARAGOZA"
                name.contains("Manchester City", true) -> "MAN CITY"
                name.contains("Racing", true) -> "RACING"
                name.contains("Como", true) -> "COMO"
                else -> name.uppercase(Locale.ENGLISH)
            }
        }

        private fun formatCountdownText(remainingMillis: Long): String {
            if (remainingMillis <= 0L) return "SOON"
            val totalMinutes = (remainingMillis + 59_999L) / 60_000L
            val days = totalMinutes / (24L * 60L)
            val hours = (totalMinutes % (24L * 60L)) / 60L
            val mins = totalMinutes % 60L
            return when {
                days > 0 -> String.format(Locale.ENGLISH, "%dd %02dh %02dm", days, hours, mins)
                hours > 0 -> String.format(Locale.ENGLISH, "%dh %02dm", hours, mins)
                else -> String.format(Locale.ENGLISH, "%dm left", mins.coerceAtLeast(1L))
            }
        }

        fun updateAllWidgets(context: Context): String? {
            return try {
                val appContext = context.applicationContext ?: context
                val manager = AppWidgetManager.getInstance(appContext)
                val standardIds = manager.getAppWidgetIds(
                    ComponentName(appContext, BarcelonaWidgetProvider::class.java)
                )
                val compactIds = manager.getAppWidgetIds(
                    ComponentName(appContext, BarcelonaCompactWidgetProvider::class.java)
                )
                if (standardIds.isEmpty() && compactIds.isEmpty()) return null

                val now = System.currentTimeMillis()
                val fixtures = FixtureRepository.loadFixtures(appContext)
                val state = FixtureRepository.resolveState(fixtures, now)

                for (id in standardIds) {
                    try {
                        updateSingleWidget(appContext, manager, id, state, now)
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed updating 4x2 widget $id", e)
                    }
                }
                for (id in compactIds) {
                    try {
                        updateSingleCompactWidget(appContext, manager, id, state, now)
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed updating 4x1 widget $id", e)
                    }
                }

                // Refresh on the next minute tick OR phase transition (non-exact, never crashes)
                val nextTick = if (state != null) {
                    minOf(state.nextTransitionMillis, now + MINUTE_MILLIS)
                } else {
                    now + 30 * MINUTE_MILLIS
                }
                scheduleSafeRefresh(appContext, nextTick)
                null
            } catch (e: Exception) {
                Log.e(TAG, "updateAllWidgets failed", e)
                e.localizedMessage ?: e.javaClass.simpleName
            }
        }

        private fun compactTeamCode(name: String): String {
            return when {
                name.contains("Barcelona", true) -> "BARCA"
                name.contains("Espanyol", true) -> "ESPANYOL"
                name.contains("Atlético", true) || name.contains("Atletico", true) -> "ATLÉTICO"
                name.contains("Real Sociedad", true) -> "SOCIEDAD"
                name.contains("Real Madrid", true) -> "R. MADRID"
                name.contains("Manchester City", true) -> "MAN CITY"
                else -> name.uppercase(Locale.ENGLISH)
            }
        }

        private fun updateSingleCompactWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            state: WidgetDisplayState?,
            nowMillis: Long
        ) {
            val views = RemoteViews(context.packageName, R.layout.barcelona_widget_compact)

            val targetId = state?.fixture?.detailId ?: "esp-bar"
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse("barcelonafc://match?id=$targetId")
                putExtra(EXTRA_MATCH_ID, targetId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val pendingIntent = PendingIntent.getActivity(context, 2000 + appWidgetId, launchIntent, pendingFlags)
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            if (state == null) {
                views.setTextViewText(R.id.tv_compact_title, "BARCELONA FC")
                views.setTextViewText(R.id.tv_compact_sub, "Tap to open Match Center")
                views.setTextViewText(R.id.tv_compact_value, "OPEN")
                manager.updateAppWidget(appWidgetId, views)
                return
            }

            val f = state.fixture
            val shortComp = f.comp.substringBefore(" ·").uppercase(Locale.ENGLISH)
            val istShort = if (f.timeTbc) {
                istDateOnly().format(Date(f.kickoffMillis))
            } else {
                istFormat().format(Date(f.kickoffMillis))
            }
            views.setImageViewResource(R.id.iv_home_crest, crestResForTeam(f.home))
            views.setImageViewResource(R.id.iv_away_crest, crestResForTeam(f.away))
            views.setTextViewText(R.id.tv_compact_title, "${compactTeamCode(f.home)} vs ${compactTeamCode(f.away)}")
            views.setTextViewText(R.id.tv_compact_sub, "$shortComp · $istShort")

            when (state.mode) {
                WidgetMode.COUNTDOWN -> {
                    val remaining = (f.kickoffMillis - nowMillis).coerceAtLeast(0L)
                    views.setTextViewText(R.id.tv_compact_pill, "NEXT")
                    views.setTextColor(R.id.tv_compact_pill, Color.parseColor("#FDE047"))
                    views.setTextColor(R.id.tv_compact_value, Color.parseColor("#FFFFFF"))
                    views.setTextViewText(R.id.tv_compact_value, formatCountdownText(remaining))
                }
                WidgetMode.LIVE -> {
                    val liveMin = ((nowMillis - f.kickoffMillis) / 60_000L).coerceIn(1L, 90L)
                    views.setTextViewText(R.id.tv_compact_pill, "● LIVE")
                    views.setTextColor(R.id.tv_compact_pill, Color.parseColor("#FCA5A5"))
                    views.setTextColor(R.id.tv_compact_value, Color.parseColor("#FCA5A5"))
                    views.setTextViewText(R.id.tv_compact_value, "${liveMin}'")
                }
                WidgetMode.RESULT_HOLD -> {
                    val outcome = f.barcaOutcome ?: "FT"
                    views.setTextViewText(R.id.tv_compact_pill, "FT · $outcome")
                    views.setTextColor(R.id.tv_compact_pill, Color.parseColor("#6EE7B7"))
                    views.setTextColor(R.id.tv_compact_value, Color.parseColor("#6EE7B7"))
                    views.setTextViewText(R.id.tv_compact_value, f.resultSummary)
                }
            }

            manager.updateAppWidget(appWidgetId, views)
        }

        private fun updateSingleWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            state: WidgetDisplayState?,
            nowMillis: Long
        ) {
            val views = RemoteViews(context.packageName, R.layout.barcelona_widget)

            // Always bind tap-anywhere launch intent even if fixture data is empty
            val targetId = state?.fixture?.detailId ?: "esp-bar"
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse("barcelonafc://match?id=$targetId")
                putExtra(EXTRA_MATCH_ID, targetId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val pendingIntent = PendingIntent.getActivity(context, appWidgetId, launchIntent, pendingFlags)
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            if (state == null) {
                views.setTextViewText(R.id.tv_competition, "BARCELONA FC")
                views.setTextViewText(R.id.tv_home_name, "BARCELONA")
                views.setTextViewText(R.id.tv_away_name, "TBD")
                views.setImageViewResource(R.id.iv_home_crest, R.drawable.crest_barcelona)
                views.setViewVisibility(R.id.tv_countdown, View.VISIBLE)
                views.setTextViewText(R.id.tv_countdown, "OPEN APP")
                views.setViewVisibility(R.id.tv_result_score, View.GONE)
                manager.updateAppWidget(appWidgetId, views)
                return
            }

            val f = state.fixture
            views.setTextViewText(R.id.tv_competition, f.comp.uppercase(Locale.ENGLISH))
            views.setTextViewText(R.id.tv_home_name, shortTeamName(f.home))
            views.setTextViewText(R.id.tv_away_name, shortTeamName(f.away))
            views.setImageViewResource(R.id.iv_home_crest, crestResForTeam(f.home))
            views.setImageViewResource(R.id.iv_away_crest, crestResForTeam(f.away))
            views.setTextViewText(R.id.tv_venue, f.venue)

            val istKickoff = if (f.timeTbc) {
                istDateOnly().format(Date(f.kickoffMillis))
            } else {
                istFormat().format(Date(f.kickoffMillis))
            }
            views.setTextViewText(R.id.tv_kickoff_ist, istKickoff)

            when (state.mode) {
                WidgetMode.COUNTDOWN -> {
                    val remaining = (f.kickoffMillis - nowMillis).coerceAtLeast(0L)
                    views.setTextViewText(R.id.tv_status_pill, "NEXT")
                    views.setTextColor(R.id.tv_status_pill, Color.parseColor("#FDE047"))
                    views.setTextViewText(R.id.tv_countdown_label, "KICKOFF IN")
                    views.setViewVisibility(R.id.tv_result_score, View.GONE)
                    views.setViewVisibility(R.id.tv_countdown, View.VISIBLE)
                    views.setTextViewText(R.id.tv_countdown, formatCountdownText(remaining))
                }

                WidgetMode.LIVE -> {
                    val liveMin = ((nowMillis - f.kickoffMillis) / 60_000L).coerceIn(1L, 90L)
                    views.setTextViewText(R.id.tv_status_pill, "● LIVE")
                    views.setTextColor(R.id.tv_status_pill, Color.parseColor("#FCA5A5"))
                    views.setTextViewText(R.id.tv_countdown_label, "IN PROGRESS")
                    views.setViewVisibility(R.id.tv_countdown, View.GONE)
                    views.setViewVisibility(R.id.tv_result_score, View.VISIBLE)
                    views.setTextViewText(R.id.tv_result_score, "${liveMin}'")
                }

                WidgetMode.RESULT_HOLD -> {
                    val outcome = f.barcaOutcome
                    val pill = if (outcome != null) "FT · $outcome" else "FINAL"
                    val hoursLeft = ((state.nextTransitionMillis - nowMillis) / 3_600_000L).coerceAtLeast(1L)
                    views.setTextViewText(R.id.tv_status_pill, pill)
                    views.setTextColor(R.id.tv_status_pill, Color.parseColor("#6EE7B7"))
                    views.setTextViewText(R.id.tv_countdown_label, "NEXT IN ~${hoursLeft}H")
                    views.setViewVisibility(R.id.tv_countdown, View.GONE)
                    views.setViewVisibility(R.id.tv_result_score, View.VISIBLE)
                    views.setTextViewText(R.id.tv_result_score, f.resultSummary)
                }
            }

            manager.updateAppWidget(appWidgetId, views)
        }

        private fun scheduleSafeRefresh(context: Context, triggerAtMillis: Long) {
            try {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
                val refreshIntent = Intent(context, BarcelonaWidgetProvider::class.java).apply {
                    action = ACTION_WIDGET_REFRESH
                }
                val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                val pi = PendingIntent.getBroadcast(context, 1001, refreshIntent, pendingFlags)
                val safeTrigger = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 30_000L)
                // Use non-exact alarm so Android 12-16 NEVER throws SecurityException
                alarmManager.set(AlarmManager.RTC, safeTrigger, pi)
            } catch (e: Exception) {
                Log.w(TAG, "Non-exact refresh alarm skipped", e)
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAllWidgets(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateAllWidgets(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        try {
            super.onReceive(context, intent)
            when (intent.action) {
                ACTION_WIDGET_REFRESH,
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
                AppWidgetManager.ACTION_APPWIDGET_UPDATE -> updateAllWidgets(context)
            }
        } catch (e: Exception) {
            Log.e(TAG, "onReceive error for action=${intent.action}", e)
        }
    }
}
