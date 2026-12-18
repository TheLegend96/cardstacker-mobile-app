package com.deck.wallet.nfc

import android.nfc.Tag
import android.nfc.tech.IsoDep
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.ScannedCardDraft
import java.io.ByteArrayOutputStream
import java.security.SecureRandom

/**
 * Pure Android IsoDep EMV contactless card reader (no cloud calls, zero extra dependencies).
 * Extracts PAN, Expiry (MM/YY), Application Label / Brand hint, and Cardholder Name (if exposed).
 * Note: Contactless EMV chips never expose CVV by design.
 */
object EmvNfcCardReader {
  private val PPSE_AID = "2PAY.SYS.DDF01".toByteArray(Charsets.US_ASCII)
  private val FALLBACK_AIDS =
    listOf(
      hexToBytes("A0000000031010"), // Visa Credit/Debit
      hexToBytes("A0000000032010"), // Visa Electron
      hexToBytes("A0000000041010"), // Mastercard
      hexToBytes("A0000005241010"), // RuPay
      hexToBytes("A000000025010801"), // Amex
    )

  fun readCard(tag: Tag): Result<ScannedCardDraft> {
    val isoDep = IsoDep.get(tag)
      ?: return Result.failure(IllegalArgumentException("Card doesn't support contactless EMV (NFC)."))

    return try {
      isoDep.connect()
      isoDep.timeout = 4000

      val candidateAids = mutableListOf<ByteArray>()
      val ppseResp = transceive(isoDep, buildSelectApdu(PPSE_AID))
      if (isSuccessStatus(ppseResp)) {
        candidateAids.addAll(extractAllTags(ppseResp.dropLast(2).toByteArray(), 0x4F))
      }
      if (candidateAids.isEmpty()) {
        candidateAids.addAll(FALLBACK_AIDS)
      }

      for (aid in candidateAids) {
        val fci = transceive(isoDep, buildSelectApdu(aid))
        if (!isSuccessStatus(fci)) continue

        val fciPayload = fci.dropLast(2).toByteArray()
        val pdolBytes = extractFirstTag(fciPayload, 0x9F38)
        val gpoApdu = buildGpoApdu(pdolBytes)
        val gpoResp = transceive(isoDep, gpoApdu)

        val collectedPayloads = mutableListOf<ByteArray>()
        collectedPayloads.add(fciPayload)

        if (isSuccessStatus(gpoResp)) {
          val gpoPayload = gpoResp.dropLast(2).toByteArray()
          collectedPayloads.add(gpoPayload)

          val aflBytes = extractFirstTag(gpoPayload, 0x94)
          if (aflBytes != null) {
            for (apdu in buildReadRecordApdus(aflBytes)) {
              val recResp = transceive(isoDep, apdu)
              if (isSuccessStatus(recResp)) {
                collectedPayloads.add(recResp.dropLast(2).toByteArray())
              }
            }
          }
        }

        // Also probe common SFIs 1..3 record 1..2 if AFL wasn't populated
        val combinedFirst = parseDraftFromPayloads(collectedPayloads)
        if (combinedFirst != null) return Result.success(combinedFirst)

        for (sfi in 1..3) {
          for (rec in 1..2) {
            val recResp = transceive(isoDep, buildReadRecord(sfi, rec))
            if (isSuccessStatus(recResp)) {
              collectedPayloads.add(recResp.dropLast(2).toByteArray())
              val found = parseDraftFromPayloads(collectedPayloads)
              if (found != null) return Result.success(found)
            }
          }
        }
      }

      Result.failure(IllegalStateException("Couldn't read card details over NFC. Hold steady for 1 second or enter manually."))
    } catch (e: Throwable) {
      Result.failure(IllegalStateException(e.message ?: "NFC read interrupted. Keep the card steady on the back of your phone.", e))
    } finally {
      runCatching { isoDep.close() }
    }
  }

  internal fun parseDraftFromPayloads(payloads: List<ByteArray>): ScannedCardDraft? {
    var pan = ""
    var expiry = ""
    var holder = ""
    var appLabel = ""

    for (payload in payloads) {
      if (pan.isEmpty() || expiry.isEmpty()) {
        extractFirstTag(payload, 0x57)?.let { track2 ->
          val hex = bytesToHex(track2)
          val sep = hex.indexOf('D')
          if (sep > 0) {
            val parsedPan = hex.substring(0, sep).filter(Char::isDigit).take(16)
            if (parsedPan.length in 13..16) pan = parsedPan
            if (sep + 4 < hex.length) {
              val yy = hex.substring(sep + 1, sep + 3)
              val mm = hex.substring(sep + 3, sep + 5)
              if (mm.toIntOrNull() in 1..12 && yy.all(Char::isDigit)) {
                expiry = "$mm/$yy"
              }
            }
          }
        }
      }
      if (pan.isEmpty()) {
        extractFirstTag(payload, 0x5A)?.let { tag5a ->
          val digits = bytesToHex(tag5a).trimEnd('F').filter(Char::isDigit).take(16)
          if (digits.length in 13..16) pan = digits
        }
      }
      if (expiry.isEmpty()) {
        extractFirstTag(payload, 0x5F24)?.let { tag5f24 ->
          val hex = bytesToHex(tag5f24)
          if (hex.length >= 4) {
            val yy = hex.substring(0, 2)
            val mm = hex.substring(2, 4)
            if (mm.toIntOrNull() in 1..12 && yy.all(Char::isDigit)) {
              expiry = "$mm/$yy"
            }
          }
        }
      }
      if (holder.isEmpty()) {
        extractFirstTag(payload, 0x5F20)?.let { raw ->
          val text = String(raw, Charsets.US_ASCII).trim().replace("/", " ")
          if (text.isNotBlank() && !text.equals("CARDHOLDER", ignoreCase = true)) {
            holder = text.split(Regex("\\s+")).filter { it.isNotBlank() }.joinToString(" ")
          }
        }
      }
      if (appLabel.isEmpty()) {
        val rawLabel = extractFirstTag(payload, 0x9F12) ?: extractFirstTag(payload, 0x50)
        if (rawLabel != null) {
          val text = String(rawLabel, Charsets.US_ASCII).trim()
          if (text.isNotBlank()) appLabel = text
        }
      }
    }

    if (pan.length !in 13..16) return null

    val upperLabel = appLabel.uppercase()
    val kind =
      when {
        upperLabel.contains("DEBIT") -> CardKind.DEBIT
        upperLabel.contains("CREDIT") -> CardKind.CREDIT
        else -> null
      }
    val nickname =
      CardFormatter.detectCardNickname(appLabel).ifEmpty {
        val network = CardFormatter.detectNetwork(pan)
        if (appLabel.isNotBlank()) appLabel.take(24) else network.label
      }

    return ScannedCardDraft(
      number = pan,
      expiry = expiry,
      holderName = holder,
      nickname = nickname,
      detectedKind = kind,
    )
  }

  internal fun buildSelectApdu(aid: ByteArray): ByteArray =
    byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x00, aid.size.toByte()) + aid + byteArrayOf(0x00)

  internal fun buildGpoApdu(pdol: ByteArray?): ByteArray {
    if (pdol == null || pdol.isEmpty()) {
      return hexToBytes("80A8000002830000")
    }
    val out = ByteArrayOutputStream()
    var i = 0
    while (i < pdol.size) {
      val tagRes = readTagNumber(pdol, i)
      i = tagRes.second
      if (i >= pdol.size) break
      val len = pdol[i].toInt() and 0xFF
      i++
      val value = ByteArray(len)
      when (tagRes.first) {
        0x9F66 -> { // Terminal Transaction Qualifiers (TTQ: contactless EMV supported)
          val ttq = byteArrayOf(0x36, 0x00, 0x40, 0x00)
          ttq.copyInto(value, endIndex = minOf(len, ttq.size))
        }
        0x9F02 -> { // Authorized Amount (000000000100)
          if (len >= 6) value[5] = 0x01
        }
        0x9F1A, 0x5F2A -> { // Country/Currency INR (0356)
          if (len >= 2) {
            value[len - 2] = 0x03
            value[len - 1] = 0x56
          }
        }
        0x9F37 -> SecureRandom().nextBytes(value)
        0x9A -> { // Transaction Date YYMMDD
          if (len >= 3) {
            value[0] = 0x26
            value[1] = 0x12
            value[2] = 0x18
          }
        }
      }
      out.write(value)
    }
    val data = out.toByteArray()
    val apduData = byteArrayOf(0x83.toByte(), data.size.toByte()) + data
    return byteArrayOf(0x80.toByte(), 0xA8.toByte(), 0x00, 0x00, apduData.size.toByte()) +
      apduData +
      byteArrayOf(0x00)
  }

  private fun buildReadRecordApdus(afl: ByteArray): List<ByteArray> {
    val list = mutableListOf<ByteArray>()
    var i = 0
    while (i + 3 < afl.size) {
      val sfi = (afl[i].toInt() and 0xFF) ushr 3
      val firstRec = afl[i + 1].toInt() and 0xFF
      val lastRec = afl[i + 2].toInt() and 0xFF
      for (rec in firstRec..lastRec) {
        list.add(buildReadRecord(sfi, rec))
      }
      i += 4
    }
    return list
  }

  private fun buildReadRecord(sfi: Int, recordNumber: Int): ByteArray =
    byteArrayOf(0x00, 0xB2.toByte(), recordNumber.toByte(), ((sfi shl 3) or 4).toByte(), 0x00)

  private fun transceive(isoDep: IsoDep, apdu: ByteArray): ByteArray =
    runCatching { isoDep.transceive(apdu) }.getOrDefault(byteArrayOf())

  private fun isSuccessStatus(resp: ByteArray): Boolean =
    resp.size >= 2 && resp[resp.size - 2] == 0x90.toByte() && resp[resp.size - 1] == 0x00.toByte()

  private fun extractFirstTag(tlv: ByteArray, targetTag: Int): ByteArray? =
    extractAllTags(tlv, targetTag).firstOrNull()

  private fun extractAllTags(tlv: ByteArray, targetTag: Int): List<ByteArray> {
    val results = mutableListOf<ByteArray>()
    var i = 0
    while (i < tlv.size) {
      val b = tlv[i].toInt() and 0xFF
      if (b == 0x00 || b == 0xFF) {
        i++
        continue
      }
      val isConstructed = (b and 0x20) != 0
      val (tag, nextIdx) = readTagNumber(tlv, i)
      i = nextIdx
      if (i >= tlv.size) break

      val lenByte = tlv[i].toInt() and 0xFF
      i++
      val len =
        if ((lenByte and 0x80) == 0) {
          lenByte
        } else {
          val numLenBytes = lenByte and 0x7F
          if (i + numLenBytes > tlv.size) break
          var v = 0
          repeat(numLenBytes) {
            v = (v shl 8) or (tlv[i].toInt() and 0xFF)
            i++
          }
          v
        }
      if (len < 0 || i + len > tlv.size) break
      val value = tlv.copyOfRange(i, i + len)
      if (tag == targetTag) {
        results.add(value)
      }
      if (isConstructed) {
        results.addAll(extractAllTags(value, targetTag))
      }
      i += len
    }
    return results
  }

  private fun readTagNumber(bytes: ByteArray, startIndex: Int): Pair<Int, Int> {
    var i = startIndex
    var tag = bytes[i].toInt() and 0xFF
    i++
    if ((tag and 0x1F) == 0x1F) {
      while (i < bytes.size) {
        val next = bytes[i].toInt() and 0xFF
        tag = (tag shl 8) or next
        i++
        if ((next and 0x80) == 0) break
      }
    }
    return tag to i
  }

  private fun hexToBytes(hex: String): ByteArray {
    val clean = hex.filter { !it.isWhitespace() }
    return ByteArray(clean.length / 2) { idx ->
      clean.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
    }
  }

  private fun bytesToHex(bytes: ByteArray): String =
    bytes.joinToString("") { "%02X".format(it) }
}
