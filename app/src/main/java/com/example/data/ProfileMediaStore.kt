package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Base64
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Supports either an image bitmap or a local muted looping video file for profile banners.
 */
sealed interface BannerMedia {
    data class Image(val bitmap: Bitmap) : BannerMedia
    data class Video(val file: File, val version: Long = file.lastModified()) : BannerMedia
}

/**
 * Local persistent store for user-selected profile avatar & banner (photo or video)
 * saved inside app-internal storage via zero-permission PickVisualMedia URIs,
 * plus compressed Base64 helpers so custom avatars and banners sync via Firestore.
 */
object ProfileMediaStore {

    private const val MAX_VIDEO_BYTES = 45L * 1024L * 1024L
    private const val MAX_AVATAR_B64_CHARS = 78_000
    private const val MAX_BANNER_B64_CHARS = 195_000

    private val decodedCache = LruCache<String, Bitmap>(28)

    private fun safeKey(uid: String): String =
        uid.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }

    private fun avatarFile(context: Context, uid: String): File =
        File(context.filesDir, "profile_avatar_${safeKey(uid)}.jpg")

    private fun bannerImageFile(context: Context, uid: String): File =
        File(context.filesDir, "profile_banner_${safeKey(uid)}.jpg")

    private fun bannerVideoFile(context: Context, uid: String): File =
        File(context.filesDir, "profile_banner_video_${safeKey(uid)}.mp4")

    fun loadAvatar(context: Context, uid: String): Bitmap? =
        decodeFileSafe(avatarFile(context, uid))

    fun loadBannerMedia(context: Context, uid: String): BannerMedia? {
        val video = bannerVideoFile(context, uid)
        if (video.exists() && video.length() > 0L) {
            return BannerMedia.Video(video, video.lastModified())
        }
        val image = decodeFileSafe(bannerImageFile(context, uid))
        return if (image != null) BannerMedia.Image(image) else null
    }

    suspend fun encodeAvatarBase64(bitmap: Bitmap?): String = withContext(Dispatchers.IO) {
        if (bitmap == null) return@withContext ""
        encodeBitmapToBase64(bitmap, maxDim = 160, quality = 68, maxChars = MAX_AVATAR_B64_CHARS)
            .ifEmpty {
                encodeBitmapToBase64(bitmap, maxDim = 120, quality = 48, maxChars = MAX_AVATAR_B64_CHARS)
            }
    }

    suspend fun encodeBannerBase64(media: BannerMedia?): String = withContext(Dispatchers.IO) {
        if (media == null) return@withContext ""
        val sourceBitmap = when (media) {
            is BannerMedia.Image -> media.bitmap
            is BannerMedia.Video -> extractVideoPosterFrame(media.file)
        } ?: return@withContext ""

        encodeBitmapToBase64(sourceBitmap, maxDim = 640, quality = 62, maxChars = MAX_BANNER_B64_CHARS)
            .ifEmpty {
                encodeBitmapToBase64(sourceBitmap, maxDim = 480, quality = 44, maxChars = MAX_BANNER_B64_CHARS)
            }
    }

    fun decodeBase64Bitmap(data: String?): Bitmap? {
        if (data.isNullOrBlank()) return null
        val key = "${data.length}:${data.hashCode()}:${data.take(16)}"
        decodedCache.get(key)?.let { return it }
        return try {
            val bytes = Base64.decode(data, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            decodedCache.put(key, bmp)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    private fun extractVideoPosterFrame(file: File): Bitmap? {
        if (!file.exists() || file.length() == 0L) return null
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun encodeBitmapToBase64(
        bitmap: Bitmap,
        maxDim: Int,
        quality: Int,
        maxChars: Int
    ): String = try {
        val scaled = resizeIfNeeded(bitmap, maxDim)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        if (encoded.length <= maxChars) encoded else ""
    } catch (_: Exception) {
        ""
    }

    suspend fun saveAvatar(context: Context, uid: String, uri: Uri): Bitmap? =
        withContext(Dispatchers.IO) {
            saveResizedJpeg(context, uri, avatarFile(context, uid), maxDim = 512, quality = 88)
        }

    suspend fun saveBannerMedia(context: Context, uid: String, uri: Uri): Result<BannerMedia> =
        withContext(Dispatchers.IO) {
            val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
            if (mime.startsWith("video/")) {
                saveBannerVideo(context, uid, uri)
            } else {
                val bmp = saveResizedJpeg(context, uri, bannerImageFile(context, uid), maxDim = 1080, quality = 84)
                if (bmp != null) {
                    val oldVideo = bannerVideoFile(context, uid)
                    if (oldVideo.exists()) oldVideo.delete()
                    Result.success(BannerMedia.Image(bmp))
                } else {
                    Result.failure(IllegalStateException("Gagal memuat foto banner"))
                }
            }
        }

    private fun saveBannerVideo(context: Context, uid: String, uri: Uri): Result<BannerMedia> {
        val dest = bannerVideoFile(context, uid)
        val temp = File(context.filesDir, "${dest.name}.tmp")
        return try {
            val copiedBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(temp).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_VIDEO_BYTES) {
                            throw IllegalStateException("Ukuran video maksimal 45 MB")
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                    total
                }
            } ?: throw IllegalStateException("Tidak dapat membaca file video")

            if (copiedBytes <= 0L) {
                throw IllegalStateException("File video kosong")
            }

            if (dest.exists()) dest.delete()
            if (!temp.renameTo(dest)) {
                temp.copyTo(dest, overwrite = true)
                temp.delete()
            }
            val oldImg = bannerImageFile(context, uid)
            if (oldImg.exists()) oldImg.delete()

            Result.success(BannerMedia.Video(dest, System.currentTimeMillis()))
        } catch (e: Exception) {
            if (temp.exists()) temp.delete()
            Result.failure(e)
        }
    }

    suspend fun clearBanner(context: Context, uid: String) =
        withContext(Dispatchers.IO) {
            val img = bannerImageFile(context, uid)
            if (img.exists()) img.delete()
            val vid = bannerVideoFile(context, uid)
            if (vid.exists()) vid.delete()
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
