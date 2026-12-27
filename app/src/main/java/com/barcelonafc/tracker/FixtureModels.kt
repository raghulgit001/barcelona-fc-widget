package com.barcelonafc.tracker

import android.content.Context
import android.util.Log
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class BarcaFixture(
    val id: String,
    val comp: String,
    val home: String,
    val away: String,
    val venue: String,
    val kickoffMillis: Long,
    val scoreH: Int?,
    val scoreA: Int?,
    val detailId: String,
    val timeTbc: Boolean = false
) {
    val opponentText: String
        get() = "$home vs $away"

    val resultSummary: String
        get() = if (scoreH != null && scoreA != null) "$scoreH – $scoreA" else "FT"

    val barcaOutcome: String?
        get() {
            if (scoreH == null || scoreA == null) return null
            val barcaIsHome = home.contains("Barcelona", ignoreCase = true)
            val barcaScore = if (barcaIsHome) scoreH else scoreA
            val oppScore = if (barcaIsHome) scoreA else scoreH
            return when {
                barcaScore > oppScore -> "WIN"
                barcaScore == oppScore -> "DRAW"
                else -> "LOSS"
            }
        }
}

enum class WidgetMode { COUNTDOWN, LIVE, RESULT_HOLD }

data class WidgetDisplayState(
    val mode: WidgetMode,
    val fixture: BarcaFixture,
    val nextTransitionMillis: Long
)

object FixtureRepository {
    private const val TAG = "FixtureRepository"
    const val MATCH_DURATION_MILLIS = 2L * 60L * 60L * 1000L   // 2 hours (incl. HT & stoppage)
    const val RESULT_HOLD_MILLIS = 24L * 60L * 60L * 1000L     // 24 hours after FT

    private fun isoParser(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

    fun loadFixtures(context: Context): List<BarcaFixture> {
        return try {
            val raw = context.assets.open("fixtures.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(raw)
            val parser = isoParser()
            val out = mutableListOf<BarcaFixture>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val ko = parser.parse(o.getString("kickoffUtc"))?.time ?: continue
                out.add(
                    BarcaFixture(
                        id = o.getString("id"),
                        comp = o.getString("comp"),
                        home = o.getString("home"),
                        away = o.getString("away"),
                        venue = o.getString("venue"),
                        kickoffMillis = ko,
                        scoreH = if (o.isNull("scoreH")) null else o.getInt("scoreH"),
                        scoreA = if (o.isNull("scoreA")) null else o.getInt("scoreA"),
                        detailId = o.optString("detailId", o.getString("id")),
                        timeTbc = o.optBoolean("timeTbc", false)
                    )
                )
            }
            out.sortedBy { it.kickoffMillis }
        } catch (e: Exception) {
            Log.e(TAG, "Failed loading fixtures.json", e)
            emptyList()
        }
    }

    /**
     * Lifecycle rule:
     * - Before kickoff: show opponent, competition, IST kickoff & countdown.
     * - Kickoff to +2h: show LIVE status.
     * - +2h (FT) to +26h (+24h after FT): keep displaying the match result.
     * - After +26h: automatically move on to the next scheduled fixture.
     */
    fun resolveState(fixtures: List<BarcaFixture>, nowMillis: Long): WidgetDisplayState? {
        for (f in fixtures) {
            val ftMillis = f.kickoffMillis + MATCH_DURATION_MILLIS
            val holdEndMillis = ftMillis + RESULT_HOLD_MILLIS

            when {
                nowMillis < f.kickoffMillis -> {
                    return WidgetDisplayState(WidgetMode.COUNTDOWN, f, f.kickoffMillis)
                }
                nowMillis < ftMillis -> {
                    return WidgetDisplayState(WidgetMode.LIVE, f, ftMillis)
                }
                nowMillis < holdEndMillis -> {
                    return WidgetDisplayState(WidgetMode.RESULT_HOLD, f, holdEndMillis)
                }
            }
        }
        return fixtures.lastOrNull()?.let {
            WidgetDisplayState(WidgetMode.RESULT_HOLD, it, nowMillis + RESULT_HOLD_MILLIS)
        }
    }
}
