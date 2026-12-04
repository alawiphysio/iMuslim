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

    const val NOTE = "تنبيه: لم يثبت عن النبي ﷺ دعاء مخصوص بشوط بعينه؛ فالأدعية هنا مختارة من القرآن والسنة الصحيحة ومرتبة على الأشواط للتيسير، وادعُ بما شئت."

    val TALBIYA = Dua("لَبَّيْكَ اللَّهُمَّ لَبَّيْكَ، لَبَّيْكَ لَا شَرِيكَ لَكَ لَبَّيْكَ، إِنَّ الْحَمْدَ وَالنِّعْمَةَ لَكَ وَالْمُلْكَ، لَا شَرِيكَ لَكَ", "متفق عليه")
    val BETWEEN_CORNERS = Dua("رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ", "أبو داود، وحسّنه الألباني")
    val SAFA_DHIKR = Dua("اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ، أَنْجَزَ وَعْدَهُ، وَنَصَرَ عَبْدَهُ، وَهَزَمَ الْأَحْزَابَ وَحْدَهُ", "مسلم (حديث جابر) — تقوله 3 مرات وتدعو بين كل مرة رافعاً يديك")
    val SAI_RUN = Dua("رَبِّ اغْفِرْ وَارْحَمْ، إِنَّكَ أَنْتَ الْأَعَزُّ الْأَكْرَمُ", "ثابت موقوفاً عن ابن مسعود وابن عمر رضي الله عنهم (ابن أبي شيبة)")

    class Round(val theme: String, val duas: List<Dua>)

    /** أدعية الطواف: لكل شوط باقة من الأدعية الصحيحة (قرآن وسنة) بموضوع مختلف */
    val TAWAF_ROUNDS = listOf(
        Round("الهداية والثبات", listOf(
            Dua("اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى وَالتُّقَى وَالْعَفَافَ وَالْغِنَى", "مسلم"),
            Dua("يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ", "الترمذي، صحيح"),
            Dua("اللَّهُمَّ مُصَرِّفَ الْقُلُوبِ صَرِّفْ قُلُوبَنَا عَلَى طَاعَتِكَ", "مسلم"),
            Dua("اللَّهُمَّ اهْدِنِي وَسَدِّدْنِي", "مسلم"),
            Dua("رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِنْ لَدُنْكَ رَحْمَةً إِنَّكَ أَنْتَ الْوَهَّابُ", "آل عمران: 8")
        )),
        Round("المغفرة والتوبة", listOf(
            Dua("اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي، فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ", "البخاري — سيد الاستغفار"),
            Dua("اللَّهُمَّ إِنِّي ظَلَمْتُ نَفْسِي ظُلْمًا كَثِيرًا، وَلَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ، فَاغْفِرْ لِي مَغْفِرَةً مِنْ عِنْدِكَ، وَارْحَمْنِي، إِنَّكَ أَنْتَ الْغَفُورُ الرَّحِيمُ", "متفق عليه"),
            Dua("رَبِّ اغْفِرْ لِي وَتُبْ عَلَيَّ إِنَّكَ أَنْتَ التَّوَّابُ الرَّحِيمُ", "أبو داود والترمذي، صحيح"),
            Dua("رَبَّنَا اغْفِرْ لَنَا ذُنُوبَنَا وَإِسْرَافَنَا فِي أَمْرِنَا وَثَبِّتْ أَقْدَامَنَا وَانْصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ", "آل عمران: 147")
        )),
        Round("العافية والحفظ", listOf(
            Dua("اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ", "ابن ماجه وأبو داود، صحيح"),
            Dua("اللَّهُمَّ عَافِنِي فِي بَدَنِي، اللَّهُمَّ عَافِنِي فِي سَمْعِي، اللَّهُمَّ عَافِنِي فِي بَصَرِي، لَا إِلَهَ إِلَّا أَنْتَ", "أبو داود، حسن"),
            Dua("اللَّهُمَّ احْفَظْنِي مِنْ بَيْنِ يَدَيَّ، وَمِنْ خَلْفِي، وَعَنْ يَمِينِي، وَعَنْ شِمَالِي، وَمِنْ فَوْقِي، وَأَعُوذُ بِعَظَمَتِكَ أَنْ أُغْتَالَ مِنْ تَحْتِي", "أبو داود وابن ماجه، صحيح"),
            Dua("اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْبَرَصِ، وَالْجُنُونِ، وَالْجُذَامِ، وَمِنْ سَيِّئِ الْأَسْقَامِ", "أبو داود، صحيح")
        )),
        Round("العلم والرزق وتفريج الهم", listOf(
            Dua("اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا، وَرِزْقًا طَيِّبًا، وَعَمَلًا مُتَقَبَّلًا", "ابن ماجه، صحيح"),
            Dua("اللَّهُمَّ اكْفِنِي بِحَلَالِكَ عَنْ حَرَامِكَ، وَأَغْنِنِي بِفَضْلِكَ عَمَّنْ سِوَاكَ", "الترمذي، حسن"),
            Dua("اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَالْعَجْزِ وَالْكَسَلِ، وَالْبُخْلِ وَالْجُبْنِ، وَضَلَعِ الدَّيْنِ وَغَلَبَةِ الرِّجَالِ", "البخاري"),
            Dua("رَبِّ زِدْنِي عِلْمًا", "طه: 114")
        )),
        Round("حسن العبادة والذرية الصالحة", listOf(
            Dua("اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ", "أبو داود والنسائي، صحيح"),
            Dua("اللَّهُمَّ آتِ نَفْسِي تَقْوَاهَا، وَزَكِّهَا أَنْتَ خَيْرُ مَنْ زَكَّاهَا، أَنْتَ وَلِيُّهَا وَمَوْلَاهَا", "مسلم"),
            Dua("رَبِّ اجْعَلْنِي مُقِيمَ الصَّلَاةِ وَمِنْ ذُرِّيَّتِي رَبَّنَا وَتَقَبَّلْ دُعَاءِ", "إبراهيم: 40"),
            Dua("رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ وَاجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا", "الفرقان: 74"),
            Dua("تَوَفَّنِي مُسْلِمًا وَأَلْحِقْنِي بِالصَّالِحِينَ", "يوسف: 101")
        )),
        Round("الاستعاذة من الشرور", listOf(
            Dua("اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ عَذَابِ جَهَنَّمَ، وَمِنْ عَذَابِ الْقَبْرِ، وَمِنْ فِتْنَةِ الْمَحْيَا وَالْمَمَاتِ، وَمِنْ شَرِّ فِتْنَةِ الْمَسِيحِ الدَّجَّالِ", "مسلم"),
            Dua("اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ عِلْمٍ لَا يَنْفَعُ، وَمِنْ قَلْبٍ لَا يَخْشَعُ، وَمِنْ نَفْسٍ لَا تَشْبَعُ، وَمِنْ دَعْوَةٍ لَا يُسْتَجَابُ لَهَا", "مسلم"),
            Dua("اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ شَرِّ مَا عَمِلْتُ، وَمِنْ شَرِّ مَا لَمْ أَعْمَلْ", "مسلم"),
            Dua("رَبَّنَا اصْرِفْ عَنَّا عَذَابَ جَهَنَّمَ إِنَّ عَذَابَهَا كَانَ غَرَامًا", "الفرقان: 65")
        )),
        Round("سؤال الجنة والقبول", listOf(
            Dua("اللَّهُمَّ إِنِّي أَسْأَلُكَ الْجَنَّةَ، وَأَعُوذُ بِكَ مِنَ النَّارِ", "أبو داود، صحيح"),
            Dua("اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنَ الْخَيْرِ كُلِّهِ، عَاجِلِهِ وَآجِلِهِ، مَا عَلِمْتُ مِنْهُ وَمَا لَمْ أَعْلَمْ، وَأَعُوذُ بِكَ مِنَ الشَّرِّ كُلِّهِ، عَاجِلِهِ وَآجِلِهِ، مَا عَلِمْتُ مِنْهُ وَمَا لَمْ أَعْلَمْ", "ابن ماجه، صحيح"),
            Dua("رَبَّنَا وَآتِنَا مَا وَعَدْتَنَا عَلَى رُسُلِكَ وَلَا تُخْزِنَا يَوْمَ الْقِيَامَةِ إِنَّكَ لَا تُخْلِفُ الْمِيعَادَ", "آل عمران: 194"),
            Dua("رَبَّنَا تَقَبَّلْ مِنَّا إِنَّكَ أَنْتَ السَّمِيعُ الْعَلِيمُ، وَتُبْ عَلَيْنَا إِنَّكَ أَنْتَ التَّوَّابُ الرَّحِيمُ", "البقرة: 127–128")
        ))
    )

    /** أدعية السعي: لكل شوط باقة */
    val SAI_ROUNDS = listOf(
        Round("الوالدان والأهل", listOf(
            Dua("رَبِّ اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ", "إبراهيم: 41"),
            Dua("رَبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا", "الإسراء: 24"),
            Dua("رَبِّ أَوْزِعْنِي أَنْ أَشْكُرَ نِعْمَتَكَ الَّتِي أَنْعَمْتَ عَلَيَّ وَعَلَى وَالِدَيَّ وَأَنْ أَعْمَلَ صَالِحًا تَرْضَاهُ وَأَصْلِحْ لِي فِي ذُرِّيَّتِي إِنِّي تُبْتُ إِلَيْكَ وَإِنِّي مِنَ الْمُسْلِمِينَ", "الأحقاف: 15")
        )),
        Round("المغفرة", listOf(
            Dua("اللَّهُمَّ اغْفِرْ لِي ذَنْبِي كُلَّهُ، دِقَّهُ وَجِلَّهُ، وَأَوَّلَهُ وَآخِرَهُ، وَعَلَانِيَتَهُ وَسِرَّهُ", "مسلم"),
            Dua("اللَّهُمَّ اغْفِرْ لِي خَطِيئَتِي وَجَهْلِي، وَإِسْرَافِي فِي أَمْرِي، وَمَا أَنْتَ أَعْلَمُ بِهِ مِنِّي", "متفق عليه"),
            Dua("رَبَّنَا ظَلَمْنَا أَنْفُسَنَا وَإِنْ لَمْ تَغْفِرْ لَنَا وَتَرْحَمْنَا لَنَكُونَنَّ مِنَ الْخَاسِرِينَ", "الأعراف: 23"),
            Dua("لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ", "الأنبياء: 87")
        )),
        Round("الذكر والثناء", listOf(
            Dua("سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ", "مسلم — أحب الكلام إلى الله"),
            Dua("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ", "متفق عليه"),
            Dua("لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", "متفق عليه — كنز من كنوز الجنة"),
            Dua("حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ", "التوبة: 129")
        )),
        Round("التيسير والرزق", listOf(
            Dua("رَبِّ اشْرَحْ لِي صَدْرِي وَيَسِّرْ لِي أَمْرِي", "طه: 25–26"),
            Dua("اللَّهُمَّ لَا سَهْلَ إِلَّا مَا جَعَلْتَهُ سَهْلًا، وَأَنْتَ تَجْعَلُ الْحَزْنَ إِذَا شِئْتَ سَهْلًا", "ابن حبان، صحيح"),
            Dua("رَبِّ إِنِّي لِمَا أَنْزَلْتَ إِلَيَّ مِنْ خَيْرٍ فَقِيرٌ", "القصص: 24"),
            Dua("رَبَّنَا آتِنَا مِنْ لَدُنْكَ رَحْمَةً وَهَيِّئْ لَنَا مِنْ أَمْرِنَا رَشَدًا", "الكهف: 10")
        )),
        Round("دوام النعمة والحفظ", listOf(
            Dua("اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ زَوَالِ نِعْمَتِكَ، وَتَحَوُّلِ عَافِيَتِكَ، وَفُجَاءَةِ نِقْمَتِكَ، وَجَمِيعِ سَخَطِكَ", "مسلم"),
            Dua("اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ جَهْدِ الْبَلَاءِ، وَدَرَكِ الشَّقَاءِ، وَسُوءِ الْقَضَاءِ، وَشَمَاتَةِ الْأَعْدَاءِ", "متفق عليه"),
            Dua("اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ مُنْكَرَاتِ الْأَخْلَاقِ، وَالْأَعْمَالِ، وَالْأَهْوَاءِ", "الترمذي، صحيح"),
            Dua("رَبِّ أَعُوذُ بِكَ مِنْ هَمَزَاتِ الشَّيَاطِينِ، وَأَعُوذُ بِكَ رَبِّ أَنْ يَحْضُرُونِ", "المؤمنون: 97–98")
        )),
        Round("صلاح الدين والدنيا والآخرة", listOf(
            Dua("اللَّهُمَّ أَصْلِحْ لِي دِينِي الَّذِي هُوَ عِصْمَةُ أَمْرِي، وَأَصْلِحْ لِي دُنْيَايَ الَّتِي فِيهَا مَعَاشِي، وَأَصْلِحْ لِي آخِرَتِي الَّتِي فِيهَا مَعَادِي، وَاجْعَلِ الْحَيَاةَ زِيَادَةً لِي فِي كُلِّ خَيْرٍ، وَاجْعَلِ الْمَوْتَ رَاحَةً لِي مِنْ كُلِّ شَرٍّ", "مسلم"),
            Dua("رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ", "البقرة: 201"),
            Dua("اللَّهُمَّ إِنِّي أَسْأَلُكَ حُبَّكَ، وَحُبَّ مَنْ يُحِبُّكَ، وَالْعَمَلَ الَّذِي يُبَلِّغُنِي حُبَّكَ", "الترمذي، حسن"),
            Dua("اللَّهُمَّ إِنِّي أَسْأَلُكَ فِعْلَ الْخَيْرَاتِ، وَتَرْكَ الْمُنْكَرَاتِ، وَحُبَّ الْمَسَاكِينِ، وَأَنْ تَغْفِرَ لِي وَتَرْحَمَنِي", "الترمذي، صحيح")
        )),
        Round("الختام والقبول", listOf(
            Dua("رَبَّنَا تَقَبَّلْ مِنَّا إِنَّكَ أَنْتَ السَّمِيعُ الْعَلِيمُ", "البقرة: 127"),
            Dua("رَبَّنَا لَا تُؤَاخِذْنَا إِنْ نَسِينَا أَوْ أَخْطَأْنَا، رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَا إِصْرًا كَمَا حَمَلْتَهُ عَلَى الَّذِينَ مِنْ قَبْلِنَا، رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِ، وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا، أَنْتَ مَوْلَانَا فَانْصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ", "البقرة: 286"),
            Dua("اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ، كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ، اللَّهُمَّ بَارِكْ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ، كَمَا بَارَكْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ", "البخاري"),
            Dua("سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا أَنْتَ، أَسْتَغْفِرُكَ وَأَتُوبُ إِلَيْكَ", "أبو داود والترمذي، صحيح")
        ))
    )

    /** أدعيتك الخاصة (مثلاً لوالديك) — تظهر في كل شوط */
    fun myDuas(ctx: Context): List<String> =
        ctx.getSharedPreferences("umrah", Context.MODE_PRIVATE).getString("my_duas", "")!!.split("\n").filter { it.isNotBlank() }

    fun setMyDuas(ctx: Context, l: List<String>) =
        ctx.getSharedPreferences("umrah", Context.MODE_PRIVATE).edit().putString("my_duas", l.joinToString("\n")).apply()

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

/** بطاقة دعاء: النص بخط المصحف + المصدر */
fun duaView(ctx: Context, du: Umrah.Dua, big: Boolean = true): View {
    val d = ctx.resources.displayMetrics.density
    val font = try { ctx.resources.getFont(R.font.amiri_quran) } catch (e: Exception) { Typeface.SERIF }
    return LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding((12 * d).toInt(), (10 * d).toInt(), (12 * d).toInt(), (8 * d).toInt())
        background = GradientDrawable().apply { cornerRadius = 16 * d; setColor(0x22D9B44A); setStroke((1 * d).toInt(), 0x44D9B44A) }
        addView(TextView(ctx).apply {
            text = du.text; textSize = if (big) 21f else 19f; setTextColor(0xFFF3E9C8.toInt()); typeface = font
            gravity = Gravity.CENTER; setLineSpacing(0f, 1.35f); setTextIsSelectable(true)
        })
        if (du.src.isNotEmpty()) addView(TextView(ctx).apply {
            text = "📚 ${du.src}"; textSize = 11f; setTextColor(0xFFA9BDB4.toInt()); gravity = Gravity.CENTER
            setPadding(0, (4 * d).toInt(), 0, 0)
        })
    }
}

/** باقة أدعية شوط + أدعيتك الخاصة */
fun fillRound(ctx: Context, box: LinearLayout, r: Umrah.Round, n: Int) {
    val d = ctx.resources.displayMetrics.density
    box.removeAllViews()
    box.addView(TextView(ctx).apply {
        text = "📿 أدعية الشوط ${Fmt.num(n)} • ${r.theme}"; textSize = 16f; setTextColor(C_GOLD)
        setTypeface(typeface, Typeface.BOLD); setPadding(0, (6 * d).toInt(), 0, (2 * d).toInt())
    })
    for (du in r.duas) box.addView(duaView(ctx, du), LinearLayout.LayoutParams(-1, -2).also { it.topMargin = (8 * d).toInt() })
    val mine = Umrah.myDuas(ctx)
    if (mine.isNotEmpty()) {
        box.addView(TextView(ctx).apply {
            text = "🤍 أدعيتك الخاصة"; textSize = 15f; setTextColor(C_GOLD); setTypeface(typeface, Typeface.BOLD)
            setPadding(0, (12 * d).toInt(), 0, 0)
        })
        for (m in mine) box.addView(duaView(ctx, Umrah.Dua(m, ""), false), LinearLayout.LayoutParams(-1, -2).also { it.topMargin = (8 * d).toInt() })
    }
}

/** إضافة/تعديل أدعيتك الخاصة */
fun editMyDuas(a: Activity, after: () -> Unit) {
    val et = android.widget.EditText(a).apply {
        setText(Umrah.myDuas(a).joinToString("\n")); minLines = 4; gravity = Gravity.TOP or Gravity.START
        hint = "كل دعاء في سطر — مثال: اللهم اغفر لوالدي وارحمهما"
    }
    val box = FrameLayout(a).apply { val p = (18 * a.resources.displayMetrics.density).toInt(); setPadding(p, p / 2, p, 0); addView(et) }
    android.app.AlertDialog.Builder(a).setTitle("🤍 أدعيتك الخاصة (تظهر في كل شوط)").setView(box)
        .setPositiveButton("حفظ") { _, _ -> Umrah.setMyDuas(a, et.text.toString().split("\n").map { it.trim() }.filter { it.isNotEmpty() }); after() }
        .setNegativeButton("إلغاء", null).show()
}

/** صفة العمرة: الخطوات + المعقّب */
class UmrahActivity : Activity() {
    private var whereNow: WhereNow? = null
    override fun onPause() { super.onPause(); whereNow?.stop() }
    override fun onResume() { super.onResume(); if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) whereNow?.start() }
    override fun onRequestPermissionsResult(r: Int, p: Array<out String>, g: IntArray) { super.onRequestPermissionsResult(r, p, g); if (r == 61 && g.any { it == android.content.pm.PackageManager.PERMISSION_GRANTED }) whereNow?.start() }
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

        whereNow = WhereNow(this)
        col.addView(whereNow!!.view, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(14) })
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
        // 📿 أدعية الأشواط (تنفتح بالضغط)
        fun roundsSection(title: String, rounds: List<Umrah.Round>) {
            col.addView(tv(title, 22f, C_GOLD, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(22), 0, dp(2)) })
            col.addView(tv(Umrah.NOTE, 11.5f, 0xFFA9BDB4.toInt()).apply { gravity = Gravity.CENTER })
            for ((i, r) in rounds.withIndex()) {
                val c = card()
                val head = tv("${Fmt.num(i + 1)}  •  الشوط ${listOf("الأول", "الثاني", "الثالث", "الرابع", "الخامس", "السادس", "السابع")[i]}: ${r.theme}   ▾", 17f, C_GOLD, true)
                val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE }
                head.setOnClickListener {
                    if (body.visibility == View.GONE) { fillRound(this, body, r, i + 1); body.visibility = View.VISIBLE }
                    else body.visibility = View.GONE
                }
                c.addView(head); c.addView(body)
                col.addView(c, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(8) })
            }
        }
        roundsSection("🔄 أدعية أشواط الطواف", Umrah.TAWAF_ROUNDS)
        roundsSection("🚶 أدعية أشواط السعي", Umrah.SAI_ROUNDS)
        col.addView(TextView(this).apply {
            text = "🤍 أضف أدعيتك الخاصة (لوالديك وأهلك) — تظهر في كل شوط"; textSize = 15f; setTextColor(C_GOLD); gravity = Gravity.CENTER
            setPadding(dp(8), dp(16), dp(8), dp(16))
            background = GradientDrawable().apply { cornerRadius = 22 * d; setColor(0x26D9B44A); setStroke(dp(1), 0x66D9B44A) }
            setOnClickListener { editMyDuas(this@UmrahActivity) { } }
        }, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(14) })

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
    private lateinit var duaBox: LinearLayout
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
        duaBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        card.addView(duaBox)
        card.addView(tv("✏️ أدعيتك الخاصة", 14f, C_GOLD, true).apply {
            setPadding(0, dp(12), 0, dp(4)); setOnClickListener { editMyDuas(this@UmrahTrackerActivity) { render() } }
        })
        card.addView(tv(Umrah.NOTE, 11f, 0xFFA9BDB4.toInt()).apply { setPadding(0, dp(8), 0, 0) })
        col.addView(card, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(14) })

        // مساعد الـ GPS
        gpsBtn = pill("📡 تشغيل العدّ التلقائي بالموقع (تجريبي)", false) { toggleGps() }
        col.addView(gpsBtn, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(14) })
        gpsTv = tv(if (sai) "يعرف مكانك على المسعى بإحداثيات الصفا والمروة الدقيقة، ويعدّ الشوط إذا وصلت طرفه."
            else "شغّله وأنت على خط الحجر الأسود. يعدّ الشوط إذا لفّيت 360° حول الكعبة (GPS + واي فاي).\nالعدّ اليدوي هو الأدق — الـ GPS داخل الحرم يضعف أحياناً.", 12f, 0xFFA9BDB4.toInt())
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
            } else tips.append("• الآن: الحلق أو التقصير، وبه تمت عمرتك. تقبّل الله منك.")
            tipsTv.text = tips.trimEnd()
            val idx = count.coerceAtMost(6)
            fillRound(this, duaBox, Umrah.SAI_ROUNDS[idx], idx + 1)
            if (count < 7) duaBox.addView(duaView(this, Umrah.SAFA_DHIKR, false), 1, LinearLayout.LayoutParams(-1, -2).also { it.topMargin = (8 * resources.displayMetrics.density).toInt() })
        } else {
            ring.sub = if (count >= 7) "تم الطواف ✅" else "الشوط ${Fmt.num(n)}"
            titleTv.text = if (count >= 7) "أتممت 7 أشواط" else "الكعبة عن يسارك"
            val tips = StringBuilder()
            if (count < 7) {
                tips.append("• عند الحجر الأسود: استلمه أو أشِر بيدك وقل: «${if (count == 0) "بسم الله، والله أكبر" else "الله أكبر"}».\n")
                if (count < 3) tips.append("• الرَّمَل للرجال في هذا الشوط (إسراع مع مقاربة الخطى).\n")
                tips.append("• الركن اليماني: استلمه بيدك إن تيسّر بلا تقبيل ولا إشارة.\n")
                tips.append("• بين الركنين: «رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ».")
            } else tips.append("• الآن: غطِّ كتفك، صلِّ ركعتين خلف المقام، اشرب زمزم، ثم السعي.")
            tipsTv.text = tips
            if (count >= 7) {
                duaBox.removeAllViews()
                duaBox.addView(duaView(this, Umrah.Dua("وَاتَّخِذُوا مِنْ مَقَامِ إِبْرَاهِيمَ مُصَلًّى", "البقرة: 125")))
            } else fillRound(this, duaBox, Umrah.TAWAF_ROUNDS[count], count + 1)
        }
        ring.lapProgress = if (!sai && gpsOn) (abs(swept) / 360f) else 0f
    }

    // ---------------- GPS ----------------
    @android.annotation.SuppressLint("MissingPermission")
    private var precise: PreciseLocation? = null
    private var saiPos = -1f          // آخر موقع معروف على المسعى (0 الصفا – 1 المروة)

    private fun toggleGps() {
        if (gpsOn) { stopGps(); return }
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION), 51); return
        }
        val pl = PreciseLocation(this) { la, ln, acc -> onFix(la, ln, acc) }
        if (!pl.start()) { gpsTv.text = "⚠️ شغّل الموقع (GPS) أول، ويفضّل الواي فاي كمان (يحسّن الدقة داخل الحرم)"; return }
        precise = pl
        gpsOn = true; lastAngle = Float.NaN; swept = 0f; saiPos = -1f
        gpsBtn.text = "⏹ إيقاف العدّ التلقائي"
        gpsTv.text = "📡 جاري التقاط الإشارة (GPS + واي فاي)…"
    }

    private fun stopGps() {
        precise?.stop(); precise = null
        gpsOn = false
        gpsBtn.text = "📡 تشغيل العدّ التلقائي بالموقع (تجريبي)"
        render()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 51 && grantResults.any { it == android.content.pm.PackageManager.PERMISSION_GRANTED }) toggleGps()
        if (requestCode == 52 && grantResults.any { it == android.content.pm.PackageManager.PERMISSION_GRANTED }) startCompassLocation()
    }

    override fun onLocationChanged(loc: Location) { }

    /** موقع مصفّى ودقيق */
    private fun onFix(lat: Double, lng: Double, acc: Float) {
        lastLat = lat; lastLng = lng
        updateQibla()
        if (!gpsOn || count >= 7) return
        val where = Mashaer.where(lat, lng)
        if (acc > 25f) { gpsTv.text = "📡 الإشارة ضعيفة (±${acc.toInt()}م) — اعتمد على العدّ اليدوي\n${where.text}"; return }
        if (sai) {
            // نعرف مكانك على المسعى بالضبط من إحداثيات الصفا والمروة
            val (t, side) = Mashaer.saiProgress(lat, lng)
            if (side > 45f) { gpsTv.text = "📍 أنت مو في المسعى (${side.toInt()}م عن خطه)\n${where.text}"; return }
            saiPos = t
            val toMarwa = count % 2 == 0
            val legPct = if (toMarwa) t else 1f - t
            ring.lapProgress = legPct.coerceIn(0f, 1f)
            val m = (t.coerceIn(0f, 1f) * 377).toInt()
            gpsTv.text = "📡 ${if (toMarwa) "باقي للمروة" else "باقي للصفا"} ${if (toMarwa) 377 - m else m} م • الدقة ±${acc.toInt()}م"
            // الوصول: داخل آخر 6% من الطرف (≈ 22م) — نعدّ الشوط
            if (toMarwa && t > 0.94f) addLap(manual = false)
            else if (!toMarwa && t < 0.06f) addLap(manual = false)
        } else {
            val k = Location("k").apply { latitude = Mashaer.KAABA_LAT; longitude = Mashaer.KAABA_LNG }
            val me = Location("m").apply { latitude = lat; longitude = lng }
            val dist = k.distanceTo(me)
            if (dist > 300f) { gpsTv.text = "📡 أنت بعيد عن المطاف (${dist.toInt()}م)"; return }
            val ang = k.bearingTo(me)
            if (!lastAngle.isNaN()) {
                var dA = ang - lastAngle
                if (dA > 180) dA -= 360; if (dA < -180) dA += 360
                // كلما قربت من الكعبة الزاوية تتغير أسرع؛ نتجاهل القفزات غير المنطقية
                val maxJump = if (dist < 40f) 70f else 45f
                if (abs(dA) < maxJump) swept += -dA
                if (swept < -40f) swept = 0f
            }
            lastAngle = ang
            gpsTv.text = "📡 الشوط ${Fmt.num(count + 1)}: ${((swept / 360f) * 100).toInt().coerceIn(0, 100)}% • تبعد عن الكعبة ${dist.toInt()}م • ±${acc.toInt()}م"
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
        precise?.stop()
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
