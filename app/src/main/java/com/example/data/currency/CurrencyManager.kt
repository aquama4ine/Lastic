package com.example.data.currency

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLasticPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import java.util.TimeZone

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val label: String
)

object CurrencyCatalog {
    const val AUTO_CODE = "AUTO"
    const val CACHE_TTL_MS = 12L * 60L * 60L * 1000L // 12 hours
    const val RATES_ENDPOINT = "https://api.frankfurter.dev/v1/latest?base=USD"

    val supported: List<CurrencyOption> = listOf(
        CurrencyOption("USD", "$", "US Dollar"),
        CurrencyOption("INR", "₹", "Indian Rupee"),
        CurrencyOption("EUR", "€", "Euro"),
        CurrencyOption("GBP", "£", "British Pound"),
        CurrencyOption("JPY", "¥", "Japanese Yen"),
        CurrencyOption("CAD", "CA$", "Canadian Dollar"),
        CurrencyOption("AUD", "A$", "Australian Dollar"),
        CurrencyOption("SGD", "S$", "Singapore Dollar"),
        CurrencyOption("CHF", "CHF", "Swiss Franc"),
        CurrencyOption("BRL", "R$", "Brazilian Real"),
        CurrencyOption("MXN", "MX$", "Mexican Peso"),
        CurrencyOption("KRW", "₩", "South Korean Won")
    )

    private val euroCountries = setOf(
        "AT", "BE", "CY", "EE", "FI", "FR", "DE", "GR", "HR", "IE",
        "IT", "LT", "LU", "LV", "MT", "NL", "PT", "SI", "SK", "ES"
    )

    private val euroTimeZones = setOf(
        "Europe/Amsterdam", "Europe/Athens", "Europe/Berlin", "Europe/Bratislava",
        "Europe/Brussels", "Europe/Dublin", "Europe/Helsinki", "Europe/Lisbon",
        "Europe/Ljubljana", "Europe/Luxembourg", "Europe/Madrid", "Europe/Malta",
        "Europe/Nicosia", "Europe/Paris", "Europe/Riga", "Europe/Rome",
        "Europe/Tallinn", "Europe/Vienna", "Europe/Vilnius", "Europe/Zagreb"
    )

    private val zeroDecimalCodes = setOf("JPY", "KRW")

    fun findOption(code: String): CurrencyOption =
        supported.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: supported.first()

    /**
     * Detects the user's preferred currency from timezone first (works even when the phone's
     * system language is English-US), then locale country, falling back cleanly to USD.
     */
    fun detectCurrencyCode(
        locale: Locale = Locale.getDefault(),
        timeZoneId: String = TimeZone.getDefault().id
    ): String {
        val tz = timeZoneId.trim()
        when {
            tz == "Asia/Kolkata" || tz == "Asia/Calcutta" -> return "INR"
            tz == "Europe/London" || tz == "Europe/Belfast" -> return "GBP"
            tz == "Europe/Zurich" -> return "CHF"
            tz in euroTimeZones -> return "EUR"
            tz == "Asia/Tokyo" -> return "JPY"
            tz == "Asia/Seoul" -> return "KRW"
            tz == "Asia/Singapore" -> return "SGD"
            tz == "America/Sao_Paulo" || tz == "America/Fortaleza" || tz == "America/Recife" -> return "BRL"
            tz == "America/Mexico_City" || tz == "America/Monterrey" || tz == "America/Tijuana" -> return "MXN"
            tz.startsWith("Australia/") -> return "AUD"
            tz == "America/Toronto" || tz == "America/Vancouver" || tz == "America/Edmonton" ||
                tz == "America/Winnipeg" || tz == "America/Halifax" -> return "CAD"
        }

        val country = locale.country.uppercase(Locale.ROOT)
        return when {
            country == "IN" -> "INR"
            country == "GB" || country == "UK" -> "GBP"
            country == "CH" -> "CHF"
            country in euroCountries -> "EUR"
            country == "JP" -> "JPY"
            country == "KR" -> "KRW"
            country == "SG" -> "SGD"
            country == "AU" -> "AUD"
            country == "CA" -> "CAD"
            country == "BR" -> "BRL"
            country == "MX" -> "MXN"
            tz.startsWith("Europe/") -> "EUR"
            else -> "USD"
        }
    }

    fun isZeroDecimal(code: String): Boolean = code.uppercase(Locale.ROOT) in zeroDecimalCodes

    fun formatAmount(
        amountUsd: Double,
        targetCode: String,
        rates: Map<String, Double>,
        suffix: String = "",
        locale: Locale = Locale.getDefault()
    ): String {
        val normalized = targetCode.uppercase(Locale.ROOT)
        val hasRate = normalized == "USD" || ((rates[normalized] ?: 0.0) > 0.0)
        val effectiveCode = if (hasRate) normalized else "USD"
        val rate = if (effectiveCode == "USD") 1.0 else (rates[effectiveCode] ?: 1.0)
        val converted = amountUsd * rate

        val formatted = try {
            val formatLocale = when (effectiveCode) {
                "INR" -> Locale("en", "IN")
                "GBP" -> Locale.UK
                "EUR" -> if (locale.country in euroCountries) locale else Locale.GERMANY
                "JPY" -> Locale.JAPAN
                "KRW" -> Locale.KOREA
                "CAD" -> Locale.CANADA
                "AUD" -> Locale("en", "AU")
                "SGD" -> Locale("en", "SG")
                "CHF" -> Locale("de", "CH")
                "BRL" -> Locale("pt", "BR")
                "MXN" -> Locale("es", "MX")
                else -> Locale.US
            }
            val nf = NumberFormat.getCurrencyInstance(formatLocale)
            nf.currency = Currency.getInstance(effectiveCode)
            if (isZeroDecimal(effectiveCode)) {
                nf.maximumFractionDigits = 0
                nf.minimumFractionDigits = 0
            } else {
                nf.maximumFractionDigits = 2
                nf.minimumFractionDigits = 2
            }
            nf.format(converted)
        } catch (_: Exception) {
            val sym = findOption(effectiveCode).symbol
            if (isZeroDecimal(effectiveCode)) "$sym${"%.0f".format(converted)}" else "$sym${"%.2f".format(converted)}"
        }
        return "$formatted$suffix"
    }

    fun encodeRatesJson(rates: Map<String, Double>): String {
        val entries = linkedMapOf("USD" to 1.0)
        rates.forEach { (k, v) ->
            if (v.isFinite() && v > 0.0) {
                entries[k.uppercase(Locale.ROOT)] = v
            }
        }
        return entries.entries.joinToString(prefix = "{", postfix = "}", separator = ",") { (k, v) ->
            "\"$k\":$v"
        }
    }

    fun decodeRatesJson(raw: String?): Map<String, Double> {
        if (raw.isNullOrBlank()) return mapOf("USD" to 1.0)
        return try {
            val map = linkedMapOf("USD" to 1.0)
            val pairRegex = Regex("\"([A-Za-z]{3})\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?)")
            pairRegex.findAll(raw).forEach { match ->
                val k = match.groupValues[1].uppercase(Locale.ROOT)
                val v = match.groupValues[2].toDoubleOrNull() ?: -1.0
                if (v.isFinite() && v > 0.0) {
                    map[k] = v
                }
            }
            map
        } catch (_: Exception) {
            mapOf("USD" to 1.0)
        }
    }

    fun parseFrankfurterRatesResponse(body: String): Map<String, Double>? {
        val ratesIdx = body.indexOf("\"rates\"")
        if (ratesIdx < 0) return null
        val braceStart = body.indexOf('{', ratesIdx)
        val braceEnd = if (braceStart >= 0) body.indexOf('}', braceStart) else -1
        if (braceStart < 0 || braceEnd <= braceStart) return null
        val ratesSlice = body.substring(braceStart, braceEnd + 1)
        val decoded = decodeRatesJson(ratesSlice)
        return if (decoded.size <= 1) null else decoded
    }
}

@Immutable
data class CurrencyState(
    val selectedOverride: String = CurrencyCatalog.AUTO_CODE,
    val detectedCode: String = CurrencyCatalog.detectCurrencyCode(),
    val rates: Map<String, Double> = mapOf("USD" to 1.0),
    val lastFetchedMs: Long = 0L
) {
    val isAuto: Boolean
        get() = selectedOverride.isBlank() || selectedOverride.equals(CurrencyCatalog.AUTO_CODE, ignoreCase = true)

    val requestedCode: String
        get() = if (isAuto) detectedCode else selectedOverride.uppercase(Locale.ROOT)

    val activeCode: String
        get() = if (requestedCode == "USD" || (rates[requestedCode] ?: 0.0) > 0.0) requestedCode else "USD"

    val activeOption: CurrencyOption
        get() = CurrencyCatalog.findOption(activeCode)

    val isFallbackUsd: Boolean
        get() = requestedCode != "USD" && activeCode == "USD"

    fun formatUsd(amountUsd: Double, suffix: String = ""): String =
        CurrencyCatalog.formatAmount(
            amountUsd = amountUsd,
            targetCode = requestedCode,
            rates = rates,
            suffix = suffix
        )
}

object CurrencyRateClient {
    suspend fun fetchLatestUsdRates(): Map<String, Double>? = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(CurrencyCatalog.RATES_ENDPOINT)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode !in 200..299) return@withContext null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            CurrencyCatalog.parseFrankfurterRatesResponse(body)
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }
}

val LocalCurrencyState = staticCompositionLocalOf { CurrencyState() }
val LocalCurrencySetter = staticCompositionLocalOf<(String) -> Unit> { {} }

@Composable
fun CurrencySwitcherDropdown(
    modifier: Modifier = Modifier,
    testTag: String = "currency_switcher_dropdown"
) {
    val currency = LocalCurrencyState.current
    val onSelectCurrency = LocalCurrencySetter.current
    val palette = LocalLasticPalette.current
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = palette.background,
            border = BorderStroke(1.2.dp, palette.border),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(999.dp))
                .clickable { expanded = true }
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Public,
                    contentDescription = "Change currency",
                    tint = palette.accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${currency.activeOption.symbol} ${currency.activeCode}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.heading
                )
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                    tint = palette.secondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            val autoOption = CurrencyCatalog.findOption(currency.detectedCode)
            DropdownMenuItem(
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Auto (${autoOption.symbol} ${autoOption.code})",
                            fontWeight = if (currency.isAuto) FontWeight.Bold else FontWeight.Normal
                        )
                        if (currency.isAuto) {
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = palette.accent, modifier = Modifier.size(16.dp))
                        }
                    }
                },
                onClick = {
                    expanded = false
                    onSelectCurrency(CurrencyCatalog.AUTO_CODE)
                }
            )
            CurrencyCatalog.supported.forEach { opt ->
                val isSelected = !currency.isAuto && currency.selectedOverride.equals(opt.code, ignoreCase = true)
                val available = opt.code == "USD" || (currency.rates[opt.code] ?: 0.0) > 0.0
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${opt.symbol} ${opt.code} — ${opt.label}" + if (!available) " (USD fallback)" else "",
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                            if (isSelected) {
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Filled.Check, contentDescription = "Selected", tint = palette.accent, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelectCurrency(opt.code)
                    }
                )
            }
        }
    }
}
