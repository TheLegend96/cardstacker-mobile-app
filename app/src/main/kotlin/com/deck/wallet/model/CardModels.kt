package com.deck.wallet.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

enum class CardKind(val label: String) {
  CREDIT("Credit"),
  DEBIT("Debit"),
}

enum class CardNetwork(val label: String) {
  VISA("Visa"),
  MASTERCARD("Mastercard"),
  RUPAY("RuPay"),
  AMEX("Amex"),
  OTHER("Card"),
}

enum class CardFinish(
  val id: String,
  val label: String,
  val baseColor: Color,
  val secondaryColor: Color,
  val accentColor: Color,
  val darkInkOnCard: Boolean = false,
  val goldChip: Boolean = true,
) {
  NAVY_PRISM(
    id = "navy",
    label = "Midnight Navy",
    baseColor = Color(0xFF0B192E),
    secondaryColor = Color(0xFF173154),
    accentColor = Color(0xFF4F89C9),
    goldChip = false,
  ),
  COPPER(
    id = "copper",
    label = "Coral Dusk",
    baseColor = Color(0xFF9C3E1C),
    secondaryColor = Color(0xFFD1602D),
    accentColor = Color(0xFFF09D6C),
    goldChip = true,
  ),
  GOLD(
    id = "gold",
    label = "Champagne Gold",
    baseColor = Color(0xFFB9934C),
    secondaryColor = Color(0xFFE0C382),
    accentColor = Color(0xFFF5E1AF),
    darkInkOnCard = true,
    goldChip = true,
  ),
  EMERALD(
    id = "emerald",
    label = "Emeralde Green",
    baseColor = Color(0xFF0A3327),
    secondaryColor = Color(0xFF155743),
    accentColor = Color(0xFF63B396),
    goldChip = true,
  ),
  COBALT(
    id = "cobalt",
    label = "Sapphiro Blue",
    baseColor = Color(0xFF0A2A5E),
    secondaryColor = Color(0xFF174A94),
    accentColor = Color(0xFF6BA0EA),
    goldChip = false,
  ),
  BURGUNDY(
    id = "burgundy",
    label = "Magnus Wine",
    baseColor = Color(0xFF440B1B),
    secondaryColor = Color(0xFF6E1A32),
    accentColor = Color(0xFFC96880),
    goldChip = true,
  ),
  CRIMSON(
    id = "crimson",
    label = "Ruby Pulse",
    baseColor = Color(0xFF7B1228),
    secondaryColor = Color(0xFFBA2643),
    accentColor = Color(0xFFFF7A90),
    goldChip = false,
  ),
  VIOLET_INK(
    id = "plum",
    label = "Violet Cashback",
    baseColor = Color(0xFF311E4F),
    secondaryColor = Color(0xFF4D3178),
    accentColor = Color(0xFFA086CC),
    goldChip = false,
  ),
  TEAL(
    id = "teal",
    label = "Diners Teal",
    baseColor = Color(0xFF11393E),
    secondaryColor = Color(0xFF1E5D64),
    accentColor = Color(0xFF6BB5BC),
    goldChip = false,
  ),
  OBSIDIAN(
    id = "obsidian",
    label = "Stealth Obsidian",
    baseColor = Color(0xFF151414),
    secondaryColor = Color(0xFF2A2827),
    accentColor = Color(0xFFAD8159),
    goldChip = true,
  ),
  SLATE(
    id = "slate",
    label = "Brushed Graphite",
    baseColor = Color(0xFF23252A),
    secondaryColor = Color(0xFF3A3E46),
    accentColor = Color(0xFF8C93A0),
    goldChip = false,
  ),
  SANDSTONE(
    id = "sandstone",
    label = "Platinum Metal",
    baseColor = Color(0xFFE6DFD4),
    secondaryColor = Color(0xFFD2C8B8),
    accentColor = Color(0xFF8E7B64),
    darkInkOnCard = true,
    goldChip = false,
  ),
}

enum class DeckFilter(val label: String) {
  ALL("All"),
  CREDIT("Credit"),
  DEBIT("Debit"),
}

enum class DeckViewMode {
  STACK,
  LIST,
}

enum class ThemePreference(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
}

@Serializable
data class CardItem(
  val id: String,
  val nickname: String,
  val issuer: String,
  val kind: CardKind,
  val network: CardNetwork,
  val number: String,
  val holderName: String,
  val expiry: String = "",
  val cvv: String = "",
  val finishId: String = CardFinish.OBSIDIAN.id,
  val note: String = "",
  val pinned: Boolean = false,
  val updatedAt: Long = 0L,
) {
  val finish: CardFinish
    get() = CardFinish.entries.firstOrNull { it.id == finishId } ?: CardFinish.OBSIDIAN

  val digitsOnly: String
    get() = number.filter(Char::isDigit)

  val last4: String
    get() = digitsOnly.takeLast(4).padStart(4, '•')

  val hasFullNumber: Boolean
    get() = digitsOnly.length >= 13
}

data class AppSettings(
  val requireBiometric: Boolean = false,
  val maskNumbersByDefault: Boolean = true,
  val autoPipOnDetails: Boolean = true,
  val autoClearClipboard: Boolean = true,
  val blockScreenshots: Boolean = false,
  val viewMode: DeckViewMode = DeckViewMode.STACK,
  val themePreference: ThemePreference = ThemePreference.SYSTEM,
)

data class ScannedCardDraft(
  val number: String = "",
  val expiry: String = "",
  val holderName: String = "",
  val cvv: String = "",
  val nickname: String = "",
  val detectedKind: CardKind? = null,
  val finishId: String? = null,
)

object CardFormatter {
  fun detectNetwork(rawDigits: String): CardNetwork {
    val digits = rawDigits.filter(Char::isDigit)
    if (digits.isEmpty()) return CardNetwork.OTHER
    if (digits.startsWith("4")) return CardNetwork.VISA
    if (digits.startsWith("34") || digits.startsWith("37")) return CardNetwork.AMEX
    val first2 = digits.take(2).toIntOrNull() ?: 0
    val first4 = digits.take(4).toIntOrNull() ?: 0
    if (
      first2 in listOf(60, 65, 81, 82) ||
        digits.startsWith("508") ||
        first4 in 3530..3569 ||
        first4 in 6521..6532
    ) {
      return CardNetwork.RUPAY
    }
    if (first2 in 51..55 || first4 in 2221..2720) return CardNetwork.MASTERCARD
    return CardNetwork.OTHER
  }

  fun isValidLuhn(rawDigits: String): Boolean {
    val digits = rawDigits.filter(Char::isDigit)
    if (digits.length !in 13..19) return false
    if (digits.all { it == digits.first() }) return false
    var sum = 0
    var alternate = false
    for (i in digits.lastIndex downTo 0) {
      var n = digits[i] - '0'
      if (alternate) {
        n *= 2
        if (n > 9) n -= 9
      }
      sum += n
      alternate = !alternate
    }
    return sum % 10 == 0
  }

  fun formatInline(rawDigits: String, network: CardNetwork = detectNetwork(rawDigits)): String {
    val digits = rawDigits.filter(Char::isDigit)
    if (digits.isEmpty()) return ""
    if (digits.length <= 4) return "••••  ••••  ••••  ${digits.padStart(4, '•')}"
    if (network == CardNetwork.AMEX && digits.length == 15) {
      return "${digits.substring(0, 4)}  ${digits.substring(4, 10)}  ${digits.substring(10)}"
    }
    return digits.chunked(4).joinToString("  ")
  }

  fun formatMasked(last4: String): String = "••••  ••••  ••••  ${last4.takeLast(4).padStart(4, '•')}"

  fun formatInputGroups(rawDigits: String, network: CardNetwork = detectNetwork(rawDigits)): String {
    val digits = rawDigits.filter(Char::isDigit).take(16)
    if (digits.isEmpty()) return ""
    if (network == CardNetwork.AMEX && digits.length <= 15) {
      val a = digits.take(4)
      val b = digits.drop(4).take(6)
      val c = digits.drop(10).take(5)
      return listOf(a, b, c).filter { it.isNotEmpty() }.joinToString(" ")
    }
    return digits.chunked(4).joinToString(" ")
  }

  fun formatExpiryInput(raw: String): String {
    val digits = raw.filter(Char::isDigit).take(4)
    return if (digits.length > 2) "${digits.take(2)}/${digits.drop(2)}" else digits
  }

  fun isValidExpiry(expiry: String): Boolean {
    if (expiry.isBlank()) return true
    return Regex("""^(0[1-9]|1[0-2])/\d{2}$""").matches(expiry)
  }

  /**
   * Splits a card number into 4-digit (or Amex 4-6-5) chunks rendered on a single
   * horizontal line inside Android PiP so users can read left-to-right effortlessly.
   */
  fun formatSingleLineGroupsForPip(
    rawDigits: String,
    network: CardNetwork = detectNetwork(rawDigits),
  ): List<String> {
    val digits = rawDigits.filter(Char::isDigit)
    if (digits.length <= 4) {
      return listOf("••••", "••••", "••••", digits.padStart(4, '•'))
    }
    if (network == CardNetwork.AMEX && digits.length == 15) {
      return listOf(
        digits.substring(0, 4),
        digits.substring(4, 10),
        digits.substring(10),
      )
    }
    return digits.chunked(4)
  }

  /**
   * Splits a card number into 2 balanced rows of 4-digit chunks.
   */
  fun formatChunksForPip(
    rawDigits: String,
    network: CardNetwork = detectNetwork(rawDigits),
  ): List<List<String>> {
    val digits = rawDigits.filter(Char::isDigit)
    if (digits.length <= 4) {
      return listOf(listOf("••••", "••••"), listOf("••••", digits.padStart(4, '•')))
    }
    if (network == CardNetwork.AMEX && digits.length == 15) {
      return listOf(
        listOf(digits.substring(0, 4), digits.substring(4, 10)),
        listOf(digits.substring(10)),
      )
    }
    val groups = digits.chunked(4)
    return if (groups.size <= 2) {
      listOf(groups)
    } else {
      val split = (groups.size + 1) / 2
      listOf(groups.take(split), groups.drop(split))
    }
  }

  fun isExpiringSoon(expiry: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (!isValidExpiry(expiry) || expiry.isBlank()) return false
    val parts = expiry.split("/")
    val month = parts.getOrNull(0)?.toIntOrNull() ?: return false
    val year = 2000 + (parts.getOrNull(1)?.toIntOrNull() ?: return false)
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = nowMillis }
    val curYear = cal.get(java.util.Calendar.YEAR)
    val curMonth = cal.get(java.util.Calendar.MONTH) + 1
    val monthsRemaining = (year - curYear) * 12 + (month - curMonth)
    return monthsRemaining in -1..2
  }

  fun parseCardOcrText(rawText: String): ScannedCardDraft {
    val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val candidates = mutableListOf<String>()
    val panRegex = Regex("""(?<!\d)(?:\d[ \t\-]*){13,16}(?!\d)""")
    for (line in lines) {
      panRegex.findAll(line).forEach { match ->
        val cleaned = match.value.filter(Char::isDigit)
        if (cleaned.length in 13..16) candidates.add(cleaned)
      }
    }

    // Reconstruct PANs split across lines / 2x2 grids (common on vertical & flat Indian cards)
    val joined = lines.joinToString(" ")
    val digitRun =
      Regex("""\b\d{4}[\s\-]+\d{4}[\s\-]+\d{4}[\s\-]+\d{3,4}\b""")
        .find(joined)
        ?.value
        ?.filter(Char::isDigit)
    if (digitRun != null) candidates.add(digitRun)

    val fourDigitGroups = Regex("""(?<!\d)\d{4}(?!\d)""").findAll(joined).map { it.value }.toList()
    for (i in 0..(fourDigitGroups.size - 4)) {
      val combined = fourDigitGroups[i] + fourDigitGroups[i + 1] + fourDigitGroups[i + 2] + fourDigitGroups[i + 3]
      if (isValidLuhn(combined)) candidates.add(combined)
    }

    // Also try strict Luhn-verified digit normalization (e.g. 'O' -> '0', 'I' -> '1') on numeric-heavy runs
    val ocrDigitTokenRegex = Regex("""(?<!\w)[0-9OoIl|SBZ]{4}(?:[\s\-]*[0-9OoIl|SBZ]{3,6}){2,3}(?!\w)""")
    for (line in lines) {
      ocrDigitTokenRegex.findAll(line).forEach { match ->
        val normalized = normalizeOcrDigits(match.value)
        if (normalized.length in 13..19 && isValidLuhn(normalized)) {
          candidates.add(normalized)
        }
      }
    }

    val bestNumber =
      candidates.firstOrNull { isValidLuhn(it) }
        ?: candidates.maxByOrNull { it.length }
        ?: Regex("""(?:[*•xX]{2,}[\s\-]*)+(\d{4})\b""").find(rawText)?.groupValues?.getOrNull(1)
        ?: ""

    val expiry = extractBestExpiry(rawText)
    val cvv = extractCvv(rawText)

    val ignoredWords = setOf(
      "VALID", "THRU", "FROM", "EXPIRES", "EXP", "MONTH", "YEAR", "CREDIT", "DEBIT",
      "BANK", "VISA", "MASTERCARD", "RUPAY", "AMEX", "PLATINUM", "SIGNATURE", "CARD",
      "MEMBER", "SINCE", "GOOD", "ELECTRONIC", "USE", "ONLY", "INDIA", "INTERNATIONAL",
      "GLOBAL", "CONTACTLESS", "TITANIUM", "PREMIER", "SELECT", "WORLD", "HDFC",
      "ICICI", "SBI", "HSBC", "AXIS", "KOTAK", "IDFC", "FEDERAL",
    )
    val holder =
      lines
        .filter { line ->
          line.length in 4..32 &&
            line.none(Char::isDigit) &&
            Regex("""^[A-Za-z][A-Za-z .'-]+$""").matches(line) &&
            line.uppercase().split(" ").none { it in ignoredWords }
        }
        .maxByOrNull { it.count { ch -> ch == ' ' } * 10 + it.length }
        .orEmpty()

    val nickname = detectCardNickname(rawText)
    val upper = rawText.uppercase()
    val detectedKind =
      when {
        Regex("""\bDEBIT\b""").containsMatchIn(upper) -> CardKind.DEBIT
        Regex("""\bCREDIT\b""").containsMatchIn(upper) -> CardKind.CREDIT
        else -> null
      }

    return ScannedCardDraft(
      number = bestNumber,
      expiry = expiry,
      holderName = holder,
      cvv = cvv,
      nickname = nickname,
      detectedKind = detectedKind,
    )
  }

  private fun extractCvv(rawText: String): String {
    val labeled = Regex("""(?i)\b(?:CVV|CVC|CID|CSC)\b[\s:#\-]*(\d{3,4})\b""").find(rawText)
    return labeled?.groupValues?.getOrNull(1).orEmpty()
  }

  fun detectCardNickname(rawText: String): String {
    val upper = rawText.uppercase()
    return when {
      upper.contains("SWIGGY") -> "Swiggy HDFC"
      upper.contains("INFINIA") -> "HDFC Infinia"
      upper.contains("MILLENNIA") -> "HDFC Millennia"
      upper.contains("REGALIA") && upper.contains("GOLD") -> "HDFC Regalia Gold"
      upper.contains("REGALIA") -> "HDFC Regalia"
      upper.contains("DINERS") -> "HDFC Diners"
      upper.contains("EMERALDE") -> "ICICI Emeralde"
      upper.contains("SAPPHIRO") -> "ICICI Sapphiro"
      upper.contains("RUBYX") -> "ICICI Rubyx"
      upper.contains("CORAL") -> "ICICI Coral"
      upper.contains("AMAZON") -> "Amazon Pay ICICI"
      upper.contains("CASHBACK") && upper.contains("SBI") -> "SBI Cashback"
      upper.contains("MAGNUS") -> "Axis Magnus"
      upper.contains("FLIPKART") && upper.contains("AXIS") -> "Flipkart Axis"
      upper.contains("AIRTEL") && upper.contains("AXIS") -> "Airtel Axis"
      upper.contains("ACE") && upper.contains("AXIS") -> "Axis Ace"
      upper.contains("SCAPIA") -> "Scapia Federal"
      upper.contains("ONECARD") || upper.contains("ONE CARD") -> "OneCard"
      upper.contains("TATA NEU") -> "Tata Neu"
      upper.contains("HSBC") && upper.contains("PREMIER") -> "HSBC Premier"
      upper.contains("HSBC") -> "HSBC"
      upper.contains("IDFC") -> "IDFC FIRST"
      upper.contains("AMERICAN EXPRESS") || upper.contains("AMEX") -> "American Express"
      upper.contains("HDFC") -> "HDFC Bank"
      upper.contains("ICICI") -> "ICICI Bank"
      upper.contains("SBI") -> "SBI Card"
      upper.contains("AXIS") -> "Axis Bank"
      upper.contains("KOTAK") -> "Kotak"
      upper.contains("FEDERAL") -> "Federal Bank"
      upper.contains("INDUSIND") -> "IndusInd"
      upper.contains("YES BANK") -> "YES Bank"
      else -> ""
    }
  }

  /**
   * Maps sampled RGB card interior pixels (plus optional OCR brand hints) to the closest
   * CardFinish palette using HSV + luminance clustering.
   */
  fun matchFinishFromRgbSamples(rgbPixels: List<Int>, ocrText: String = ""): CardFinish {
    val upper = ocrText.uppercase()
    val brandHint: CardFinish? =
      when {
        upper.contains("SWIGGY") -> CardFinish.COPPER
        upper.contains("INFINIA") -> CardFinish.NAVY_PRISM
        upper.contains("REGALIA") && upper.contains("GOLD") -> CardFinish.GOLD
        upper.contains("EMERALDE") -> CardFinish.EMERALD
        upper.contains("SAPPHIRO") -> CardFinish.COBALT
        upper.contains("MAGNUS") -> CardFinish.BURGUNDY
        upper.contains("CASHBACK") && upper.contains("SBI") -> CardFinish.VIOLET_INK
        else -> null
      }

    if (rgbPixels.isEmpty()) return brandHint ?: CardFinish.NAVY_PRISM

    data class HsvSample(val h: Float, val s: Float, val v: Float)

    val samples =
      rgbPixels.map { argb ->
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val maxC = maxOf(r, g, b)
        val minC = minOf(r, g, b)
        val delta = maxC - minC
        val s = if (maxC == 0f) 0f else delta / maxC
        val h =
          when {
            delta == 0f -> 0f
            maxC == r -> 60f * (((g - b) / delta) % 6f)
            maxC == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
          }.let { if (it < 0f) it + 360f else it }
        HsvSample(h, s, maxC)
      }

    // Filter out pure paper/specular glare highlights unless the card itself is bright platinum
    val nonGlare = samples.filterNot { it.v > 0.94f && it.s < 0.12f }
    val working = if (nonGlare.size >= samples.size / 3) nonGlare else samples
    val chromatic = working.filter { it.s >= 0.22f && it.v >= 0.15f }

    if (chromatic.size < working.size * 0.28f) {
      val avgV = working.map { it.v }.average().toFloat()
      val achromaticFinish =
        when {
          avgV >= 0.62f -> CardFinish.SANDSTONE
          avgV >= 0.23f -> CardFinish.SLATE
          else -> CardFinish.OBSIDIAN
        }
      return if (achromaticFinish == CardFinish.OBSIDIAN && brandHint != null) brandHint else achromaticFinish
    }

    // Circular mean hue + median saturation/value of chromatic pixels
    var sinSum = 0.0
    var cosSum = 0.0
    for (sample in chromatic) {
      val rad = Math.toRadians(sample.h.toDouble())
      sinSum += kotlin.math.sin(rad)
      cosSum += kotlin.math.cos(rad)
    }
    var meanHue = Math.toDegrees(kotlin.math.atan2(sinSum, cosSum)).toFloat()
    if (meanHue < 0f) meanHue += 360f
    val avgV = chromatic.map { it.v }.average().toFloat()

    return when {
      meanHue in 8f..35f -> CardFinish.COPPER
      meanHue in 35f..58f -> CardFinish.GOLD
      meanHue in 58f..162f -> CardFinish.EMERALD
      meanHue in 162f..198f -> CardFinish.TEAL
      meanHue in 198f..246f -> if (avgV < 0.34f) CardFinish.NAVY_PRISM else CardFinish.COBALT
      meanHue in 246f..312f -> CardFinish.VIOLET_INK
      else -> if (avgV < 0.44f) CardFinish.BURGUNDY else CardFinish.CRIMSON
    }
  }

  private fun normalizeOcrDigits(token: String): String =
    buildString {
      for (ch in token) {
        when (ch) {
          in '0'..'9' -> append(ch)
          'O', 'o' -> append('0')
          'I', 'l', '|' -> append('1')
          'Z' -> append('2')
          'S' -> append('5')
          'B' -> append('8')
        }
      }
    }

  private fun extractBestExpiry(rawText: String): String {
    val expiryRegex = Regex("""\b(0[1-9]|1[0-2])\s*[/\-]\s*(?:20)?(\d{2})\b""")
    val matches = expiryRegex.findAll(rawText).toList()
    if (matches.isEmpty()) return ""
    val upper = rawText.uppercase()
    val preferred =
      matches.lastOrNull { m ->
        val prefix = upper.substring((m.range.first - 20).coerceAtLeast(0), m.range.first)
        prefix.contains("THRU") || prefix.contains("EXP") || prefix.contains("END") || prefix.contains("TO")
      }
    val chosen =
      preferred
        ?: matches.maxByOrNull { m ->
          val yy = m.groupValues[2].toIntOrNull() ?: 0
          val mm = m.groupValues[1].toIntOrNull() ?: 0
          yy * 100 + mm
        }
    return chosen?.let { "${it.groupValues[1]}/${it.groupValues[2]}" }.orEmpty()
  }
}

object SampleCards {
  fun createStarterDeck(): List<CardItem> {
    val now = System.currentTimeMillis()
    return listOf(
      CardItem(
        id = "sample-infinia",
        nickname = "HDFC Infinia",
        issuer = "HDFC Bank",
        kind = CardKind.CREDIT,
        network = CardNetwork.VISA,
        number = "4532891044216995",
        holderName = "Pruthviraj Mane",
        expiry = "08/29",
        cvv = "418",
        finishId = CardFinish.NAVY_PRISM.id,
        note = "Travel & lounges",
        updatedAt = now,
      ),
      CardItem(
        id = "sample-swiggy",
        nickname = "Swiggy HDFC",
        issuer = "HDFC Bank",
        kind = CardKind.CREDIT,
        network = CardNetwork.MASTERCARD,
        number = "5412780422190832",
        holderName = "Pruthviraj Mane",
        expiry = "11/28",
        cvv = "762",
        finishId = CardFinish.COPPER.id,
        note = "Food & online",
        updatedAt = now - 1000,
      ),
      CardItem(
        id = "sample-hsbc",
        nickname = "HSBC Premier",
        issuer = "HSBC",
        kind = CardKind.CREDIT,
        network = CardNetwork.MASTERCARD,
        number = "5291340081144216",
        holderName = "Pruthviraj Mane",
        expiry = "04/30",
        cvv = "905",
        finishId = CardFinish.SLATE.id,
        note = "Zero forex",
        updatedAt = now - 2000,
      ),
      CardItem(
        id = "sample-idfc",
        nickname = "IDFC FIRST",
        issuer = "IDFC FIRST Bank",
        kind = CardKind.DEBIT,
        network = CardNetwork.VISA,
        number = "4147209188307024",
        holderName = "Pruthviraj Mane",
        expiry = "06/29",
        cvv = "234",
        finishId = CardFinish.BURGUNDY.id,
        note = "Salary account",
        updatedAt = now - 3000,
      ),
      CardItem(
        id = "sample-emeralde",
        nickname = "ICICI Emeralde",
        issuer = "ICICI Bank",
        kind = CardKind.CREDIT,
        network = CardNetwork.VISA,
        number = "4386510299471560",
        holderName = "Pruthviraj Mane",
        expiry = "09/29",
        cvv = "641",
        finishId = CardFinish.EMERALD.id,
        note = "Primary bills",
        updatedAt = now - 4000,
      ),
      CardItem(
        id = "sample-cashback",
        nickname = "SBI Cashback",
        issuer = "State Bank of India",
        kind = CardKind.CREDIT,
        network = CardNetwork.VISA,
        number = "4716902311584281",
        holderName = "Pruthviraj Mane",
        expiry = "02/28",
        cvv = "519",
        finishId = CardFinish.VIOLET_INK.id,
        note = "Online 5% back",
        updatedAt = now - 5000,
      ),
      CardItem(
        id = "sample-yes",
        nickname = "YES Bank Select",
        issuer = "YES Bank",
        kind = CardKind.DEBIT,
        network = CardNetwork.MASTERCARD,
        number = "5521940072319802",
        holderName = "Pruthviraj Mane",
        expiry = "12/28",
        cvv = "387",
        finishId = CardFinish.COBALT.id,
        updatedAt = now - 6000,
      ),
      CardItem(
        id = "sample-federal",
        nickname = "Federal Titanium",
        issuer = "Federal Bank",
        kind = CardKind.DEBIT,
        network = CardNetwork.RUPAY,
        number = "6070941288036148",
        holderName = "Pruthviraj Mane",
        expiry = "05/29",
        cvv = "814",
        finishId = CardFinish.SANDSTONE.id,
        note = "UPI & ATM",
        updatedAt = now - 7000,
      ),
    )
  }
}
