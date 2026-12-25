package com.example.engine

import java.util.Calendar

object PersianUtils {

    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toPersianDigits(value: Int): String = toPersianDigits(value.toString())

    fun formatPercent(score: Float): String {
        val pct = (score * 100f).toInt().coerceIn(0, 100)
        return "${toPersianDigits(pct)}٪"
    }

    fun formatTime(timestampMillis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val h = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
        val m = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
        val s = cal.get(Calendar.SECOND).toString().padStart(2, '0')
        return toPersianDigits("$h:$m:$s")
    }

    fun formatShortTime(timestampMillis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val h = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
        val m = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
        return toPersianDigits("$h:$m")
    }

    /**
     * Exact Gregorian to Solar Hijri (Jalali / Shamsi) conversion (Borkowski algorithm).
     * Returns Triple(jalaliYear, jalaliMonth 1..12, jalaliDay 1..31).
     */
    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val gDaysInMonth = intArrayOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd
        for (i in 0 until gm - 1) {
            days += gDaysInMonth[i]
        }
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return Triple(jy, jm, jd)
    }

    fun formatShamsiDate(timestampMillis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val (jy, jm, jd) = gregorianToJalali(
            gy = cal.get(Calendar.YEAR),
            gm = cal.get(Calendar.MONTH) + 1,
            gd = cal.get(Calendar.DAY_OF_MONTH)
        )
        val mStr = jm.toString().padStart(2, '0')
        val dStr = jd.toString().padStart(2, '0')
        return toPersianDigits("$jy/$mStr/$dStr")
    }

    fun formatDateTime(timestampMillis: Long): String {
        return "${formatShamsiDate(timestampMillis)} - ${formatTime(timestampMillis)}"
    }

    fun formatCooldownDuration(seconds: Int): String {
        return when {
            seconds < 60 -> "${toPersianDigits(seconds)} ثانیه"
            seconds % 60 == 0 -> "${toPersianDigits(seconds / 60)} دقیقه"
            else -> "${toPersianDigits(seconds / 60)} دقیقه و ${toPersianDigits(seconds % 60)} ثانیه"
        }
    }

    fun isSameDay(a: Long, b: Long): Boolean {
        val ca = Calendar.getInstance().apply { timeInMillis = a }
        val cb = Calendar.getInstance().apply { timeInMillis = b }
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
            ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
    }

    fun normalizePhone(raw: String): String {
        val asciiDigits = buildString {
            for (ch in raw.trim()) {
                when (ch) {
                    in '۰'..'۹' -> append(('0' + (ch - '۰')))
                    in '٠'..'٩' -> append(('0' + (ch - '٠')))
                    in '0'..'9', '+' -> append(ch)
                }
            }
        }
        return asciiDigits
    }

    fun isValidSupervisorPhone(raw: String): Boolean {
        val normalized = normalizePhone(raw)
        if (normalized.isEmpty()) return false
        return normalized.matches(Regex("^09\\d{9}$")) ||
            normalized.matches(Regex("^\\+989\\d{9}$")) ||
            normalized.matches(Regex("^\\+?\\d{8,15}$"))
    }
}
