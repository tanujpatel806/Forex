package com.example.currency

import java.util.Currency
import java.util.Locale

object CurrencyCatalog {

    val POPULAR_CODES = listOf(
        "USD", "EUR", "GBP", "INR", "JPY", "AUD", "CAD", "CHF", "CNY", "SGD", "AED", "SAR"
    )

    val DEFAULT_PINNED_CODES = listOf(
        "USD", "EUR", "GBP", "INR", "JPY", "AED", "CAD", "AUD"
    )

    private val KNOWN_CURRENCIES: Map<String, CurrencyInfo> = listOf(
        CurrencyInfo("USD", "US Dollar", "$", "🇺🇸"),
        CurrencyInfo("EUR", "Euro", "€", "🇪🇺"),
        CurrencyInfo("GBP", "British Pound", "£", "🇬🇧"),
        CurrencyInfo("INR", "Indian Rupee", "₹", "🇮🇳"),
        CurrencyInfo("JPY", "Japanese Yen", "¥", "🇯🇵"),
        CurrencyInfo("AUD", "Australian Dollar", "A$", "🇦🇺"),
        CurrencyInfo("CAD", "Canadian Dollar", "C$", "🇨🇦"),
        CurrencyInfo("CHF", "Swiss Franc", "CHF", "🇨🇭"),
        CurrencyInfo("CNY", "Chinese Yuan", "¥", "🇨🇳"),
        CurrencyInfo("HKD", "Hong Kong Dollar", "HK$", "🇭🇰"),
        CurrencyInfo("SGD", "Singapore Dollar", "S$", "🇸🇬"),
        CurrencyInfo("NZD", "New Zealand Dollar", "NZ$", "🇳🇿"),
        CurrencyInfo("AED", "UAE Dirham", "د.إ", "🇦🇪"),
        CurrencyInfo("SAR", "Saudi Riyal", "﷼", "🇸🇦"),
        CurrencyInfo("QAR", "Qatari Riyal", "﷼", "🇶🇦"),
        CurrencyInfo("KWD", "Kuwaiti Dinar", "KD", "🇰🇼"),
        CurrencyInfo("BHD", "Bahraini Dinar", "BD", "🇧🇭"),
        CurrencyInfo("OMR", "Omani Rial", "OMR", "🇴🇲"),
        CurrencyInfo("JOD", "Jordanian Dinar", "JD", "🇯🇴"),
        CurrencyInfo("KRW", "South Korean Won", "₩", "🇰🇷"),
        CurrencyInfo("TWD", "New Taiwan Dollar", "NT$", "🇹🇼"),
        CurrencyInfo("THB", "Thai Baht", "฿", "🇹🇭"),
        CurrencyInfo("MYR", "Malaysian Ringgit", "RM", "🇲🇾"),
        CurrencyInfo("IDR", "Indonesian Rupiah", "Rp", "🇮🇩"),
        CurrencyInfo("PHP", "Philippine Peso", "₱", "🇵🇭"),
        CurrencyInfo("VND", "Vietnamese Dong", "₫", "🇻🇳"),
        CurrencyInfo("PKR", "Pakistani Rupee", "₨", "🇵🇰"),
        CurrencyInfo("BDT", "Bangladeshi Taka", "৳", "🇧🇩"),
        CurrencyInfo("NPR", "Nepalese Rupee", "रू", "🇳🇵"),
        CurrencyInfo("LKR", "Sri Lankan Rupee", "Rs", "🇱🇰"),
        CurrencyInfo("BRL", "Brazilian Real", "R$", "🇧🇷"),
        CurrencyInfo("MXN", "Mexican Peso", "MX$", "🇲🇽"),
        CurrencyInfo("ARS", "Argentine Peso", "$", "🇦🇷"),
        CurrencyInfo("CLP", "Chilean Peso", "$", "🇨🇱"),
        CurrencyInfo("COP", "Colombian Peso", "$", "🇨🇴"),
        CurrencyInfo("PEN", "Peruvian Sol", "S/", "🇵🇪"),
        CurrencyInfo("UYU", "Uruguayan Peso", "\$U", "🇺🇾"),
        CurrencyInfo("ZAR", "South African Rand", "R", "🇿🇦"),
        CurrencyInfo("EGP", "Egyptian Pound", "E£", "🇪🇬"),
        CurrencyInfo("NGN", "Nigerian Naira", "₦", "🇳🇬"),
        CurrencyInfo("KES", "Kenyan Shilling", "KSh", "🇰🇪"),
        CurrencyInfo("GHS", "Ghanaian Cedi", "₵", "🇬🇭"),
        CurrencyInfo("MAD", "Moroccan Dirham", "MAD", "🇲🇦"),
        CurrencyInfo("ILS", "Israeli New Shekel", "₪", "🇮🇱"),
        CurrencyInfo("TRY", "Turkish Lira", "₺", "🇹🇷"),
        CurrencyInfo("RUB", "Russian Ruble", "₽", "🇷🇺"),
        CurrencyInfo("UAH", "Ukrainian Hryvnia", "₴", "🇺🇦"),
        CurrencyInfo("PLN", "Polish Zloty", "zł", "🇵🇱"),
        CurrencyInfo("CZK", "Czech Koruna", "Kč", "🇨🇿"),
        CurrencyInfo("HUF", "Hungarian Forint", "Ft", "🇭🇺"),
        CurrencyInfo("RON", "Romanian Leu", "lei", "🇷🇴"),
        CurrencyInfo("BGN", "Bulgarian Lev", "лв", "🇧🇬"),
        CurrencyInfo("SEK", "Swedish Krona", "kr", "🇸🇪"),
        CurrencyInfo("NOK", "Norwegian Krone", "kr", "🇳🇴"),
        CurrencyInfo("DKK", "Danish Krone", "kr", "🇩🇰"),
        CurrencyInfo("ISK", "Icelandic Krona", "kr", "🇮🇸"),
        CurrencyInfo("RSD", "Serbian Dinar", "RSD", "🇷🇸"),
        CurrencyInfo("GEL", "Georgian Lari", "₾", "🇬🇪"),
        CurrencyInfo("KZT", "Kazakhstani Tenge", "₸", "🇰🇿"),
        CurrencyInfo("UZS", "Uzbekistani Som", "soʻm", "🇺🇿"),
        CurrencyInfo("MMK", "Myanmar Kyat", "K", "🇲🇲"),
        CurrencyInfo("KHR", "Cambodian Riel", "៛", "🇰🇭"),
        CurrencyInfo("MNT", "Mongolian Tugrik", "₮", "🇲🇳"),
        CurrencyInfo("TND", "Tunisian Dinar", "DT", "🇹🇳"),
        CurrencyInfo("DZD", "Algerian Dinar", "DA", "🇩🇿"),
        CurrencyInfo("ETB", "Ethiopian Birr", "Br", "🇪🇹"),
        CurrencyInfo("TZS", "Tanzanian Shilling", "TSh", "🇹🇿"),
        CurrencyInfo("UGX", "Ugandan Shilling", "USh", "🇺🇬"),
        CurrencyInfo("XOF", "West African CFA Franc", "CFA", "🇸🇳"),
        CurrencyInfo("XAF", "Central African CFA Franc", "FCFA", "🇨🇲"),
        CurrencyInfo("DOP", "Dominican Peso", "RD$", "🇩🇴"),
        CurrencyInfo("CRC", "Costa Rican Colon", "₡", "🇨🇷"),
        CurrencyInfo("GTQ", "Guatemalan Quetzal", "Q", "🇬🇹"),
        CurrencyInfo("BOB", "Bolivian Boliviano", "Bs", "🇧🇴"),
        CurrencyInfo("PYG", "Paraguayan Guarani", "₲", "🇵🇾"),
        CurrencyInfo("FJD", "Fijian Dollar", "FJ$", "🇫🇯"),
        CurrencyInfo("JMD", "Jamaican Dollar", "J$", "🇯🇲"),
        CurrencyInfo("TTD", "Trinidad & Tobago Dollar", "TT$", "🇹🇹"),
        CurrencyInfo("BBD", "Barbadian Dollar", "Bds$", "🇧🇧"),
        CurrencyInfo("BSD", "Bahamian Dollar", "B$", "🇧🇸"),
        CurrencyInfo("MUR", "Mauritian Rupee", "₨", "🇲🇺"),
        CurrencyInfo("MVR", "Maldivian Rufiyaa", "Rf", "🇲🇻"),
        CurrencyInfo("BND", "Brunei Dollar", "B$", "🇧🇳"),
        CurrencyInfo("MOP", "Macanese Pataca", "MOP$", "🇲🇴")
    ).associateBy { it.code }

    fun getInfo(rawCode: String): CurrencyInfo {
        val code = rawCode.uppercase(Locale.US)
        KNOWN_CURRENCIES[code]?.let { return it }

        val jvmCurrency = runCatching { Currency.getInstance(code) }.getOrNull()
        val displayName = jvmCurrency?.getDisplayName(Locale.US) ?: code
        val symbol = jvmCurrency?.getSymbol(Locale.US) ?: code
        val flag = deriveFlagEmoji(code)
        return CurrencyInfo(
            code = code,
            name = displayName,
            symbol = symbol,
            flag = flag
        )
    }

    fun getAllKnown(): List<CurrencyInfo> = KNOWN_CURRENCIES.values.toList()

    private fun deriveFlagEmoji(code: String): String {
        if (code.length < 2) return "💱"
        if (code == "XAU") return "🥇"
        if (code == "XAG") return "🥈"
        if (code == "XDR") return "🌐"
        val c1 = code[0]
        val c2 = code[1]
        if (c1 !in 'A'..'Z' || c2 !in 'A'..'Z') return "💱"
        val first = Character.toChars(0x1F1E6 + (c1 - 'A'))
        val second = Character.toChars(0x1F1E6 + (c2 - 'A'))
        return String(first) + String(second)
    }
}
