package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Local persistent store for user-selected profile avatar & banner photos
 * saved inside app-internal storage via zero-permission PickVisualMedia URIs.
 */
object ProfileMediaStore {

    private fun safeKey(uid: String): String =
        uid.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }

    private fun avatarFile(context: Context, uid: String): File =
        File(context.filesDir, "profile_avatar_${safeKey(uid)}.jpg")

    private fun bannerFile(context: Context, uid: String): File =
        File(context.filesDir, "profile_banner_${safeKey(uid)}.jpg")

    fun loadAvatar(context: Context, uid: String): Bitmap? =
        decodeFileSafe(avatarFile(context, uid))

    fun loadBanner(context: Context, uid: String): Bitmap? =
        decodeFileSafe(bannerFile(context, uid))

    suspend fun saveAvatar(context: Context, uid: String, uri: Uri): Bitmap? =
        withContext(Dispatchers.IO) {
            saveResizedJpeg(context, uri, avatarFile(context, uid), maxDim = 512, quality = 88)
        }

    suspend fun saveBanner(context: Context, uid: String, uri: Uri): Bitmap? =
        withContext(Dispatchers.IO) {
            saveResizedJpeg(context, uri, bannerFile(context, uid), maxDim = 1080, quality = 84)
        }

    suspend fun clearBanner(context: Context, uid: String) =
        withContext(Dispatchers.IO) {
            val file = bannerFile(context, uid)
            if (file.exists()) file.delete()
        }

    suspend fun clearAvatar(context: Context, uid: String) =
        withContext(Dispatchers.IO) {
            val file = avatarFile(context, uid)
            if (file.exists()) file.delete()
        }

    private fun decodeFileSafe(file: File): Bitmap? = try {
        if (!file.exists() || file.length() == 0L) null
        else BitmapFactory.decodeFile(file.absolutePath)
    } catch (_: Exception) {
        null
    }

    private fun saveResizedJpeg(
        context: Context,
        uri: Uri,
        dest: File,
        maxDim: Int,
        quality: Int
    ): Bitmap? = try {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false
                val maxSide = maxOf(info.size.width, info.size.height)
                if (maxSide > maxDim) {
                    val scale = maxDim.toFloat() / maxSide.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            @Suppress("DEPRECATION")
            val bmp = MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            resizeIfNeeded(bmp, maxDim)
        }

        val scaled = resizeIfNeeded(raw, maxDim)
        FileOutputStream(dest).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            out.flush()
        }
        scaled
    } catch (_: Exception) {
        null
    }

    private fun resizeIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxSide = maxOf(bitmap.width, bitmap.height)
        if (maxSide <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }
}
