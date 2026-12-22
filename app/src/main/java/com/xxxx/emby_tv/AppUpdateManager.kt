package com.xxxx.emby_tv

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.xxxx.emby_tv.data.remote.HttpClient
import okhttp3.Call
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * Fork: robust in-app updater.
 *
 * Downloads the release APK with the app's own OkHttp client (same proxy / certificate settings
 * as the rest of the app), resumes partial downloads with HTTP Range, retries automatically with
 * a growing delay, reports every failure on screen, checks the downloaded APK, then opens the
 * system installer. Replaces the io.github.azhon:appupdate downloader, which could stay at 0%
 * forever without any error (GitHub downloads are often slow or cut from some networks).
 */
class AppUpdateManager(private val context: Context) {

    companion object {
        private const val TAG = "AppUpdateManager"
        private const val MAX_ATTEMPTS = 8
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile private var cancelled = false
    @Volatile private var currentCall: Call? = null
    private var worker: Thread? = null

    private fun ui(block: () -> Unit) = mainHandler.post(block)

    /**
     * @param onStatus  human readable status (retry information, errors in progress)
     */
    fun startUpdate(
        downloadUrl: String,
        onProgress: ((Int) -> Unit)? = null,
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null,
        onStatus: ((String) -> Unit)? = null,
    ) {
        if (worker?.isAlive == true) return
        cancelled = false
        worker = Thread({
            try {
                val apk = download(downloadUrl, onProgress, onStatus)
                if (cancelled) return@Thread
                checkApk(apk)
                ui {
                    onProgress?.invoke(100)
                    onSuccess?.invoke()
                    install(apk, onError)
                }
            } catch (e: Throwable) {
                if (cancelled) return@Thread
                Log.e(TAG, "Update failed", e)
                ui { onError?.invoke(describe(e)) }
            }
        }, "app-update").apply { isDaemon = true; start() }
    }

    private fun describe(e: Throwable): String =
        "${e.javaClass.simpleName}: ${e.message ?: ""}".take(200)

    private fun download(
        url: String,
        onProgress: ((Int) -> Unit)?,
        onStatus: ((String) -> Unit)?,
    ): File {
        val dir = updateDir()
        val part = File(dir, "OpenEmby-YaYa.apk.part")
        val apk = File(dir, "OpenEmby-YaYa.apk")
        apk.delete()
        // A partial file from another version must not be resumed
        val urlTag = File(dir, "url.txt")
        val sameUrl = try { urlTag.exists() && urlTag.readText() == url } catch (_: Exception) { false }
        if (!sameUrl) {
            part.delete()
            try { urlTag.writeText(url) } catch (e: Exception) { Log.w(TAG, "url tag", e) }
        }

        val client = com.xxxx.emby_tv.data.remote.ModernRoots.apply(context, HttpClient.getClient(context).newBuilder())
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(0, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        var lastError: Throwable? = null
        for (attempt in 1..MAX_ATTEMPTS) {
            if (cancelled) throw InterruptedException("cancelled")
            try {
                val already = if (part.exists()) part.length() else 0L
                val request = Request.Builder().url(url)
                    .header("User-Agent", "OpenEmbyYaYa-Updater")
                    .apply { if (already > 0) header("Range", "bytes=$already-") }
                    .build()
                val call = client.newCall(request)
                currentCall = call
                call.execute().use { response ->
                    if (response.code == 416 && already > 0) {
                        // Server says nothing left: the part file is complete
                        part.renameTo(apk)
                        return apk
                    }
                    if (!response.isSuccessful) {
                        throw java.io.IOException("HTTP ${response.code}")
                    }
                    val append = response.code == 206 && already > 0
                    val body = response.body ?: throw java.io.IOException("empty response")
                    val total = if (append) already + body.contentLength() else body.contentLength()
                    var done = if (append) already else 0L
                    var lastPercent = -1
                    body.byteStream().use { input ->
                        FileOutputStream(part, append).use { out ->
                            val buf = ByteArray(64 * 1024)
                            while (true) {
                                if (cancelled) throw InterruptedException("cancelled")
                                val n = input.read(buf)
                                if (n < 0) break
                                out.write(buf, 0, n)
                                done += n
                                if (total > 0) {
                                    val p = (done * 100 / total).toInt().coerceIn(0, 99)
                                    if (p != lastPercent) {
                                        lastPercent = p
                                        ui { onProgress?.invoke(p) }
                                    }
                                }
                            }
                        }
                    }
                    if (total > 0 && part.length() < total) {
                        throw java.io.IOException("connection closed at ${part.length()}/$total bytes")
                    }
                }
                part.renameTo(apk)
                return apk
            } catch (e: InterruptedException) {
                throw e
            } catch (e: Throwable) {
                if (cancelled) throw InterruptedException("cancelled")
                lastError = e
                Log.w(TAG, "Download attempt $attempt failed", e)
                if (attempt < MAX_ATTEMPTS) {
                    val waitS = minOf(5L * attempt, 30L)
                    ui {
                        onStatus?.invoke(
                            "Attempt $attempt/$MAX_ATTEMPTS failed (${describe(e)}). Retrying in $waitS s…"
                        )
                    }
                    Thread.sleep(waitS * 1000)
                }
            } finally {
                currentCall = null
            }
        }
        throw lastError ?: java.io.IOException("download failed")
    }

    /**
     * Folder for the downloaded APK. Android 7+: private cache + FileProvider.
     * Android 6: the installer needs a file it can read: external cache if writable,
     * otherwise private files made world-readable (allowed before Android 7).
     */
    private fun updateDir(): File {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            return File(context.cacheDir, "update").apply { mkdirs() }
        }
        val candidates = listOfNotNull(
            context.externalCacheDir?.let { File(it, "update") },
            context.getExternalFilesDir(null)?.let { File(it, "update") },
        )
        for (d in candidates) {
            try {
                d.mkdirs()
                val probe = File(d, ".probe")
                probe.writeText("ok")
                probe.delete()
                return d
            } catch (e: Exception) {
                Log.w(TAG, "Not writable: $d", e)
            }
        }
        @Suppress("SetWorldReadable")
        val d = File(context.filesDir, "update").apply {
            mkdirs()
            context.filesDir.setExecutable(true, false)
            setExecutable(true, false)
            setReadable(true, false)
        }
        return d
    }

    private fun checkApk(apk: File) {
        val info = context.packageManager.getPackageArchiveInfo(apk.absolutePath, 0)
            ?: run {
                apk.delete()
                throw java.io.IOException("the downloaded file is not a valid APK")
            }
        if (info.packageName != context.packageName) {
            apk.delete()
            throw java.io.IOException("the downloaded APK is for another app (${info.packageName})")
        }
    }

    private fun install(apk: File, onError: ((String) -> Unit)?) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                // Ask once for "install unknown apps"; the user can then press Retry
                val settings = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                try {
                    context.startActivity(settings)
                } catch (_: Exception) {
                }
            }
            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
            } else {
                apk.setReadable(true, false)
                apk.parentFile?.setExecutable(true, false)
                Uri.fromFile(apk)
            }
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Cannot open installer", e)
            onError?.invoke(describe(e))
        }
    }

    fun cancelUpdate() {
        cancelled = true
        currentCall?.cancel()
    }

    fun getCurrentVersionName(): String {
        return try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            packageInfo.versionName ?: "?"
        } catch (e: PackageManager.NameNotFoundException) {
            "?"
        }
    }

    fun release() {
        cancelUpdate()
    }
}
