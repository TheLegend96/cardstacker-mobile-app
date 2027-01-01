package com.deck.wallet.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

enum class WalletRegion(
  val label: String,
  val subtitle: String,
  val shortCode: String,
) {
  AUTO("Auto (from phone)", "Matches your device region", "Auto"),
  US("United States", "Debit · Routing number · Chase / Amex", "US"),
  UK("United Kingdom", "Debit · Sort code · Monzo / HSBC", "UK"),
  EUROPE("Europe & Global", "Debit · IBAN / BIC · Revolut / Wise", "Global"),
  INDIA("India", "Savings · IFSC code · HDFC / ICICI", "India");

  fun resolveEffectiveRegion(): WalletRegion {
    if (this != AUTO) return this
    return when (java.util.Locale.getDefault().country.uppercase()) {
      "IN" -> INDIA
      "GB" -> UK
      "US" -> US
      else -> EUROPE
    }
  }

  val debitLabel: String
    get() = if (resolveEffectiveRegion() == INDIA) "Savings" else "Debit"

  val cardNamePlaceholder: String
    get() =
      when (resolveEffectiveRegion()) {
        INDIA -> "e.g. HDFC Infinia"
        US -> "e.g. Chase Sapphire"
        UK -> "e.g. Monzo Max"
        else -> "e.g. Revolut Metal"
      }

  val defaultRoutingFormat: BankRoutingFormat
    get() =
      when (resolveEffectiveRegion()) {
        INDIA -> BankRoutingFormat.IFSC
        UK -> BankRoutingFormat.SORT_CODE
        US -> BankRoutingFormat.ROUTING
        else -> BankRoutingFormat.IBAN
      }

  val preferredNetworks: List<CardNetwork>
    get() =
      when (resolveEffectiveRegion()) {
        INDIA ->
          listOf(
            CardNetwork.VISA,
            CardNetwork.MASTERCARD,
            CardNetwork.RUPAY,
            CardNetwork.AMEX,
            CardNetwork.DINERS,
            CardNetwork.DISCOVER,
            CardNetwork.JCB,
            CardNetwork.UNIONPAY,
          )
        US ->
          listOf(
            CardNetwork.VISA,
            CardNetwork.MASTERCARD,
            CardNetwork.AMEX,
            CardNetwork.DISCOVER,
            CardNetwork.DINERS,
            CardNetwork.JCB,
            CardNetwork.UNIONPAY,
            CardNetwork.RUPAY,
          )
        UK, EUROPE, AUTO ->
          listOf(
            CardNetwork.VISA,
            CardNetwork.MASTERCARD,
            CardNetwork.AMEX,
            CardNetwork.DISCOVER,
            CardNetwork.DINERS,
            CardNetwork.JCB,
            CardNetwork.UNIONPAY,
            CardNetwork.RUPAY,
          )
      }
}

enum class BankRoutingFormat(
  val label: String,
  val shortLabel: String,
  val placeholder: String,
  val validationMessage: String,
) {
  SORT_CODE(
    label = "Sort code",
    shortLabel = "Sort code",
    placeholder = "Optional · e.g. 04-00-04",
    validationMessage = "Enter a valid 6-digit sort code (e.g. 04-00-04).",
  ),
  ROUTING(
    label = "Routing number",
    shortLabel = "Routing no.",
    placeholder = "Optional · e.g. 021000021",
    validationMessage = "Enter a valid 9-digit routing number.",
  ),
  IBAN(
    label = "IBAN / BIC",
    shortLabel = "IBAN / BIC",
    placeholder = "Optional · e.g. GB29 NWBK...",
    validationMessage = "Enter a valid IBAN or BIC (6–34 characters).",
  ),
  IFSC(
    label = "IFSC code",
    shortLabel = "IFSC code",
    placeholder = "Optional · e.g. HDFC0001234",
    validationMessage = "Enter a valid 11-character IFSC code (e.g. HDFC0001234).",
  ),
}

enum class CardKind(val label: String) {
  CREDIT("Credit"),
  DEBIT("Debit"),
}

fun CardKind.displayLabel(region: WalletRegion): String =
  if (this == CardKind.DEBIT) region.debitLabel else label

enum class CardNetwork(val label: String) {
  VISA("Visa"),
  MASTERCARD("Mastercard"),
  AMEX("Amex"),
  DISCOVER("Discover"),
  RUPAY("RuPay"),
  DINERS("Diners"),
  JCB("JCB"),
  UNIONPAY("UnionPay"),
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
  ROSE_QUARTZ(
    id = "rose",
    label = "Rose Titanium",
    baseColor = Color(0xFFB57C73),
    secondaryColor = Color(0xFFE5BFB6),
    accentColor = Color(0xFF6B3E37),
    darkInkOnCard = true,
    goldChip = true,
  ),
  ARCTIC_ICE(
    id = "arctic",
    label = "Glacier Silver",
    baseColor = Color(0xFFB9C9DA),
    secondaryColor = Color(0xFFE5EEF6),
    accentColor = Color(0xFF536B84),
    darkInkOnCard = true,
    goldChip = false,
  ),
  MIDNIGHT_CARBON(
    id = "carbon",
    label = "Carbon Bronze",
    baseColor = Color(0xFF0E0F12),
    secondaryColor = Color(0xFF1F1B18),
    accentColor = Color(0xFFD7A86E),
    goldChip = true,
  ),
  FOREST_BRONZE(
    id = "jade",
    label = "British Racing",
    baseColor = Color(0xFF12231B),
    secondaryColor = Color(0xFF233F31),
    accentColor = Color(0xFFB5C99A),
    goldChip = true,
  ),
}

enum class EmvChipTone {
  GOLD,
  PLATINUM,
  TITANIUM,
}

val CardFinish.emvChipTone: EmvChipTone
  get() =
    when (this) {
      CardFinish.GOLD,
      CardFinish.SANDSTONE,
      CardFinish.ARCTIC_ICE,
      CardFinish.ROSE_QUARTZ -> EmvChipTone.TITANIUM
      CardFinish.NAVY_PRISM,
      CardFinish.COBALT,
      CardFinish.CRIMSON,
      CardFinish.VIOLET_INK,
      CardFinish.TEAL,
      CardFinish.SLATE -> EmvChipTone.PLATINUM
      CardFinish.COPPER,
      CardFinish.EMERALD,
      CardFinish.BURGUNDY,
      CardFinish.OBSIDIAN,
      CardFinish.MIDNIGHT_CARBON,
      CardFinish.FOREST_BRONZE -> EmvChipTone.GOLD
    }

enum class CardPattern(
  val id: String,
  val label: String,
) {
  SMOOTH("smooth", "Smooth"),
  PRISM("prism", "Prism"),
  DIAGONAL("diagonal", "Brushed"),
  PINSTRIPE("pinstripe", "Fluted"),
  WAVES("waves", "Contour"),
  ORBIT("orbit", "Orbit"),
  CARBON("carbon", "Carbon"),
  SLASH("slash", "Horizon"),
}

val CardFinish.defaultPattern: CardPattern
  get() =
    when (this) {
      CardFinish.NAVY_PRISM -> CardPattern.PRISM
      CardFinish.SLATE -> CardPattern.DIAGONAL
      CardFinish.SANDSTONE -> CardPattern.PINSTRIPE
      CardFinish.OBSIDIAN -> CardPattern.SLASH
      CardFinish.MIDNIGHT_CARBON -> CardPattern.CARBON
      CardFinish.ARCTIC_ICE -> CardPattern.ORBIT
      CardFinish.ROSE_QUARTZ, CardFinish.FOREST_BRONZE -> CardPattern.WAVES
      else -> CardPattern.SMOOTH
    }

enum class DeckFilter(val label: String) {
  ALL("All"),
  CREDIT("Credit"),
  DEBIT("Debit"),
}

fun DeckFilter.displayLabel(region: WalletRegion): String =
  if (this == DeckFilter.DEBIT) region.debitLabel else label

enum class DeckViewMode(val label: String) {
  STACK("Stack"),
  GRID("Grid"),
  LIST("List"),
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
  val patternId: String? = null,
  val customFrontImageId: String? = null,
  val backFinishId: String? = null,
  val customBackColorArgb: Long? = null,
  val note: String = "",
  val accountNumber: String = "",
  val ifscCode: String = "",
  val bankRoutingFormat: String? = null,
  val pinned: Boolean = false,
  val updatedAt: Long = 0L,
) {
  val finish: CardFinish
    get() = CardFinish.entries.firstOrNull { it.id == finishId } ?: CardFinish.OBSIDIAN

  val backFinish: CardFinish
    get() = CardFinish.entries.firstOrNull { it.id == backFinishId } ?: finish

  val pattern: CardPattern
    get() = CardPattern.entries.firstOrNull { it.id == patternId } ?: finish.defaultPattern

  fun resolvedRoutingFormat(region: WalletRegion): BankRoutingFormat {
    val explicit = BankRoutingFormat.entries.firstOrNull { it.name == bankRoutingFormat }
    if (explicit != null) return explicit
    val cleanCode = ifscCode.trim().uppercase()
    if (cleanCode.isNotEmpty()) {
      return when {
        cleanCode.contains('-') && cleanCode.filter(Char::isDigit).length == 6 -> BankRoutingFormat.SORT_CODE
        Regex("""^[A-Z]{4}0[A-Z0-9]{6}$""").matches(cleanCode) -> BankRoutingFormat.IFSC
        cleanCode.all(Char::isDigit) && cleanCode.length == 9 -> BankRoutingFormat.ROUTING
        cleanCode.all(Char::isDigit) && cleanCode.length == 6 -> BankRoutingFormat.SORT_CODE
        cleanCode.length > 11 -> BankRoutingFormat.IBAN
        else -> region.defaultRoutingFormat
      }
    }
    return region.defaultRoutingFormat
  }

  fun resolveBackAppearance(): CardBackAppearance =
    resolveCardBackAppearance(
      finish = backFinish,
      customBackColorArgb = customBackColorArgb,
    )

  val hasBankDetails: Boolean
    get() = kind == CardKind.DEBIT && (accountNumber.isNotBlank() || ifscCode.isNotBlank())

  val digitsOnly: String
    get() = number.filter(Char::isDigit)

  val last4: String
    get() = digitsOnly.takeLast(4).padStart(4, '•')

  val hasFullNumber: Boolean
    get() = digitsOnly.length >= 13
}

/** Resolved brushed metallic surface colors for the back of a card and PiP card. */
data class CardBackAppearance(
  val baseColor: Color,
  val secondaryColor: Color,
  val accentColor: Color,
  val darkInkOnCard: Boolean,
  val presetFinish: CardFinish,
  val isCustomColor: Boolean,
)

fun resolveCardBackAppearance(
  finish: CardFinish,
  customBackColorArgb: Long?,
): CardBackAppearance {
  if (customBackColorArgb != null) {
    val base = Color(customBackColorArgb)
    val luminance = 0.299f * base.red + 0.587f * base.green + 0.114f * base.blue
    val darkInk = luminance > 0.54f
    val secondary =
      if (darkInk) {
        Color(
          red = (base.red * 0.90f).coerceIn(0f, 1f),
          green = (base.green * 0.90f).coerceIn(0f, 1f),
          blue = (base.blue * 0.90f).coerceIn(0f, 1f),
        )
      } else {
        Color(
          red = (base.red + (1f - base.red) * 0.16f).coerceIn(0f, 1f),
          green = (base.green + (1f - base.green) * 0.16f).coerceIn(0f, 1f),
          blue = (base.blue + (1f - base.blue) * 0.16f).coerceIn(0f, 1f),
        )
      }
    val accent =
      if (darkInk) {
        Color(
          red = (base.red * 0.70f).coerceIn(0f, 1f),
          green = (base.green * 0.70f).coerceIn(0f, 1f),
          blue = (base.blue * 0.70f).coerceIn(0f, 1f),
        )
      } else {
        Color(
          red = (base.red + (1f - base.red) * 0.34f).coerceIn(0f, 1f),
          green = (base.green + (1f - base.green) * 0.34f).coerceIn(0f, 1f),
          blue = (base.blue + (1f - base.blue) * 0.34f).coerceIn(0f, 1f),
        )
      }
    return CardBackAppearance(
      baseColor = base,
      secondaryColor = secondary,
      accentColor = accent,
      darkInkOnCard = darkInk,
      presetFinish = finish,
      isCustomColor = true,
    )
  }
  return CardBackAppearance(
    baseColor = finish.baseColor,
    secondaryColor = finish.secondaryColor,
    accentColor = finish.accentColor,
    darkInkOnCard = finish.darkInkOnCard || finish == CardFinish.COPPER,
    presetFinish = finish,
    isCustomColor = false,
  )
}

data class AppSettings(
  val requireBiometric: Boolean = true,
  val maskNumbersByDefault: Boolean = true,
  val autoPipOnDetails: Boolean = true,
  val autoClearClipboard: Boolean = true,
  val blockScreenshots: Boolean = false,
  val hasCompletedOnboarding: Boolean = false,
  val viewMode: DeckViewMode = DeckViewMode.STACK,
  val themePreference: ThemePreference = ThemePreference.SYSTEM,
  val enableHaptics: Boolean = true,
  val enableSoundEffects: Boolean = false,
  val region: WalletRegion = WalletRegion.AUTO,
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
  fun detectNetwork(
    rawDigits: String,
    region: WalletRegion = WalletRegion.AUTO,
  ): CardNetwork {
    val digits = rawDigits.filter(Char::isDigit)
    if (digits.isEmpty()) return CardNetwork.OTHER
    if (digits.startsWith("4")) return CardNetwork.VISA
    if (digits.startsWith("34") || digits.startsWith("37")) return CardNetwork.AMEX

    val first2 = digits.take(2).toIntOrNull() ?: 0
    val first3 = digits.take(3).toIntOrNull() ?: 0
    val first4 = digits.take(4).toIntOrNull() ?: 0
    val first6 = digits.take(6).toIntOrNull() ?: 0
    val effectiveRegion = region.resolveEffectiveRegion()

    if (first3 in 300..305 || first4 == 3095 || first2 == 36 || first2 in 38..39) {
      return CardNetwork.DINERS
    }
    if (first4 in 3528..3589) {
      return if (effectiveRegion == WalletRegion.INDIA && first4 in 3530..3569) {
        CardNetwork.RUPAY
      } else {
        CardNetwork.JCB
      }
    }
    if (first4 == 6011 || first3 in 644..649 || first6 in 622126..622925) {
      return CardNetwork.DISCOVER
    }
    if (first4 in 6521..6532 || digits.startsWith("508") || first2 == 81 || first2 == 82) {
      return CardNetwork.RUPAY
    }
    if (first2 == 60) {
      return CardNetwork.RUPAY
    }
    if (first2 == 65) {
      return if (effectiveRegion == WalletRegion.INDIA) CardNetwork.RUPAY else CardNetwork.DISCOVER
    }
    if (first2 == 62) {
      return CardNetwork.UNIONPAY
    }
    if (first2 in 51..55 || first4 in 2221..2720) return CardNetwork.MASTERCARD
    return CardNetwork.OTHER
  }

  fun minDigitsForNetwork(network: CardNetwork): Int =
    when (network) {
      CardNetwork.AMEX -> 15
      CardNetwork.DINERS -> 14
      else -> 16
    }

  fun maxDigitsForNetwork(network: CardNetwork): Int =
    when (network) {
      CardNetwork.AMEX -> 15
      CardNetwork.DINERS -> 14
      CardNetwork.UNIONPAY -> 19
      else -> 16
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
    if (network == CardNetwork.DINERS && digits.length == 14) {
      return "${digits.substring(0, 4)}  ${digits.substring(4, 10)}  ${digits.substring(10)}"
    }
    return digits.chunked(4).joinToString("  ")
  }

  fun formatMasked(last4: String): String = "••••  ••••  ••••  ${last4.takeLast(4).padStart(4, '•')}"

  fun formatInputGroups(rawDigits: String, network: CardNetwork = detectNetwork(rawDigits)): String {
    val maxLen = maxDigitsForNetwork(network)
    val digits = rawDigits.filter(Char::isDigit).take(maxLen)
    if (digits.isEmpty()) return ""
    if (network == CardNetwork.AMEX && digits.length <= 15) {
      val a = digits.take(4)
      val b = digits.drop(4).take(6)
      val c = digits.drop(10).take(5)
      return listOf(a, b, c).filter { it.isNotEmpty() }.joinToString(" ")
    }
    if (network == CardNetwork.DINERS && digits.length <= 14) {
      val a = digits.take(4)
      val b = digits.drop(4).take(6)
      val c = digits.drop(10).take(4)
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

  fun cleanAccountDigits(raw: String): String =
    raw.uppercase().filter { it.isLetterOrDigit() }.take(34)

  fun formatAccountNumber(rawValue: String): String {
    val clean = rawValue.uppercase().filter { it.isLetterOrDigit() }
    if (clean.isEmpty()) return ""
    return clean.chunked(4).joinToString(" ")
  }

  fun cleanIfsc(raw: String): String = raw.uppercase().filter { it.isLetterOrDigit() }.take(11)

  fun isValidIfsc(ifsc: String): Boolean {
    if (ifsc.isBlank()) return true
    return Regex("""^[A-Z]{4}0[A-Z0-9]{6}$""").matches(ifsc.trim().uppercase())
  }

  fun cleanRoutingCode(raw: String, format: BankRoutingFormat): String =
    when (format) {
      BankRoutingFormat.IFSC -> raw.uppercase().filter { it.isLetterOrDigit() }.take(11)
      BankRoutingFormat.ROUTING -> raw.filter(Char::isDigit).take(9)
      BankRoutingFormat.SORT_CODE -> {
        val digits = raw.filter(Char::isDigit).take(6)
        digits.chunked(2).joinToString("-")
      }
      BankRoutingFormat.IBAN -> raw.uppercase().filter { it.isLetterOrDigit() }.take(34)
    }

  fun formatRoutingDisplay(raw: String, format: BankRoutingFormat): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    return when (format) {
      BankRoutingFormat.SORT_CODE -> {
        val digits = trimmed.filter(Char::isDigit).take(6)
        if (digits.length == 6) digits.chunked(2).joinToString("-") else trimmed
      }
      BankRoutingFormat.IBAN -> trimmed.uppercase().filter { it.isLetterOrDigit() }.chunked(4).joinToString(" ")
      BankRoutingFormat.IFSC, BankRoutingFormat.ROUTING -> trimmed.uppercase()
    }
  }

  fun isValidRoutingCode(code: String, format: BankRoutingFormat): Boolean {
    val trimmed = code.trim().uppercase()
    if (trimmed.isEmpty()) return true
    return when (format) {
      BankRoutingFormat.IFSC -> Regex("""^[A-Z]{4}0[A-Z0-9]{6}$""").matches(trimmed)
      BankRoutingFormat.SORT_CODE -> trimmed.filter(Char::isDigit).length == 6
      BankRoutingFormat.ROUTING -> trimmed.all(Char::isDigit) && trimmed.length == 9
      BankRoutingFormat.IBAN -> trimmed.filter { it.isLetterOrDigit() }.length in 6..34
    }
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
    if (network == CardNetwork.DINERS && digits.length == 14) {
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
    if ((network == CardNetwork.AMEX && digits.length == 15) ||
      (network == CardNetwork.DINERS && digits.length == 14)
    ) {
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
    val bestExpiry = extractExpiryDate(rawText)
    val bestCvv = extractCvv(rawText, bestNumber)
    return ScannedCardDraft(
      number = bestNumber,
      expiry = bestExpiry,
      cvv = bestCvv,
    )
  }

  /**
   * Extracts card expiry in MM/YY format, preferring explicit expiry labels
   * (VALID THRU / EXP / GOOD THRU) and skipping VALID FROM / MEMBER SINCE dates.
   * When multiple unlabeled dates appear, selects the latest plausible expiry date.
   */
  fun extractExpiryDate(rawText: String): String {
    val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
    if (lines.isEmpty()) return ""

    val expiryLabelRegex = Regex("""\b(EXP|EXPIRES|EXPIRY|THRU|THROUGH|UNTIL|END|GOOD\s*THRU|VALID\s*THRU|VALID\s*UNTIL)\b""", RegexOption.IGNORE_CASE)
    val issueLabelRegex = Regex("""\b(FROM|SINCE|ISSUED|MEMBER\s*SINCE|VALID\s*FROM)\b""", RegexOption.IGNORE_CASE)
    val dateRegex = Regex("""(?<!\d)([0-1Oo]?\d)\s*[/\-]\s*(20)?([2-4]\d)(?!\d)""")

    fun parseCandidate(match: MatchResult): Pair<String, Int>? {
      val monthStr = normalizeOcrDigits(match.groupValues[1]).padStart(2, '0')
      val month = monthStr.toIntOrNull() ?: return null
      if (month !in 1..12) return null
      val year2Str = normalizeOcrDigits(match.groupValues[3])
      val year2 = year2Str.toIntOrNull() ?: return null
      if (year2 !in 20..49) return null
      return "$monthStr/$year2Str" to (year2 * 12 + month)
    }

    val labeled = mutableListOf<Pair<String, Int>>()
    val unlabeled = mutableListOf<Pair<String, Int>>()

    for (i in lines.indices) {
      val line = lines[i]
      val prevLine = lines.getOrNull(i - 1).orEmpty()
      val hasExpiryLabel = expiryLabelRegex.containsMatchIn(line)
      val hasIssueLabel = issueLabelRegex.containsMatchIn(line) && !hasExpiryLabel
      val prevHasExpiryLabel = expiryLabelRegex.containsMatchIn(prevLine)
      val prevHasIssueLabel = issueLabelRegex.containsMatchIn(prevLine) && !prevHasExpiryLabel

      val matches = dateRegex.findAll(line).toList()
      if (matches.isEmpty()) continue

      if (hasExpiryLabel) {
        // If line contains both "FROM 08/24 THRU 08/29", take the date after the expiry label first
        val labelEnd = expiryLabelRegex.findAll(line).lastOrNull()?.range?.last ?: 0
        val afterLabel = matches.filter { it.range.first >= labelEnd }.mapNotNull(::parseCandidate)
        val picked = afterLabel.ifEmpty { matches.mapNotNull(::parseCandidate) }
        labeled.addAll(picked)
      } else if (!hasIssueLabel && prevHasExpiryLabel && !prevHasIssueLabel) {
        labeled.addAll(matches.mapNotNull(::parseCandidate))
      } else if (!hasIssueLabel) {
        val plausible = matches.mapNotNull(::parseCandidate).filter { (_, score) ->
          val yr = (score - 1) / 12
          yr in 24..45
        }
        unlabeled.addAll(plausible)
      }
    }

    return labeled.maxByOrNull { it.second }?.first
      ?: unlabeled.maxByOrNull { it.second }?.first
      ?: ""
  }

  /**
   * Conservatively extracts a 3-digit (or 4-digit Amex) CVV/CVC only when explicitly
   * labeled or appearing as an isolated 3-digit token that cannot be a PAN chunk,
   * phone number prefix, year, or address fragment.
   */
  fun extractCvv(rawText: String, panDigits: String = ""): String {
    val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
    if (lines.isEmpty()) return ""

    val isAmex = panDigits.startsWith("34") || panDigits.startsWith("37")
    val expectedLen = if (isAmex) 4 else 3
    val panClean = panDigits.filter(Char::isDigit)

    val labelRegex =
      Regex("""\b(CVV2?|CVC2?|CSC|CID|SECURITY\s*CODE|VERIFICATION\s*CODE)\b""", RegexOption.IGNORE_CASE)
    val noiseLineRegex =
      Regex("""\b(TOLL|FREE|HELP|HELPLINE|CALL|TEL|PHONE|FAX|WWW|HTTP|BANK|LTD|LIMITED|ROAD|PLOT|STREET|FLOOR|SECTOR|PINCODE|ZIP|IFSC|MICR|CUSTOMER|CARE|SUPPORT|SMS|EMAIL|COM|IN|VALID|THRU|EXP|DATE|SINCE|FROM|CARD|CREDIT|DEBIT|RUPAY|VISA|MASTERCARD|AMEX|PLATINUM|SIGNATURE|INFINITE|WORLD|SELECT|TITANIUM)\b""", RegexOption.IGNORE_CASE)

    fun isPlausibleCvv(code: String): Boolean {
      if (code.length != expectedLen || !code.all(Char::isDigit)) return false
      if (panClean.length >= 13 && panClean.contains(code)) {
        // Only reject exact substring if it wasn't explicitly labeled; caller decides
        return false
      }
      if (code.startsWith("180") || code.startsWith("186")) return false
      if (expectedLen == 4 && (code.startsWith("19") || code.startsWith("20"))) return false
      return true
    }

    // 1. Explicit CVV/CVC/CSC label on same line or immediately following line
    for (i in lines.indices) {
      val line = lines[i]
      val labelMatch = labelRegex.find(line) ?: continue
      val after = line.substring(labelMatch.range.last + 1)
      val sameLineDigit =
        Regex("""(?<!\d)([0-9OoIl]{$expectedLen})(?!\d)""").find(after)?.let { m ->
          normalizeOcrDigits(m.groupValues[1])
        }
      if (sameLineDigit != null && sameLineDigit.length == expectedLen && sameLineDigit.all(Char::isDigit)) {
        return sameLineDigit
      }
      val before = line.substring(0, labelMatch.range.first)
      val beforeDigit =
        Regex("""(?<!\d)([0-9OoIl]{$expectedLen})(?!\d)""").findAll(before).lastOrNull()?.let { m ->
          normalizeOcrDigits(m.groupValues[1])
        }
      if (beforeDigit != null && beforeDigit.length == expectedLen && beforeDigit.all(Char::isDigit)) {
        return beforeDigit
      }
      val nextLine = lines.getOrNull(i + 1).orEmpty()
      val nextLineNoDates =
        nextLine.replace(Regex("""(?<!\d)[0-1Oo]?\d\s*[/\-]\s*(?:20)?[2-4]\d(?!\d)"""), " ")
      val nextDigit =
        Regex("""(?<!\d)([0-9OoIl]{$expectedLen})(?!\d)""").find(nextLineNoDates)?.let { m ->
          normalizeOcrDigits(m.groupValues[1])
        }
      if (nextDigit != null && nextDigit.length == expectedLen && nextDigit.all(Char::isDigit)) {
        return nextDigit
      }
    }

    // 2. Conservative standalone 3-digit line fallback (typical back-of-card signature box)
    if (!isAmex) {
      for (line in lines) {
        if (noiseLineRegex.containsMatchIn(line) || line.contains("/") || line.contains("-")) continue
        val cleaned = line.trim()
        if (Regex("""^\d{3}$""").matches(cleaned) && isPlausibleCvv(cleaned)) {
          return cleaned
        }
      }
    }

    return ""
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
    val panRegex = Regex("""(?<!\d)(?:\d[ \t\-.]*){13,16}(?!\d)""")
    for (line in lines) {
      panRegex.findAll(line).forEach { match ->
        val cleaned = match.value.filter(Char::isDigit)
        if (cleaned.length in 13..16) {
          if (isValidLuhn(cleaned)) luhnCandidates.add(cleaned) else fallbackCandidates.add(cleaned)
        }
      }
    }

    // 2. Normalized per-line token runs for metallic/glare digit confusions (strict Luhn check)
    val ocrDigitRunRegex = Regex("""(?<!\w)[0-9OoDdQqIlL|!SBsZGgT]{3,}(?:[\s\-.]*[0-9OoDdQqIlL|!SBsZGgT]{3,})*(?!\w)""")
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
            line.length in 3..32 &&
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

data class CardBrandSuggestion(
  val bankLabel: String,
  val finish: CardFinish,
  val pattern: CardPattern,
  val suggestedKind: CardKind? = null,
  val suggestedNetwork: CardNetwork? = null,
)

/**
 * 100% offline issuer & card-line matcher. Maps typed card nicknames (e.g., "HDFC Infinia",
 * "Swiggy", "SBI Cashback", "ICICI Amazon Pay", "IDFC", "Amex Platinum") to authentic card
 * finishes, surface patterns, and issuer names without requiring network access.
 */
object CardBankMatcher {
  private data class BrandRule(
    val tokens: List<String>,
    val suggestion: CardBrandSuggestion,
  )

  private val RULES: List<BrandRule> =
    listOf(
      BrandRule(
        listOf("swiggy"),
        CardBrandSuggestion("HDFC Bank", CardFinish.COPPER, CardPattern.DIAGONAL, CardKind.CREDIT, CardNetwork.MASTERCARD),
      ),
      BrandRule(
        listOf("infinia"),
        CardBrandSuggestion("HDFC Bank", CardFinish.NAVY_PRISM, CardPattern.PRISM, CardKind.CREDIT, CardNetwork.VISA),
      ),
      BrandRule(
        listOf("regalia"),
        CardBrandSuggestion("HDFC Bank", CardFinish.GOLD, CardPattern.PINSTRIPE, CardKind.CREDIT),
      ),
      BrandRule(
        listOf("diners", "dcb"),
        CardBrandSuggestion("HDFC Bank", CardFinish.TEAL, CardPattern.PRISM, CardKind.CREDIT),
      ),
      BrandRule(
        listOf("millennia", "moneyback", "hdfc"),
        CardBrandSuggestion("HDFC Bank", CardFinish.NAVY_PRISM, CardPattern.PRISM),
      ),
      BrandRule(
        listOf("cashback sbi", "sbi cashback"),
        CardBrandSuggestion("State Bank of India", CardFinish.VIOLET_INK, CardPattern.PRISM, CardKind.CREDIT, CardNetwork.VISA),
      ),
      BrandRule(
        listOf("sbi", "simplyclick", "simplysave"),
        CardBrandSuggestion("State Bank of India", CardFinish.COBALT, CardPattern.WAVES),
      ),
      BrandRule(
        listOf("emeralde"),
        CardBrandSuggestion("ICICI Bank", CardFinish.EMERALD, CardPattern.WAVES, CardKind.CREDIT),
      ),
      BrandRule(
        listOf("amazon pay", "amazonpay", "apay"),
        CardBrandSuggestion("ICICI Bank", CardFinish.OBSIDIAN, CardPattern.CARBON, CardKind.CREDIT, CardNetwork.VISA),
      ),
      BrandRule(
        listOf("sapphiro"),
        CardBrandSuggestion("ICICI Bank", CardFinish.COBALT, CardPattern.PRISM, CardKind.CREDIT),
      ),
      BrandRule(
        listOf("rubyx", "coral", "icici"),
        CardBrandSuggestion("ICICI Bank", CardFinish.COPPER, CardPattern.WAVES),
      ),
      BrandRule(
        listOf("live+", "live plus"),
        CardBrandSuggestion("HSBC", CardFinish.CRIMSON, CardPattern.SLASH, CardKind.CREDIT, CardNetwork.VISA),
      ),
      BrandRule(
        listOf("hsbc", "premier"),
        CardBrandSuggestion("HSBC", CardFinish.SLATE, CardPattern.DIAGONAL),
      ),
      BrandRule(
        listOf("idfc"),
        CardBrandSuggestion("IDFC FIRST Bank", CardFinish.BURGUNDY, CardPattern.WAVES),
      ),
      BrandRule(
        listOf("magnus"),
        CardBrandSuggestion("Axis Bank", CardFinish.BURGUNDY, CardPattern.PRISM, CardKind.CREDIT),
      ),
      BrandRule(
        listOf("atlas"),
        CardBrandSuggestion("Axis Bank", CardFinish.TEAL, CardPattern.ORBIT, CardKind.CREDIT),
      ),
      BrandRule(
        listOf("ace", "airtel axis", "flipkart axis", "axis"),
        CardBrandSuggestion("Axis Bank", CardFinish.BURGUNDY, CardPattern.DIAGONAL),
      ),
      BrandRule(
        listOf("jupiter", "csb"),
        CardBrandSuggestion("Jupiter · Federal", CardFinish.COPPER, CardPattern.ORBIT),
      ),
      BrandRule(
        listOf("fi money", "fi "),
        CardBrandSuggestion("Federal Bank", CardFinish.EMERALD, CardPattern.WAVES, CardKind.DEBIT, CardNetwork.VISA),
      ),
      BrandRule(
        listOf("federal"),
        CardBrandSuggestion("Federal Bank", CardFinish.SANDSTONE, CardPattern.PINSTRIPE),
      ),
      BrandRule(
        listOf("yes bank", "yesbank", "yes select"),
        CardBrandSuggestion("YES Bank", CardFinish.COBALT, CardPattern.DIAGONAL),
      ),
      BrandRule(
        listOf("kotak", "811"),
        CardBrandSuggestion("Kotak Mahindra", CardFinish.CRIMSON, CardPattern.SLASH),
      ),
      BrandRule(
        listOf("amex", "american express"),
        CardBrandSuggestion("American Express", CardFinish.SANDSTONE, CardPattern.PINSTRIPE, CardKind.CREDIT, CardNetwork.AMEX),
      ),
      BrandRule(
        listOf("onecard", "one card"),
        CardBrandSuggestion("OneCard", CardFinish.MIDNIGHT_CARBON, CardPattern.CARBON, CardKind.CREDIT, CardNetwork.VISA),
      ),
      BrandRule(
        listOf("tata neu", "neu"),
        CardBrandSuggestion("HDFC Tata Neu", CardFinish.VIOLET_INK, CardPattern.ORBIT, CardKind.CREDIT, CardNetwork.RUPAY),
      ),
      BrandRule(
        listOf("scapia"),
        CardBrandSuggestion("Federal Bank", CardFinish.VIOLET_INK, CardPattern.ORBIT, CardKind.CREDIT, CardNetwork.VISA),
      ),
      BrandRule(
        listOf("indusind", "tiger"),
        CardBrandSuggestion("IndusInd Bank", CardFinish.MIDNIGHT_CARBON, CardPattern.CARBON),
      ),
      BrandRule(
        listOf("kiwi"),
        CardBrandSuggestion("YES Bank · Kiwi", CardFinish.EMERALD, CardPattern.ORBIT, CardKind.CREDIT, CardNetwork.RUPAY),
      ),
      BrandRule(
        listOf("au ", "lit", "ixigo"),
        CardBrandSuggestion("AU Small Finance", CardFinish.BURGUNDY, CardPattern.PINSTRIPE),
      ),
      BrandRule(
        listOf("bob", "bank of baroda", "eterna"),
        CardBrandSuggestion("Bank of Baroda", CardFinish.COPPER, CardPattern.PINSTRIPE),
      ),
      BrandRule(
        listOf("sapphire", "chase"),
        CardBrandSuggestion("Chase", CardFinish.NAVY_PRISM, CardPattern.PRISM, CardKind.CREDIT, CardNetwork.VISA),
      ),
      BrandRule(
        listOf("freedom", "ink "),
        CardBrandSuggestion("Chase", CardFinish.COBALT, CardPattern.DIAGONAL, CardKind.CREDIT, CardNetwork.VISA),
      ),
      BrandRule(
        listOf("apple card"),
        CardBrandSuggestion("Apple", CardFinish.SANDSTONE, CardPattern.SMOOTH, CardKind.CREDIT, CardNetwork.MASTERCARD),
      ),
      BrandRule(
        listOf("venture", "savor", "quicksilver", "capital one"),
        CardBrandSuggestion("Capital One", CardFinish.NAVY_PRISM, CardPattern.SLASH, CardKind.CREDIT, CardNetwork.MASTERCARD),
      ),
      BrandRule(
        listOf("citi", "double cash", "custom cash", "strata"),
        CardBrandSuggestion("Citi", CardFinish.COBALT, CardPattern.WAVES, CardKind.CREDIT, CardNetwork.MASTERCARD),
      ),
      BrandRule(
        listOf("bank of america", "bofa", "customized cash"),
        CardBrandSuggestion("Bank of America", CardFinish.CRIMSON, CardPattern.PINSTRIPE),
      ),
      BrandRule(
        listOf("wells fargo", "bilt", "autograph", "active cash"),
        CardBrandSuggestion("Wells Fargo", CardFinish.OBSIDIAN, CardPattern.CARBON, CardKind.CREDIT),
      ),
      BrandRule(
        listOf("discover"),
        CardBrandSuggestion("Discover", CardFinish.COPPER, CardPattern.ORBIT, CardKind.CREDIT, CardNetwork.DISCOVER),
      ),
      BrandRule(
        listOf("sofi", "chime", "venmo"),
        CardBrandSuggestion("Digital Bank", CardFinish.TEAL, CardPattern.WAVES, CardKind.DEBIT),
      ),
      BrandRule(
        listOf("monzo"),
        CardBrandSuggestion("Monzo", CardFinish.COPPER, CardPattern.DIAGONAL, CardKind.DEBIT, CardNetwork.MASTERCARD),
      ),
      BrandRule(
        listOf("starling"),
        CardBrandSuggestion("Starling Bank", CardFinish.TEAL, CardPattern.WAVES, CardKind.DEBIT, CardNetwork.MASTERCARD),
      ),
      BrandRule(
        listOf("barclay", "avios"),
        CardBrandSuggestion("Barclays", CardFinish.COBALT, CardPattern.PRISM),
      ),
      BrandRule(
        listOf("lloyds"),
        CardBrandSuggestion("Lloyds Bank", CardFinish.EMERALD, CardPattern.PINSTRIPE, CardKind.DEBIT, CardNetwork.VISA),
      ),
      BrandRule(
        listOf("natwest", "rbs"),
        CardBrandSuggestion("NatWest", CardFinish.VIOLET_INK, CardPattern.ORBIT, CardKind.DEBIT, CardNetwork.MASTERCARD),
      ),
      BrandRule(
        listOf("santander"),
        CardBrandSuggestion("Santander", CardFinish.CRIMSON, CardPattern.SLASH),
      ),
      BrandRule(
        listOf("nationwide", "halifax", "virgin money"),
        CardBrandSuggestion("UK Bank", CardFinish.COBALT, CardPattern.DIAGONAL, CardKind.DEBIT),
      ),
      BrandRule(
        listOf("revolut"),
        CardBrandSuggestion("Revolut", CardFinish.SLATE, CardPattern.CARBON),
      ),
      BrandRule(
        listOf("wise"),
        CardBrandSuggestion("Wise", CardFinish.EMERALD, CardPattern.ORBIT, CardKind.DEBIT, CardNetwork.VISA),
      ),
      BrandRule(
        listOf("n26", "bunq", "trade republic", "ing ", "deutsche"),
        CardBrandSuggestion("European Bank", CardFinish.ARCTIC_ICE, CardPattern.PINSTRIPE, CardKind.DEBIT),
      ),
      BrandRule(
        listOf("dbs", "ocbc", "uob", "maribank"),
        CardBrandSuggestion("Singapore Bank", CardFinish.CRIMSON, CardPattern.PRISM),
      ),
      BrandRule(
        listOf("rbc", "td ", "scotiabank", "bmo", "cibc", "wealthsimple"),
        CardBrandSuggestion("Canadian Bank", CardFinish.NAVY_PRISM, CardPattern.DIAGONAL),
      ),
      BrandRule(
        listOf("commbank", "westpac", "anz", "nab", "macquarie"),
        CardBrandSuggestion("Australian Bank", CardFinish.GOLD, CardPattern.PINSTRIPE),
      ),
      BrandRule(
        listOf("checking", "current", "salary", "savings"),
        CardBrandSuggestion("Bank Account", CardFinish.FOREST_BRONZE, CardPattern.WAVES, CardKind.DEBIT),
      ),
    )

  fun match(rawName: String): CardBrandSuggestion? {
    val clean = rawName.trim().lowercase()
    if (clean.length < 2) return null
    val padded = " $clean "
    val direct =
      RULES.firstOrNull { rule ->
        rule.tokens.any { token ->
          if (token.endsWith(" ")) padded.contains(" $token")
          else clean.contains(token)
        }
      }?.suggestion
    if (direct != null) return direct

    return CreditCardCatalog.matchPreset(rawName)?.let { preset ->
      CardBrandSuggestion(
        bankLabel = preset.bankFullName,
        finish = preset.finish,
        pattern = preset.pattern,
        suggestedKind = CardKind.CREDIT,
        suggestedNetwork = preset.network,
      )
    }
  }
}
