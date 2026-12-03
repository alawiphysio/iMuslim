package com.alawi.mawaqit

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min

/**
 * صفة العمرة على السنة — كل نص معه مصدره.
 * ملاحظة أمانة: لم يثبت عن النبي ﷺ دعاء مخصوص لكل شوط في الطواف أو السعي،
 * فنعرض في كل شوط السنن الثابتة + دعاء مأثور مقترح (من القرآن أو السنة الصحيحة)، ولك أن تدعو بما شئت.
 */
object Umrah {
    class Dua(val text: String, val src: String)
    class Step(val emoji: String, val title: String, val body: String, val duas: List<Dua> = emptyList())

    const val NOTE = "لم يثبت عن النبي ﷺ دعاء مخصوص لكل شوط؛ فادعُ بما شئت من خيري الدنيا والآخرة، والأدعية هنا مأثورة مقترحة."

    val TALBIYA = Dua("لَبَّيْكَ اللَّهُمَّ لَبَّيْكَ، لَبَّيْكَ لَا شَرِيكَ لَكَ لَبَّيْكَ، إِنَّ الْحَمْدَ وَالنِّعْمَةَ لَكَ وَالْمُلْكَ، لَا شَرِيكَ لَكَ", "متفق عليه")
    val BETWEEN_CORNERS = Dua("رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ", "أبو داود، وحسّنه الألباني")
    val SAFA_DHIKR = Dua("اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ، أَنْجَزَ وَعْدَهُ، وَنَصَرَ عَبْدَهُ، وَهَزَمَ الْأَحْزَابَ وَحْدَهُ", "مسلم (حديث جابر) — تقوله 3 مرات وتدعو بين كل مرة رافعاً يديك")
    val SAI_RUN = Dua("رَبِّ اغْفِرْ وَارْحَمْ، إِنَّكَ أَنْتَ الْأَعَزُّ الْأَكْرَمُ", "ثابت موقوفاً عن ابن مسعود وابن عمر رضي الله عنهم (ابن أبي شيبة)")

    /** أدعية مأثورة مقترحة للطواف — شوط لكل دعاء */
    val TAWAF_DUAS = listOf(
        Dua("اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى وَالتُّقَى وَالْعَفَافَ وَالْغِنَى", "مسلم"),
        Dua("اللَّهُمَّ آتِ نَفْسِي تَقْوَاهَا، وَزَكِّهَا أَنْتَ خَيْرُ مَنْ زَكَّاهَا، أَنْتَ وَلِيُّهَا وَمَوْلَاهَا", "مسلم"),
        Dua("يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ", "الترمذي، وصححه الألباني"),
        Dua("اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ", "ابن ماجه وأبو داود، صحيح"),
        Dua("اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ", "أبو داود والنسائي، صحيح"),
        Dua("رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِنْ لَدُنْكَ رَحْمَةً إِنَّكَ أَنْتَ الْوَهَّابُ", "آل عمران: 8"),
        Dua("اللَّهُمَّ إِنِّي أَسْأَلُكَ الْجَنَّةَ، وَأَعُوذُ بِكَ مِنَ النَّارِ", "أبو داود، صحيح")
    )

    /** أدعية مأثورة مقترحة للسعي */
    val SAI_DUAS = listOf(
        Dua("رَبِّ اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ", "إبراهيم: 41"),
        Dua("اللَّهُمَّ اغْفِرْ لِي ذَنْبِي كُلَّهُ، دِقَّهُ وَجِلَّهُ، وَأَوَّلَهُ وَآخِرَهُ، وَعَلَانِيَتَهُ وَسِرَّهُ", "مسلم"),
        Dua("رَبَّنَا ظَلَمْنَا أَنْفُسَنَا وَإِنْ لَمْ تَغْفِرْ لَنَا وَتَرْحَمْنَا لَنَكُونَنَّ مِنَ الْخَاسِرِينَ", "الأعراف: 23"),
        Dua("اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ زَوَالِ نِعْمَتِكَ، وَتَحَوُّلِ عَافِيَتِكَ، وَفُجَاءَةِ نِقْمَتِكَ، وَجَمِيعِ سَخَطِكَ", "مسلم"),
        Dua("رَبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا", "الإسراء: 24"),
        Dua("اللَّهُمَّ أَصْلِحْ لِي دِينِي الَّذِي هُوَ عِصْمَةُ أَمْرِي، وَأَصْلِحْ لِي دُنْيَايَ الَّتِي فِيهَا مَعَاشِي، وَأَصْلِحْ لِي آخِرَتِي الَّتِي فِيهَا مَعَادِي", "مسلم"),
        Dua("رَبَّنَا تَقَبَّلْ مِنَّا إِنَّكَ أَنْتَ السَّمِيعُ الْعَلِيمُ", "البقرة: 127")
    )

    val STEPS = listOf(
        Step("🤍", "الإحرام من الميقات",
            "• يُسنّ الاغتسال والتطيّب في البدن (للرجل) قبل الإحرام، ثم لبس الإزار والرداء الأبيضين، والمرأة تلبس ما شاءت من الثياب الساترة بلا نقاب ولا قفازين.\n" +
            "• انوِ بقلبك وقل: «لبيك عمرة».\n• من خاف عائقاً يشترط: «فإنْ حبسني حابس فمحلّي حيث حبستني» (متفق عليه).\n" +
            "• أكثِر من التلبية ويرفع الرجل صوته بها، وتقطعها إذا شرعت في الطواف.",
            listOf(TALBIYA)),
        Step("🚪", "دخول المسجد الحرام",
            "• قدّم رجلك اليمنى وقل دعاء دخول المسجد.\n• لم يصح دعاء خاص عند رؤية الكعبة؛ فادعُ بما شئت.",
            listOf(
                Dua("بِسْمِ اللَّهِ، وَالصَّلَاةُ وَالسَّلَامُ عَلَى رَسُولِ اللَّهِ، اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ", "مسلم وأبو داود"),
                Dua("أَعُوذُ بِاللَّهِ الْعَظِيمِ، وَبِوَجْهِهِ الْكَرِيمِ، وَسُلْطَانِهِ الْقَدِيمِ، مِنَ الشَّيْطَانِ الرَّجِيمِ", "أبو داود، صحيح")
            )),
        Step("🕋", "الطواف (7 أشواط)",
            "• الاضطباع للرجل: اجعل وسط الرداء تحت إبطك الأيمن وطرفيه على كتفك الأيسر، طوال طواف العمرة.\n" +
            "• ابدأ من الحجر الأسود (الخط/الضوء الأخضر)، والكعبة عن يسارك.\n" +
            "• الرَّمَل (الإسراع مع مقاربة الخطى) في الأشواط الثلاثة الأولى للرجال.\n" +
            "• الطواف يكون من خارج الحِجْر (حِجْر إسماعيل)؛ فهو من البيت.\n" + NOTE,
            emptyList()),
        Step("⚫", "الحجر الأسود",
            "• في بداية كل شوط: استلمه بيدك وقبّله إن تيسّر بلا زحام ولا أذى، وإلا استلمه بيدك وقبّل يدك، وإلا أشِر إليه بيدك ولا تقبّلها.\n" +
            "• قل عنده: «الله أكبر» (البخاري)، وكان ابن عمر رضي الله عنهما يقول: «بسم الله والله أكبر» (البيهقي بإسناد صحيح).",
            listOf(Dua("بِسْمِ اللَّهِ، وَاللَّهُ أَكْبَرُ", "البخاري (التكبير)، والبيهقي عن ابن عمر (التسمية)"))),
        Step("🧱", "الركن اليماني وما بينه وبين الحجر الأسود",
            "• استلم الركن اليماني بيدك إن تيسّر، بلا تقبيل، ولا تُشِر إليه إن لم تستطع.\n• وبين الركن اليماني والحجر الأسود قل:",
            listOf(BETWEEN_CORNERS)),
        Step("🚪", "الملتزم وباب الكعبة",
            "• الملتزم: ما بين الحجر الأسود وباب الكعبة. ثبت عن بعض الصحابة أنهم كانوا يلتزمونه (يضع صدره ووجهه وذراعيه) ويدعون.\n" +
            "• لم يثبت دعاء مخصوص عند الملتزم أو باب الكعبة؛ فادعُ بما تحب، وإن كان زحام فلا تؤذِ أحداً.",
            emptyList()),
        Step("🪨", "مقام إبراهيم عليه السلام",
            "• بعد الطواف غطِّ كتفك الأيمن، واتجه إلى المقام وأنت تقرأ الآية.\n" +
            "• صلِّ ركعتين خلف المقام إن تيسّر، وإلا ففي أي مكان من المسجد. اقرأ في الأولى «قل يا أيها الكافرون» وفي الثانية «قل هو الله أحد» (مسلم).",
            listOf(Dua("وَاتَّخِذُوا مِنْ مَقَامِ إِبْرَاهِيمَ مُصَلًّى", "البقرة: 125 — قرأها النبي ﷺ (مسلم)"))),
        Step("💧", "ماء زمزم ثم العودة للحجر",
            "• اشرب من زمزم وصُبّ على رأسك (أحمد، حديث جابر)، و«ماء زمزم لما شُرب له» (ابن ماجه، حسن)؛ فادعُ بما تحب.\n" +
            "• ثم ارجع للحجر الأسود واستلمه إن تيسّر (مسلم)، ثم اتجه إلى الصفا.",
            emptyList()),
        Step("⛰️", "السعي: الصفا",
            "• إذا دنوت من الصفا (أول مرة فقط) اقرأ الآية وقل: «أبدأ بما بدأ الله به» (مسلم).\n" +
            "• اصعد الصفا واستقبل الكعبة (التطبيق يريك جهتها)، وارفع يديك، وقل الذكر 3 مرات وادعُ بين ذلك.",
            listOf(
                Dua("إِنَّ الصَّفَا وَالْمَرْوَةَ مِنْ شَعَائِرِ اللَّهِ ۖ فَمَنْ حَجَّ الْبَيْتَ أَوِ اعْتَمَرَ فَلَا جُنَاحَ عَلَيْهِ أَنْ يَطَّوَّفَ بِهِمَا ۚ وَمَنْ تَطَوَّعَ خَيْرًا فَإِنَّ اللَّهَ شَاكِرٌ عَلِيمٌ", "البقرة: 158"),
                SAFA_DHIKR
            )),
        Step("🟢", "بين العلمين الأخضرين",
            "• يُسنّ للرجل أن يسعى سعياً شديداً (يركض) بين العلمين الأخضرين (الأضواء الخضراء)، والمرأة تمشي.\n• يدعو بما شاء، ومما ثبت عن الصحابة:",
            listOf(SAI_RUN)),
        Step("⛰️", "المروة",
            "• إذا وصلت المروة فاصعدها واستقبل القبلة، وافعل كما فعلت على الصفا: الذكر 3 مرات والدعاء بينها.\n" +
            "• من الصفا إلى المروة شوط، ومن المروة إلى الصفا شوط، وتنتهي السبعة على المروة.\n" + NOTE,
            listOf(SAFA_DHIKR)),
        Step("✂️", "الحلق أو التقصير وختام العمرة",
            "• الحلق للرجل أفضل؛ دعا النبي ﷺ للمحلّقين ثلاثاً وللمقصّرين مرة (متفق عليه). والتقصير يعمّ الرأس.\n" +
            "• المرأة تقصّ من أطراف شعرها قدر أنملة.\n" +
            "• وبهذا تمت عمرتك بحمد الله. لم يثبت دعاء مخصوص لختام العمرة؛ فاحمد الله واسأله القبول، ومن أجمع ذلك:",
            listOf(Dua("رَبَّنَا تَقَبَّلْ مِنَّا إِنَّكَ أَنْتَ السَّمِيعُ الْعَلِيمُ", "البقرة: 127")))
    )
}

/** صفة العمرة: الخطوات + المعقّب */
class UmrahActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val font = try { resources.getFont(R.font.amiri_quran) } catch (e: Exception) { Typeface.SERIF }
        fun tv(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
            text = s; textSize = size; setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }
        fun card() = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply { cornerRadius = 22 * d; setColor(Look.cardColor(this@UmrahActivity)); setStroke(dp(1), 0x33D9B44A) }
        }
        fun bigBtn(t: String, sub: String, onClick: () -> Unit) = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(8), dp(16), dp(8), dp(16))
            background = GradientDrawable().apply { cornerRadius = 22 * d; setColor(C_GOLD) }
            addView(tv(t, 20f, 0xFF0B231E.toInt(), true).apply { gravity = Gravity.CENTER })
            addView(tv(sub, 12f, 0xFF0B231E.toInt()).apply { gravity = Gravity.CENTER })
            setOnClickListener { onClick() }
        }

        val frame = FrameLayout(this)
        frame.addView(SkyView(this), FrameLayout.LayoutParams(-1, -1))
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(16), dp(28), dp(16), dp(40))
        }
        col.addView(Nav.back(this), LinearLayout.LayoutParams(-1, -2))
        col.addView(tv("🕋 صفة العمرة", 30f, C_GOLD, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, 0) })
        col.addView(tv("على هدي النبي ﷺ، وكل دعاء معه مصدره", 13f, 0xFFA9BDB4.toInt()).apply { gravity = Gravity.CENTER })

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(16), 0, dp(6)) }
        row.addView(bigBtn("🔄 معقّب الطواف", "7 أشواط + أدعية كل شوط") {
            startActivity(Intent(this, UmrahTrackerActivity::class.java).putExtra("mode", "tawaf"))
        }, LinearLayout.LayoutParams(0, -2, 1f).also { it.marginEnd = dp(8) })
        row.addView(bigBtn("🚶 معقّب السعي", "الصفا ↔ المروة + جهة الكعبة") {
            startActivity(Intent(this, UmrahTrackerActivity::class.java).putExtra("mode", "sai"))
        }, LinearLayout.LayoutParams(0, -2, 1f))
        col.addView(row)

        for ((i, st) in Umrah.STEPS.withIndex()) {
            val c = card()
            c.addView(tv("${st.emoji}  ${Fmt.num(i + 1)}. ${st.title}", 19f, C_GOLD, true))
            c.addView(tv(st.body, 14.5f, C_TEXT).apply { setLineSpacing(0f, 1.3f); setPadding(0, dp(8), 0, 0) })
            for (du in st.duas) {
                val box = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    background = GradientDrawable().apply { cornerRadius = 16 * d; setColor(0x22D9B44A); setStroke(dp(1), 0x44D9B44A) }
                }
                box.addView(tv(du.text, 21f, 0xFFF3E9C8.toInt()).apply { typeface = font; gravity = Gravity.CENTER; setLineSpacing(0f, 1.35f) })
                box.addView(tv("📚 ${du.src}", 11f, 0xFFA9BDB4.toInt()).apply { gravity = Gravity.CENTER; setPadding(0, dp(4), 0, 0) })
                c.addView(box, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(10) })
            }
            col.addView(c, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(12) })
        }
        scroll.addView(col)
        frame.addView(scroll)
        setContentView(frame)
    }
}

/** دائرة العدّ الكبيرة */
class LapRing(ctx: Context) : View(ctx) {
    var count = 0; set(v) { field = v; invalidate() }
    var sub = ""; set(v) { field = v; invalidate() }
    var lapProgress = 0f; set(v) { field = v; invalidate() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(c: Canvas) {
        val d = resources.displayMetrics.density
        val cx = width / 2f; val cy = height / 2f
        val r = min(width, height) / 2f - 14 * d
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
        // 7 قطع (شوط لكل قطعة)
        val seg = 360f / 7f
        for (i in 0 until 7) {
            p.strokeWidth = 12 * d
            p.color = when {
                i < count -> C_GOLD
                i == count -> 0x55D9B44A
                else -> 0x22F4EFE1
            }
            c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -90f + i * seg + 3f, seg - 6f, false, p)
        }
        // تقدّم الشوط الحالي (من الـ GPS)
        if (lapProgress > 0f && count < 7) {
            p.strokeWidth = 5 * d; p.color = 0xFF7FE0A9.toInt()
            val r2 = r - 16 * d
            c.drawArc(RectF(cx - r2, cy - r2, cx + r2, cy + r2), -90f, 360f * lapProgress.coerceIn(0f, 1f), false, p)
        }
        p.style = Paint.Style.FILL
        p.textAlign = Paint.Align.CENTER
        p.color = C_TEXT; p.textSize = r * 0.75f; p.typeface = Typeface.DEFAULT_BOLD
        c.drawText(Fmt.num(count), cx, cy + r * 0.22f, p)
        p.color = 0xFFA9BDB4.toInt(); p.textSize = 14 * d; p.typeface = Typeface.DEFAULT
        c.drawText(sub, cx, cy + r * 0.55f, p)
    }
}

/** المعقّب: طواف أو سعي — عدّ يدوي دقيق + مساعد GPS + جهة الكعبة */
class UmrahTrackerActivity : Activity(), SensorEventListener, LocationListener {
    private var sai = false
    private var count = 0
    private val lapTimes = ArrayList<Long>()
    private var startedAt = 0L
    private var lastAddAt = 0L
    private lateinit var ring: LapRing
    private lateinit var titleTv: TextView
    private lateinit var tipsTv: TextView
    private lateinit var duaTv: TextView
    private lateinit var srcTv: TextView
    private lateinit var timeTv: TextView
    private lateinit var gpsTv: TextView
    private lateinit var gpsBtn: TextView
    private var compass: CompassView? = null
    private val h = android.os.Handler(android.os.Looper.getMainLooper())
    private val sp by lazy { getSharedPreferences("umrah", Context.MODE_PRIVATE) }

    // GPS
    private var gpsOn = false
    private var lm: LocationManager? = null
    private var lastAngle = Float.NaN
    private var swept = 0f            // كم درجة لفّيت حول الكعبة في الشوط الحالي
    private var saiAnchor: Location? = null
    private var saiFar = false        // وصلت المروة؟
    private var lastLat = 0.0
    private var lastLng = 0.0

    // البوصلة (جهة الكعبة في السعي)
    private var sm: SensorManager? = null
    private val rotM = FloatArray(9)
    private val ori = FloatArray(3)
    private var smooth = Float.NaN
    private var decl = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sai = intent.getStringExtra("mode") == "sai"
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val font = try { resources.getFont(R.font.amiri_quran) } catch (e: Exception) { Typeface.SERIF }
        fun tv(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
            text = s; textSize = size; setTextColor(color); gravity = Gravity.CENTER
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }
        fun pill(t: String, gold: Boolean, onClick: () -> Unit) = tv(t, 15f, if (gold) 0xFF0B231E.toInt() else C_GOLD, true).apply {
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply { cornerRadius = 22 * d; if (gold) setColor(C_GOLD) else { setColor(0x26D9B44A); setStroke(dp(1), 0x66D9B44A) } }
            setOnClickListener { onClick() }
        }

        // نرجع لنفس العدّ لو قفلت التطبيق بالغلط
        val key = if (sai) "sai" else "tawaf"
        count = sp.getInt("${key}_count", 0)
        startedAt = sp.getLong("${key}_start", 0L)
        sp.getString("${key}_laps", "")!!.split(",").mapNotNull { it.toLongOrNull() }.let { lapTimes.addAll(it) }
        // عدّ قديم (أكثر من 6 ساعات)؟ نبدأ جديد
        if (startedAt > 0 && System.currentTimeMillis() - startedAt > 6 * 3_600_000L) { count = 0; lapTimes.clear(); startedAt = 0 }

        val frame = FrameLayout(this)
        frame.addView(SkyView(this), FrameLayout.LayoutParams(-1, -1))
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(16), dp(28), dp(16), dp(40))
        }
        col.addView(Nav.back(this), LinearLayout.LayoutParams(-1, -2))
        col.addView(tv(if (sai) "🚶 معقّب السعي" else "🔄 معقّب الطواف", 26f, C_GOLD, true))
        titleTv = tv("", 17f, C_TEXT, true).apply { setPadding(0, dp(4), 0, 0) }
        col.addView(titleTv)

        ring = LapRing(this).apply {
            isHapticFeedbackEnabled = true
            setOnClickListener { addLap(manual = true) }
        }
        col.addView(ring, LinearLayout.LayoutParams(dp(260), dp(260)).also { it.topMargin = dp(10) })
        col.addView(tv("اضغط الدائرة عند كل شوط تكمله", 12f, 0xFFA9BDB4.toInt()))
        timeTv = tv("", 13f, 0xFFA9BDB4.toInt()).apply { setPadding(0, dp(4), 0, 0) }
        col.addView(timeTv)

        val btns = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(10), 0, 0) }
        btns.addView(pill("✔ أكملت الشوط", true) { addLap(manual = true) }, LinearLayout.LayoutParams(0, -2, 1.4f).also { it.marginEnd = dp(6) })
        btns.addView(pill("↩ تراجع", false) { undo() }, LinearLayout.LayoutParams(0, -2, 1f).also { it.marginEnd = dp(6) })
        btns.addView(pill("⟲ من جديد", false) { confirmReset() }, LinearLayout.LayoutParams(0, -2, 1f))
        col.addView(btns, LinearLayout.LayoutParams(-1, -2))

        // جهة الكعبة (مهمة على الصفا والمروة)
        if (sai) {
            col.addView(tv("🕋 جهة الكعبة (استقبلها على الصفا والمروة)", 13f, C_GOLD, true).apply { setPadding(0, dp(14), 0, 0) })
            val cv = CompassView(this)
            compass = cv
            col.addView(cv, LinearLayout.LayoutParams(dp(200), dp(200)))
        }

        // بطاقة الشوط الحالي: السنن + الدعاء
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply { cornerRadius = 22 * d; setColor(Look.cardColor(this@UmrahTrackerActivity)); setStroke(dp(1), 0x33D9B44A) }
        }
        tipsTv = TextView(this).apply { textSize = 14.5f; setTextColor(C_TEXT); setLineSpacing(0f, 1.3f) }
        card.addView(tipsTv)
        duaTv = tv("", 22f, 0xFFF3E9C8.toInt()).apply { typeface = font; setLineSpacing(0f, 1.35f); setPadding(0, dp(10), 0, 0) }
        card.addView(duaTv)
        srcTv = tv("", 11f, 0xFFA9BDB4.toInt())
        card.addView(srcTv)
        card.addView(tv(Umrah.NOTE, 11f, 0xFFA9BDB4.toInt()).apply { setPadding(0, dp(8), 0, 0) })
        col.addView(card, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(14) })

        // مساعد الـ GPS
        gpsBtn = pill("📡 تشغيل العدّ التلقائي بالـ GPS (تجريبي)", false) { toggleGps() }
        col.addView(gpsBtn, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(14) })
        gpsTv = tv(if (sai) "ابدأ من الصفا ثم شغّله. يعدّ الشوط إذا وصلت المروة (أكثر من 300م) أو رجعت للصفا."
            else "شغّله وأنت على خط الحجر الأسود. يعدّ الشوط إذا لفّيت 360° حول الكعبة.\nالعدّ اليدوي هو الأدق — الـ GPS داخل الحرم يضعف أحياناً.", 12f, 0xFFA9BDB4.toInt())
        col.addView(gpsTv)
        col.addView(pill("📖 صفة العمرة كاملة", false) { startActivity(Intent(this, UmrahActivity::class.java)) },
            LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(14) })

        scroll.addView(col)
        frame.addView(scroll)
        setContentView(frame)
        render()
        h.post(clock)
    }

    private val clock = object : Runnable {
        override fun run() {
            if (startedAt > 0 && count < 7) {
                val sec = (System.currentTimeMillis() - startedAt) / 1000
                val lapStart = lapTimes.lastOrNull() ?: startedAt
                val lsec = (System.currentTimeMillis() - lapStart) / 1000
                timeTv.text = "⏱ الشوط الحالي ${lsec / 60}:${"%02d".format(lsec % 60)}  •  الكل ${sec / 60}:${"%02d".format(sec % 60)}"
            }
            h.postDelayed(this, 1000)
        }
    }

    private fun save() {
        val key = if (sai) "sai" else "tawaf"
        sp.edit().putInt("${key}_count", count).putLong("${key}_start", startedAt)
            .putString("${key}_laps", lapTimes.joinToString(",")).apply()
    }

    private fun addLap(manual: Boolean) {
        if (count >= 7) return
        val now = System.currentTimeMillis()
        // حماية من الضغط المزدوج بالغلط
        if (manual && now - lastAddAt < 10_000) {
            Tasbih.vibrate(this, false)
            android.widget.Toast.makeText(this, "توّك حسبت شوط قبل ثواني — لو صحيح اضغط مرة ثانية بعد قليل", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        if (startedAt == 0L) startedAt = now
        count++
        lastAddAt = now
        lapTimes.add(now)
        swept = 0f
        save()
        Tasbih.vibrate(this, count == 7)
        render()
        if (count == 7) done()
    }

    private fun undo() {
        if (count == 0) return
        lastAddAt = 0L
        count--; if (lapTimes.isNotEmpty()) lapTimes.removeAt(lapTimes.size - 1)
        save(); render()
    }

    private fun confirmReset() {
        android.app.AlertDialog.Builder(this).setMessage("نبدأ العدّ من الصفر؟")
            .setPositiveButton("نعم") { _, _ ->
                count = 0; lapTimes.clear(); startedAt = 0; swept = 0f; lastAngle = Float.NaN
                saiAnchor = null; saiFar = false
                save(); render(); timeTv.text = ""
            }.setNegativeButton("لا", null).show()
    }

    private fun done() {
        val total = ((lapTimes.lastOrNull() ?: 0) - startedAt) / 60000
        android.app.AlertDialog.Builder(this)
            .setTitle(if (sai) "✅ أتممت السعي — تقبّل الله" else "✅ أتممت الطواف — تقبّل الله")
            .setMessage((if (sai) "المدة: ${Fmt.num(total.toInt())} دقيقة\n\nالآن: الحلق أو التقصير، وبه تتم عمرتك.\n«رَبَّنَا تَقَبَّلْ مِنَّا إِنَّكَ أَنْتَ السَّمِيعُ الْعَلِيمُ»"
                else "المدة: ${Fmt.num(total.toInt())} دقيقة\n\nالآن:\n1) غطِّ كتفك الأيمن.\n2) اتجه للمقام وأنت تقرأ: «وَاتَّخِذُوا مِنْ مَقَامِ إِبْرَاهِيمَ مُصَلًّى»\n3) صلِّ ركعتين (الكافرون ثم الإخلاص).\n4) اشرب من زمزم، ثم إلى الصفا."))
            .setPositiveButton(if (sai) "تم" else "🚶 ابدأ السعي") { _, _ ->
                if (!sai) { startActivity(Intent(this, UmrahTrackerActivity::class.java).putExtra("mode", "sai")); finish() }
            }.setNegativeButton("إغلاق", null).show()
    }

    private fun render() {
        ring.count = count
        val n = (count + 1).coerceAtMost(7)
        if (sai) {
            val toMarwa = n % 2 == 1
            ring.sub = if (count >= 7) "تم السعي ✅" else "الشوط ${Fmt.num(n)} • ${if (toMarwa) "إلى المروة" else "إلى الصفا"}"
            titleTv.text = if (count >= 7) "انتهى السعي على المروة" else if (toMarwa) "من الصفا ⬅ إلى المروة" else "من المروة ⬅ إلى الصفا"
            val tips = StringBuilder()
            if (count == 0) tips.append("• عند الصفا أول مرة: اقرأ «إِنَّ الصَّفَا وَالْمَرْوَةَ مِنْ شَعَائِرِ اللَّهِ...» وقل: «أبدأ بما بدأ الله به».\n")
            if (count < 7) {
                tips.append("• على ${if (toMarwa) "الصفا" else "المروة"}: استقبل الكعبة (البوصلة تحت)، ارفع يديك وقل الذكر 3 مرات وادعُ بينها.\n")
                tips.append("• بين العلمين الأخضرين: يسعى الرجل سعياً شديداً، ويقول ما شاء، ومنه: «رَبِّ اغْفِرْ وَارْحَمْ، إِنَّكَ أَنْتَ الْأَعَزُّ الْأَكْرَمُ».\n")
                tips.append("• دعاء مقترح لهذا الشوط:")
            } else tips.append("• الآن: الحلق أو التقصير، وبه تمت عمرتك. تقبّل الله منك.")
            tipsTv.text = tips
            val du = if (count >= 7) Umrah.SAI_DUAS[6] else Umrah.SAI_DUAS[count]
            duaTv.text = du.text; srcTv.text = "📚 ${du.src}"
        } else {
            ring.sub = if (count >= 7) "تم الطواف ✅" else "الشوط ${Fmt.num(n)}"
            titleTv.text = if (count >= 7) "أتممت 7 أشواط" else "الكعبة عن يسارك"
            val tips = StringBuilder()
            if (count < 7) {
                tips.append("• عند الحجر الأسود: استلمه أو أشِر بيدك وقل: «${if (count == 0) "بسم الله، والله أكبر" else "الله أكبر"}».\n")
                if (count < 3) tips.append("• الرَّمَل للرجال في هذا الشوط (إسراع مع مقاربة الخطى).\n")
                tips.append("• الركن اليماني: استلمه بيدك إن تيسّر بلا تقبيل ولا إشارة.\n")
                tips.append("• بين الركنين: «رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ».\n")
                tips.append("• دعاء مقترح لهذا الشوط:")
            } else tips.append("• الآن: غطِّ كتفك، صلِّ ركعتين خلف المقام، اشرب زمزم، ثم السعي.")
            tipsTv.text = tips
            val du = if (count >= 7) Umrah.Dua("وَاتَّخِذُوا مِنْ مَقَامِ إِبْرَاهِيمَ مُصَلًّى", "البقرة: 125") else Umrah.TAWAF_DUAS[count]
            duaTv.text = du.text; srcTv.text = "📚 ${du.src}"
        }
        ring.lapProgress = if (!sai && gpsOn) (abs(swept) / 360f) else 0f
    }

    // ---------------- GPS ----------------
    @android.annotation.SuppressLint("MissingPermission")
    private fun toggleGps() {
        if (gpsOn) { stopGps(); return }
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION), 51); return
        }
        val m = getSystemService(LocationManager::class.java) ?: return
        if (!m.isProviderEnabled(LocationManager.GPS_PROVIDER)) { gpsTv.text = "⚠️ شغّل الموقع (GPS) أول"; return }
        lm = m
        m.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this)
        gpsOn = true; lastAngle = Float.NaN; swept = 0f
        gpsBtn.text = "⏹ إيقاف العدّ التلقائي"
        gpsTv.text = "📡 جاري التقاط الإشارة…"
    }

    private fun stopGps() {
        try { lm?.removeUpdates(this) } catch (e: Exception) { }
        gpsOn = false
        gpsBtn.text = "📡 تشغيل العدّ التلقائي بالـ GPS (تجريبي)"
        render()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 51 && grantResults.any { it == android.content.pm.PackageManager.PERMISSION_GRANTED }) toggleGps()
        if (requestCode == 52 && grantResults.any { it == android.content.pm.PackageManager.PERMISSION_GRANTED }) startCompassLocation()
    }

    override fun onLocationChanged(loc: Location) {
        lastLat = loc.latitude; lastLng = loc.longitude
        updateQibla()
        if (!gpsOn || count >= 7) return
        val acc = if (loc.hasAccuracy()) loc.accuracy else 99f
        if (acc > 30f) { gpsTv.text = "📡 الإشارة ضعيفة (±${acc.toInt()}م) — اعتمد على العدّ اليدوي"; return }
        if (sai) {
            val a = saiAnchor
            if (a == null) { saiAnchor = loc; saiFar = false; gpsTv.text = "📍 سجّلت نقطة الصفا (±${acc.toInt()}م)"; return }
            val dist = a.distanceTo(loc)
            gpsTv.text = "📡 تبعد عن الصفا ${dist.toInt()}م (±${acc.toInt()}م)"
            // من الصفا للمروة: نوصل أبعد من 300م • ومن المروة للصفا: نرجع أقل من 70م
            val toMarwa = count % 2 == 0
            if (toMarwa && dist > 300f) addLap(manual = false)
            else if (!toMarwa && dist < 70f) addLap(manual = false)
        } else {
            val k = Location("k").apply { latitude = QiblaMath.KAABA_LAT; longitude = QiblaMath.KAABA_LNG }
            val dist = k.distanceTo(loc)
            if (dist > 300f) { gpsTv.text = "📡 أنت بعيد عن المطاف (${dist.toInt()}م)"; return }
            // الزاوية حول الكعبة (الطواف عكس عقارب الساعة)
            val ang = k.bearingTo(loc)
            if (!lastAngle.isNaN()) {
                var dA = ang - lastAngle
                if (dA > 180) dA -= 360; if (dA < -180) dA += 360
                if (abs(dA) < 60f) swept += -dA       // نتجاهل القفزات الكبيرة (أخطاء GPS)
                if (swept < -40f) swept = 0f            // رجوع للخلف = أخطاء
            }
            lastAngle = ang
            gpsTv.text = "📡 الشوط ${Fmt.num(count + 1)}: ${((swept / 360f) * 100).toInt().coerceIn(0, 100)}% (±${acc.toInt()}م)"
            if (swept >= 355f) addLap(manual = false)
            ring.lapProgress = (swept / 360f).coerceIn(0f, 1f)
        }
    }

    @Deprecated("") override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
    override fun onProviderEnabled(p: String) {}
    override fun onProviderDisabled(p: String) {}

    // ---------------- بوصلة جهة الكعبة (السعي) ----------------
    @android.annotation.SuppressLint("MissingPermission")
    private fun startCompassLocation() {
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION), 52); return
        }
        val m = getSystemService(LocationManager::class.java) ?: return
        try {
            m.getCurrentLocation(LocationManager.GPS_PROVIDER, null, mainExecutor) { l -> if (l != null) { lastLat = l.latitude; lastLng = l.longitude; updateQibla() } }
        } catch (e: Exception) { }
    }

    private fun updateQibla() {
        val cv = compass ?: return
        if (lastLat == 0.0) return
        cv.qibla = QiblaMath.bearing(lastLat, lastLng).toFloat()
        decl = GeomagneticField(lastLat.toFloat(), lastLng.toFloat(), 0f, System.currentTimeMillis()).declination
        cv.invalidate()
    }

    override fun onResume() {
        super.onResume()
        if (sai) {
            val p = Prefs(this); lastLat = p.lat; lastLng = p.lng; updateQibla()
            startCompassLocation()
            sm = getSystemService(SensorManager::class.java)
            sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)?.let { sm?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        }
    }

    override fun onPause() {
        super.onPause()
        sm?.unregisterListener(this)
    }

    override fun onDestroy() {
        h.removeCallbacksAndMessages(null)
        if (gpsOn) try { lm?.removeUpdates(this) } catch (e: Exception) { }
        super.onDestroy()
    }

    override fun onSensorChanged(e: SensorEvent) {
        val cv = compass ?: return
        SensorManager.getRotationMatrixFromVector(rotM, e.values)
        SensorManager.getOrientation(rotM, ori)
        val az = ((Math.toDegrees(ori[0].toDouble()).toFloat() + decl) + 360f) % 360f
        smooth = if (smooth.isNaN()) az else {
            var df = az - smooth; if (df > 180) df -= 360; if (df < -180) df += 360
            (smooth + df * 0.15f + 360f) % 360f
        }
        cv.azimuth = smooth
        var off = cv.qibla - smooth; if (off > 180) off -= 360; if (off < -180) off += 360
        cv.aligned = abs(off) < 5f
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
