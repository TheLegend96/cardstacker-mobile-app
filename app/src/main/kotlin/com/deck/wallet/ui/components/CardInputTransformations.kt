package com.deck.wallet.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.deck.wallet.model.CardNetwork

/**
 * Formats a raw digit string for display using delimiters without mutating the underlying
 * text buffer, eliminating IME cursor-reversal bugs during live typing.
 */
class DelimitedDigitsVisualTransformation(
  private val delimiter: Char,
  private val breakIndices: Set<Int>,
) : VisualTransformation {
  override fun filter(text: AnnotatedString): TransformedText {
    val raw = text.text
    if (raw.isEmpty()) {
      return TransformedText(text, OffsetMapping.Identity)
    }

    val sb = StringBuilder(raw.length + breakIndices.size)
    val origToTrans = IntArray(raw.length + 1)
    val transToOrig = IntArray(raw.length + breakIndices.size + 1)

    for (i in raw.indices) {
      if (i in breakIndices) {
        transToOrig[sb.length] = i
        sb.append(delimiter)
      }
      origToTrans[i] = sb.length
      transToOrig[sb.length] = i
      sb.append(raw[i])
    }
    val outLength = sb.length
    origToTrans[raw.length] = outLength
    transToOrig[outLength] = raw.length

    val offsetMapping =
      object : OffsetMapping {
        override fun originalToTransformed(offset: Int): Int =
          origToTrans[offset.coerceIn(0, raw.length)]

        override fun transformedToOriginal(offset: Int): Int =
          transToOrig[offset.coerceIn(0, outLength)]
      }

    return TransformedText(AnnotatedString(sb.toString()), offsetMapping)
  }

  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is DelimitedDigitsVisualTransformation) return false
    return delimiter == other.delimiter && breakIndices == other.breakIndices
  }

  override fun hashCode(): Int = 31 * delimiter.hashCode() + breakIndices.hashCode()
}

fun cardNumberVisualTransformation(network: CardNetwork, digitCount: Int): VisualTransformation {
  val breaks =
    if (network == CardNetwork.AMEX && digitCount <= 15) AMEX_BREAKS
    else STANDARD_CARD_BREAKS
  return DelimitedDigitsVisualTransformation(delimiter = ' ', breakIndices = breaks)
}

fun expiryVisualTransformation(): VisualTransformation =
  DelimitedDigitsVisualTransformation(delimiter = '/', breakIndices = EXPIRY_BREAKS)

private val STANDARD_CARD_BREAKS = setOf(4, 8, 12, 16)
private val AMEX_BREAKS = setOf(4, 10)
private val EXPIRY_BREAKS = setOf(2)
