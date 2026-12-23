package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object GalleryImageStorage {
    private const val MASCOT_FILE = "lastic_gallery_mascot.png"
    private const val LOGO_FILE = "lastic_gallery_logo.png"

    @Volatile
    private var cachedMascotPair: Pair<Int, Bitmap>? = null

    @Volatile
    private var cachedLogoPair: Pair<Int, Bitmap>? = null

    suspend fun saveMascotFromUri(context: Context, uri: Uri): Result<String> =
        saveSquarePng(context, uri, MASCOT_FILE, targetPx = 384)

    suspend fun saveLogoFromUri(context: Context, uri: Uri): Result<String> =
        saveSquarePng(context, uri, LOGO_FILE, targetPx = 256)

    fun loadBitmap(path: String?, revision: Int = 0, isLogo: Boolean = false): Bitmap? {
        if (path.isNullOrBlank()) return null
        val cached = if (isLogo) cachedLogoPair else cachedMascotPair
        if (cached != null && cached.first == revision && !cached.second.isRecycled) {
            return cached.second
        }
        val file = File(path)
        if (!file.exists()) return null
        return try {
            val bmp = BitmapFactory.decodeFile(file.absolutePath)
            if (bmp != null) {
                if (isLogo) cachedLogoPair = revision to bmp else cachedMascotPair = revision to bmp
            }
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    private suspend fun saveSquarePng(
        context: Context,
        uri: Uri,
        fileName: String,
        targetPx: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return@withContext Result.failure(IllegalStateException("Could not open selected photo."))

            val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (maxDim / sampleSize > targetPx * 2) {
                sampleSize *= 2
            }

            val orientation = resolver.openInputStream(uri)?.use { stream ->
                runCatching {
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawDecoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext Result.failure(IllegalStateException("Selected file is not a valid image."))

            val orientMatrix = Matrix().apply {
                when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                    ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                    ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                    ExifInterface.ORIENTATION_TRANSPOSE -> {
                        postRotate(90f)
                        postScale(-1f, 1f)
                    }
                    ExifInterface.ORIENTATION_TRANSVERSE -> {
                        postRotate(270f)
                        postScale(-1f, 1f)
                    }
                }
            }
            val decoded = if (!orientMatrix.isIdentity) {
                Bitmap.createBitmap(rawDecoded, 0, 0, rawDecoded.width, rawDecoded.height, orientMatrix, true).also {
                    if (it !== rawDecoded) rawDecoded.recycle()
                }
            } else {
                rawDecoded
            }

            val cropSize = minOf(decoded.width, decoded.height).coerceAtLeast(1)
            val startX = ((decoded.width - cropSize) / 2).coerceAtLeast(0)
            val startY = ((decoded.height - cropSize) / 2).coerceAtLeast(0)

            val scale = targetPx.toFloat() / cropSize.toFloat()
            val matrix = Matrix().apply { postScale(scale, scale) }
            val squared = Bitmap.createBitmap(decoded, startX, startY, cropSize, cropSize, matrix, true)
            if (squared !== decoded) decoded.recycle()

            val outFile = File(context.filesDir, fileName)
            FileOutputStream(outFile).use { fos ->
                squared.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            squared.recycle()
            cachedMascotPair = null
            cachedLogoPair = null
            Result.success(outFile.absolutePath)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }
}
