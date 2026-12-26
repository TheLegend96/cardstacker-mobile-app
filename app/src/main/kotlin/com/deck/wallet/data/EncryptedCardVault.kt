package com.deck.wallet.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.deck.wallet.model.AppSettings
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.DeckViewMode
import com.deck.wallet.model.ThemePreference
import com.deck.wallet.model.WalletRegion
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

internal object DeckVaultCrypto {
  private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
  private const val KEY_ALIAS = "deck_vault_aes_256_v1"
  private const val TRANSFORMATION = "AES/GCM/NoPadding"
  private const val GCM_TAG_BITS = 128
  private const val VERSION_BYTE: Byte = 1

  fun encrypt(plainBytes: ByteArray): ByteArray {
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
    val iv = cipher.iv
    val cipherText = cipher.doFinal(plainBytes)

    val out = ByteArrayOutputStream(2 + iv.size + cipherText.size)
    out.write(VERSION_BYTE.toInt())
    out.write(iv.size)
    out.write(iv)
    out.write(cipherText)
    return out.toByteArray()
  }

  fun decrypt(payload: ByteArray): ByteArray? {
    if (payload.size < 4 || payload[0] != VERSION_BYTE) return null
    val ivLen = payload[1].toInt() and 0xFF
    if (payload.size <= 2 + ivLen) return null
    val iv = payload.copyOfRange(2, 2 + ivLen)
    val cipherText = payload.copyOfRange(2 + ivLen, payload.size)

    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
    return cipher.doFinal(cipherText)
  }

  fun writeAtomic(target: File, bytes: ByteArray) {
    target.parentFile?.mkdirs()
    val tempFile = File(target.parentFile, "${target.name}.tmp")
    tempFile.writeBytes(bytes)
    if (!tempFile.renameTo(target)) {
      target.writeBytes(bytes)
      tempFile.delete()
    }
  }

  private fun getOrCreateSecretKey(): SecretKey {
    val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
    val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    if (existing != null) return existing

    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
    val spec =
      KeyGenParameterSpec.Builder(
        KEY_ALIAS,
        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
      )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    generator.init(spec)
    return generator.generateKey()
  }
}

class EncryptedCardVault(context: Context) {
  private val vaultFile = File(context.applicationContext.filesDir, "deck_cards_v1.enc")
  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  suspend fun loadCards(): List<CardItem> = withContext(Dispatchers.IO) {
    if (!vaultFile.exists()) return@withContext emptyList()
    runCatching {
      val plainBytes = DeckVaultCrypto.decrypt(vaultFile.readBytes()) ?: return@withContext emptyList()
      json.decodeFromString<List<CardItem>>(plainBytes.decodeToString())
    }.getOrElse { emptyList() }
  }

  suspend fun saveCards(cards: List<CardItem>) = withContext(Dispatchers.IO) {
    if (cards.isEmpty()) {
      if (vaultFile.exists()) vaultFile.delete()
      return@withContext
    }
    val plainBytes = json.encodeToString(cards).encodeToByteArray()
    DeckVaultCrypto.writeAtomic(vaultFile, DeckVaultCrypto.encrypt(plainBytes))
  }
}

class SettingsStore(context: Context) {
  private val prefs = context.applicationContext.getSharedPreferences("deck_settings", Context.MODE_PRIVATE)

  fun load(): AppSettings =
    AppSettings(
      requireBiometric = prefs.getBoolean(KEY_BIOMETRIC, false),
      maskNumbersByDefault = prefs.getBoolean(KEY_MASK, true),
      autoPipOnDetails = prefs.getBoolean(KEY_AUTO_PIP, true),
      autoClearClipboard = prefs.getBoolean(KEY_AUTO_CLEAR_CLIPBOARD, true),
      blockScreenshots = prefs.getBoolean(KEY_BLOCK_SCREENSHOTS, false),
      hasCompletedOnboarding = prefs.getBoolean(KEY_HAS_ONBOARDED, false),
      viewMode =
        runCatching { DeckViewMode.valueOf(prefs.getString(KEY_VIEW_MODE, DeckViewMode.STACK.name)!!) }
          .getOrDefault(DeckViewMode.STACK),
      themePreference =
        runCatching {
          ThemePreference.valueOf(prefs.getString(KEY_THEME, ThemePreference.SYSTEM.name)!!)
        }.getOrDefault(ThemePreference.SYSTEM),
      enableHaptics = prefs.getBoolean(KEY_ENABLE_HAPTICS, true),
      enableSoundEffects = prefs.getBoolean(KEY_ENABLE_SOUND, false),
      region =
        runCatching {
          WalletRegion.valueOf(prefs.getString(KEY_REGION, WalletRegion.AUTO.name)!!)
        }.getOrDefault(WalletRegion.AUTO),
    )

  fun save(settings: AppSettings) {
    prefs.edit()
      .putBoolean(KEY_BIOMETRIC, settings.requireBiometric)
      .putBoolean(KEY_MASK, settings.maskNumbersByDefault)
      .putBoolean(KEY_AUTO_PIP, settings.autoPipOnDetails)
      .putBoolean(KEY_AUTO_CLEAR_CLIPBOARD, settings.autoClearClipboard)
      .putBoolean(KEY_BLOCK_SCREENSHOTS, settings.blockScreenshots)
      .putBoolean(KEY_HAS_ONBOARDED, settings.hasCompletedOnboarding)
      .putString(KEY_VIEW_MODE, settings.viewMode.name)
      .putString(KEY_THEME, settings.themePreference.name)
      .putBoolean(KEY_ENABLE_HAPTICS, settings.enableHaptics)
      .putBoolean(KEY_ENABLE_SOUND, settings.enableSoundEffects)
      .putString(KEY_REGION, settings.region.name)
      .apply()
  }

  private companion object {
    const val KEY_BIOMETRIC = "require_biometric"
    const val KEY_MASK = "mask_numbers"
    const val KEY_AUTO_PIP = "auto_pip_details"
    const val KEY_AUTO_CLEAR_CLIPBOARD = "auto_clear_clipboard"
    const val KEY_BLOCK_SCREENSHOTS = "block_screenshots"
    const val KEY_HAS_ONBOARDED = "has_completed_onboarding"
    const val KEY_VIEW_MODE = "view_mode"
    const val KEY_ENABLE_HAPTICS = "enable_haptics"
    const val KEY_ENABLE_SOUND = "enable_sound_effects"
    const val KEY_THEME = "theme_preference"
    const val KEY_REGION = "wallet_region"
  }
}
