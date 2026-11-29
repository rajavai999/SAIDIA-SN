package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

object ImageUtils {
    private const val DEFAULT_MAX_DIMENSION = 256
    private const val DEFAULT_JPEG_QUALITY = 76
    private const val PRODUCT_MAX_DIMENSION = 400
    private const val PRODUCT_JPEG_QUALITY = 70
    private const val DATA_URI_PREFIX = "data:image/jpeg;base64,"

    suspend fun uriToCompactDataUri(
        context: Context,
        uri: Uri,
        maxDimension: Int = DEFAULT_MAX_DIMENSION,
        jpegQuality: Int = DEFAULT_JPEG_QUALITY,
        maxChars: Int = 175_000
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalStateException("ছবি পড়া যায়নি।"))

            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                ?: return@withContext Result.failure(IllegalStateException("সঠিক ছবি নির্বাচন করুন।"))

            val scaled = scaleBitmapDown(decoded, maxDimension)
            var quality = jpegQuality
            var dataUri: String
            do {
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                dataUri = "$DATA_URI_PREFIX$encoded"
                quality -= 12
            } while (dataUri.length > maxChars && quality >= 30)

            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()

            if (dataUri.length > maxChars) {
                return@withContext Result.failure(IllegalStateException("ছবির আকার অনেক বড়, অনুগ্রহ করে ছোট ছবি বেছে নিন।"))
            }
            Result.success(dataUri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uriToProductDataUri(context: Context, uri: Uri): Result<String> {
        return uriToCompactDataUri(
            context = context,
            uri = uri,
            maxDimension = PRODUCT_MAX_DIMENSION,
            jpegQuality = PRODUCT_JPEG_QUALITY,
            maxChars = 140_000
        )
    }

    fun decodeDataUriBitmap(dataUri: String): Bitmap? {
        if (!dataUri.startsWith("data:image/")) return null
        val commaIndex = dataUri.indexOf(',')
        if (commaIndex <= 0) return null
        return try {
            val base64Part = dataUri.substring(commaIndex + 1)
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleBitmapDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap
        val ratio = minOf(maxDimension.toFloat() / width, maxDimension.toFloat() / height)
        val newW = (width * ratio).toInt().coerceAtLeast(1)
        val newH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
