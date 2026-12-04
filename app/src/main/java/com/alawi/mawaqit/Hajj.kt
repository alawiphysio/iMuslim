package com.alawi.mawaqit

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** دليل الحج يوماً بيوم على السنة + معقّب رمي الجمرات */
object Hajj {
    class Day(val emoji: String, val title: String, val date: String, val body: String, val duas: List<Umrah.Dua> = emptyList())

    val TYPES = "• التمتع (الأفضل لمن لم يسق الهدي): عمرة في أشهر الحج ثم يحل، ثم يحرم بالحج يوم 8، وعليه هدي.\n" +
        "• القِران: يحرم بالعمرة والحج معاً ويبقى محرماً إلى يوم النحر، وعليه هدي.\n" +
        "• الإفراد: يحرم بالحج وحده، ولا هدي عليه.\n" +
        "التلبية في الحج: «لبيك حجاً» (أو «لبيك عمرة وحجاً» للقارن)."

    val DAYS = listOf(
        Day("⛺", "يوم التروية — منى", "8 ذو الحجة",
            "• المتمتع يحرم بالحج من مكانه ضحى، والقارن والمفرد باقيان على إحرامهما.\n" +
            "• يتوجه إلى منى ويصلي بها الظهر والعصر والمغرب والعشاء والفجر، كل صلاة في وقتها، ويقصر الرباعية بلا جمع (مسلم، حديث جابر).\n" +
            "• يكثر من التلبية.",
            listOf(Umrah.TALBIYA)),
        Day("🏔️", "يوم عرفة — الركن الأعظم", "9 ذو الحجة",
            "• «الحج عرفة» (أبو داود والترمذي، صحيح).\n" +
            "• يسير إلى عرفة بعد طلوع الشمس، ويصلي الظهر والعصر جمعاً وقصراً بأذان وإقامتين.\n" +
            "• يتأكد أنه داخل حدود عرفة، ويستقبل القبلة ويرفع يديه ويجتهد في الدعاء والذكر حتى الغروب، ولا يصعد الجبل تكلّفاً.\n" +
            "• لا يدفع منها قبل غروب الشمس.",
            listOf(
                Umrah.Dua("لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ", "«خير الدعاء دعاء يوم عرفة، وخير ما قلت أنا والنبيون من قبلي…» — الترمذي، حسن"),
                Umrah.Dua("رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ", "البقرة: 201"),
                Umrah.Dua("اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ", "ابن ماجه وأبو داود، صحيح")
            )),
        Day("🌙", "مزدلفة", "ليلة 10 ذو الحجة",
            "• بعد الغروب يدفع إلى مزدلفة بسكينة، ويصلي بها المغرب والعشاء جمعاً (العشاء ركعتين).\n" +
            "• يبيت بها ويصلي الفجر، ثم يقف عند المشعر الحرام (أو في أي مكان منها) مستقبل القبلة يدعو ويكبّر ويهلّل حتى يُسفر جداً.\n" +
            "• يجوز للضعفاء والنساء الدفع بعد منتصف الليل (متفق عليه).\n" +
            "• يلتقط الحصى من أي مكان (مثل حصى الخذف، أكبر من الحمّص قليلاً).",
            listOf(Umrah.Dua("فَإِذَا أَفَضْتُمْ مِنْ عَرَفَاتٍ فَاذْكُرُوا اللَّهَ عِنْدَ الْمَشْعَرِ الْحَرَامِ", "البقرة: 198"))),
        Day("🪨", "يوم النحر — العيد", "10 ذو الحجة",
            "أعمال اليوم بالترتيب السنّي (ولا حرج في التقديم والتأخير — متفق عليه):\n" +
            "1) رمي جمرة العقبة بسبع حصيات، يكبّر مع كل حصاة، ويقطع التلبية مع أول حصاة.\n" +
            "2) ذبح الهدي (للمتمتع والقارن).\n3) الحلق أو التقصير، وبه التحلل الأول.\n" +
            "4) طواف الإفاضة، ثم السعي (للمتمتع، وللقارن والمفرد إن لم يسعيا بعد طواف القدوم)، وبه التحلل الثاني.",
            listOf(Umrah.Dua("اللَّهُ أَكْبَرُ", "مع كل حصاة — البخاري"))),
        Day("🪨", "أيام التشريق — الرمي والمبيت بمنى", "11 و12 (و13) ذو الحجة",
            "• يبيت بمنى، ويرمي الجمرات الثلاث كل يوم بعد الزوال: الصغرى ثم الوسطى ثم العقبة، سبعاً سبعاً، يكبّر مع كل حصاة.\n" +
            "• بعد الصغرى والوسطى: يتقدّم ويستقبل القبلة ويرفع يديه ويدعو دعاءً طويلاً. ولا يقف بعد العقبة (البخاري).\n" +
            "• من تعجّل خرج من منى يوم 12 قبل الغروب، ومن تأخر رمى يوم 13.",
            listOf(Umrah.Dua("وَاذْكُرُوا اللَّهَ فِي أَيَّامٍ مَعْدُودَاتٍ ۚ فَمَنْ تَعَجَّلَ فِي يَوْمَيْنِ فَلَا إِثْمَ عَلَيْهِ وَمَنْ تَأَخَّرَ فَلَا إِثْمَ عَلَيْهِ لِمَنِ اتَّقَى", "البقرة: 203"))),
        Day("🕋", "طواف الوداع", "عند السفر من مكة",
            "• آخر عهده بالبيت طواف سبعة أشواط بلا رمل ولا سعي (متفق عليه). ويسقط عن الحائض والنفساء.\n" +
            "• ثم يخرج من مكة، وتقبّل الله حجك.",
            listOf(Umrah.Dua("رَبَّنَا تَقَبَّلْ مِنَّا إِنَّكَ أَنْتَ السَّمِيعُ الْعَلِيمُ", "البقرة: 127")))
    )
}

class HajjActivity : Activity() {
    private var whereNow: WhereNow? = null
    override fun onPause() { super.onPause(); whereNow?.stop() }
    override fun onResume() { super.onResume(); if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) whereNow?.start() }
    override fun onRequestPermissionsResult(r: Int, p: Array<out String>, g: IntArray) { super.onRequestPermissionsResult(r, p, g); if (r == 61 && g.any { it == android.content.pm.PackageManager.PERMISSION_GRANTED }) whereNow?.start() }
    private val sp by lazy { getSharedPreferences("hajj", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        fun tv(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
            text = s; textSize = size; setTextColor(color); if (bold) setTypeface(typeface, Typeface.BOLD)
        }
        fun card() = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply { cornerRadius = 22 * d; setColor(Look.cardColor(this@HajjActivity)); setStroke(dp(1), 0x33D9B44A) }
        }

        val frame = FrameLayout(this)
        frame.addView(SkyView(this), FrameLayout.LayoutParams(-1, -1))
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(16), dp(28), dp(16), dp(40))
        }
        col.addView(Nav.back(this), LinearLayout.LayoutParams(-1, -2))
        col.addView(tv("🕋 دليل الحج", 30f, C_GOLD, true).apply { gravity = Gravity.CENTER })
        col.addView(tv("يوماً بيوم على هدي النبي ﷺ «خذوا عني مناسككم» (مسلم)", 13f, 0xFFA9BDB4.toInt()).apply { gravity = Gravity.CENTER })

        whereNow = WhereNow(this)
        col.addView(whereNow!!.view, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(14) })

        val types = card()
        types.addView(tv("📌 أنواع النسك", 18f, C_GOLD, true))
        types.addView(tv(Hajj.TYPES, 14.5f, C_TEXT).apply { setLineSpacing(0f, 1.3f); setPadding(0, dp(6), 0, 0) })
        col.addView(types, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(14) })

        // 🪨 معقّب رمي الجمرات
        col.addView(tv("🪨 معقّب رمي الجمرات", 22f, C_GOLD, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(18), 0, 0) })
        col.addView(tv("اضغط الحصاة مع كل رمية وقل: الله أكبر", 12.5f, 0xFFA9BDB4.toInt()).apply { gravity = Gravity.CENTER })
        val days = listOf(10 to listOf("العقبة"), 11 to listOf("الصغرى", "الوسطى", "العقبة"),
            12 to listOf("الصغرى", "الوسطى", "العقبة"), 13 to listOf("الصغرى", "الوسطى", "العقبة"))
        for ((day, jamarat) in days) {
            val c = card()
            c.addView(tv("يوم ${Fmt.num(day)} ذو الحجة${if (day == 13) " (للمتأخر)" else ""}", 16f, C_GOLD, true))
            for ((ji, j) in jamarat.withIndex()) {
                val key = "j_${day}_$j"
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, 0) }
                val label = tv("جمرة $j", 14f, C_TEXT, true)
                row.addView(label, LinearLayout.LayoutParams(dp(92), -2))
                val dots = ArrayList<TextView>()
                val after = tv("", 11.5f, 0xFF7FE0A9.toInt())
                fun paint() {
                    val n = sp.getInt(key, 0)
                    dots.forEachIndexed { i, t ->
                        t.background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            if (i < n) setColor(C_GOLD) else { setColor(0x11FFFFFF); setStroke(dp(1), 0x66D9B44A) }
                        }
                    }
                    after.text = when {
                        n < 7 -> ""
                        j == "العقبة" -> "✅ تمت — لا يُوقف بعد العقبة"
                        else -> "✅ تمت — تقدّم واستقبل القبلة وادعُ طويلاً"
                    }
                }
                for (i in 0 until 7) {
                    val t = TextView(this)
                    t.setOnClickListener {
                        val n = sp.getInt(key, 0)
                        // لازم بالترتيب: ما تبدأ الوسطى قبل ما تكمل الصغرى
                        if (ji > 0 && sp.getInt("j_${day}_${jamarat[ji - 1]}", 0) < 7 && n == 0) {
                            android.widget.Toast.makeText(this, "الترتيب سنة: كمّل جمرة ${jamarat[ji - 1]} أول", android.widget.Toast.LENGTH_SHORT).show()
                            return@setOnClickListener
                        }
                        val nn = if (i < n) i else (n + 1).coerceAtMost(7)   // الضغط على حصاة سابقة = تصحيح
                        sp.edit().putInt(key, nn).apply()
                        Tasbih.vibrate(this, nn == 7)
                        paint()
                    }
                    dots.add(t)
                    row.addView(t, LinearLayout.LayoutParams(dp(28), dp(28)).also { it.marginStart = dp(4) })
                }
                paint()
                c.addView(row)
                c.addView(after)
            }
            c.addView(tv("⟲ تصفير هذا اليوم", 12f, 0xFFA9BDB4.toInt()).apply {
                setPadding(0, dp(8), 0, 0)
                setOnClickListener { jamarat.forEach { sp.edit().remove("j_${day}_$it").apply() }; recreate() }
            })
            col.addView(c, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(10) })
        }

        // الأيام
        for (dd in Hajj.DAYS) {
            val c = card()
            c.addView(tv("${dd.emoji} ${dd.title}", 19f, C_GOLD, true))
            c.addView(tv(dd.date, 12f, 0xFFA9BDB4.toInt()))
            c.addView(tv(dd.body, 14.5f, C_TEXT).apply { setLineSpacing(0f, 1.3f); setPadding(0, dp(6), 0, 0) })
            for (du in dd.duas) c.addView(duaView(this, du), LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(10) })
            col.addView(c, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(12) })
        }
        col.addView(TextView(this).apply {
            text = "🔄 معقّب طواف الإفاضة / الوداع"; textSize = 15f; setTextColor(0xFF0B231E.toInt()); gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD); setPadding(dp(8), dp(14), dp(8), dp(14))
            background = GradientDrawable().apply { cornerRadius = 22 * d; setColor(C_GOLD) }
            setOnClickListener { startActivity(Intent(this@HajjActivity, UmrahTrackerActivity::class.java).putExtra("mode", "tawaf")) }
        }, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(14) })

        scroll.addView(col)
        frame.addView(scroll)
        setContentView(frame)
    }
}

/** قضاء الصلوات الفائتة: عدّاد لكل صلاة */
class QadaActivity : Activity() {
    private val sp by lazy { getSharedPreferences("qada", MODE_PRIVATE) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        fun tv(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
            text = s; textSize = size; setTextColor(color); if (bold) setTypeface(typeface, Typeface.BOLD)
        }
        val frame = FrameLayout(this)
        frame.addView(SkyView(this), FrameLayout.LayoutParams(-1, -1))
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(16), dp(28), dp(16), dp(40))
        }
        col.addView(Nav.back(this), LinearLayout.LayoutParams(-1, -2))
        col.addView(tv("🕰️ قضاء الفوائت", 28f, C_GOLD, true).apply { gravity = Gravity.CENTER })
        col.addView(tv("«من نسي صلاة أو نام عنها فكفارتها أن يصليها إذا ذكرها» (مسلم). سجّل عدد الفوائت وانقصها كل ما قضيت.", 13f, 0xFFA9BDB4.toInt()).apply {
            gravity = Gravity.CENTER; setLineSpacing(0f, 1.3f)
        })
        val totalTv = tv("", 18f, C_TEXT, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(12), 0, 0) }
        col.addView(totalTv)
        fun total() { val t = listOf("fajr", "dhuhr", "asr", "maghrib", "isha").sumOf { sp.getInt(it, 0) }
            totalTv.text = if (t == 0) "✅ ما عليك فوائت مسجّلة" else "باقي عليك ${Fmt.num(t)} صلاة" }
        for (p in listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(12), dp(16), dp(12))
                background = GradientDrawable().apply { cornerRadius = 20 * d; setColor(Look.cardColor(this@QadaActivity)); setStroke(dp(1), 0x33D9B44A) }
            }
            row.addView(tv(p.ar, 18f, C_GOLD, true), LinearLayout.LayoutParams(0, -2, 1f))
            val n = tv(Fmt.num(sp.getInt(p.key, 0)), 22f, C_TEXT, true).apply { gravity = Gravity.CENTER }
            fun btn(t: String, delta: Int) = tv(t, 15f, 0xFF0B231E.toInt(), true).apply {
                gravity = Gravity.CENTER; setPadding(dp(12), dp(8), dp(12), dp(8))
                background = GradientDrawable().apply { cornerRadius = 16 * d; setColor(if (delta < 0) C_GOLD else 0xFFA9BDB4.toInt()) }
                setOnClickListener {
                    val v = (sp.getInt(p.key, 0) + delta).coerceAtLeast(0)
                    sp.edit().putInt(p.key, v).apply(); n.text = Fmt.num(v); total()
                    if (delta < 0) Tasbih.vibrate(this@QadaActivity, v == 0)
                }
            }
            row.addView(btn("＋ فائتة", 1))
            row.addView(n, LinearLayout.LayoutParams(dp(64), -2))
            row.addView(btn("✔ قضيت", -1))
            col.addView(row, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(10) })
        }
        total()
        col.addView(tv("• تُقضى الفوائت مرتبة وعلى الفور قدر الاستطاعة.\n• من ترك الصلاة عمداً فعليه التوبة الصادقة والمحافظة عليها، وفي قضائها خلاف بين أهل العلم؛ فاسأل من تثق بعلمه.", 12.5f, 0xFFA9BDB4.toInt()).apply {
            setPadding(dp(4), dp(16), dp(4), 0); setLineSpacing(0f, 1.3f)
        })
        scroll.addView(col)
        frame.addView(scroll)
        setContentView(frame)
    }
}
