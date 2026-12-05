package com.drmaysam.clinic.core

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Period
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

object ClinicFormatter {
    private val sypFormat = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))
    private val usdFormat = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))

    val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    val dateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    fun newUuid(): String = UUID.randomUUID().toString()

    fun nowMillis(): Long = System.currentTimeMillis()

    fun todayDate(): String = LocalDate.now().format(dateFormatter)

    fun nowDateTimeString(): String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"))

    fun formatTimestamp(epochMillis: Long): String {
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), ZoneId.systemDefault())
        return dt.format(dateTimeFormatter)
    }

    fun startOfTodayMillis(): Long =
        LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun startOfMonthMillis(): Long =
        LocalDate.now().withDayOfMonth(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun calculateAge(birthDateStr: String): Int {
        return try {
            val dob = LocalDate.parse(birthDateStr.trim(), dateFormatter)
            Period.between(dob, LocalDate.now()).years.coerceAtLeast(0)
        } catch (_: Exception) {
            0
        }
    }

    fun computeEndTime(startTimeStr: String, durationMinutes: Int): String {
        val start = LocalTime.parse(startTimeStr.trim(), timeFormatter)
        return start.plusMinutes(durationMinutes.toLong()).format(timeFormatter)
    }

    fun timesOverlap(startA: String, endA: String, startB: String, endB: String): Boolean {
        val sA = LocalTime.parse(startA, timeFormatter)
        val eA = LocalTime.parse(endA, timeFormatter)
        val sB = LocalTime.parse(startB, timeFormatter)
        val eB = LocalTime.parse(endB, timeFormatter)
        return sA.isBefore(eB) && sB.isBefore(eA)
    }

    fun convertSypToUsd(syp: Double, exchangeRate: Double): Double {
        if (exchangeRate <= 0.0) return 0.0
        return syp / exchangeRate
    }

    fun convertUsdToSyp(usd: Double, exchangeRate: Double): Double {
        if (exchangeRate <= 0.0) return 0.0
        return usd * exchangeRate
    }

    fun formatMoney(amount: Double, currency: CurrencyCode, lang: AppLanguage): String {
        return when (currency) {
            CurrencyCode.SYP -> "${sypFormat.format(amount)} ${if (lang == AppLanguage.AR) currency.symbolAr else currency.symbolEn}"
            CurrencyCode.USD -> "${currency.symbolEn} ${usdFormat.format(amount)}"
        }
    }

    fun formatDualMoney(
        amountSyp: Double,
        activeCurrency: CurrencyCode,
        exchangeRate: Double,
        lang: AppLanguage
    ): String {
        return if (activeCurrency == CurrencyCode.SYP) {
            formatMoney(amountSyp, CurrencyCode.SYP, lang)
        } else {
            formatMoney(convertSypToUsd(amountSyp, exchangeRate), CurrencyCode.USD, lang)
        }
    }
}
