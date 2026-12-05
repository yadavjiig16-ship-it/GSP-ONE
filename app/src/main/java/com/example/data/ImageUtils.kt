package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

object ImageUtils {
    private const val MAX_DIMENSION = 480
    private const val MAX_BASE64_LENGTH = 230_000

    private val decodedCache = object : LruCache<Int, ImageBitmap>(48) {}

    suspend fun compressUriToBase64(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    return@withContext Result.failure(IllegalArgumentException("Unable to read image"))
                }

                var sampleSize = 1
                val longestSide = max(bounds.outWidth, bounds.outHeight)
                while (longestSide / (sampleSize * 2) >= MAX_DIMENSION) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext Result.failure(IllegalArgumentException("Image decode failed"))

                val scale = min(
                    MAX_DIMENSION.toFloat() / rawBitmap.width.toFloat(),
                    MAX_DIMENSION.toFloat() / rawBitmap.height.toFloat()
                ).coerceAtMost(1f)

                val scaledBitmap = if (scale < 1f) {
                    val targetW = (rawBitmap.width * scale).toInt().coerceAtLeast(1)
                    val targetH = (rawBitmap.height * scale).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true).also {
                        if (it != rawBitmap) rawBitmap.recycle()
                    }
                } else {
                    rawBitmap
                }

                var quality = 70
                var encoded = ""
                val out = ByteArrayOutputStream()
                while (quality >= 30) {
                    out.reset()
                    scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    val candidate = "data:image/jpeg;base64," +
                        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    encoded = candidate
                    if (candidate.length <= MAX_BASE64_LENGTH) break
                    quality -= 15
                }
                scaledBitmap.recycle()

                if (encoded.length > MAX_BASE64_LENGTH) {
                    Result.failure(IllegalArgumentException("Selected image is too large even after compression."))
                } else {
                    Result.success(encoded)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun decodeBase64ToImageBitmap(base64DataUri: String): ImageBitmap? {
        if (base64DataUri.isBlank()) return null
        val cacheKey = base64DataUri.hashCode()
        decodedCache.get(cacheKey)?.let { return it }

        return try {
            val payload = base64DataUri.substringAfter("base64,", base64DataUri)
            val bytes = Base64.decode(payload, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            bitmap.asImageBitmap().also { decodedCache.put(cacheKey, it) }
        } catch (_: Exception) {
            null
        }
    }
}
