package com.example.data.preprocessing

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

object DateUtils {
    private val supportedInputFormats = listOf(
        "yyyy-MM-dd",
        "dd/MM/yyyy",
        "dd-MM-yyyy",
        "yyyy/MM/dd",
        "MM/dd/yyyy",
        "d/M/yyyy",
        "d-M-yyyy",
        "dd MMM yyyy"
    )

    fun todayIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun currentMonthKey(): String = todayIso().substring(0, 7)

    fun shiftDaysFromToday(daysOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(cal.time)
    }

    fun shiftMonthsFromToday(monthsOffset: Int, dayOfMonth: Int = 10): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, monthsOffset)
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        cal.set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, maxDay))
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(cal.time)
    }

    fun standardizeDateIso(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val outFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        for (pattern in supportedInputFormats) {
            try {
                val parser = SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = false
                }
                val parsed = parser.parse(trimmed)
                if (parsed != null) {
                    return outFormat.format(parsed)
                }
            } catch (_: Exception) {
                // Try next format
            }
        }
        return null
    }

    fun extractMonthKey(dateIso: String): String {
        return if (dateIso.length >= 7) dateIso.substring(0, 7) else currentMonthKey()
    }

    fun extractWeekBasketKey(dateIso: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(dateIso) ?: return dateIso
            val cal = Calendar.getInstance(Locale.US).apply {
                firstDayOfWeek = Calendar.MONDAY
                minimalDaysInFirstWeek = 4
                time = date
            }
            val year = cal.get(Calendar.YEAR)
            val week = cal.get(Calendar.WEEK_OF_YEAR)
            String.format(Locale.US, "%04d-W%02d", year, week)
        } catch (_: Exception) {
            dateIso
        }
    }

    fun extractDayOfMonth(dateIso: String): Int {
        return dateIso.split("-").getOrNull(2)?.toIntOrNull()?.coerceIn(1, 31) ?: 15
    }

    fun formatFriendlyDate(dateIso: String): String {
        return try {
            val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val outFmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
            val d = inFmt.parse(dateIso) ?: return dateIso
            outFmt.format(d)
        } catch (_: Exception) {
            dateIso
        }
    }

    fun formatMonthDisplay(monthKey: String): String {
        return try {
            val inFmt = SimpleDateFormat("yyyy-MM", Locale.US)
            val outFmt = SimpleDateFormat("MMM yyyy", Locale.US)
            val d = inFmt.parse(monthKey) ?: return monthKey
            outFmt.format(d)
        } catch (_: Exception) {
            monthKey
        }
    }

    fun daysRemainingInMonth(): Int {
        val cal = Calendar.getInstance()
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val today = cal.get(Calendar.DAY_OF_MONTH)
        return (maxDay - today + 1).coerceAtLeast(1)
    }

    fun formatRupees(amount: Double, showDecimals: Boolean = false): String {
        val format = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            minimumFractionDigits = if (showDecimals) 2 else 0
            maximumFractionDigits = if (showDecimals) 2 else 0
        }
        val rounded = if (showDecimals) amount else amount.roundToLong().toDouble()
        return "₹${format.format(rounded)}"
    }
}
