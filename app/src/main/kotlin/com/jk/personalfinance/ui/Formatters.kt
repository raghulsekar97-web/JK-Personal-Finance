package com.jk.personalfinance.ui

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object Formatters {
    private val indianLocale = Locale.Builder().setLanguage("en").setRegion("IN").build()

    fun inr(amount: Double, showDecimalsIfNonZero: Boolean = true): String {
        val sign = if (amount < -0.005) "-" else ""
        val absVal = abs(amount)
        val hasFraction = absVal % 1.0 > 0.005 && absVal % 1.0 < 0.995
        val formatter = NumberFormat.getNumberInstance(indianLocale).apply {
            if (showDecimalsIfNonZero && hasFraction) {
                minimumFractionDigits = 1
                maximumFractionDigits = 2
            } else {
                minimumFractionDigits = 0
                maximumFractionDigits = 0
            }
        }
        val valueToFormat = if (showDecimalsIfNonZero && hasFraction) absVal else absVal.roundToLong()
        return "$sign₹${formatter.format(valueToFormat)}"
    }

    fun compactInr(amount: Double): String {
        val sign = if (amount < -0.005) "-" else ""
        val absVal = abs(amount)
        return when {
            absVal >= 100000.0 -> String.format(indianLocale, "%s₹%.2fL", sign, absVal / 100000.0)
            absVal >= 1000.0 -> String.format(indianLocale, "%s₹%.1fk", sign, absVal / 1000.0)
            else -> inr(amount)
        }
    }

    fun percent(ratio: Double, decimals: Int = 1): String =
        String.format(Locale.US, "%.${decimals}f%%", ratio * 100.0)

    fun number(value: Double, decimals: Int = 1): String =
        String.format(Locale.US, "%.${decimals}f", value)
}
