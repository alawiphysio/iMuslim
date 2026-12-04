package com.alawi.mawaqit

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object QiblaMath {
    const val KAABA_LAT = 21.422516
    const val KAABA_LNG = 39.826182
    const val AQSA_LAT = 31.776100
    const val AQSA_LNG = 35.235800

    /** اتجاه القبلة بالدرجات من الشمال الحقيقي (الدائرة العظمى) */
    fun bearing(lat: Double, lng: Double): Double = bearingTo(lat, lng, KAABA_LAT, KAABA_LNG)

    /** اتجاه المسجد الأقصى (أولى القبلتين) */
    fun aqsa(lat: Double, lng: Double): Double = bearingTo(lat, lng, AQSA_LAT, AQSA_LNG)

    fun bearingTo(lat: Double, lng: Double, tLat: Double, tLng: Double): Double {
        val p1 = Math.toRadians(lat)
        val p2 = Math.toRadians(tLat)
        val dl = Math.toRadians(tLng - lng)
        val y = sin(dl) * cos(p2)
        val x = cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dl)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    /** موقع الشمس (الاتجاه، الارتفاع) — للتأكد من صحة البوصلة بالعين */
    fun sun(lat: Double, lng: Double, t: Long = System.currentTimeMillis()): Pair<Double, Double> {
        val d = t / 86_400_000.0 + 2440587.5 - 2451545.0
        val g = Math.toRadians((357.529 + 0.98560028 * d) % 360)
        val q = (280.459 + 0.98564736 * d) % 360
        val L = Math.toRadians(q + 1.915 * sin(g) + 0.020 * sin(2 * g))
        val e = Math.toRadians(23.439 - 0.00000036 * d)
        val ra = Math.toDegrees(atan2(cos(e) * sin(L), cos(L)))
        val dec = Math.asin(sin(e) * sin(L))
        val gmst = (18.697374558 + 24.06570982441908 * d) % 24
        val h = Math.toRadians(((gmst * 15 + lng - ra) % 360 + 540) % 360 - 180)
        val la = Math.toRadians(lat)
        val alt = Math.toDegrees(Math.asin(sin(la) * sin(dec) + cos(la) * cos(dec) * cos(h)))
        val az = (Math.toDegrees(atan2(sin(h), cos(h) * sin(la) - Math.tan(dec) * cos(la))) + 180 + 360) % 360
        return az to alt
    }

    fun distanceKm(lat: Double, lng: Double): Int {
        val r = FloatArray(1)
        Location.distanceBetween(lat, lng, KAABA_LAT, KAABA_LNG, r)
        return (r[0] / 1000f).toInt()
    }
}

/** البوصلة: القرص يدور مع الجوال، والكعبة على اتجاه القبلة */
class CompassView(ctx: Context) : View(ctx) {
    var azimuth = 0f          // اتجاه الجوال من الشمال الحقيقي
        set(v) { field = v; invalidate() }
    var qibla = 0f
    var aqsa = Float.NaN
    var sunAz = Float.NaN
    var aligned = false
        set(v) { field = v; invalidate() }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(c: Canvas) {
        val cx = width / 2f; val cy = height / 2f
        val r = min(width, height) / 2f * 0.86f
        val d = resources.displayMetrics.density

        // هالة
        p.shader = RadialGradient(cx, cy, r * 1.15f,
            intArrayOf(if (aligned) 0x6634D399 else 0x40D9B44A, 0x00000000), null, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r * 1.15f, p)
        p.shader = null

        // القرص
        p.style = Paint.Style.FILL
        p.shader = RadialGradient(cx, cy - r * 0.3f, r * 1.3f, 0xFF16463A.toInt(), 0xFF071814.toInt(), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, p)
        p.shader = null
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.5f * d
        p.color = if (aligned) 0xFF34D399.toInt() else C_GOLD
        c.drawCircle(cx, cy, r, p)

        c.save()
        c.rotate(-azimuth, cx, cy)
        // علامات الدرجات
        for (i in 0 until 72) {
            val a = Math.toRadians(i * 5.0 - 90)
            val len = if (i % 6 == 0) 0.1f else 0.05f
            p.strokeWidth = (if (i % 6 == 0) 2f else 1f) * d
            p.color = if (i % 6 == 0) 0xCCF6DE8D.toInt() else 0x66F6DE8D
            c.drawLine((cx + r * 0.95f * cos(a)).toFloat(), (cy + r * 0.95f * sin(a)).toFloat(),
                (cx + r * (0.95f - len) * cos(a)).toFloat(), (cy + r * (0.95f - len) * sin(a)).toFloat(), p)
        }
        // الجهات
        p.style = Paint.Style.FILL
        p.textAlign = Paint.Align.CENTER
        p.textSize = 20f * d
        val dirs = arrayOf("ش" to 0f, "ق" to 90f, "ج" to 180f, "غ" to 270f)
        for ((t, deg) in dirs) {
            val a = Math.toRadians(deg - 90.0)
            p.color = if (deg == 0f) 0xFFFF6B6B.toInt() else C_TEXT
            c.drawText(t, (cx + r * 0.72f * cos(a)).toFloat(), (cy + r * 0.72f * sin(a)).toFloat() + 7 * d, p)
        }
        // ☀ الشمس (لو طالعة): تتأكد بعينك إن البوصلة صح
        if (!sunAz.isNaN()) {
            c.save(); c.rotate(sunAz, cx, cy)
            p.shader = RadialGradient(cx, cy - r * 0.86f, r * 0.11f, intArrayOf(0xFFFFE08A.toInt(), 0x00FFE08A), null, Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy - r * 0.86f, r * 0.11f, p); p.shader = null
            p.color = 0xFFFFD54F.toInt(); c.drawCircle(cx, cy - r * 0.86f, r * 0.045f, p)
            c.restore()
        }
        // سهم المسجد الأقصى (أولى القبلتين) — فضي ورفيع
        if (!aqsa.isNaN()) {
            c.save(); c.rotate(aqsa, cx, cy)
            val n2 = Path().apply {
                moveTo(cx, cy - r * 0.5f); lineTo(cx - r * 0.035f, cy); lineTo(cx + r * 0.035f, cy); close()
            }
            p.color = 0xCCB8C7D9.toInt(); c.drawPath(n2, p)
            // قبة صغيرة
            val qx = cx; val qy = cy - r * 0.6f; val qs = r * 0.07f
            p.color = 0xFFE6C15A.toInt()
            c.drawArc(RectF(qx - qs, qy - qs, qx + qs, qy + qs), 180f, 180f, true, p)
            p.color = 0xFF5B8FC9.toInt()
            c.drawRect(qx - qs, qy, qx + qs, qy + qs * 0.8f, p)
            c.restore()
        }
        // سهم القبلة
        c.save()
        c.rotate(qibla, cx, cy)
        val needle = Path().apply {
            moveTo(cx, cy - r * 0.62f)
            lineTo(cx - r * 0.06f, cy)
            lineTo(cx, cy + r * 0.12f)
            lineTo(cx + r * 0.06f, cy)
            close()
        }
        p.color = if (aligned) 0xFF34D399.toInt() else C_GOLD
        c.drawPath(needle, p)
        // الكعبة على طرف السهم
        val ks = r * 0.16f
        val kx = cx; val ky = cy - r * 0.78f
        p.color = 0xFF0C0C0C.toInt()
        c.drawRect(kx - ks / 2, ky - ks / 2, kx + ks / 2, ky + ks / 2, p)
        p.color = C_GOLD
        c.drawRect(kx - ks / 2, ky - ks * 0.22f, kx + ks / 2, ky - ks * 0.1f, p)
        c.drawRect(kx + ks * 0.1f, ky, kx + ks * 0.28f, ky + ks / 2, p)
        c.restore()
        c.restore()

        // المركز
        p.color = C_GOLD_LIGHT
        c.drawCircle(cx, cy, 7 * d, p)
        // مؤشر ثابت فوق (اتجاه الجوال)
        val tri = Path().apply {
            moveTo(cx, cy - r - 4 * d); lineTo(cx - 10 * d, cy - r - 22 * d); lineTo(cx + 10 * d, cy - r - 22 * d); close()
        }
        p.color = if (aligned) 0xFF34D399.toInt() else C_TEXT
        c.drawPath(tri, p)
    }
}

class QiblaActivity : Activity(), SensorEventListener {
    private lateinit var sm: SensorManager
    private lateinit var compass: CompassView
    private lateinit var info: TextView
    private lateinit var hint: TextView
    private var smooth = Float.NaN
    private var declination = 0f
    private var qibla = 0f
    private var wasAligned = false
    private lateinit var locTv: TextView
    private lateinit var degTv: TextView
    private val rotR = FloatArray(9)
    private val rot = FloatArray(9)
    private val orient = FloatArray(3)
    private val upright = FloatArray(9)
    private var aqsaDeg = 0f
    private lateinit var aqsaTv: TextView
    private lateinit var accTv: TextView
    private var lat = 0.0
    private var lng = 0.0
    private var magAcc = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
    private var magField = 50f
    private var headingErr = -1f
    private val accel = FloatArray(3)
    private val magn = FloatArray(3)
    private var haveAcc = false
    private var haveMag = false
    private var useFallback = false
    private var lastEvent = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = Prefs(this)
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()

        val frame = FrameLayout(this)
        frame.addView(SkyView(this), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(20), dp(36), dp(20), dp(24))
        }
        fun tv(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
            text = s; textSize = size; setTextColor(color); gravity = Gravity.CENTER
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        col.addView(Nav.back(this), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        col.addView(tv("🕋 اتجاه القبلة", 28f, C_GOLD, true))
        locTv = tv("📍 جاري تحديد موقعك بدقة…", 14f, C_TEXT)
        col.addView(locTv)
        compass = CompassView(this).apply { qibla = this@QiblaActivity.qibla }
        col.addView(compass, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(360)).also { it.topMargin = dp(20) })
        info = tv("", 22f, C_TEXT, true)
        col.addView(info)
        hint = tv("ضع الجوال مسطّح، ولفّ لين يصير السهم الذهبي فوق", 13f, 0xFFA9BDB4.toInt())
        col.addView(hint)
        degTv = tv("", 12f, 0xFFA9BDB4.toInt()).apply { setPadding(0, dp(10), 0, 0) }
        col.addView(degTv)
        aqsaTv = tv("", 12f, 0xFFB8C7D9.toInt())
        col.addView(aqsaTv)
        accTv = tv("", 12f, 0xFFA9BDB4.toInt()).apply { setPadding(0, dp(6), 0, 0) }
        col.addView(accTv)
        col.addView(tv("🕋 السهم الذهبي: الكعبة   •   🔷 الفضي: المسجد الأقصى   •   ☀ الشمس", 11f, 0xFFA9BDB4.toInt()).apply { setPadding(0, dp(8), 0, 0) })
        col.addView(TextView(this).apply {
            text = "🔄 إعادة معايرة البوصلة"; textSize = 14f; setTextColor(C_GOLD); gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(4))
            setOnClickListener { recalibrate() }
        })
        setLocation(prefs.lat, prefs.lng, false)
        frame.addView(col)
        setContentView(frame)

        sm = getSystemService(SensorManager::class.java)
        fetchPreciseLocation()
    }

    /** نحسب القبلة من موقعك الدقيق (مهم جداً داخل مكة: الفرق بين حيّ وحيّ يغيّر الاتجاه كلياً) */
    private fun setLocation(lat: Double, lng: Double, precise: Boolean) {
        this.lat = lat; this.lng = lng
        aqsaDeg = QiblaMath.aqsa(lat, lng).toFloat()
        compass.aqsa = aqsaDeg
        aqsaTv.text = "🔷 اتجاه المسجد الأقصى ${Fmt.num(aqsaDeg.toInt())}° • يبعد ${Fmt.num(run { val r = FloatArray(1); Location.distanceBetween(lat, lng, QiblaMath.AQSA_LAT, QiblaMath.AQSA_LNG, r); (r[0] / 1000).toInt() })} كم"
        updateSun()
        val km = QiblaMath.distanceKm(lat, lng)
        qibla = QiblaMath.bearing(lat, lng).toFloat()
        declination = GeomagneticField(lat.toFloat(), lng.toFloat(), 0f, System.currentTimeMillis()).declination
        compass.qibla = qibla
        compass.invalidate()
        val m = FloatArray(1)
        Location.distanceBetween(lat, lng, QiblaMath.KAABA_LAT, QiblaMath.KAABA_LNG, m)
        locTv.text = when {
            !precise -> "📍 جاري تحديد موقعك بدقة… (شغّل الموقع GPS)"
            m[0] < 150 -> "🕋 أنت في المسجد الحرام، الكعبة قريبة منك جداً"
            km < 1 -> "📍 تبعد عن الكعبة ${Fmt.num(m[0].toInt())} متر"
            else -> "📍 تبعد عن الكعبة ${Fmt.num(km)} كم"
        }
        degTv.text = "اتجاه القبلة ${Fmt.num(qibla.toInt())}° من الشمال الحقيقي"
    }

    @android.annotation.SuppressLint("MissingPermission")
    private fun fetchPreciseLocation() {
        val ok = checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!ok) {
            requestPermissions(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION), 31)
            return
        }
        val lm = getSystemService(android.location.LocationManager::class.java) ?: return
        // آخر موقع معروف (سريع) ثم موقع GPS جديد (دقيق)
        listOf(android.location.LocationManager.GPS_PROVIDER, android.location.LocationManager.NETWORK_PROVIDER, android.location.LocationManager.FUSED_PROVIDER)
            .mapNotNull { try { lm.getLastKnownLocation(it) } catch (e: Exception) { null } }
            .maxByOrNull { it.time }
            ?.let { if (System.currentTimeMillis() - it.time < 10 * 60_000L) setLocation(it.latitude, it.longitude, true) }
        val provider = when {
            lm.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER) -> android.location.LocationManager.GPS_PROVIDER
            lm.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER) -> android.location.LocationManager.NETWORK_PROVIDER
            else -> { locTv.text = "⚠️ شغّل الموقع (GPS) عشان اتجاه القبلة يكون دقيق"; return }
        }
        try {
            lm.getCurrentLocation(provider, null, mainExecutor) { loc ->
                if (loc != null) {
                    setLocation(loc.latitude, loc.longitude, true)
                    // نحدّث موقع التطبيق كمان
                    Prefs(this).lat = loc.latitude; Prefs(this).lng = loc.longitude
                }
            }
        } catch (e: Exception) { }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.any { it == android.content.pm.PackageManager.PERMISSION_GRANTED }) fetchPreciseLocation()
    }

    private fun updateSun() {
        val (az, alt) = QiblaMath.sun(lat, lng)
        compass.sunAz = if (alt > 2) az.toFloat() else Float.NaN
    }

    private val watchdog = object : Runnable {
        override fun run() {
            // لو الحساس وقف (يصير في بعض الجوالات): نعيد تشغيله لحاله
            if (System.currentTimeMillis() - lastEvent > 2500) { registerSensors() }
            updateSun()
            compass.postDelayed(this, 3000)
        }
    }

    private fun registerSensors() {
        sm.unregisterListener(this)
        val rv = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sm.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        useFallback = rv == null
        if (rv != null) sm.registerListener(this, rv, SensorManager.SENSOR_DELAY_GAME)
        else sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        // المغناطيسي دايماً: نعرف منه هل البوصلة تحتاج معايرة أو فيه حديد قريب
        val mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        if (mag != null) sm.registerListener(this, mag, SensorManager.SENSOR_DELAY_GAME)
        else if (rv == null) info.text = "جوالك ما فيه حساس بوصلة"
        lastEvent = System.currentTimeMillis()
    }

    private fun recalibrate() {
        smooth = Float.NaN
        registerSensors()
        android.app.AlertDialog.Builder(this)
            .setTitle("معايرة البوصلة")
            .setMessage("1) ابعد عن الحديد والمغناطيس (كفر مغناطيسي، سيارة، لابتوب، سماعات).\n2) حرّك الجوال في الهواء على شكل رقم 8 ببطء، 3 مرات، وأنت تقلبه.\n3) حطه مسطّح ولفّ ببطء.\n\n✅ تأكد بنفسك: لو الشمس طالعة، علامة ☀ لازم تكون على الشمس الحقيقية.")
            .setPositiveButton("تمام", null).show()
    }

    override fun onResume() {
        super.onResume()
        registerSensors()
        compass.postDelayed(watchdog, 3000)
    }

    override fun onPause() {
        super.onPause()
        compass.removeCallbacks(watchdog)
        sm.unregisterListener(this)
    }

    override fun onSensorChanged(e: SensorEvent) {
        lastEvent = System.currentTimeMillis()
        when (e.sensor.type) {
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(e.values, 0, magn, 0, 3); haveMag = true
                magField = kotlin.math.sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2])
                updateAccuracy()
                if (!useFallback) return
            }
            Sensor.TYPE_ACCELEROMETER -> { System.arraycopy(e.values, 0, accel, 0, 3); haveAcc = true }
        }
        if (useFallback) {
            if (!haveAcc || !haveMag) return
            if (!SensorManager.getRotationMatrix(rotR, null, accel, magn)) return
        } else {
            if (e.sensor.type != Sensor.TYPE_ROTATION_VECTOR && e.sensor.type != Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR) return
            SensorManager.getRotationMatrixFromVector(rotR, e.values)
            if (e.values.size > 4 && e.values[4] > 0) headingErr = Math.toDegrees(e.values[4].toDouble()).toFloat()
        }
        // نراعي اتجاه الشاشة (مهم في الـ Fold: الشاشة الداخلية والخارجية مختلفة)
        val r = if (android.os.Build.VERSION.SDK_INT >= 30) display?.rotation ?: 0 else @Suppress("DEPRECATION") windowManager.defaultDisplay.rotation
        when (r) {
            android.view.Surface.ROTATION_90 -> SensorManager.remapCoordinateSystem(rotR, SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X, rot)
            android.view.Surface.ROTATION_180 -> SensorManager.remapCoordinateSystem(rotR, SensorManager.AXIS_MINUS_X, SensorManager.AXIS_MINUS_Y, rot)
            android.view.Surface.ROTATION_270 -> SensorManager.remapCoordinateSystem(rotR, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, rot)
            else -> System.arraycopy(rotR, 0, rot, 0, 9)
        }
        // الجوال واقف (مو مسطّح)؟ نحسب الاتجاه من ظهر الجوال (الكاميرا) بدل ما يخرب
        if (abs(rot[8]) < 0.55f) {
            SensorManager.remapCoordinateSystem(rot, SensorManager.AXIS_X, SensorManager.AXIS_Z, upright)
            System.arraycopy(upright, 0, rot, 0, 9)
        }
        SensorManager.getOrientation(rot, orient)
        val az = ((Math.toDegrees(orient[0].toDouble()).toFloat() + declination) + 360f) % 360f
        // تنعيم الحركة
        smooth = if (smooth.isNaN()) az else {
            var diff = az - smooth
            if (diff > 180) diff -= 360
            if (diff < -180) diff += 360
            (smooth + diff * 0.15f + 360f) % 360f
        }
        compass.azimuth = smooth
        var off = qibla - smooth
        if (off > 180) off -= 360
        if (off < -180) off += 360
        val aligned = abs(off) < 3f
        compass.aligned = aligned
        info.text = when {
            aligned -> "✅ أنت على اتجاه القبلة"
            off > 0 -> "لف يمين ${Fmt.num(abs(off).toInt())}°"
            else -> "لف يسار ${Fmt.num(abs(off).toInt())}°"
        }
        info.setTextColor(if (aligned) 0xFF34D399.toInt() else C_TEXT)
        if (aligned && !wasAligned) vibrate()
        wasAligned = aligned
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD) { magAcc = accuracy; updateAccuracy() }
    }

    private var lastAccText = ""
    private fun updateAccuracy() {
        val interference = magField < 22f || magField > 70f
        val t = when {
            interference -> "⚠️ فيه حديد أو مغناطيس قريب (${magField.toInt()} µT) — ابعد عنه أو شيل الكفر المغناطيسي"
            magAcc <= SensorManager.SENSOR_STATUS_ACCURACY_LOW -> "⚠️ البوصلة تحتاج معايرة: حرّك الجوال على شكل رقم 8"
            headingErr > 15 -> "دقة البوصلة ±${headingErr.toInt()}° — حرّك الجوال على شكل 8 لتحسينها"
            headingErr > 0 -> "✅ البوصلة دقيقة (±${headingErr.toInt()}°)"
            magAcc == SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "دقة البوصلة متوسطة — حرّك الجوال على شكل 8"
            else -> "✅ البوصلة دقيقة"
        }
        if (t != lastAccText) {
            lastAccText = t
            accTv.text = t
            accTv.setTextColor(if (t.startsWith("✅")) 0xFF7FE0A9.toInt() else 0xFFFFB27A.toInt())
        }
    }

    private fun vibrate() {
        try {
            val v = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                getSystemService(android.os.VibratorManager::class.java)?.defaultVibrator
            else @Suppress("DEPRECATION") getSystemService(VIBRATOR_SERVICE) as? android.os.Vibrator
            v?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 60, 80, 60), -1))
        } catch (e: Exception) { }
    }
}
