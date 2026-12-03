package com.alawi.mawaqit

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

/**
 * 🧠 مساعدك الآن: يقترح عليك أنسب عبادة لهذه اللحظة (حسب الوقت واليوم والتاريخ الهجري)
 * كل اقتراح مبني على سنة ثابتة.
 */
object Smart {
    class Tip(val icon: String, val title: String, val text: String, val action: String?, val run: ((Activity) -> Unit)?)

    fun now(ctx: Context, now: Long = System.currentTimeMillis()): Tip {
        val t = Times.forDay(ctx, 0, now)
        val fajr = t[Prayer.FAJR.ordinal]; val sunrise = t[Prayer.SUNRISE.ordinal]
        val dhuhr = t[Prayer.DHUHR.ordinal]; val asr = t[Prayer.ASR.ordinal]
        val maghrib = t[Prayer.MAGHRIB.ordinal]; val isha = t[Prayer.ISHA.ordinal]
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val friday = dow == Calendar.FRIDAY
        val st = Times.state(ctx, now)
        val name = Prefs(ctx).userName
        val (duhaS, duhaE) = Night.duha(ctx, now)
        val lastThirdToday = Night.lastThird(ctx, -1, now)   // ثلث الليلة اللي بدأت أمس

        fun adhkar(id: Int): (Activity) -> Unit = { a -> Adhkar.open(a, id) }

        // بين الأذان والإقامة
        if (st.iqamaPhase && now >= st.adhanT)
            return Tip("🤲", "بين الأذان والإقامة", "«الدعاء لا يُردّ بين الأذان والإقامة» (أبو داود والترمذي، صحيح). اغتنمها يا $name.",
                "أذكار الأذان", adhkar(Adhkar.ADHAN))
        // الثلث الأخير
        if (now in lastThirdToday until fajr)
            return Tip("🌌", "الثلث الأخير من الليل", "ينزل ربنا كل ليلة إلى السماء الدنيا: «من يدعوني فأستجيب له، من يسألني فأعطيه، من يستغفرني فأغفر له» (متفق عليه).",
                "أذكار الاستيقاظ", adhkar(Adhkar.WAKE))
        // بعد الفجر إلى الشروق
        if (now in fajr until sunrise)
            return Tip("☀️", "أذكار الصباح", "وقتها من الفجر. ومن صلّى الفجر في جماعة ثم قعد يذكر الله حتى تطلع الشمس ثم صلى ركعتين كانت له كأجر حجة وعمرة (الترمذي، حسن).",
                "افتح أذكار الصباح", adhkar(Adhkar.MORNING_EVENING))
        // الجمعة: الكهف قبل المغرب + ساعة الاستجابة آخر ساعة بعد العصر
        if (friday && now in (maghrib - 60 * 60_000L) until maghrib)
            return Tip("🕰️", "ساعة الاستجابة يوم الجمعة", "«التمسوها آخر ساعة بعد العصر» (أبو داود والنسائي، صحيح). أكثِر من الدعاء الحين.",
                null, null)
        if (friday && now in sunrise until maghrib)
            return Tip("📖", "سورة الكهف", "«من قرأ سورة الكهف يوم الجمعة أضاء له من النور ما بين الجمعتين» (الحاكم والبيهقي، صحيح). وأكثِر من الصلاة على النبي ﷺ.",
                "اقرأ الكهف") { a -> Quran.open(a, 18) }
        // الضحى
        if (now in duhaS until duhaE)
            return Tip("🌤️", "صلاة الضحى", "«يُصبح على كل سُلامى من أحدكم صدقة… ويجزئ من ذلك ركعتان يركعهما من الضحى» (مسلم). وقتها الحين إلى ${Fmt.time(duhaE)}.",
                null, null)
        // العصر إلى المغرب: أذكار المساء
        if (now in asr until maghrib)
            return Tip("🌇", "أذكار المساء", "وقتها بعد العصر إلى المغرب، حصّن نفسك وأهلك.",
                "افتح أذكار المساء", adhkar(Adhkar.MORNING_EVENING))
        // ليلة صيام سنة
        if (now in maghrib until (maghrib + 5 * 3_600_000L)) {
            val tomorrow = now + 86_400_000L
            Fasting.reason(tomorrow)?.let { why ->
                return Tip("🌙", "غداً $why", "انوِ الصيام من الليل وتسحّر، «تسحّروا فإن في السحور بركة» (متفق عليه).", null, null)
            }
        }
        // قبل النوم
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        if (now > isha && (hour >= 22 || hour < 3))
            return Tip("🛏️", "قبل النوم", "أوتر قبل أن تنام إن خشيت ألا تقوم، واقرأ آية الكرسي والمعوذات وأذكار النوم.",
                "أذكار النوم", adhkar(Adhkar.SLEEP))
        // افتراضي: وردك من القرآن
        val ls = QuranPrefs.lastSurah(ctx)
        return if (ls > 0) Tip("📖", "وردك من القرآن", "كمّل من حيث وقفت: سورة ${Quran.surah(ctx, ls).name} آية ${Fmt.num(QuranPrefs.lastAyah(ctx))}.",
            "كمّل القراءة") { a -> Quran.open(a, ls, QuranPrefs.lastAyah(ctx)) }
        else Tip("📖", "وردك من القرآن", "«اقرؤوا القرآن فإنه يأتي يوم القيامة شفيعاً لأصحابه» (مسلم).",
            "افتح المصحف") { a -> a.startActivity(Intent(a, QuranActivity::class.java)) }
    }
}

/** 💰 حاسبة الزكاة — على المعتمد عند أهل السنة (ربع العشر بعد بلوغ النصاب وحولان الحول) */
class ZakatActivity : Activity() {
    private val sp by lazy { getSharedPreferences("zakat", MODE_PRIVATE) }
    private val fields = LinkedHashMap<String, EditText>()
    private lateinit var resultTv: TextView
    private lateinit var priceTv: TextView
    private var basisSilver = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        fun tv(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
            text = s; textSize = size; setTextColor(color); if (bold) setTypeface(typeface, Typeface.BOLD)
        }
        fun card() = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply { cornerRadius = 22 * d; setColor(Look.cardColor(this@ZakatActivity)); setStroke(dp(1), 0x33D9B44A) }
        }
        fun field(parent: LinearLayout, key: String, label: String, hint: String) {
            parent.addView(tv(label, 14f, C_TEXT).apply { setPadding(0, dp(10), 0, dp(2)) })
            val et = EditText(this).apply {
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                setText(sp.getString(key, "")); this.hint = hint; setTextColor(C_TEXT); setHintTextColor(0x66F4EFE1)
                textSize = 18f; gravity = Gravity.CENTER
                background = GradientDrawable().apply { cornerRadius = 14 * d; setColor(0x22FFFFFF); setStroke(dp(1), 0x44D9B44A) }
                setPadding(dp(12), dp(10), dp(12), dp(10))
                addTextChangedListener(object : android.text.TextWatcher {
                    override fun afterTextChanged(s: android.text.Editable?) {
                        sp.edit().putString(key, s.toString()).apply()
                        if (key == "gold_price" && hasFocus()) sp.edit().putBoolean("gold_manual", true).apply()
                        calc()
                    }
                    override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                    override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                })
            }
            fields[key] = et
            parent.addView(et)
        }

        basisSilver = sp.getBoolean("silver", true)
        val frame = FrameLayout(this)
        frame.addView(SkyView(this), FrameLayout.LayoutParams(-1, -1))
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(16), dp(28), dp(16), dp(40))
        }
        col.addView(Nav.back(this), LinearLayout.LayoutParams(-1, -2))
        col.addView(tv("💰 حاسبة الزكاة", 28f, C_GOLD, true).apply { gravity = Gravity.CENTER })
        col.addView(tv("ربع العشر (2.5%) فيما بلغ النصاب وحال عليه الحول الهجري", 13f, 0xFFA9BDB4.toInt()).apply { gravity = Gravity.CENTER })

        val prices = card()
        prices.addView(tv("📈 الأسعار (ريال للجرام)", 17f, C_GOLD, true))
        priceTv = tv("جاري جلب سعر الذهب…", 12f, 0xFFA9BDB4.toInt())
        prices.addView(priceTv)
        field(prices, "gold_price", "سعر جرام الذهب عيار 24", "مثلاً 400")
        // لو كتبت السعر بيدك: نوقف التحديث التلقائي لين تضغط «حدّث السعر»
        prices.addView(tv("🔄 حدّث سعر الذهب الحين", 14f, C_GOLD, true).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(10))
            background = GradientDrawable().apply { cornerRadius = 18 * d; setColor(0x26D9B44A); setStroke(dp(1), 0x66D9B44A) }
            setOnClickListener { sp.edit().putBoolean("gold_manual", false).apply(); fetchGold() }
        }, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(8) })
        field(prices, "silver_price", "سعر جرام الفضة (من محل الذهب أو البنك)", "مثلاً 5")
        val basis = tv("", 14f, C_GOLD, true).apply { setPadding(0, dp(12), 0, 0) }
        fun showBasis() { basis.text = if (basisSilver) "النصاب: بالفضة 595 جم (الأحوط للفقراء) — اضغط للتغيير" else "النصاب: بالذهب 85 جم — اضغط للتغيير" }
        showBasis()
        basis.setOnClickListener { basisSilver = !basisSilver; sp.edit().putBoolean("silver", basisSilver).apply(); showBasis(); calc() }
        prices.addView(basis)
        col.addView(prices, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(14) })

        val money = card()
        money.addView(tv("💵 أموالك", 17f, C_GOLD, true))
        field(money, "cash", "النقود في البنك والبيت (ريال)", "0")
        field(money, "gold_g", "ذهب للادّخار أو التجارة (جرام، عيار 24)", "0")
        field(money, "gold21_g", "ذهب عيار 21 (جرام)", "0")
        field(money, "gold18_g", "ذهب عيار 18 (جرام)", "0")
        field(money, "silver_g", "فضة (جرام)", "0")
        field(money, "trade", "عروض التجارة بسعر السوق اليوم (ريال)", "0")
        field(money, "loans", "ديون لك على أشخاص مليئين يرجّعونها (ريال)", "0")
        field(money, "stocks", "أسهم للمتاجرة (القيمة السوقية بالريال)", "0")
        field(money, "debts", "ديون عليك حالّة الآن (تُخصم) (ريال)", "0")
        col.addView(money, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(12) })

        val res = card()
        resultTv = tv("", 17f, C_TEXT, true).apply { gravity = Gravity.CENTER; setLineSpacing(0f, 1.3f) }
        res.addView(resultTv)
        col.addView(res, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(12) })

        col.addView(tv("ملاحظات:\n• الذهب المعدّ للبس المعتاد فيه خلاف، والمفتى به عند اللجنة الدائمة وجوب زكاته إذا بلغ النصاب؛ ولو أردت إدخاله فأضفه في الحقول.\n• لا زكاة في البيت والسيارة والأثاث الشخصي.\n• الحول: سنة هجرية كاملة من بلوغ المال النصاب.\n• للحالات الخاصة (الشركات، المساهمات العقارية، المكافآت) اسأل أهل العلم.", 12.5f, 0xFFA9BDB4.toInt()).apply {
            setPadding(dp(4), dp(14), dp(4), 0); setLineSpacing(0f, 1.3f)
        })
        scroll.addView(col)
        frame.addView(scroll)
        setContentView(frame)
        calc()
        fetchGold()
    }

    private fun num(k: String) = fields[k]?.text?.toString()?.replace(",", "")?.replace("٫", ".")?.let { Fmt.latinDigits(it).toDoubleOrNull() } ?: 0.0

    private fun fetchGold() {
        priceTv.text = "⏳ جاري جلب سعر الذهب…"
        Thread {
            val p = try {
                val c = URL("https://xaus.com/api/v1/spot?unit=gram").openConnection() as HttpURLConnection
                c.connectTimeout = 8000; c.readTimeout = 8000; c.setRequestProperty("User-Agent", "iMuslim-app")
                val o = org.json.JSONObject(c.inputStream.bufferedReader().use { it.readText() }); c.disconnect()
                val usdGram = o.optJSONObject("xau")?.optDouble("price", Double.NaN)?.takeIf { !it.isNaN() }
                    ?: (o.optDouble("spot_usd_oz", Double.NaN) / 31.1034768)
                if (usdGram.isNaN() || usdGram <= 0) null else usdGram * 3.75   // الريال مربوط بالدولار
            } catch (e: Exception) { null }
            runOnUiThread {
                val time = android.text.format.DateFormat.format("hh:mm a", System.currentTimeMillis())
                if (p != null) {
                    sp.edit().putLong("gold_at", System.currentTimeMillis()).apply()
                    priceTv.text = "✅ سعر الذهب العالمي: ${"%.1f".format(p)} ريال/جم • حُدّث $time"
                    if (!sp.getBoolean("gold_manual", false) || num("gold_price") == 0.0) {
                        fields["gold_price"]?.setText("%.1f".format(p))
                        sp.edit().putBoolean("gold_manual", false).apply()
                    }
                } else priceTv.text = "ما قدرت أجيب السعر (تأكد من النت) — اكتبه بنفسك أو اضغط «حدّث»"
            }
        }.start()
    }

    private fun calc() {
        if (!::resultTv.isInitialized) return
        val gp = num("gold_price"); val spr = num("silver_price")
        val goldValue = (num("gold_g") + num("gold21_g") * 21 / 24 + num("gold18_g") * 18 / 24) * gp
        val total = num("cash") + goldValue + num("silver_g") * spr + num("trade") + num("loans") + num("stocks") - num("debts")
        val nisab = if (basisSilver) 595 * spr else 85 * gp
        resultTv.text = when {
            nisab <= 0 -> "اكتب سعر ${if (basisSilver) "الفضة" else "الذهب"} عشان نحسب النصاب"
            total <= 0 -> "اكتب أموالك فوق 👆\nالنصاب الحين: ${"%,.0f".format(nisab)} ريال"
            total < nisab -> "مجموع أموالك ${"%,.0f".format(total)} ريال\nأقل من النصاب (${"%,.0f".format(nisab)} ريال)\nلا زكاة عليك الآن ✅"
            else -> "مجموع أموالك ${"%,.0f".format(total)} ريال\nالنصاب ${"%,.0f".format(nisab)} ريال\n\n💰 الزكاة الواجبة: ${"%,.2f".format(total * 0.025)} ريال\n(إذا حال عليها الحول)"
        }
    }
}
