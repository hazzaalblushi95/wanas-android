package app.wanas.data

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * مواقيت الصلاة والتقويم الهجري — حساب على الجهاز زي التطبيق الشيبّد:
 * خوارزمية Solar Position (PrayTimes)، من غير أي خدمة خارجية ولا مفتاح.
 */
object PrayerTimesCalc {

    data class City(val name: String, val country: String, val lat: Double, val lng: Double, val tz: Double)

    val CITIES = listOf(
        City("القاهرة", "مصر", 30.0444, 31.2357, 2.0),
        City("الجيزة", "مصر", 30.0131, 31.2089, 2.0),
        City("الإسكندرية", "مصر", 31.2001, 29.9187, 2.0),
        City("المنصورة", "مصر", 31.0409, 31.3785, 2.0),
        City("أسيوط", "مصر", 27.1809, 31.1837, 2.0),
        City("الأقصر", "مصر", 25.6872, 32.6396, 2.0),
        City("أسوان", "مصر", 24.0889, 32.8998, 2.0),
        City("الرياض", "السعودية", 24.7136, 46.6753, 3.0),
        City("جدة", "السعودية", 21.4858, 39.1925, 3.0),
        City("دبي", "الإمارات", 25.2048, 55.2708, 4.0),
        City("الدوحة", "قطر", 25.2854, 51.5310, 3.0),
        City("الكويت", "الكويت", 29.3759, 47.9774, 3.0),
    )

    data class Method(val key: String, val label: String, val fajr: Double, val isha: Double, val ishaInterval: Int = 0)

    val METHODS = listOf(
        Method("egyptian", "الهيئة المصرية العامة للمساحة", 19.5, 17.5),
        Method("mwl", "رابطة العالم الإسلامي", 18.0, 17.0),
        Method("umm_al_qura", "أم القرى — مكة المكرمة", 18.5, 0.0, 90),
        Method("isna", "الجمعية الإسلامية بأمريكا الشمالية", 15.0, 15.0),
        Method("karachi", "جامعة العلوم الإسلامية بكراتشي", 18.0, 18.0),
    )

    val PRAYER_KEYS = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
    val PRAYER_LABELS = mapOf(
        "fajr" to "الفجر", "dhuhr" to "الظهر", "asr" to "العصر", "maghrib" to "المغرب", "isha" to "العشاء",
    )

    private const val DEG = 180.0 / PI
    private fun rad(d: Double) = d / DEG
    private fun deg(r: Double) = r * DEG
    private fun sinD(d: Double) = sin(rad(d))
    private fun cosD(d: Double) = cos(rad(d))
    private fun tanD(d: Double) = tan(rad(d))
    private fun asinD(x: Double) = deg(asin(x))
    private fun acosD(x: Double) = deg(acos(x.coerceIn(-1.0, 1.0)))
    private fun atan2D(y: Double, x: Double) = deg(atan2(y, x))

    fun julianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private val HIJRI_MONTHS = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
    )

    fun hijri(year: Int, month: Int, day: Int): Triple<Int, Int, String> {
        val jd = floor(julianDay(year, month, day)) + 1
        val l = jd - 1948440 + 10632
        val n = floor((l - 1) / 10631)
        var l2 = l - 10631 * n + 354
        val j = floor((10985 - l2) / 5316) * floor((50 * l2) / 17719) +
            floor(l2 / 5670) * floor((43 * l2) / 15238)
        l2 = l2 - floor((30 - j) / 15) * floor((17719 * j) / 50) -
            floor(j / 16) * floor((15238 * j) / 43) + 29
        val hMonth = floor((24 * l2) / 709).toInt()
        val hDay = (l2 - floor((709 * hMonth) / 24.0)).toInt()
        val hYear = (30 * n + j - 30).toInt()
        val safe = hMonth.coerceIn(1, 12)
        return Triple(hDay, safe, "$hDay ${HIJRI_MONTHS[safe - 1]} $hYear هـ")
    }

    fun times(
        year: Int,
        month: Int,
        day: Int,
        city: City,
        method: Method,
        asrHanafi: Boolean = false,
    ): Map<String, Double> {
        val jd0 = julianDay(year, month, day)

        fun sunPosition(jd: Double): Pair<Double, Double> {
            val d = jd - 2451545.0
            val g = ((357.529 + 0.98560028 * d) % 360 + 360) % 360
            val q = ((280.459 + 0.98564736 * d) % 360 + 360) % 360
            val l = ((q + 1.915 * sinD(g) + 0.02 * sinD(2 * g)) % 360 + 360) % 360
            val e = 23.439 - 0.00000036 * d
            val decl = asinD(sinD(e) * sinD(l))
            val ra = ((atan2D(cosD(e) * sinD(l), cosD(l)) / 15) + 24) % 24
            val eqt = q / 15 - ra
            return decl to eqt
        }

        fun midDay(jd: Double): Double {
            val eqt = sunPosition(jd).second
            return jd + (12 - eqt) / 24
        }

        fun sunAngleTime(jd: Double, angle: Double, beforeNoon: Boolean): Double {
            val decl = sunPosition(jd).first
            val ratio = (sinD(-angle) - sinD(city.lat) * sinD(decl)) / (cosD(city.lat) * cosD(decl))
            if (ratio < -1 || ratio > 1) return Double.NaN
            val ha = acosD(ratio) / 15
            return midDay(jd) + (if (beforeNoon) -ha else ha) / 24
        }

        val jd = jd0 - city.lng / (15 * 24)
        val dhuhrJd = midDay(jd) + 1.0 / (24 * 60)
        val decl = sunPosition(jd).first
        val shadow = if (asrHanafi) 2.0 else 1.0
        val asrAngle = deg(atan(1 / (shadow + tanD(abs(city.lat - decl)))))
        val asrAltitude = if (city.lat >= 0) asrAngle else -asrAngle
        val asrHourAngle = acosD((sinD(asrAltitude) - sinD(city.lat) * sinD(decl)) / (cosD(city.lat) * cosD(decl))) / 15
        val asrJd = midDay(jd) + asrHourAngle / 24

        var fajrJd = sunAngleTime(jd, method.fajr, true)
        var sunriseJd = sunAngleTime(jd, 0.833, true)
        var maghribJd = sunAngleTime(jd, 0.833, false)
        var ishaJd = if (method.ishaInterval > 0) maghribJd + method.ishaInterval / (24.0 * 60)
        else sunAngleTime(jd, method.isha, false)

        if (sunriseJd.isNaN()) sunriseJd = dhuhrJd - 6.0 / 24
        if (maghribJd.isNaN()) {
            maghribJd = dhuhrJd + 6.0 / 24
            if (method.ishaInterval > 0) ishaJd = maghribJd + method.ishaInterval / (24.0 * 60)
        }
        val nightJd = sunriseJd + 1 - maghribJd
        if (fajrJd.isNaN()) fajrJd = sunriseJd - nightJd / 7
        if (ishaJd.isNaN()) ishaJd = maghribJd + nightJd / 7

        fun localHours(j: Double): Double {
            val utcMillis = (j - 2440587.5) * 86400000.0
            val h = utcMillis / 3600000.0 + city.tz
            return ((h % 24) + 24) % 24
        }

        return mapOf(
            "fajr" to localHours(fajrJd),
            "dhuhr" to localHours(dhuhrJd),
            "asr" to localHours(asrJd),
            "maghrib" to localHours(maghribJd),
            "isha" to localHours(ishaJd),
        )
    }

    fun format(hours: Double): String {
        val total = Math.round(hours * 60).toInt()
        val h24 = (total / 60) % 24
        val m = total % 60
        val suffix = if (h24 < 12) "ص" else "م"
        val h12 = if (h24 % 12 == 0) 12 else h24 % 12
        return "$h12:${m.toString().padStart(2, '0')} $suffix"
    }

    /**
     * فحص ذاتي على تاريخ ومدينة ثابتين مقابل مرجع مستقل (aladhan.com — طريقة الهيئة المصرية).
     * القاهرة ٢٥ ديسمبر ٢٠٢٦: ٠٥:١٦ · ١١:٥٥ · ١٤:٤٣ · ١٧:٠٢ · ١٨:٢٥
     */
    fun selfTest(): Pair<Boolean, String> {
        val cairo = CITIES.first()
        val m = METHODS.first()
        val got = times(2026, 12, 25, cairo, m)
        val expected = mapOf(
            "fajr" to 5 + 16 / 60.0,
            "dhuhr" to 11 + 55 / 60.0,
            "asr" to 14 + 43 / 60.0,
            "maghrib" to 17 + 2 / 60.0,
            "isha" to 18 + 25 / 60.0,
        )
        val diffs = expected.mapValues { (k, v) -> abs((got[k] ?: 0.0) - v) * 60 }
        val ok = diffs.values.all { it <= 3.0 }
        val detail = diffs.entries.joinToString(" ") { (k, d) -> "$k=" + String.format("%.1f", d) + "m" }
        return ok to detail
    }
}
