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
  val hasCompletedOnboarding: Boolean = false,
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
    val bestNumber = extractPanNumber(rawText)
    return ScannedCardDraft(
      number = bestNumber,
    )
  }

  /**
   * Focuses strictly on extracting a Luhn-valid 15/16-digit PAN across inline rows,
   * spaced groups, 8-8 pairs, and stacked 4x4 vertical card grids.
   */
  fun extractPanNumber(rawText: String): String {
    val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
    if (lines.isEmpty()) return ""

    val luhnCandidates = mutableListOf<String>()
    val fallbackCandidates = mutableListOf<String>()

    // 1. Direct per-line 13-16 digit runs (clean digits first, then normalized embossed confusions)
    val panRegex = Regex("""(?<!\d)(?:\d[ \t\-]*){13,16}(?!\d)""")
    for (line in lines) {
      panRegex.findAll(line).forEach { match ->
        val cleaned = match.value.filter(Char::isDigit)
        if (cleaned.length in 13..16) {
          if (isValidLuhn(cleaned)) luhnCandidates.add(cleaned) else fallbackCandidates.add(cleaned)
        }
      }
    }

    // 2. Normalized per-line token runs for metallic/glare digit confusions (strict Luhn check)
    val ocrDigitRunRegex = Regex("""(?<!\w)[0-9OoDdQqIlL|!SBsZGgT]{3,}(?:[\s\-]*[0-9OoDdQqIlL|!SBsZGgT]{3,})*(?!\w)""")
    for (line in lines) {
      ocrDigitRunRegex.findAll(line).forEach { match ->
        val norm = normalizeOcrDigits(match.value)
        if (norm.length in 15..16 && isValidLuhn(norm) && looksLikeCardBin(norm)) {
          luhnCandidates.add(norm)
        }
      }
    }

    // 3. Multi-line reconstruction across joined OCR lines (handles 2x8 & 4x4 vertical cards)
    val joined = lines.joinToString(" ")
    Regex("""\b\d{4}[\s\-]+\d{4}[\s\-]+\d{4}[\s\-]+\d{3,4}\b""")
      .findAll(joined)
      .forEach { m ->
        val digits = m.value.filter(Char::isDigit)
        if (isValidLuhn(digits)) luhnCandidates.add(digits) else fallbackCandidates.add(digits)
      }

    // 4. Token-level 4-digit & 8-digit sliding reconstruction (tolerates 1 intervening noise token like a year)
    val normTokens =
      Regex("""[0-9OoDdQqIlL|!SBsZGgT]{4,8}""")
        .findAll(joined)
        .map { normalizeOcrDigits(it.value) }
        .filter { token -> token.length == 4 || token.length == 8 }
        .toList()

    // Pairwise 8+8 vertical split
    val eightTokens = normTokens.filter { it.length == 8 }
    for (i in eightTokens.indices) {
      for (j in (i + 1) until eightTokens.size) {
        val candidate = eightTokens[i] + eightTokens[j]
        if (isValidLuhn(candidate) && looksLikeCardBin(candidate)) {
          luhnCandidates.add(candidate)
        }
      }
    }

    // Adjacent and skip-1-noise 4x4 combinations across vertical/stacked cards
    val fourTokens = normTokens.filter { it.length == 4 }.take(10)
    if (fourTokens.size >= 4) {
      for (i in 0..(fourTokens.size - 4)) {
        val adj = fourTokens[i] + fourTokens[i + 1] + fourTokens[i + 2] + fourTokens[i + 3]
        if (isValidLuhn(adj) && looksLikeCardBin(adj)) {
          luhnCandidates.add(adj)
        }
      }
      if (luhnCandidates.isEmpty()) {
        for (a in 0 until fourTokens.size - 3) {
          for (b in a + 1 until fourTokens.size - 2) {
            for (c in b + 1 until fourTokens.size - 1) {
              for (d in c + 1 until fourTokens.size) {
                val combined = fourTokens[a] + fourTokens[b] + fourTokens[c] + fourTokens[d]
                if (isValidLuhn(combined) && looksLikeCardBin(combined)) {
                  luhnCandidates.add(combined)
                }
              }
            }
          }
        }
      }
    }

    // 5. Fallback substring scan of all digits concatenated per line or pure-digit vertical lines if glare split groups
    if (luhnCandidates.isEmpty()) {
      val digitHeavyJoined =
        lines
          .filter { line ->
            line.length in 3..24 &&
              !line.contains("/") &&
              line.count { it.isLetter() } <= line.count { it.isDigit() }
          }
          .joinToString("") { normalizeOcrDigits(it) }
      val searchPools = lines.map { normalizeOcrDigits(it) } + digitHeavyJoined
      for (digits in searchPools) {
        if (digits.length in 15..24) {
          for (start in 0..(digits.length - 15)) {
            val len16 = if (start + 16 <= digits.length) digits.substring(start, start + 16) else null
            if (len16 != null && isValidLuhn(len16) && looksLikeCardBin(len16)) {
              luhnCandidates.add(len16)
              break
            }
            val len15 = digits.substring(start, start + 15)
            if ((len15.startsWith("34") || len15.startsWith("37")) && isValidLuhn(len15)) {
              luhnCandidates.add(len15)
              break
            }
          }
        }
      }
    }

    return luhnCandidates.maxByOrNull { it.length }
      ?: fallbackCandidates.maxByOrNull { it.length }
      ?: ""
  }

  private fun looksLikeCardBin(digits: String): Boolean {
    if (digits.length !in 13..16) return false
    return digits.startsWith("34") ||
      digits.startsWith("37") ||
      digits.startsWith("4") ||
      digits.startsWith("5") ||
      digits.startsWith("6") ||
      digits.startsWith("8")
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
          'O', 'o', 'D', 'Q' -> append('0')
          'I', 'l', 'L', '|', '!' -> append('1')
          'Z' -> append('2')
          'S', 's' -> append('5')
          'G' -> append('6')
          'T' -> append('7')
          'B' -> append('8')
          'g', 'q' -> append('9')
        }
      }
    }
}
