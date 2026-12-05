package com.alawi.mawaqit

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.IBinder
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray

// ======================================================================
// قاعدة مشتركة للشاشات الجديدة (نفس الشكل في كل مكان)
// ======================================================================
abstract class Screen : Activity() {
    protected val d by lazy { resources.displayMetrics.density }
    protected fun dp(v: Int) = (v * d).toInt()
    protected val quranFont: Typeface by lazy { try { resources.getFont(R.font.amiri_quran) } catch (e: Exception) { Typeface.SERIF } }
    protected lateinit var col: LinearLayout

    protected fun tv(s: String, size: Float, color: Int = C_TEXT, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color); if (bold) setTypeface(typeface, Typeface.BOLD)
        setLineSpacing(0f, 1.25f)
    }

    protected fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(14), dp(16), dp(14))
        background = GradientDrawable().apply { cornerRadius = 22 * d; setColor(Look.cardColor(this@Screen)); setStroke(dp(1), 0x33D9B44A) }
    }

    protected fun pill(t: String, gold: Boolean = true, onClick: () -> Unit) = tv(t, 15f, if (gold) 0xFF0B231E.toInt() else C_GOLD, true).apply {
        gravity = Gravity.CENTER; setPadding(dp(12), dp(12), dp(12), dp(12))
        background = GradientDrawable().apply { cornerRadius = 20 * d; if (gold) setColor(C_GOLD) else { setColor(0x26D9B44A); setStroke(dp(1), 0x66D9B44A) } }
        setOnClickListener { onClick() }
    }

    protected fun add(v: View, top: Int = 10) = col.addView(v, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(top) })

    protected fun scaffold(title: String, sub: String) {
        val frame = FrameLayout(this)
        frame.addView(SkyView(this), FrameLayout.LayoutParams(-1, -1))
        val scroll = ScrollView(this)
        col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(16), dp(28), dp(16), dp(40))
        }
        col.addView(Nav.back(this), LinearLayout.LayoutParams(-1, -2))
        col.addView(tv(title, 28f, C_GOLD, true).apply { gravity = Gravity.CENTER })
        if (sub.isNotEmpty()) col.addView(tv(sub, 13f, 0xFFA9BDB4.toInt()).apply { gravity = Gravity.CENTER })
        scroll.addView(col)
        frame.addView(scroll)
        setContentView(frame)
    }
}

// ======================================================================
// 3) 🎧 الأذكار الصوتية التلقائية (خدمة تشغّل أذكار الفئة بالترتيب)
// ======================================================================
object AdhkarAudio {
    fun auto(ctx: Context) = ctx.getSharedPreferences("f2", Context.MODE_PRIVATE).getBoolean("adhkar_audio", false)
    fun setAuto(ctx: Context, on: Boolean) = ctx.getSharedPreferences("f2", Context.MODE_PRIVATE).edit().putBoolean("adhkar_audio", on).apply()

    /** ملفات الصوت لفئة من حصن المسلم */
    fun audios(ctx: Context, cat: Int): List<String> = try {
        val arr = JSONArray(ctx.assets.open("adhkar.json").bufferedReader().use { it.readText() })
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val c = arr.getJSONObject(i)
            if (c.optInt("id") != cat) continue
            val items = c.optJSONArray("items") ?: continue
            for (j in 0 until items.length()) items.getJSONObject(j).optString("a").takeIf { it.isNotEmpty() }?.let { out.add(it) }
        }
        out
    } catch (e: Exception) { emptyList() }

    fun start(ctx: Context, cat: Int, title: String) {
        val i = Intent(ctx, AdhkarAudioService::class.java).putExtra("cat", cat).putExtra("title", title)
        try { ctx.startForegroundService(i) } catch (e: Exception) { Diag.log(ctx, "تعذّر تشغيل الأذكار الصوتية: ${e.message?.take(60)}") }
    }
}

class AdhkarAudioService : Service() {
    private var mp: MediaPlayer? = null
    private var list: List<String> = emptyList()
    private var idx = 0
    private var title = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "stop") { stopSelf(); return START_NOT_STICKY }
        val cat = intent?.getIntExtra("cat", Adhkar.MORNING_EVENING) ?: Adhkar.MORNING_EVENING
        title = intent?.getStringExtra("title") ?: "الأذكار"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("adhkar_audio", "الأذكار الصوتية", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 801, Intent(this, AdhkarAudioService::class.java).setAction("stop"), PendingIntent.FLAG_IMMUTABLE)
        val open = PendingIntent.getActivity(this, 802, Intent(this, AdhkarReaderActivity::class.java).putExtra("cat", cat), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, "adhkar_audio").setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("🎧 $title").setContentText("تُتلى الآن بالصوت • اضغط للمتابعة بالنص")
            .setContentIntent(open).addAction(Notification.Action.Builder(null, "⏹ إيقاف", stop).build())
            .setOngoing(true).setColor(C_GOLD).build()
        if (android.os.Build.VERSION.SDK_INT >= 29) startForeground(803, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else startForeground(803, n)
        list = AdhkarAudio.audios(this, cat); idx = 0
        if (list.isEmpty()) stopSelf() else playNext()
        return START_NOT_STICKY
    }

    private fun playNext() {
        mp?.release(); mp = null
        if (idx >= list.size) { stopSelf(); return }
        try {
            val fd = assets.openFd("adhkar/${list[idx]}.ogg")
            mp = MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                setDataSource(fd.fileDescriptor, fd.startOffset, fd.length); fd.close()
                setOnCompletionListener { idx++; playNext() }
                prepare(); start()
            }
        } catch (e: Exception) { idx++; playNext() }
    }

    override fun onDestroy() { mp?.release(); mp = null; super.onDestroy() }
}

// ======================================================================
// 4) 🧠 مساعد الحفظ: تكرار الآية بصوت الشيخ + اختبار بإخفاء الكلمات
// ======================================================================
class HifzActivity : Screen() {
    private val sp by lazy { getSharedPreferences("hifz", MODE_PRIVATE) }
    private var surah = 1; private var from = 1; private var to = 7; private var reps = 3
    private var cur = 1; private var rep = 0; private var running = false; private var test = false
    private lateinit var info: TextView
    private lateinit var ayahTv: TextView
    private lateinit var playBtn: TextView
    private val h = android.os.Handler(android.os.Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        surah = sp.getInt("s", 1); from = sp.getInt("f", 1); to = sp.getInt("t", 7); reps = sp.getInt("r", 3); cur = from
        scaffold("🧠 مساعد الحفظ", "كرّر الآية بصوت ${QuranPlayer.RECITER} ثم اختبر نفسك")
        info = tv("", 15f, C_GOLD, true).apply { gravity = Gravity.CENTER }
        add(info, 14)
        add(pill("📖 اختر السورة والآيات", false) { choose() })
        ayahTv = tv("", 26f, 0xFFF3E9C8.toInt()).apply { typeface = quranFont; gravity = Gravity.CENTER; setLineSpacing(0f, 1.4f) }
        val c = card(); c.addView(ayahTv); add(c, 14)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        playBtn = pill("▶ ابدأ التكرار") { if (running) stopRun() else startRun() }
        row.addView(playBtn, LinearLayout.LayoutParams(0, -2, 1.3f).also { it.marginEnd = dp(6) })
        row.addView(pill("⏮", false) { step(-1) }, LinearLayout.LayoutParams(0, -2, 0.5f).also { it.marginEnd = dp(6) })
        row.addView(pill("⏭", false) { step(1) }, LinearLayout.LayoutParams(0, -2, 0.5f))
        add(row, 12)
        add(pill("🙈 اختبرني (إخفاء كلمات)", false) { test = !test; show() })
        add(tv("في وضع الاختبار تختفي كلمة وتظهر كلمة؛ اقرأ من حفظك ثم اضغط الآية لتكشفها.", 12f, 0xFFA9BDB4.toInt()).apply { gravity = Gravity.CENTER })
        ayahTv.setOnClickListener { if (test) { test = false; show() } }
        show()
    }

    private fun save() = sp.edit().putInt("s", surah).putInt("f", from).putInt("t", to).putInt("r", reps).apply()

    private fun show() {
        val s = Quran.surah(this, surah)
        cur = cur.coerceIn(from, to)
        var t = Quran.verseText(s, cur - 1)
        if (test) t = t.split(" ").mapIndexed { i, w -> if (i % 2 == 1) "▁".repeat((w.length / 2).coerceIn(2, 6)) else w }.joinToString(" ")
        ayahTv.text = "$t ﴿${Fmt.num(cur)}﴾"
        info.text = "سورة ${s.name} • الآيات ${Fmt.num(from)}–${Fmt.num(to)} • التكرار ×${Fmt.num(reps)}" +
            if (running) "\nالآية ${Fmt.num(cur)} — المرة ${Fmt.num(rep + 1)} من ${Fmt.num(reps)}" else ""
    }

    private fun step(dir: Int) { cur = (cur + dir).coerceIn(from, to); rep = 0; if (running) QuranPlayer.playAyah(this, surah, cur); show() }

    private fun startRun() { running = true; rep = 0; playBtn.text = "⏸ إيقاف"; QuranPlayer.playAyah(this, surah, cur); show(); h.postDelayed(watch, 1500) }
    private fun stopRun() { running = false; playBtn.text = "▶ ابدأ التكرار"; h.removeCallbacks(watch); QuranPlayer.stop(this); show() }

    private val watch = object : Runnable {
        override fun run() {
            if (!running) return
            if (!QuranPlayer.isSingle(surah, cur)) {
                rep++
                if (rep >= reps) { rep = 0; cur++ }
                if (cur > to) { stopRun(); cur = from; show(); android.widget.Toast.makeText(this@HifzActivity, "ما شاء الله، أتممت المقطع 🤍", android.widget.Toast.LENGTH_SHORT).show(); return }
                QuranPlayer.playAyah(this@HifzActivity, surah, cur); show()
            }
            h.postDelayed(this, 700)
        }
    }

    private fun choose() {
        val names = Quran.load(this).map { "${Fmt.num(it.n)}. ${it.name}" }.toTypedArray()
        android.app.AlertDialog.Builder(this).setTitle("اختر السورة").setItems(names) { _, w ->
            surah = w + 1
            val n = Quran.surah(this, surah).verses.size
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0) }
            fun num(hint: String, v: Int) = EditText(this).apply { inputType = InputType.TYPE_CLASS_NUMBER; this.hint = hint; setText(v.toString()); gravity = Gravity.CENTER }
            val f = num("من آية", 1); val t = num("إلى آية", n.coerceAtMost(10)); val r = num("عدد التكرار لكل آية", reps)
            box.addView(tv("من آية:", 13f, 0xFF555555.toInt())); box.addView(f)
            box.addView(tv("إلى آية (آخرها ${n}):", 13f, 0xFF555555.toInt())); box.addView(t)
            box.addView(tv("كم مرة تتكرر كل آية:", 13f, 0xFF555555.toInt())); box.addView(r)
            android.app.AlertDialog.Builder(this).setTitle(Quran.surah(this, surah).name).setView(box)
                .setPositiveButton("تمام") { _, _ ->
                    from = (Fmt.latinDigits(f.text.toString()).toIntOrNull() ?: 1).coerceIn(1, n)
                    to = (Fmt.latinDigits(t.text.toString()).toIntOrNull() ?: n).coerceIn(from, n)
                    reps = (Fmt.latinDigits(r.text.toString()).toIntOrNull() ?: 3).coerceIn(1, 50)
                    cur = from; save(); if (running) stopRun(); show()
                }.show()
        }.show()
    }

    override fun onDestroy() { h.removeCallbacksAndMessages(null); if (running) QuranPlayer.stop(this); super.onDestroy() }
}

// ======================================================================
// 5) 🔍 البحث في القرآن (يتجاهل التشكيل والهمزات)
// ======================================================================
object QuranSearch {
    private val marks = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    fun norm(s: String): String = marks.replace(s, "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا')
        .replace('ى', 'ي').replace('ة', 'ه').replace('ؤ', 'و').replace('ئ', 'ي')

    fun find(ctx: Context, q: String, limit: Int = 200): List<Triple<Int, Int, String>> {
        val nq = norm(q.trim()); if (nq.length < 2) return emptyList()
        val out = ArrayList<Triple<Int, Int, String>>()
        for (s in Quran.load(ctx)) for (i in s.verses.indices) {
            val t = Quran.verseText(s, i)
            if (norm(t).contains(nq)) { out.add(Triple(s.n, i + 1, t)); if (out.size >= limit) return out }
        }
        return out
    }
}

class QuranSearchActivity : Screen() {
    private lateinit var results: LinearLayout
    private lateinit var countTv: TextView
    private val h = android.os.Handler(android.os.Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        scaffold("🔍 البحث في القرآن", "اكتب كلمة أو جزء من آية — بدون تشكيل")
        val et = EditText(this).apply {
            hint = "مثلاً: الصبر، رب اغفر لي"; textSize = 18f; setTextColor(C_TEXT); setHintTextColor(0x66F4EFE1); gravity = Gravity.CENTER
            background = GradientDrawable().apply { cornerRadius = 18 * d; setColor(0x22FFFFFF); setStroke(dp(1), 0x66D9B44A) }
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        add(et, 14)
        countTv = tv("", 13f, 0xFFA9BDB4.toInt()).apply { gravity = Gravity.CENTER }
        add(countTv, 6)
        results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        add(results, 6)
        et.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) { h.removeCallbacksAndMessages(null); h.postDelayed({ search(s.toString()) }, 350) }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
    }

    private fun search(q: String) {
        Thread {
            val r = QuranSearch.find(this, q)
            runOnUiThread {
                results.removeAllViews()
                countTv.text = if (q.trim().length < 2) "" else if (r.isEmpty()) "ما فيه نتائج" else "${Fmt.num(r.size)} نتيجة${if (r.size >= 200) " (أول 200)" else ""}"
                for ((s, a, t) in r.take(200)) {
                    val c = card()
                    c.addView(tv("سورة ${Quran.surah(this, s).name} • آية ${Fmt.num(a)}", 13f, C_GOLD, true))
                    c.addView(tv(t, 20f, 0xFFF3E9C8.toInt()).apply { typeface = quranFont; setLineSpacing(0f, 1.35f) })
                    c.setOnClickListener { Quran.open(this, s, a) }
                    results.addView(c, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(8) })
                }
            }
        }.start()
    }
}

// ======================================================================
// 6) 📅 خطة ختمة ذكية بتاريخ (وتعيد الحساب لو فاتك)
// ======================================================================
object SmartKhatma {
    private fun sp(ctx: Context) = ctx.getSharedPreferences("khatma2", Context.MODE_PRIVATE)
    fun active(ctx: Context) = sp(ctx).getLong("target", 0L) > 0
    fun target(ctx: Context) = sp(ctx).getLong("target", 0L)
    fun page(ctx: Context) = sp(ctx).getInt("page", 0)                 // آخر صفحة قرأتها
    fun start(ctx: Context, target: Long) = sp(ctx).edit().putLong("target", target).putInt("page", 0).putString("day", "").putInt("today", 0).apply()
    fun stop(ctx: Context) = sp(ctx).edit().clear().apply()
    fun daysLeft(ctx: Context): Int = (((target(ctx) - System.currentTimeMillis()) / 86_400_000L).toInt() + 1).coerceAtLeast(1)
    /** ورد اليوم يُحسب من جديد كل يوم: الباقي ÷ الأيام الباقية */
    fun todayPages(ctx: Context): Int {
        val key = Tracker.dayKey(System.currentTimeMillis())
        val s = sp(ctx)
        if (s.getString("day", "") != key) {
            val left = Khatma.PAGES - page(ctx)
            s.edit().putString("day", key).putInt("today", ((left + daysLeft(ctx) - 1) / daysLeft(ctx)).coerceAtLeast(0)).putInt("startPage", page(ctx)).apply()
        }
        return s.getInt("today", 0)
    }
    fun todayRange(ctx: Context): Pair<Int, Int> {
        val n = todayPages(ctx); val st = sp(ctx).getInt("startPage", page(ctx))
        return (st + 1).coerceAtMost(Khatma.PAGES) to (st + n).coerceAtMost(Khatma.PAGES)
    }
    fun doneToday(ctx: Context): Boolean { val (_, b) = todayRange(ctx); return page(ctx) >= b }
    fun markToday(ctx: Context) { val (_, b) = todayRange(ctx); sp(ctx).edit().putInt("page", b).apply() }
}

class KhatmaPlanActivity : Screen() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); build() }

    private fun build() {
        scaffold("📅 ختمة بتاريخ", "حدد متى تبغى تختم، ونقسّم لك الورد ونعيد الحساب كل يوم")
        if (!SmartKhatma.active(this)) {
            add(tv("اختر موعد الختم:", 16f, C_GOLD, true), 16)
            val hd = Hijri.date(System.currentTimeMillis())
            val ramadanStart = Hijri.monthStart(if (hd.month >= android.icu.util.IslamicCalendar.RAMADAN) hd.year + 1 else hd.year, android.icu.util.IslamicCalendar.RAMADAN)
            val opts = listOf("قبل رمضان" to ramadanStart - 86_400_000L, "خلال شهر" to System.currentTimeMillis() + 29 * 86_400_000L,
                "خلال أسبوعين" to System.currentTimeMillis() + 13 * 86_400_000L, "خلال 3 أشهر" to System.currentTimeMillis() + 89 * 86_400_000L)
            for ((t, ms) in opts) {
                val days = ((ms - System.currentTimeMillis()) / 86_400_000L + 1).toInt().coerceAtLeast(1)
                add(pill("$t • ${Fmt.num(days)} يوم • ${Fmt.num((604 + days - 1) / days)} صفحة يومياً", false) { SmartKhatma.start(this, ms); recreate() })
            }
            return
        }
        val (a, b) = SmartKhatma.todayRange(this)
        val pct = SmartKhatma.page(this) * 100 / Khatma.PAGES
        val c = card()
        c.addView(tv("التقدّم: ${Fmt.num(pct)}% • قرأت ${Fmt.num(SmartKhatma.page(this))} من 604 صفحة", 15f, C_TEXT, true))
        c.addView(tv("باقي ${Fmt.num(SmartKhatma.daysLeft(this))} يوم على موعدك", 13f, 0xFFA9BDB4.toInt()))
        c.addView(tv(if (SmartKhatma.doneToday(this)) "✅ خلّصت ورد اليوم، بارك الله فيك"
            else "📖 ورد اليوم: من صفحة ${Fmt.num(a)} إلى ${Fmt.num(b)} (${Fmt.num(b - a + 1)} صفحة)", 17f, C_GOLD, true).apply { setPadding(0, dp(10), 0, 0) })
        c.addView(tv("لو فاتك يوم، الخطة تعيد توزيع الباقي لحالها على الأيام الباقية.", 12f, 0xFFA9BDB4.toInt()))
        add(c, 16)
        if (!SmartKhatma.doneToday(this)) {
            add(pill("📖 افتح ورد اليوم") { val (s, ay) = Quran.pageStart(this, a); Quran.open(this, s, ay) })
            add(pill("✔ قرأت ورد اليوم", false) { SmartKhatma.markToday(this); Tasbih.vibrate(this, true); recreate() })
        }
        add(pill("⟲ إلغاء الخطة", false) { SmartKhatma.stop(this); recreate() }, 18)
    }
}

// ======================================================================
// 8) 👶 ركن الأطفال: قصار السور بالتكرار + أذكار يومية بالنجوم
// ======================================================================
class KidsActivity : Screen() {
    private val sp by lazy { getSharedPreferences("kids", MODE_PRIVATE) }
    private lateinit var starsTv: TextView
    private val playBtns = HashMap<Int, TextView>()
    private val h = android.os.Handler(android.os.Looper.getMainLooper())
    private var repeatOn = false

    private fun isPlaying(n: Int) = QuranPlayer.surah == n && (QuranPlayer.playing || QuranPlayer.preparing) && QuranPlayer.singleAyah == 0

    /** نحدّث أزرار التشغيل/الإيقاف، ونعيد السورة لو التكرار شغّال */
    private var lastPlayed = 0
    private val sync = object : Runnable {
        override fun run() {
            for ((n, b) in playBtns) b.text = if (isPlaying(n)) "⏸" else "▶"
            if (repeatOn && lastPlayed > 0 && !QuranPlayer.playing && !QuranPlayer.preparing) QuranPlayer.play(this@KidsActivity, lastPlayed, 1)
            h.postDelayed(this, 500)
        }
    }

    // في ركن الأطفال: السورة تخلص وتوقف (ما تنتقل للي بعدها)
    private var prevAutoNext = true
    override fun onResume() { super.onResume(); prevAutoNext = QuranPlayer.autoNext; QuranPlayer.autoNext = false; h.post(sync) }
    override fun onPause() { super.onPause(); QuranPlayer.autoNext = prevAutoNext; h.removeCallbacks(sync) }
    override fun onDestroy() { h.removeCallbacksAndMessages(null); if (lastPlayed > 0) QuranPlayer.stop(this); super.onDestroy() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        scaffold("👶 ركن الأطفال", "نتعلّم قصار السور والأذكار ونجمع النجوم ⭐")
        starsTv = tv("", 22f, C_GOLD, true).apply { gravity = Gravity.CENTER }
        add(starsTv, 12); showStars()

        add(tv("📖 قصار السور", 18f, C_GOLD, true), 16)
        val ctl = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        lateinit var repBtn: TextView
        repBtn = pill("🔁 التكرار: مطفأ", false) {
            repeatOn = !repeatOn; repBtn.text = if (repeatOn) "🔁 التكرار: شغّال" else "🔁 التكرار: مطفأ"
        }
        ctl.addView(repBtn, LinearLayout.LayoutParams(0, -2, 1f).also { it.marginEnd = dp(6) })
        ctl.addView(pill("⏹ إيقاف") { repeatOn = false; repBtn.text = "🔁 التكرار: مطفأ"; lastPlayed = 0; QuranPlayer.stop(this) }, LinearLayout.LayoutParams(0, -2, 1f))
        add(ctl, 8)
        val surahs = listOf(1, 114, 113, 112, 111, 110, 109, 108, 107, 106, 105, 104, 103, 102, 101, 100, 99, 97, 95, 94, 93)
        for (n in surahs) {
            val s = Quran.surah(this, n)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(10), dp(14), dp(10))
                background = GradientDrawable().apply { cornerRadius = 18 * d; setColor(Look.cardColor(this@KidsActivity)); setStroke(dp(1), 0x33D9B44A) }
            }
            val learned = sp.getBoolean("s$n", false)
            row.addView(tv("${if (learned) "⭐" else "📗"} سورة ${s.name}", 17f, C_TEXT, true), LinearLayout.LayoutParams(0, -2, 1f))
            val pb = tv("▶", 22f, C_GOLD, true).apply {
                setPadding(dp(12), dp(4), dp(12), dp(4))
                setOnClickListener {
                    if (isPlaying(n)) { lastPlayed = 0; QuranPlayer.stop(this@KidsActivity); text = "▶" }
                    else { lastPlayed = n; QuranPlayer.play(this@KidsActivity, n, 1); text = "⏸" }
                }
            }
            playBtns[n] = pb
            row.addView(pb)
            row.addView(tv("📖", 18f, C_GOLD).apply { setPadding(dp(10), 0, dp(10), 0); setOnClickListener { Quran.open(this@KidsActivity, n) } })
            row.addView(tv(if (learned) "✔" else "حفظتها", 13f, 0xFF0B231E.toInt(), true).apply {
                setPadding(dp(10), dp(6), dp(10), dp(6))
                background = GradientDrawable().apply { cornerRadius = 14 * d; setColor(if (learned) 0xFF7FE0A9.toInt() else C_GOLD) }
                setOnClickListener {
                    val v = !sp.getBoolean("s$n", false); sp.edit().putBoolean("s$n", v).apply()
                    if (v) { Tasbih.vibrate(this@KidsActivity, true); android.widget.Toast.makeText(this@KidsActivity, "⭐ أحسنت! حفظت سورة ${s.name}", android.widget.Toast.LENGTH_SHORT).show() }
                    recreate()
                }
            })
            add(row, 8)
        }

        add(tv("🤲 أذكار يومية صغيرة (اضغط ⭐ لما تقولها اليوم)", 16f, C_GOLD, true), 18)
        val today = Tracker.dayKey(System.currentTimeMillis())
        val kid = listOf(
            "🍽️ قبل الأكل" to "بِسْمِ اللَّهِ",
            "😋 بعد الأكل" to "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنِي هَذَا، وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ",
            "🛏️ قبل النوم" to "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
            "🌅 بعد الاستيقاظ" to "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ",
            "🚪 الخروج من البيت" to "بِسْمِ اللَّهِ، تَوَكَّلْتُ عَلَى اللَّهِ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            "🏠 دخول البيت" to "بِسْمِ اللَّهِ وَلَجْنَا، وَبِسْمِ اللَّهِ خَرَجْنَا، وَعَلَى اللَّهِ رَبِّنَا تَوَكَّلْنَا",
            "🤧 العطاس" to "الْحَمْدُ لِلَّهِ",
            "🚻 دخول الخلاء" to "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْخُبُثِ وَالْخَبَائِثِ"
        )
        for ((i, p) in kid.withIndex()) {
            val c = card()
            c.addView(tv(p.first, 15f, C_GOLD, true))
            c.addView(tv(p.second, 22f, 0xFFF3E9C8.toInt()).apply { typeface = quranFont; gravity = Gravity.CENTER })
            val k = "d_${today}_$i"
            val done = sp.getBoolean(k, false)
            c.addView(tv(if (done) "⭐ قلتها اليوم" else "☆ اضغط لما تقولها", 14f, if (done) C_GOLD else 0xFFA9BDB4.toInt(), true).apply {
                gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0)
                setOnClickListener {
                    if (!sp.getBoolean(k, false)) {
                        sp.edit().putBoolean(k, true).putInt("stars", sp.getInt("stars", 0) + 1).apply()
                        Tasbih.vibrate(this@KidsActivity, false); recreate()
                    }
                }
            })
            add(c, 8)
        }
    }

    private fun showStars() {
        val surahStars = (1..114).count { sp.getBoolean("s$it", false) } * 5
        val total = sp.getInt("stars", 0) + surahStars
        starsTv.text = "⭐ نجومك: ${Fmt.num(total)}" + when {
            total >= 100 -> " 🏆 بطل!"
            total >= 50 -> " 🥇 ممتاز"
            total >= 20 -> " 🥈 رائع"
            else -> ""
        }
    }
}

// ======================================================================
// 9) 🕌 أقرب مسجد (يفتح الخرائط على المساجد حولك)
// ======================================================================
object NearMosque {
    fun open(a: Activity) {
        val uris = listOf("geo:0,0?q=" + Uri.encode("مسجد"), "https://www.google.com/maps/search/" + Uri.encode("مسجد قريب"))
        for (u in uris) try { a.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))); return } catch (e: Exception) { }
        android.widget.Toast.makeText(a, "ما فيه تطبيق خرائط", android.widget.Toast.LENGTH_SHORT).show()
    }
}

// ======================================================================
// 11) 📅 المناسبات القادمة بالعدّ التنازلي + سننها
// ======================================================================
object Occasions {
    class Occ(val emoji: String, val name: String, val month: Int, val day: Int, val sunnah: String)
    val ALL = listOf(
        Occ("🌙", "رمضان", android.icu.util.IslamicCalendar.RAMADAN, 1, "صيام الشهر، والقيام، وختم القرآن، وتحرّي ليلة القدر في العشر الأواخر"),
        Occ("🎉", "عيد الفطر", android.icu.util.IslamicCalendar.SHAWWAL, 1, "زكاة الفطر قبل الصلاة، والتكبير ليلة العيد، والأكل تمرات وتراً قبل الخروج"),
        Occ("🌿", "ست من شوال", android.icu.util.IslamicCalendar.SHAWWAL, 2, "«من صام رمضان ثم أتبعه ستاً من شوال كان كصيام الدهر» (مسلم)"),
        Occ("✨", "العشر من ذي الحجة", android.icu.util.IslamicCalendar.DHU_AL_HIJJAH, 1, "أفضل أيام الدنيا: الإكثار من التكبير والتهليل والعمل الصالح، والصيام"),
        Occ("🏔️", "يوم عرفة", android.icu.util.IslamicCalendar.DHU_AL_HIJJAH, 9, "صيامه لغير الحاج يكفّر سنتين (مسلم)، والإكثار من الدعاء"),
        Occ("🐑", "عيد الأضحى", android.icu.util.IslamicCalendar.DHU_AL_HIJJAH, 10, "الأضحية، والتكبير المطلق والمقيّد إلى عصر آخر أيام التشريق"),
        Occ("🗓️", "رأس السنة الهجرية", android.icu.util.IslamicCalendar.MUHARRAM, 1, "شهر الله المحرّم: أفضل الصيام بعد رمضان (مسلم)"),
        Occ("💧", "عاشوراء", android.icu.util.IslamicCalendar.MUHARRAM, 10, "صيامه يكفّر السنة الماضية (مسلم)، ويُستحب صيام التاسع معه")
    )

    /** أقرب تاريخ ميلادي لهذا اليوم الهجري (من اليوم فصاعداً) */
    fun next(o: Occ, now: Long = System.currentTimeMillis()): Long {
        val hd = Hijri.date(now)
        for (y in hd.year..hd.year + 1) {
            val t = Hijri.monthStart(y, o.month) + (o.day - 1) * 86_400_000L
            if (t + 86_400_000L > now) return t
        }
        return now
    }
}

class OccasionsActivity : Screen() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        scaffold("📅 المناسبات القادمة", "عدّ تنازلي حسب تقويم أم القرى، مع سنّة كل مناسبة")
        val now = System.currentTimeMillis()
        for ((o, t) in Occasions.ALL.map { it to Occasions.next(it, now) }.sortedBy { it.second }) {
            val days = ((t - now) / 86_400_000L).toInt().coerceAtLeast(0)
            val c = card()
            c.addView(tv("${o.emoji} ${o.name}", 19f, C_GOLD, true))
            c.addView(tv(if (days == 0) "اليوم 🤍" else "باقي ${Fmt.num(days)} يوم • ${Hijri.format(t)}", 15f, C_TEXT, true))
            c.addView(tv(o.sunnah, 13.5f, 0xFFA9BDB4.toInt()).apply { setPadding(0, dp(4), 0, 0) })
            add(c, 10)
        }
        add(tv("التواريخ حسب تقويم أم القرى، وقد تختلف يوماً حسب رؤية الهلال (تقدر تعدّل التاريخ الهجري من الإعدادات).", 12f, 0xFFA9BDB4.toInt()).apply { gravity = Gravity.CENTER }, 16)
    }
}

// ======================================================================
// 12) 🤲 أدعية المواقف (مربوطة بحصن المسلم)
// ======================================================================
class LifeDuasActivity : Screen() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        scaffold("🤲 أدعية المواقف", "دعاء كل موقف في حياتك من حصن المسلم")
        val items = listOf(
            "✈️" to ("السفر والركوب" to intArrayOf(95, 96, 97, 102, 104, 105)),
            "😔" to ("الهم والكرب والحزن" to intArrayOf(34, 35, 43, 46)),
            "🤒" to ("المرض وزيارة المريض" to intArrayOf(49, 50, 51, 83)),
            "🏠" to ("الخروج والدخول للبيت" to intArrayOf(8, 9)),
            "🕌" to ("الذهاب للمسجد" to intArrayOf(10, 11, 12)),
            "🍽️" to ("الطعام والضيافة" to intArrayOf(69, 70, 71, 68)),
            "🌧️" to ("المطر والريح والرعد" to intArrayOf(61, 62, 63, 64, 65)),
            "😠" to ("الغضب" to intArrayOf(82)),
            "🧭" to ("الاستخارة" to intArrayOf(28)),
            "💳" to ("قضاء الدين" to intArrayOf(41)),
            "💔" to ("المصيبة والتعزية" to intArrayOf(53, 57)),
            "😨" to ("الخوف والظلم" to intArrayOf(36, 37, 39)),
            "👕" to ("لبس الثوب" to intArrayOf(14, 15, 16)),
            "🛒" to ("دخول السوق" to intArrayOf(98)),
            "🌙" to ("رؤية الهلال" to intArrayOf(67)),
            "💍" to ("الزواج والمولود" to intArrayOf(79, 80, 47))
        )
        for (r in items.indices step 2) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (k in r..(r + 1).coerceAtMost(items.size - 1)) {
                val (e, p) = items[k]
                row.addView(LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(8), dp(14), dp(8), dp(14))
                    background = GradientDrawable().apply { cornerRadius = 20 * d; setColor(Look.cardColor(this@LifeDuasActivity)); setStroke(dp(1), 0x44D9B44A) }
                    addView(tv(e, 28f).apply { gravity = Gravity.CENTER })
                    addView(tv(p.first, 14f, C_GOLD, true).apply { gravity = Gravity.CENTER })
                    setOnClickListener {
                        startActivity(Intent(this@LifeDuasActivity, AdhkarReaderActivity::class.java).putExtra("cats", p.second).putExtra("title", p.first))
                    }
                    Press.apply(this)
                }, LinearLayout.LayoutParams(0, -1, 1f).also { if (k == r) it.marginEnd = dp(8) })
            }
            add(row, 8)
        }
    }
}
