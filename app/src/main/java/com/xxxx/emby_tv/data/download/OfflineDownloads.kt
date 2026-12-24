package com.xxxx.emby_tv.data.download

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.xxxx.emby_tv.data.model.BaseItemDto
import com.xxxx.emby_tv.data.remote.EmbyApi
import com.xxxx.emby_tv.data.remote.HttpClient
import com.xxxx.emby_tv.data.repository.EmbyRepository
import com.xxxx.emby_tv.data.session.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Call
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/** Fork: one media item saved on the device for offline viewing. */
data class OfflineItem(
    val id: String,
    val accountKey: String,
    val name: String,
    val type: String?,
    val seriesId: String? = null,
    val seriesName: String? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val year: Int? = null,
    val overview: String? = null,
    val runTimeTicks: Long? = null,
    val container: String? = null,
    val mediaSourceId: String? = null,
    val filePath: String? = null,
    val posterPath: String? = null,
    val subtitlePaths: List<OfflineSubtitle> = emptyList(),
    val totalBytes: Long = 0,
    val downloadedBytes: Long = 0,
    val status: String = STATUS_QUEUED,
    val error: String? = null,
    val positionMs: Long = 0,
    val played: Boolean = false,
    val needsSync: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
    val lastPlayedAt: Long = 0,
) {
    val progressPercent: Int
        get() = if (totalBytes > 0) (downloadedBytes * 100 / totalBytes).toInt().coerceIn(0, 100) else 0

    val displayTitle: String
        get() = if (type == "Episode" && seriesName != null) {
            val se = buildString {
                if (seasonNumber != null) append("S").append(seasonNumber)
                if (episodeNumber != null) append("E").append(episodeNumber)
            }
            if (se.isNotEmpty()) "$seriesName · $se · $name" else "$seriesName · $name"
        } else name

    companion object {
        const val STATUS_QUEUED = "queued"
        const val STATUS_DOWNLOADING = "downloading"
        const val STATUS_PAUSED = "paused"
        const val STATUS_DONE = "done"
        const val STATUS_FAILED = "failed"
    }
}

data class OfflineSubtitle(val path: String, val language: String?, val title: String?, val format: String)

/**
 * Fork: offline downloads (original file, like the official Emby app's "Download").
 * The list is persisted as JSON in the app's private files; media files go to the app's
 * external movies folder (no storage permission needed, deleted with the app).
 */
object OfflineDownloads {
    private const val TAG = "OfflineDownloads"
    private val gson = Gson()
    private val _items = MutableStateFlow<List<OfflineItem>>(emptyList())
    val items: StateFlow<List<OfflineItem>> = _items.asStateFlow()
    private var loaded = false
    private val lock = Any()

    @Volatile private var currentCall: Call? = null
    @Volatile private var currentId: String? = null

    private fun indexFile(context: Context) = File(context.filesDir, "offline/index.json")

    fun mediaDir(context: Context): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
            ?.takeIf { (it.isDirectory || it.mkdirs()) && it.canWrite() }
            ?: File(context.filesDir, "media")
        return File(base, "offline").apply { mkdirs() }
    }

    fun freeBytes(context: Context): Long = try {
        StatFs(mediaDir(context).absolutePath).availableBytes
    } catch (_: Exception) {
        0L
    }

    fun ensureLoaded(context: Context) {
        synchronized(lock) {
            if (loaded) return
            loaded = true
            val f = indexFile(context)
            if (f.exists()) {
                try {
                    val type = object : TypeToken<List<OfflineItem>>() {}.type
                    val list: List<OfflineItem> = gson.fromJson(f.readText(), type) ?: emptyList()
                    // A download that was running when the app died goes back to the queue
                    _items.value = list.map {
                        if (it.status == OfflineItem.STATUS_DOWNLOADING) it.copy(status = OfflineItem.STATUS_QUEUED) else it
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Cannot read offline index", e)
                }
            }
        }
    }

    private fun save(context: Context) {
        synchronized(lock) {
            try {
                val f = indexFile(context)
                f.parentFile?.mkdirs()
                val tmp = File(f.parentFile, "index.json.tmp")
                tmp.writeText(gson.toJson(_items.value))
                tmp.renameTo(f)
            } catch (e: Exception) {
                Log.e(TAG, "Cannot save offline index", e)
            }
        }
    }

    private fun update(context: Context, id: String, persist: Boolean = true, block: (OfflineItem) -> OfflineItem) {
        synchronized(lock) {
            _items.value = _items.value.map { if (it.id == id) block(it) else it }
        }
        if (persist) save(context)
    }

    fun get(id: String): OfflineItem? = _items.value.firstOrNull { it.id == id }

    /** A list card for an offline item (home screen rows). */
    fun toBaseItem(item: OfflineItem): BaseItemDto = BaseItemDto(
        id = item.id,
        name = item.name,
        type = item.type,
        seriesId = item.seriesId,
        seriesName = item.seriesName,
        indexNumber = item.episodeNumber,
        parentIndexNumber = item.seasonNumber,
        productionYear = item.year,
        overview = item.overview,
        runTimeTicks = item.runTimeTicks,
        userData = com.xxxx.emby_tv.data.model.UserDataDto(
            playbackPositionTicks = item.positionMs * 10_000,
            played = item.played
        )
    )

    fun accountKey(context: Context): String {
        val s = SessionManager.getInstance(context)
        return "${s.serverUrl}|${s.userId}"
    }

    /** Items of the current account (or all if not logged in). */
    fun visibleItems(context: Context, all: List<OfflineItem>): List<OfflineItem> {
        val key = accountKey(context)
        val mine = all.filter { it.accountKey == key }
        return if (mine.isEmpty() && SessionManager.getInstance(context).userId == null) all else mine
    }

    /**
     * Queues a movie or episode; for a series or season, queues all its episodes.
     * Returns the number of items queued.
     */
    suspend fun enqueue(context: Context, item: BaseItemDto): Int {
        ensureLoaded(context)
        val repo = EmbyRepository.getInstance(context)
        val id = item.id ?: return 0
        val targets: List<BaseItemDto> = when (item.type) {
            "Series", "Season" -> repo.getSeriesList(id)
                .filter { it.type == "Episode" }
            else -> listOf(item)
        }
        var added = 0
        val key = accountKey(context)
        for (t in targets) {
            val tid = t.id ?: continue
            val existing = get(tid)
            if (existing != null && existing.status != OfflineItem.STATUS_FAILED) continue
            val entry = OfflineItem(
                id = tid,
                accountKey = key,
                name = t.name ?: tid,
                type = t.type,
                seriesId = t.seriesId,
                seriesName = t.seriesName,
                seasonNumber = t.parentIndexNumber,
                episodeNumber = t.indexNumber,
                year = t.productionYear,
                overview = t.overview,
                runTimeTicks = t.runTimeTicks,
                positionMs = (t.userData?.playbackPositionTicks ?: 0L) / 10_000,
                played = t.userData?.played == true,
            )
            synchronized(lock) {
                _items.value = _items.value.filterNot { it.id == tid } + entry
            }
            added++
        }
        save(context)
        if (added > 0) startService(context)
        return added
    }

    fun startService(context: Context) {
        val intent = Intent(context, OfflineDownloadService::class.java)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Cannot start download service", e)
        }
    }

    fun pause(context: Context, id: String) {
        update(context, id) { it.copy(status = OfflineItem.STATUS_PAUSED) }
        if (currentId == id) currentCall?.cancel()
    }

    fun resume(context: Context, id: String) {
        update(context, id) { it.copy(status = OfflineItem.STATUS_QUEUED, error = null) }
        startService(context)
    }

    /** Fork: delete the local copy and download it again (e.g. file damaged by an interrupted download). */
    fun redownload(context: Context, id: String) {
        val item = get(id) ?: return
        if (currentId == id) currentCall?.cancel()
        item.filePath?.let { File(it).delete() }
        File(mediaDir(context), "$id.part").delete()
        update(context, id) {
            it.copy(status = OfflineItem.STATUS_QUEUED, filePath = null, downloadedBytes = 0, error = null)
        }
        startService(context)
    }

    fun remove(context: Context, id: String) {
        val item = get(id)
        if (currentId == id) currentCall?.cancel()
        synchronized(lock) { _items.value = _items.value.filterNot { it.id == id } }
        save(context)
        item?.filePath?.let { File(it).delete(); File("$it.part").delete() }
        item?.posterPath?.let { File(it).delete() }
        item?.subtitlePaths?.forEach { File(it.path).delete() }
        // part file named by id
        File(mediaDir(context), "$id.part").delete()
    }

    /** Called by the offline player. */
    /** Fork: "Play from start" for an offline copy. */
    fun restart(context: Context, id: String) {
        update(context, id) { it.copy(positionMs = 0, needsSync = true) }
    }

    fun savePosition(context: Context, id: String, positionMs: Long, durationMs: Long) {
        val played = durationMs > 0 && positionMs >= durationMs * 0.9
        update(context, id) {
            it.copy(
                positionMs = if (played) 0 else positionMs,
                played = played || it.played,
                needsSync = true,
                lastPlayedAt = System.currentTimeMillis()
            )
        }
    }

    /** Sends offline progress back to Emby when the server is reachable again. */
    suspend fun syncWatchState(context: Context) {
        ensureLoaded(context)
        val repo = EmbyRepository.getInstance(context)
        if (!repo.isLoggedIn) return
        val key = accountKey(context)
        for (item in _items.value.filter { it.needsSync && it.accountKey == key }) {
            val ok = try {
                repo.updateUserData(item.id, item.positionMs * 10_000, item.played)
            } catch (_: Exception) {
                false
            }
            if (ok) update(context, item.id) { it.copy(needsSync = false) } else return
        }
    }

    // ===================== Worker (runs in OfflineDownloadService) =====================

    /** Downloads queued items one by one. Returns when the queue is empty. */
    fun runQueue(context: Context, onProgress: (OfflineItem) -> Unit) {
        ensureLoaded(context)
        while (true) {
            val next = _items.value.firstOrNull { it.status == OfflineItem.STATUS_QUEUED } ?: return
            downloadOne(context, next, onProgress)
        }
    }

    private fun downloadOne(context: Context, start: OfflineItem, onProgress: (OfflineItem) -> Unit) {
        val id = start.id
        currentId = id
        update(context, id) { it.copy(status = OfflineItem.STATUS_DOWNLOADING, error = null) }
        try {
            val session = SessionManager.getInstance(context)
            val serverUrl = session.serverUrl ?: throw IllegalStateException("not logged in")
            val apiKey = session.apiKey ?: throw IllegalStateException("not logged in")
            val repo = EmbyRepository.getInstance(context)
            val dir = mediaDir(context)

            // 1. Metadata: media source, container, subtitles
            val full = kotlinx.coroutines.runBlocking { repo.getItemForDownload(id) }
            val source = full.mediaSources?.firstOrNull()
            val container = (source?.container ?: full.container ?: "mkv").split(",").first().lowercase()
            val sourceId = source?.id ?: id
            update(context, id) {
                it.copy(
                    container = container,
                    mediaSourceId = sourceId,
                    totalBytes = source?.size ?: it.totalBytes,
                    overview = full.overview ?: it.overview,
                    runTimeTicks = full.runTimeTicks ?: it.runTimeTicks,
                )
            }

            val client = HttpClient.getClient(context).newBuilder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .callTimeout(0, TimeUnit.SECONDS)
                .build()

            // 2. Poster (small)
            if (get(id)?.posterPath == null) {
                val imgId = if (full.type == "Episode") (full.seriesId ?: id) else id
                val poster = File(dir, "$id.jpg")
                try {
                    val req = Request.Builder()
                        .url("$serverUrl/emby/Items/$imgId/Images/Primary?maxWidth=400&quality=85&api_key=$apiKey")
                        .build()
                    client.newCall(req).execute().use { r ->
                        if (r.isSuccessful) {
                            r.body?.byteStream()?.use { input -> poster.outputStream().use { input.copyTo(it) } }
                            update(context, id) { it.copy(posterPath = poster.absolutePath) }
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "poster failed", e)
                }
            }

            // 3. External / text subtitles not stored inside the file
            val subs = mutableListOf<OfflineSubtitle>()
            val streams = source?.mediaStreams ?: full.mediaStreams ?: emptyList()
            for (st in streams.filter { it.type == "Subtitle" && it.isExternal == true && it.isTextSubtitleStream != false }) {
                val idx = st.index ?: continue
                val subFile = File(dir, "$id.$idx.srt")
                try {
                    val req = Request.Builder()
                        .url("$serverUrl/emby/Videos/$id/$sourceId/Subtitles/$idx/Stream.srt?api_key=$apiKey")
                        .build()
                    client.newCall(req).execute().use { r ->
                        if (r.isSuccessful) {
                            r.body?.byteStream()?.use { input -> subFile.outputStream().use { input.copyTo(it) } }
                            subs += OfflineSubtitle(subFile.absolutePath, st.language, st.displayTitle, "srt")
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "subtitle $idx failed", e)
                }
            }
            if (subs.isNotEmpty()) update(context, id) { it.copy(subtitlePaths = subs) }

            // 4. The original file, resumable
            val part = File(dir, "$id.part")
            val target = File(dir, "$id.$container")
            val url = "$serverUrl/emby/Videos/$id/stream.$container?Static=true&MediaSourceId=$sourceId&api_key=$apiKey" +
                "&DeviceId=${session.deviceId}"
            // Fork: size announced by Emby, used to check the file is really complete
            val expected = source?.size?.takeIf { it > 0 } ?: 0L
            var attempt = 0
            while (true) {
                if (get(id)?.status != OfflineItem.STATUS_DOWNLOADING) return // paused or removed
                attempt++
                try {
                    val already = if (part.exists()) part.length() else 0L
                    val req = Request.Builder().url(url)
                        .apply { if (already > 0) header("Range", "bytes=$already-") }
                        .build()
                    val call = client.newCall(req)
                    currentCall = call
                    call.execute().use { r ->
                        if (r.code == 416 && already > 0) {
                            // Server says we are past the end: only OK if the size matches
                            if (expected > 0 && already != expected) {
                                part.delete()
                                throw java.io.IOException("size mismatch ($already/$expected), restarting")
                            }
                            return@use
                        }
                        if (!r.isSuccessful) throw java.io.IOException("HTTP ${r.code}")
                        val append = r.code == 206 && already > 0
                        val body = r.body ?: throw java.io.IOException("empty response")
                        val total = if (append) already + body.contentLength() else body.contentLength()
                        var done = if (append) already else 0L
                        var lastSave = 0L
                        if (total > 0) update(context, id, persist = false) { it.copy(totalBytes = total) }
                        body.byteStream().use { input ->
                            FileOutputStream(part, append).use { out ->
                                val buf = ByteArray(256 * 1024)
                                while (true) {
                                    val n = input.read(buf)
                                    if (n < 0) break
                                    out.write(buf, 0, n)
                                    done += n
                                    if (done - lastSave > 2L * 1024 * 1024) {
                                        lastSave = done
                                        val d = done
                                        update(context, id, persist = false) { it.copy(downloadedBytes = d) }
                                        get(id)?.let(onProgress)
                                    }
                                }
                            }
                        }
                        if (total > 0 && part.length() < total) {
                            throw java.io.IOException("connection closed at ${part.length()}/$total bytes")
                        }
                        if (expected > 0 && part.length() < expected) {
                            throw java.io.IOException("incomplete: ${part.length()}/$expected bytes")
                        }
                    }
                    break
                } catch (e: Exception) {
                    if (get(id) == null) { part.delete(); return } // removed while downloading
                    if (get(id)?.status != OfflineItem.STATUS_DOWNLOADING) return
                    Log.w(TAG, "download attempt $attempt failed", e)
                    if (attempt >= 30) throw e
                    update(context, id) { it.copy(error = "${e.javaClass.simpleName}: ${e.message}".take(160)) }
                    get(id)?.let(onProgress)
                    Thread.sleep(minOf(5_000L * attempt, 60_000L))
                } finally {
                    currentCall = null
                }
            }
            part.renameTo(target)
            update(context, id) {
                it.copy(
                    status = OfflineItem.STATUS_DONE,
                    filePath = target.absolutePath,
                    downloadedBytes = target.length(),
                    totalBytes = target.length(),
                    error = null
                )
            }
            get(id)?.let(onProgress)
        } catch (e: Throwable) {
            Log.e(TAG, "download failed: $id", e)
            if (get(id)?.status == OfflineItem.STATUS_DOWNLOADING) {
                update(context, id) {
                    it.copy(status = OfflineItem.STATUS_FAILED, error = "${e.javaClass.simpleName}: ${e.message}".take(160))
                }
            }
        } finally {
            currentId = null
        }
    }
}

