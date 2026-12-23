package com.example.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.Keep
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.example.BuildConfig
import com.example.data.isDevAccountEmail
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

@Keep
@IgnoreExtraProperties
data class AppReleaseDoc(
    val versionCode: Long = 0L,
    val versionName: String = "",
    val downloadUrl: String = "",
    val changelog: String = "",
    val mandatory: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface AppUpdateDownloadState {
    data object Idle : AppUpdateDownloadState
    data class Downloading(
        val progressPercent: Int,
        val downloadedMb: Float,
        val totalMb: Float
    ) : AppUpdateDownloadState
    data class ReadyToInstall(val apkFile: File) : AppUpdateDownloadState
    data class Error(val message: String) : AppUpdateDownloadState
}

object AppUpdateManager {
    const val DEFAULT_RELEASE_APK_URL =
        "https://github.com/faizclavellyn-netizen/mel-ai/releases/latest/download/app-release.apk"
    private const val COLLECTION_APP_META = "appMeta"
    private const val DOC_LATEST_RELEASE = "latestRelease"
    private const val MIN_VALID_APK_BYTES = 500_000L // ~500 KB safety floor to reject HTML error pages
    private const val MAX_REDIRECTS = 6

    fun getInstalledVersionCode(context: Context): Long {
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            PackageInfoCompat.getLongVersionCode(info)
        } catch (_: Exception) {
            BuildConfig.VERSION_CODE.toLong()
        }
    }

    fun getInstalledVersionName(context: Context): String {
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
                ?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME
        } catch (_: Exception) {
            BuildConfig.VERSION_NAME
        }
    }

    fun observeLatestRelease(db: FirebaseFirestore): Flow<AppReleaseDoc?> = flow {
        emitAll(
            db.collection(COLLECTION_APP_META)
                .document(DOC_LATEST_RELEASE)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else {
                        val parsed = snapshot.toObject(
                            AppReleaseDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        val rawCode = snapshot.getLong("versionCode") ?: parsed?.versionCode ?: 0L
                        parsed?.copy(versionCode = rawCode)
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(null)
                }
        )
    }

    suspend fun fetchLatestReleaseOnce(db: FirebaseFirestore): AppReleaseDoc? {
        return try {
            val snapshot = db.collection(COLLECTION_APP_META)
                .document(DOC_LATEST_RELEASE)
                .get()
                .await()
            if (!snapshot.exists()) return null
            val parsed = snapshot.toObject(
                AppReleaseDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val rawCode = snapshot.getLong("versionCode") ?: parsed?.versionCode ?: 0L
            parsed?.copy(versionCode = rawCode)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchApkSizeMb(downloadUrl: String): Float? = withContext(Dispatchers.IO) {
        val cleanUrl = downloadUrl.trim().ifBlank { DEFAULT_RELEASE_APK_URL }
        if (!cleanUrl.startsWith("https://")) return@withContext null
        var connection: HttpURLConnection? = null
        try {
            var currentUrl = cleanUrl
            var redirects = 0
            while (redirects < MAX_REDIRECTS) {
                val url = URL(currentUrl)
                if (!url.protocol.equals("https", ignoreCase = true)) return@withContext null
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "HEAD"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("User-Agent", "MelAI-Android-Updater")
                    connect()
                }
                connection = conn
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location").orEmpty().trim()
                    conn.disconnect()
                    if (location.isEmpty()) return@withContext null
                    currentUrl = if (location.startsWith("http")) location else URL(url, location).toString()
                    redirects++
                    continue
                }
                if (code == HttpURLConnection.HTTP_OK) {
                    val bytes = conn.contentLengthLong
                    return@withContext if (bytes > 0L) bytes / (1024f * 1024f) else null
                }
                return@withContext null
            }
            null
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun publishLatestRelease(
        db: FirebaseFirestore,
        auth: FirebaseAuth,
        versionCode: Long,
        versionName: String,
        downloadUrl: String,
        changelog: String,
        mandatory: Boolean
    ): Result<Unit> {
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Harus login terlebih dahulu."))
            if (!isDevAccountEmail(user.email, user.isEmailVerified)) {
                return Result.failure(IllegalStateException("Hanya akun DEV owner yang dapat menerbitkan pembaruan."))
            }
            val safeUrl = downloadUrl.trim().ifBlank { DEFAULT_RELEASE_APK_URL }
            if (!safeUrl.startsWith("https://") || safeUrl.length < 10 || safeUrl.length > 500) {
                return Result.failure(IllegalArgumentException("URL unduhan APK wajib diawali https:// dan valid."))
            }
            if (versionCode !in 1L..1_000_000L) {
                return Result.failure(IllegalArgumentException("Version code harus antara 1 sampai 1.000.000."))
            }
            val safeName = versionName.trim().take(32)
            if (safeName.isEmpty()) {
                return Result.failure(IllegalArgumentException("Nama versi tidak boleh kosong."))
            }
            val payload = mapOf(
                "versionCode" to versionCode,
                "versionName" to safeName,
                "downloadUrl" to safeUrl,
                "changelog" to changelog.trim().take(1000),
                "mandatory" to mandatory,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(COLLECTION_APP_META)
                .document(DOC_LATEST_RELEASE)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_APP_META/$DOC_LATEST_RELEASE")
            Result.failure(e)
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        versionCode: Long,
        onProgress: (AppUpdateDownloadState.Downloading) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val cleanUrl = downloadUrl.trim()
        if (!cleanUrl.startsWith("https://")) {
            return@withContext Result.failure(IllegalArgumentException("Link APK wajib menggunakan HTTPS."))
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean previous APKs to keep storage tidy
        updatesDir.listFiles()?.forEach { old ->
            if (old.isFile && old.name.endsWith(".apk")) runCatching { old.delete() }
        }
        val targetFile = File(updatesDir, "mel-ai-v$versionCode.apk")
        val tempFile = File(updatesDir, "mel-ai-v$versionCode.apk.part")

        var connection: HttpURLConnection? = null
        try {
            var currentUrl = cleanUrl
            var redirects = 0
            while (redirects < MAX_REDIRECTS) {
                val url = URL(currentUrl)
                if (!url.protocol.equals("https", ignoreCase = true)) {
                    throw IllegalStateException("Redirect ke koneksi non-HTTPS ditolak.")
                }
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "MelAI-Android-Updater")
                    connect()
                }
                connection = conn
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location").orEmpty().trim()
                    conn.disconnect()
                    if (location.isEmpty()) throw IllegalStateException("Redirect link unduhan tidak valid.")
                    currentUrl = if (location.startsWith("http")) location else URL(url, location).toString()
                    redirects++
                    continue
                }
                if (code != HttpURLConnection.HTTP_OK) {
                    throw IllegalStateException("Gagal mengunduh APK (kode HTTP $code).")
                }
                break
            }

            val conn = connection ?: throw IllegalStateException("Tidak dapat terhubung ke server unduhan.")
            val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: -1L
            val totalMb = if (totalBytes > 0L) totalBytes / (1024f * 1024f) else 0f

            var downloaded = 0L
            var lastReportedPct = -1
            conn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val pct = if (totalBytes > 0L) {
                            ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                        } else {
                            0
                        }
                        if (pct != lastReportedPct || totalBytes <= 0L) {
                            lastReportedPct = pct
                            val dlMb = downloaded / (1024f * 1024f)
                            withContext(Dispatchers.Main) {
                                onProgress(
                                    AppUpdateDownloadState.Downloading(
                                        progressPercent = pct,
                                        downloadedMb = dlMb,
                                        totalMb = totalMb
                                    )
                                )
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (downloaded < MIN_VALID_APK_BYTES) {
                tempFile.delete()
                return@withContext Result.failure(
                    IllegalStateException("File unduhan terlalu kecil atau bukan APK valid.")
                )
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            Result.success(targetFile)
        } catch (e: CancellationException) {
            tempFile.delete()
            throw e
        } catch (e: Exception) {
            tempFile.delete()
            Result.failure(IllegalStateException(e.message ?: "Gagal mengunduh pembaruan APK."))
        } finally {
            connection?.disconnect()
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "Gagal membuka installer Android."))
        }
    }
}
