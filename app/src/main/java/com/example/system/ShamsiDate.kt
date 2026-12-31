package com.example.system

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Pure-Kotlin Gregorian to Solar Hijri (Shamsi / Jalali) date converter.
 * Uses the standard Borkowski / Iran official algorithmic table with zero external dependencies.
 */
data class ShamsiDate(
    val year: Int,
    val month: Int,
    val day: Int,
    val dayOfWeek: DayOfWeek,
) {
    fun formatPersian(): String {
        val weekday = PERSIAN_WEEKDAYS[dayOfWeek] ?: ""
        val monthName = PERSIAN_MONTHS.getOrElse(month - 1) { "" }
        return "$weekday، $day $monthName $year"
    }

    fun formatCompactPersian(): String {
        val monthName = PERSIAN_MONTHS.getOrElse(month - 1) { "" }
        return "$day $monthName $year"
    }

    fun weekdayPersian(): String = PERSIAN_WEEKDAYS[dayOfWeek].orEmpty()

    fun formatNumeric(): String =
        String.format(java.util.Locale.US, "%04d/%02d/%02d", year, month, day)

    companion object {
        private val PERSIAN_MONTHS = listOf(
            "فروردین",
            "اردیبهشت",
            "خرداد",
            "تیر",
            "مرداد",
            "شهریور",
            "مهر",
            "آبان",
            "آذر",
            "دی",
            "بهمن",
            "اسفند",
        )

        private val PERSIAN_WEEKDAYS = mapOf(
            DayOfWeek.SATURDAY to "شنبه",
            DayOfWeek.SUNDAY to "یکشنبه",
            DayOfWeek.MONDAY to "دوشنبه",
            DayOfWeek.TUESDAY to "سه‌شنبه",
            DayOfWeek.WEDNESDAY to "چهارشنبه",
            DayOfWeek.THURSDAY to "پنجشنبه",
            DayOfWeek.FRIDAY to "جمعه",
        )

        fun today(): ShamsiDate = fromGregorian(LocalDate.now())

        fun fromGregorian(date: LocalDate): ShamsiDate =
            fromGregorian(date.year, date.monthValue, date.dayOfMonth, date.dayOfWeek)

        fun fromGregorian(
            gy: Int,
            gm: Int,
            gd: Int,
            dayOfWeek: DayOfWeek = LocalDate.of(gy, gm, gd).dayOfWeek,
        ): ShamsiDate {
            val gDM = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
            var gy2 = if (gm > 2) gy + 1 else gy
            var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
                ((gy2 + 399) / 400) + gd + gDM[gm - 1]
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
            return ShamsiDate(
                year = jy,
                month = jm,
                day = jd,
                dayOfWeek = dayOfWeek,
            )
        }
    }
}
