package com.alawi.mawaqit

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import java.util.Calendar

/** ✅ ويدجت «صلواتي اليوم»: تضغط الصلاة من الشاشة الرئيسية = صليت، مرة ثانية = جماعة، ثالثة = إلغاء */
class SalatWidget : AppWidgetProvider() {
    companion object {
        const val ACTION_TAP = "com.alawi.mawaqit.SALAT_TAP"
        private val PRAYERS = listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)
        private val IDS = intArrayOf(R.id.w_p0, R.id.w_p1, R.id.w_p2, R.id.w_p3, R.id.w_p4)

        fun update(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, SalatWidget::class.java)) ?: return
            if (ids.isEmpty()) return
            try { mgr.updateAppWidget(ids, build(ctx)) } catch (e: Exception) { }
        }

        private fun build(ctx: Context): RemoteViews {
            val now = System.currentTimeMillis()
            val day = Tracker.dayKey(now)
            val times = Times.forDay(ctx, 0, now)
            val rv = RemoteViews(ctx.packageName, R.layout.widget_salat)
            var done = 0; var jam = 0
            for ((i, p) in PRAYERS.withIndex()) {
                val v = Tracker.get(ctx, day, p)
                val t = times[p.ordinal]
                val future = now < t
                if (v >= 1) done++; if (v == 2) jam++
                val mark = when { future -> "🕐"; v == 2 -> "👥"; v == 1 -> "✓"; else -> "○" }
                rv.setTextViewText(IDS[i], "$mark\n${p.displayName(t)}")
                rv.setInt(IDS[i], "setBackgroundResource", when {
                    future -> R.drawable.cell_future
                    v == 2 -> R.drawable.cell_jamaah
                    v == 1 -> R.drawable.cell_done
                    else -> R.drawable.cell_none
                })
                rv.setTextColor(IDS[i], if (v == 2) 0xFF0B231E.toInt() else if (future) 0x66F4EFE1 else 0xFFF4EFE1.toInt())
                val pi = PendingIntent.getBroadcast(ctx, 900 + i,
                    Intent(ctx, SalatWidget::class.java).setAction(ACTION_TAP).putExtra("p", p.key),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                rv.setOnClickPendingIntent(IDS[i], pi)
            }
            val streak = Tracker.fajrStreak(ctx)
            rv.setTextViewText(R.id.w_title, "صلواتي اليوم ${Fmt.num(done)}/٥" +
                (if (jam > 0) " • جماعة ${Fmt.num(jam)}" else "") + (if (streak > 1) " • 🌅 فجر متواصل ${Fmt.num(streak)}" else ""))
            rv.setOnClickPendingIntent(R.id.w_title, PendingIntent.getActivity(ctx, 909, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            return rv
        }
    }

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) = update(ctx)

    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == ACTION_TAP) {
            val p = Prayer.byKey(intent.getStringExtra("p")) ?: return
            val now = System.currentTimeMillis()
            if (now < Times.forDay(ctx, 0, now)[p.ordinal]) {
                android.widget.Toast.makeText(ctx, "لسّا ما دخل وقت ${p.displayName(now)}", android.widget.Toast.LENGTH_SHORT).show()
                return
            }
            val v = Tracker.cycle(ctx, Tracker.dayKey(now), p)
            val vib = ctx.getSystemService(android.os.Vibrator::class.java)
            try { vib?.vibrate(android.os.VibrationEffect.createOneShot(if (v == 0) 15 else 35, android.os.VibrationEffect.DEFAULT_AMPLITUDE)) } catch (e: Exception) { }
            update(ctx)
            return
        }
        super.onReceive(ctx, intent)
    }
}

/** ⚡ ويدجت الاختصارات: أهم 5 أشياء بضغطة من برّا */
class QuickWidget : AppWidgetProvider() {
    companion object {
        fun update(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, QuickWidget::class.java)) ?: return
            if (ids.isEmpty()) return
            val rv = RemoteViews(ctx.packageName, R.layout.widget_quick)
            val hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val evening = hr in 14..23
            fun act(cls: Class<*>, code: Int, extras: Intent.() -> Unit = {}) = PendingIntent.getActivity(ctx, code,
                Intent(ctx, cls).apply(extras).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            // 1) أذكار الصباح/المساء بالصوت مباشرة
            rv.setTextViewText(R.id.q_b0, "🎧\n${if (evening) "أذكار المساء" else "أذكار الصباح"}")
            rv.setOnClickPendingIntent(R.id.q_b0, PendingIntent.getForegroundService(ctx, 951,
                Intent(ctx, AdhkarAudioService::class.java).putExtra("cat", Adhkar.MORNING_EVENING)
                    .putExtra("title", if (evening) "أذكار المساء" else "أذكار الصباح"),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            // 2) القبلة
            rv.setTextViewText(R.id.q_b1, "🧭\nالقبلة")
            rv.setOnClickPendingIntent(R.id.q_b1, act(QiblaActivity::class.java, 952))
            // 3) المصحف: يكمّل من حيث وقفت
            rv.setTextViewText(R.id.q_b2, "📖\nكمّل وردك")
            rv.setOnClickPendingIntent(R.id.q_b2, act(QuickActionActivity::class.java, 953) { putExtra("do", "quran") })
            // 4) المسبحة
            rv.setTextViewText(R.id.q_b3, "📿\nالمسبحة")
            rv.setOnClickPendingIntent(R.id.q_b3, act(TasbihActivity::class.java, 954))
            // 5) أدعية المواقف
            rv.setTextViewText(R.id.q_b4, "🤲\nأدعية")
            rv.setOnClickPendingIntent(R.id.q_b4, act(LifeDuasActivity::class.java, 955))
            try { mgr.updateAppWidget(ids, rv) } catch (e: Exception) { }
        }
    }

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) = update(ctx)
}

/** نشاط شفاف ينفّذ أمر سريع ويختفي (للاختصارات والويدجت) */
class QuickActionActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        when (intent.getStringExtra("do")) {
            "quran" -> {
                val s = QuranPrefs.lastSurah(this)
                if (s > 0) Quran.open(this, s, QuranPrefs.lastAyah(this)) else startActivity(Intent(this, QuranActivity::class.java))
            }
            else -> {   // اختصار «أذكار بالصوت»
                val hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                AdhkarAudio.start(this, Adhkar.MORNING_EVENING, if (hr in 14..23) "أذكار المساء" else "أذكار الصباح")
                android.widget.Toast.makeText(this, "🎧 بدأت الأذكار — توقفها من الإشعار", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        finish()
    }
}
