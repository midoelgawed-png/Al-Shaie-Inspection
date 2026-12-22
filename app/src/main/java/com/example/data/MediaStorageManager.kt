package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class MediaStorageManager(private val context: Context) {

    private val photosDir: File
        get() = File(context.filesDir, "photos").apply { if (!exists()) mkdirs() }

    private val signaturesDir: File
        get() = File(context.filesDir, "signatures").apply { if (!exists()) mkdirs() }

    private val logosDir: File
        get() = File(context.filesDir, "logos").apply { if (!exists()) mkdirs() }

    val cameraTempDir: File
        get() = File(context.cacheDir, "camera").apply { if (!exists()) mkdirs() }

    val exportsDir: File
        get() = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }

    fun createCameraCaptureFile(): File {
        return File(cameraTempDir, "capture_${UUID.randomUUID()}.jpg")
    }

    /**
     * Copies and downscales an image from a content Uri (Photo Picker or Camera) into internal storage
     * so it persists permanently offline without needing external storage permissions.
     */
    suspend fun saveImageFromUri(uri: Uri, maxDimension: Int = 1600): String? = withContext(Dispatchers.IO) {
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var sampleSize = 1
            val longest = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (longest / sampleSize > maxDimension) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val rotated = applyExifRotationIfNeeded(uri, decoded)
            val scaled = scaleDownIfNeeded(rotated, maxDimension)
            val outFile = File(photosDir, "img_${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            if (scaled !== rotated) scaled.recycle()
            if (rotated !== decoded) rotated.recycle()
            decoded.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    /**
     * Saves a company logo image chosen from the device Photo Picker as a crisp PNG in internal storage.
     */
    suspend fun saveLogoFromUri(uri: Uri, maxDimension: Int = 600): String? = withContext(Dispatchers.IO) {
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var sampleSize = 1
            val longest = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (longest / sampleSize > maxDimension) {
                sampleSize *= 2
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
            } ?: return@withContext null

            val scaled = scaleDownIfNeeded(decoded, maxDimension)
            val outFile = File(logosDir, "logo_${UUID.randomUUID()}.png")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    /**
     * Downloads a company logo from an HTTP/HTTPS URL on demand when online and saves it locally
     * so PDF headers work fully offline afterwards. Returns null safely if offline or invalid.
     */
    suspend fun downloadAndSaveLogo(rawUrl: String, maxDimension: Int = 600): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val trimmed = rawUrl.trim()
                if (!trimmed.startsWith("https://", ignoreCase = true) &&
                    !trimmed.startsWith("http://", ignoreCase = true)
                ) return@withContext null

                val conn = (URL(trimmed).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 10000
                    instanceFollowRedirects = true
                    requestMethod = "GET"
                }
                val bytes = try {
                    if (conn.responseCode !in 200..299) return@withContext null
                    conn.inputStream.use { it.readBytes() }
                } finally {
                    conn.disconnect()
                }
                if (bytes.isEmpty() || bytes.size > 10 * 1024 * 1024) return@withContext null

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

                var sampleSize = 1
                val longest = maxOf(bounds.outWidth, bounds.outHeight)
                while (longest / sampleSize > maxDimension) {
                    sampleSize *= 2
                }
                val decoded = BitmapFactory.decodeByteArray(
                    bytes,
                    0,
                    bytes.size,
                    BitmapFactory.Options().apply { inSampleSize = sampleSize }
                ) ?: return@withContext null

                val scaled = scaleDownIfNeeded(decoded, maxDimension)
                val outFile = File(logosDir, "logo_${UUID.randomUUID()}.png")
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.PNG, 100, fos)
                }
                if (scaled !== decoded) scaled.recycle()
                decoded.recycle()
                outFile.absolutePath
            }.getOrNull()
        }

    suspend fun saveSignatureBitmap(bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        runCatching {
            val outFile = File(signaturesDir, "sig_${UUID.randomUUID()}.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            outFile.absolutePath
        }.getOrNull()
    }

    suspend fun saveBase64File(
        base64: String,
        isSignature: Boolean,
        ext: String,
        isLogo: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val dir = when {
                isLogo -> logosDir
                isSignature -> signaturesDir
                else -> photosDir
            }
            val prefix = when {
                isLogo -> "logo"
                isSignature -> "sig"
                else -> "img"
            }
            val outFile = File(dir, "${prefix}_${UUID.randomUUID()}.$ext")
            outFile.writeBytes(bytes)
            outFile.absolutePath
        }.getOrNull()
    }

    fun readFileAsBase64(path: String?): String? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
        }.getOrNull()
    }

    fun copyFile(path: String, isSignature: Boolean): String? {
        val src = File(path)
        if (!src.exists()) return null
        return runCatching {
            val dir = if (isSignature) signaturesDir else photosDir
            val ext = src.extension.ifBlank { if (isSignature) "png" else "jpg" }
            val dst = File(dir, "${if (isSignature) "sig" else "img"}_${UUID.randomUUID()}.$ext")
            src.copyTo(dst, overwrite = true)
            dst.absolutePath
        }.getOrNull()
    }

    fun deleteFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }

    fun clearAllMedia() {
        runCatching { photosDir.listFiles()?.forEach { it.delete() } }
        runCatching { signaturesDir.listFiles()?.forEach { it.delete() } }
        runCatching { logosDir.listFiles()?.forEach { it.delete() } }
    }

    fun deleteAllExcept(keepPaths: Set<String>, includeLogos: Boolean = false) {
        runCatching {
            photosDir.listFiles()?.forEach { file ->
                if (file.absolutePath !in keepPaths) file.delete()
            }
        }
        runCatching {
            signaturesDir.listFiles()?.forEach { file ->
                if (file.absolutePath !in keepPaths) file.delete()
            }
        }
        if (includeLogos) {
            runCatching {
                logosDir.listFiles()?.forEach { file ->
                    if (file.absolutePath !in keepPaths) file.delete()
                }
            }
        }
    }

    fun decodeThumbnail(path: String, maxDimension: Int = 512): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            var sample = 1
            while (maxOf(opts.outWidth, opts.outHeight) / sample > maxDimension) {
                sample *= 2
            }
            BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
        }.getOrNull()
    }

    fun loadScaledBitmap(path: String, maxWidth: Int, maxHeight: Int): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val bmp = decodeThumbnail(path, maxOf(maxWidth, maxHeight)) ?: return null
            val ratio = minOf(maxWidth.toFloat() / bmp.width, maxHeight.toFloat() / bmp.height, 1f)
            if (ratio < 1f) {
                val scaled = Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * ratio).toInt().coerceAtLeast(1),
                    (bmp.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
                bmp.recycle()
                scaled
            } else {
                bmp
            }
        }.getOrNull()
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    private fun applyExifRotationIfNeeded(uri: Uri, bitmap: Bitmap): Bitmap {
        return runCatching {
            val rotation = readExifOrientationDegrees(uri)
            if (rotation == 0f) return bitmap
            val matrix = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    private fun readExifOrientationDegrees(uri: Uri): Float {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = android.media.ExifInterface(stream)
                when (exif.getAttributeInt(
                    android.media.ExifInterface.TAG_ORIENTATION,
                    android.media.ExifInterface.ORIENTATION_NORMAL
                )) {
                    android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
    }

    @Suppress("unused")
    fun bitmapToJpegBytes(bitmap: Bitmap, quality: Int = 82): ByteArray {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        return baos.toByteArray()
    }
}
