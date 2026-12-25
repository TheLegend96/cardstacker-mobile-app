package com.deck.wallet.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Encrypted on-device storage and bounded in-memory cache for custom card front images.
 */
object CardImageVault {
  private val memoryCache = LruCache<String, ImageBitmap>(28)

  private fun artDir(context: Context): File =
    File(context.applicationContext.filesDir, "card_art")

  private fun fileFor(context: Context, imageId: String): File {
    val safeId = imageId.filter { it.isLetterOrDigit() || it == '-' || it == '_' }
    return File(artDir(context), "$safeId.enc")
  }

  fun cachedImage(imageId: String?): ImageBitmap? =
    if (imageId.isNullOrBlank()) null else memoryCache.get(imageId)

  suspend fun saveCardFront(
    context: Context,
    bitmap: Bitmap,
    imageId: String = UUID.randomUUID().toString(),
  ): String =
    withContext(Dispatchers.IO) {
      val out = ByteArrayOutputStream(64 * 1024)
      val format =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          Bitmap.CompressFormat.WEBP_LOSSY
        } else {
          @Suppress("DEPRECATION")
          Bitmap.CompressFormat.WEBP
        }
      bitmap.compress(format, 90, out)
      val bytes = out.toByteArray()
      val encrypted = DeckVaultCrypto.encrypt(bytes)
      DeckVaultCrypto.writeAtomic(fileFor(context, imageId), encrypted)

      val imageBitmap = bitmap.asImageBitmap()
      memoryCache.put(imageId, imageBitmap)
      imageId
    }

  suspend fun loadCardFront(context: Context, imageId: String?): ImageBitmap? {
    if (imageId.isNullOrBlank()) return null
    memoryCache.get(imageId)?.let { return it }
    return withContext(Dispatchers.IO) {
      val file = fileFor(context, imageId)
      if (!file.exists()) return@withContext null
      runCatching {
        val plain = DeckVaultCrypto.decrypt(file.readBytes()) ?: return@withContext null
        val decoded = BitmapFactory.decodeByteArray(plain, 0, plain.size) ?: return@withContext null
        decoded.asImageBitmap().also { memoryCache.put(imageId, it) }
      }.getOrNull()
    }
  }

  suspend fun loadRawBitmap(context: Context, imageId: String?): Bitmap? {
    if (imageId.isNullOrBlank()) return null
    return withContext(Dispatchers.IO) {
      val file = fileFor(context, imageId)
      if (!file.exists()) return@withContext null
      runCatching {
        val plain = DeckVaultCrypto.decrypt(file.readBytes()) ?: return@withContext null
        BitmapFactory.decodeByteArray(plain, 0, plain.size)
      }.getOrNull()
    }
  }

  suspend fun pruneUnused(context: Context, activeIds: Set<String>) =
    withContext(Dispatchers.IO) {
      val dir = artDir(context)
      if (!dir.exists()) return@withContext
      dir.listFiles()?.forEach { file ->
        val id = file.name.removeSuffix(".enc")
        if (id !in activeIds) {
          file.delete()
          memoryCache.remove(id)
        }
      }
    }

  suspend fun clearAll(context: Context) =
    withContext(Dispatchers.IO) {
      memoryCache.evictAll()
      val dir = artDir(context)
      if (dir.exists()) {
        dir.listFiles()?.forEach { it.delete() }
      }
    }
}
