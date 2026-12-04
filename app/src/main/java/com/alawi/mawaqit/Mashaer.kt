package com.alawi.mawaqit

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * مواقع المشاعر والحرم بدقة (من OpenStreetMap):
 * الكعبة، الصفا، المروة، الجمرات، وحدود عرفة ومنى (تقريبية — تأكد دائماً من اللوحات الرسمية).
 */
object Mashaer {
    const val KAABA_LAT = 21.422516
    const val KAABA_LNG = 39.826182
    const val SAFA_LAT = 21.4217996
    const val SAFA_LNG = 39.8274307
    const val MARWA_LAT = 21.4251754
    const val MARWA_LNG = 39.8271276
    val JAMARAT = listOf(
        Triple("الجمرة الصغرى", 21.4199079, 39.8741791),
        Triple("الجمرة الوسطى", 21.4207404, 39.8729996),
        Triple("جمرة العقبة (الكبرى)", 21.4216493, 39.8709424)
    )
    const val MASHAR_LAT = 21.38621
    const val MASHAR_LNG = 39.91249
    const val MUZDALIFAH_LAT = 21.3863464
    const val MUZDALIFAH_LNG = 39.9151466

    private val ARAFAT = doubleArrayOf(21.369598, 39.977380, 21.376150, 39.982689, 21.378204, 39.985264, 21.379323, 39.986666, 21.377153, 39.989969, 21.376305, 39.991291, 21.367458, 39.990598, 21.364975, 39.989863, 21.365307, 39.988148, 21.364578, 39.987285, 21.362382, 39.987124, 21.361012, 39.988206, 21.357948, 39.992883, 21.356364, 39.994232, 21.354685, 39.995172, 21.349534, 39.996504, 21.347274, 39.996932, 21.345937, 39.997090, 21.344405, 39.997086, 21.341888, 39.996322, 21.340403, 39.995588, 21.339246, 39.994703, 21.338242, 39.993612, 21.336718, 39.991142, 21.336358, 39.990130, 21.335373, 39.983598, 21.335717, 39.981130, 21.334363, 39.976242, 21.334349, 39.973583, 21.333189, 39.970300, 21.335144, 39.966615, 21.345661, 39.956170, 21.350100, 39.960942, 21.352334, 39.964262, 21.354098, 39.968028, 21.359149, 39.973501)
    private val MINA = doubleArrayOf(21.399410, 39.898452, 21.401071, 39.900605, 21.403054, 39.902068, 21.404181, 39.902610, 21.405937, 39.902697, 21.406983, 39.906889, 21.413740, 39.905151, 21.419031, 39.904124, 21.423293, 39.904435, 21.427159, 39.904595, 21.429728, 39.901071, 21.431208, 39.897998, 21.427450, 39.891090, 21.426938, 39.889496, 21.419455, 39.891791, 21.418624, 39.889854, 21.417099, 39.890632, 21.416698, 39.890054, 21.418332, 39.887579, 21.421142, 39.886342, 21.422375, 39.881594, 21.421122, 39.880992, 21.422299, 39.877457, 21.425068, 39.876374, 21.427543, 39.872779, 21.426264, 39.871693, 21.427465, 39.869540, 21.422479, 39.866095, 21.419326, 39.870883, 21.417198, 39.874136, 21.415695, 39.875357, 21.414622, 39.876388, 21.413541, 39.877877, 21.412568, 39.879345, 21.412263, 39.880128, 21.412369, 39.881037, 21.412784, 39.882458, 21.412233, 39.883676, 21.411484, 39.884443, 21.410566, 39.884876, 21.409652, 39.885397, 21.409191, 39.885760, 21.408596, 39.886395, 21.408052, 39.886954, 21.407217, 39.887805, 21.406391, 39.888781, 21.405844, 39.889635, 21.405305, 39.890474, 21.404608, 39.891621, 21.404093, 39.892578, 21.403634, 39.893585, 21.403290, 39.894268, 21.402911, 39.894951, 21.402657, 39.895268, 21.402082, 39.895936, 21.401304, 39.896701, 21.400794, 39.897116, 21.400176, 39.897585, 21.399305, 39.898250)

    private fun inside(poly: DoubleArray, lat: Double, lng: Double): Boolean {
        var c = false
        val n = poly.size / 2
        var j = n - 1
        for (i in 0 until n) {
            val yi = poly[i * 2]; val xi = poly[i * 2 + 1]
            val yj = poly[j * 2]; val xj = poly[j * 2 + 1]
            if ((yi > lat) != (yj > lat) && lng < (xj - xi) * (lat - yi) / (yj - yi) + xi) c = !c
            j = i
        }
        return c
    }

    fun inArafat(lat: Double, lng: Double) = inside(ARAFAT, lat, lng)
    fun inMina(lat: Double, lng: Double) = inside(MINA, lat, lng)

    fun dist(a: Double, b: Double, c: Double, d: Double): Float {
        val r = FloatArray(1); Location.distanceBetween(a, b, c, d, r); return r[0]
    }

    /** موقعك على المسعى: 0 = الصفا، 1 = المروة، والمسافة الجانبية عن خط المسعى بالمتر */
    fun saiProgress(lat: Double, lng: Double): Pair<Float, Float> {
        val k = cos(Math.toRadians(SAFA_LAT))
        val ax = 0.0; val ay = 0.0
        val bx = (MARWA_LNG - SAFA_LNG) * k; val by = MARWA_LAT - SAFA_LAT
        val px = (lng - SAFA_LNG) * k; val py = lat - SAFA_LAT
        val len2 = bx * bx + by * by
        val t = ((px - ax) * bx + (py - ay) * by) / len2
        val cx = bx * t; val cy = by * t
        val side = sqrt((px - cx) * (px - cx) + (py - cy) * (py - cy)) * 111_320.0
        return t.toFloat() to side.toFloat()
    }

    enum class Zone { MATAF, HARAM, MASAA, MINA, MUZDALIFAH, ARAFAT, MAKKAH, OTHER }

    class Where(val zone: Zone, val text: String)

    fun where(lat: Double, lng: Double): Where {
        val dk = dist(lat, lng, KAABA_LAT, KAABA_LNG)
        val (t, side) = saiProgress(lat, lng)
        return when {
            t in -0.05f..1.05f && side < 35f ->
                Where(Zone.MASAA, "🚶 أنت في المسعى • ${(t.coerceIn(0f, 1f) * 100).toInt()}% من الصفا إلى المروة")
            dk < 75f -> Where(Zone.MATAF, "🕋 أنت في المطاف • تبعد عن الكعبة ${dk.toInt()} م")
            lat in 21.42075..21.42868 && lng in 39.82022..39.82779 -> Where(Zone.HARAM, "🕌 أنت داخل المسجد الحرام • الكعبة على بُعد ${dk.toInt()} م")
            inArafat(lat, lng) -> Where(Zone.ARAFAT, "✅ أنت داخل حدود عرفة")
            inMina(lat, lng) -> {
                val (jn, jd) = JAMARAT.map { it.first to dist(lat, lng, it.second, it.third) }.minByOrNull { it.second }!!
                Where(Zone.MINA, "⛺ أنت داخل منى • أقرب جمرة: $jn (${(jd / 1000f).let { if (it < 1) "${jd.toInt()} م" else "%.1f كم".format(it) }})")
            }
            dist(lat, lng, MUZDALIFAH_LAT, MUZDALIFAH_LNG) < 3200f ->
                Where(Zone.MUZDALIFAH, "🌙 غالباً أنت في مزدلفة (تقريبي) • المشعر الحرام على بُعد ${(dist(lat, lng, MASHAR_LAT, MASHAR_LNG) / 1000f).let { "%.1f".format(it) }} كم")
            dk < 25_000f -> Where(Zone.MAKKAH, "📍 تبعد عن الكعبة ${"%.1f".format(dk / 1000f)} كم")
            else -> Where(Zone.OTHER, "📍 خارج مكة")
        }
    }
}

/**
 * موقع دقيق: نجمع الـ GPS + الموقع المدمج (واي فاي وأبراج) ونصفّي القفزات بمتوسط موزون بالدقة.
 * داخل الحرم الـ GPS لحاله يضعف، والمدمج يساعد كثير.
 */
class PreciseLocation(private val ctx: Context, private val onFix: (lat: Double, lng: Double, acc: Float) -> Unit) : LocationListener {
    private val lm = ctx.getSystemService(LocationManager::class.java)
    private val recent = ArrayList<Location>()
    var running = false
        private set

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        val m = lm ?: return false
        var any = false
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.GPS_PROVIDER); add(LocationManager.NETWORK_PROVIDER)
        }
        for (p in providers) try {
            if (m.isProviderEnabled(p)) { m.requestLocationUpdates(p, 1000L, 0f, this); any = true }
        } catch (e: Exception) { }
        running = any
        return any
    }

    fun stop() { try { lm?.removeUpdates(this) } catch (e: Exception) { }; running = false; recent.clear() }

    override fun onLocationChanged(l: Location) {
        val now = System.currentTimeMillis()
        if (!l.hasAccuracy() || l.accuracy > 60f) return
        recent.add(l)
        recent.removeAll { now - it.time > 4000 || it.time > now + 5000 }
        // متوسط موزون: الأدق له وزن أكبر (1/دقة²)
        var w = 0.0; var la = 0.0; var ln = 0.0; var best = 999f
        for (r in recent) {
            val ww = 1.0 / (r.accuracy * r.accuracy).coerceAtLeast(1f)
            w += ww; la += r.latitude * ww; ln += r.longitude * ww
            if (r.accuracy < best) best = r.accuracy
        }
        if (w > 0) onFix(la / w, ln / w, best)
    }

    @Deprecated("") override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
    override fun onProviderEnabled(p: String) {}
    override fun onProviderDisabled(p: String) {}
}

/** بطاقة «📍 أين أنا الآن؟» حيّة — تُستخدم في صفحات العمرة والحج */
class WhereNow(private val a: android.app.Activity) {
    val view = android.widget.TextView(a).apply {
        textSize = 14.5f; setTextColor(C_TEXT); gravity = android.view.Gravity.CENTER
        val d = a.resources.displayMetrics.density
        setPadding((14 * d).toInt(), (12 * d).toInt(), (14 * d).toInt(), (12 * d).toInt())
        background = android.graphics.drawable.GradientDrawable().apply { cornerRadius = 20 * d; setColor(0x2626A65B); setStroke((1 * d).toInt(), 0x667FE0A9) }
        text = "📍 اضغط هنا لمعرفة مكانك بدقة (الحرم، المسعى، منى، مزدلفة، عرفة)"
        setOnClickListener { start() }
    }
    private var pl: PreciseLocation? = null

    fun start() {
        if (a.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            a.requestPermissions(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION), 61); return
        }
        if (pl != null) return
        view.text = "📡 جاري تحديد مكانك بدقة…"
        pl = PreciseLocation(a) { la, ln, acc ->
            val w = Mashaer.where(la, ln)
            val hd = Hijri.date(System.currentTimeMillis())
            val arafahDay = hd.month == android.icu.util.IslamicCalendar.DHU_AL_HIJJAH && hd.day == 9
            val warn = if (arafahDay && w.zone != Mashaer.Zone.ARAFAT && w.zone != Mashaer.Zone.OTHER)
                "\n⚠️ اليوم يوم عرفة وأنت خارج حدودها حسب الخريطة — تأكد من اللوحات" else ""
            view.text = "${w.text}$warn\nالدقة ±${acc.toInt()}م • الحدود تقريبية، والمعتمد اللوحات الرسمية"
        }.also { if (!it.start()) view.text = "⚠️ شغّل الموقع (GPS)" }
    }

    fun stop() { pl?.stop(); pl = null }
}
