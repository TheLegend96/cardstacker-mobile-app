package com.deck.wallet.data

import android.util.Base64
import com.deck.wallet.model.CardItem
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Passphrase-encrypted portable `.deck` backup format (PBKDF2-HMAC-SHA256 + AES-256-GCM).
 * Works across phones without cloud accounts or Android Keystore device bindings.
 */
object DeckBackupHelper {
  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  @Serializable
  private data class BackupEnvelope(
    val version: Int = 1,
    val salt: String,
    val iv: String,
    val ciphertext: String,
  )

  fun encryptBackup(cards: List<CardItem>, passphrase: String): String {
    require(passphrase.length >= 4) { "Passphrase must be at least 4 characters." }
    val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
    val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
    val key = deriveKey(passphrase, salt)

    val plainBytes = json.encodeToString(cards).toByteArray(Charsets.UTF_8)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
    val encrypted = cipher.doFinal(plainBytes)

    return json.encodeToString(
      BackupEnvelope(
        salt = Base64.encodeToString(salt, Base64.NO_WRAP),
        iv = Base64.encodeToString(iv, Base64.NO_WRAP),
        ciphertext = Base64.encodeToString(encrypted, Base64.NO_WRAP),
      ),
    )
  }

  fun decryptBackup(backupJson: String, passphrase: String): Result<List<CardItem>> =
    runCatching {
      val envelope = json.decodeFromString<BackupEnvelope>(backupJson)
      val salt = Base64.decode(envelope.salt, Base64.NO_WRAP)
      val iv = Base64.decode(envelope.iv, Base64.NO_WRAP)
      val encrypted = Base64.decode(envelope.ciphertext, Base64.NO_WRAP)
      val key = deriveKey(passphrase, salt)

      val cipher = Cipher.getInstance("AES/GCM/NoPadding")
      cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
      val plain = cipher.doFinal(encrypted).toString(Charsets.UTF_8)
      json.decodeFromString<List<CardItem>>(plain)
    }

  private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
    val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
    val spec = PBEKeySpec(passphrase.toCharArray(), salt, 65_536, 256)
    return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
  }
}
