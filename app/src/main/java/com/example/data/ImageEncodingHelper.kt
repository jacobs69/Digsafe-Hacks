package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Compresses camera/gallery bitmaps to compact JPEG Base64 strings suitable for
 * durable persistence inside Cloud Firestore documents (well under 1 MiB limit),
 * and provides sampled + background-thread helpers so decoding never stalls rendering.
 */
object ImageEncodingHelper {
    const val MAX_BASE64_LENGTH = 300_000

    private val decodedCache = object : LruCache<Int, Bitmap>(16) {}

    fun encodeBitmapToBase64(
        bitmap: Bitmap,
        maxDimensionPx: Int = 640,
        initialQuality: Int = 62
    ): String {
        val scaled = scaleDownIfNeeded(bitmap, maxDimensionPx)
        var quality = initialQuality
        var encoded = compressToBase64(scaled, quality)
        // Step down JPEG quality only if needed to stay within Firestore rule budget.
        while (encoded.length > MAX_BASE64_LENGTH && quality > 24) {
            quality -= 12
            encoded = compressToBase64(scaled, quality)
        }
        if (encoded.length > MAX_BASE64_LENGTH) {
            val smaller = scaleDownIfNeeded(scaled, 420)
            encoded = compressToBase64(smaller, 40)
        }
        return encoded.takeIf { it.length <= MAX_BASE64_LENGTH }.orEmpty()
    }

    suspend fun encodeBitmapToBase64Async(
        bitmap: Bitmap,
        maxDimensionPx: Int = 640,
        initialQuality: Int = 62
    ): String = withContext(Dispatchers.Default) {
        encodeBitmapToBase64(bitmap, maxDimensionPx, initialQuality)
    }

    fun decodeBase64ToBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank() || base64.length > 400_000) return null
        val key = base64.hashCode()
        decodedCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bmp != null) {
                decodedCache.put(key, bmp)
            }
            bmp
        } catch (_: Exception) {
            null
        }
    }

    suspend fun decodeBase64ToBitmapAsync(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        val key = base64.hashCode()
        decodedCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
        return withContext(Dispatchers.Default) {
            decodeBase64ToBitmap(base64)
        }
    }

    fun decodeSampledBitmapFromUri(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = 640
    ): Bitmap? = try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimensionPx)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }?.let { scaleDownIfNeeded(it, maxDimensionPx) }
    } catch (_: Exception) {
        null
    }

    suspend fun decodeSampledBitmapFromUriAsync(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = 640
    ): Bitmap? = withContext(Dispatchers.IO) {
        decodeSampledBitmapFromUri(context, uri, maxDimensionPx)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        if (height > maxDim || width > maxDim) {
            var halfH = height / 2
            var halfW = width / 2
            while (halfH / inSampleSize >= maxDim && halfW / inSampleSize >= maxDim) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDim || maxSide <= 0) return bitmap
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val newW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val newH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun compressToBase64(bitmap: Bitmap, quality: Int): String {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }
}
