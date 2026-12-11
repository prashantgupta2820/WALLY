package com.example.data.model

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val name: String,
    val flagEmoji: String,
    val zeroDecimal: Boolean = false
)

object SupportedCurrencies {
    val all: List<CurrencyOption> = listOf(
        CurrencyOption("USD", "$", "US Dollar", "🇺🇸"),
        CurrencyOption("EUR", "€", "Euro", "🇪🇺"),
        CurrencyOption("GBP", "£", "British Pound", "🇬🇧"),
        CurrencyOption("INR", "₹", "Indian Rupee", "🇮🇳"),
        CurrencyOption("JPY", "¥", "Japanese Yen", "🇯🇵", zeroDecimal = true),
        CurrencyOption("CAD", "C$", "Canadian Dollar", "🇨🇦"),
        CurrencyOption("AUD", "A$", "Australian Dollar", "🇦🇺"),
        CurrencyOption("SGD", "S$", "Singapore Dollar", "🇸🇬"),
        CurrencyOption("AED", "د.إ", "UAE Dirham", "🇦🇪"),
        CurrencyOption("CHF", "Fr", "Swiss Franc", "🇨🇭"),
        CurrencyOption("CNY", "¥", "Chinese Yuan", "🇨🇳"),
        CurrencyOption("KRW", "₩", "South Korean Won", "🇰🇷", zeroDecimal = true),
        CurrencyOption("BRL", "R$", "Brazilian Real", "🇧🇷"),
        CurrencyOption("MXN", "MX$", "Mexican Peso", "🇲🇽"),
        CurrencyOption("NZD", "NZ$", "New Zealand Dollar", "🇳🇿"),
        CurrencyOption("HKD", "HK$", "Hong Kong Dollar", "🇭🇰"),
        CurrencyOption("SEK", "kr", "Swedish Krona", "🇸🇪"),
        CurrencyOption("NOK", "kr", "Norwegian Krone", "🇳🇴"),
        CurrencyOption("SAR", "﷼", "Saudi Riyal", "🇸🇦"),
        CurrencyOption("ZAR", "R", "South African Rand", "🇿🇦"),
        CurrencyOption("NGN", "₦", "Nigerian Naira", "🇳🇬"),
        CurrencyOption("PHP", "₱", "Philippine Peso", "🇵🇭"),
        CurrencyOption("IDR", "Rp", "Indonesian Rupiah", "🇮🇩", zeroDecimal = true),
        CurrencyOption("MYR", "RM", "Malaysian Ringgit", "🇲🇾"),
        CurrencyOption("THB", "฿", "Thai Baht", "🇹🇭"),
        CurrencyOption("TRY", "₺", "Turkish Lira", "🇹🇷"),
        CurrencyOption("PLN", "zł", "Polish Zloty", "🇵🇱"),
        CurrencyOption("VND", "₫", "Vietnamese Dong", "🇻🇳", zeroDecimal = true),
        CurrencyOption("BDT", "৳", "Bangladeshi Taka", "🇧🇩"),
        CurrencyOption("PKR", "₨", "Pakistani Rupee", "🇵🇰")
    )

    fun findByCode(code: String): CurrencyOption =
        all.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: all.first()

    fun format(
        amount: Double,
        currencyCode: String,
        currencySymbol: String,
        showSign: Boolean = false
    ): String {
        val option = findByCode(currencyCode)
        val absValue = abs(amount)
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            if (option.zeroDecimal) {
                maximumFractionDigits = 0
                minimumFractionDigits = 0
            } else {
                val hasFraction = (absValue * 100).toLong() % 100L != 0L
                maximumFractionDigits = 2
                minimumFractionDigits = if (hasFraction) 2 else 0
            }
        }
        val formattedNumber = formatter.format(absValue)
        val prefix = when {
            amount < 0 -> "-"
            showSign && amount > 0 -> "+"
            else -> ""
        }
        return "$prefix$currencySymbol$formattedNumber"
    }
}
