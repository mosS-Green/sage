package com.mossgreen.sage.service

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.mossgreen.sage.manager.StoragePermissionManager
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.regex.Pattern

object MediaDownloader {

    private val initialized = AtomicBoolean(false)
    const val CLEANUP_DELAY_MINUTES = 30L
    private const val STAGING_DIR_NAME = "dl_staging"

    private val YT_URL_PATTERN = Pattern.compile(
        "(https?://)?(www\\.|music\\.|m\\.)?(youtube\\.com/(watch\\?v=|shorts/|live/)|youtu\\.be/)[A-Za-z0-9_-]+[\\S]*",
        Pattern.CASE_INSENSITIVE
    )

    private val FB_URL_PATTERN = Pattern.compile(
        "(https?://)?((www\\.|m\\.|mbasic\\.|web\\.)?facebook\\.com/(watch/?\\?v=|reel/|share/[vr]/|[^\\s/]+/videos/|video\\.php\\?v=)|fb\\.watch/)[^\\s]+",
        Pattern.CASE_INSENSITIVE
    )

    private val IG_URL_PATTERN = Pattern.compile(
        "(https?://)?([a-z0-9-]+\\.)?(instagram\\.com|instagr\\.am)/[^\\s]+",
        Pattern.CASE_INSENSITIVE
    )

    fun extractYouTubeUrl(text: String): String? {
        val matcher = YT_URL_PATTERN.matcher(text)
        return if (matcher.find()) matcher.group(0) else null
    }

    fun extractFacebookUrl(text: String): String? {
        val matcher = FB_URL_PATTERN.matcher(text)
        return if (matcher.find()) matcher.group(0) else null
    }

    fun extractInstagramUrl(text: String): String? {
        val matcher = IG_URL_PATTERN.matcher(text)
        return if (matcher.find()) matcher.group(0) else null
    }

    fun extractVideoUrl(text: String): String? {
        return extractYouTubeUrl(text)
            ?: extractFacebookUrl(text)
            ?: extractInstagramUrl(text)
    }

    fun isAudioOnlyUrl(url: String): Boolean {
        return url.contains("music.youtube.com", ignoreCase = true)
    }

    fun getStagingDir(context: Context): File {
        val dir = File(context.cacheDir, STAGING_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun sweepExpiredStagingFiles(context: Context) {
        val cutoff = System.currentTimeMillis() - CLEANUP_DELAY_MINUTES * 60_000L
        getStagingDir(context).listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) {
                file.delete()
            }
        }
    }

    @Synchronized
    private fun ensureInitialized(context: Context) {
        if (initialized.compareAndSet(false, true)) {
            try {
                val appCtx = context.applicationContext
                YoutubeDL.getInstance().init(appCtx)
                FFmpeg.getInstance().init(appCtx)
            } catch (e: Exception) {
                initialized.set(false)
                throw e
            }
        }
    }

    /**
     * Downloads video+audio (YouTube, Facebook, Instagram) or audio-only (YouTube Music)
     * using yt-dlp into a temporary staging directory.
     */
    fun download(
        context: Context,
        url: String,
        onProgress: (Float, Long, String) -> Unit = { _, _, _ -> }
    ): Result<File> {
        return try {
            ensureInitialized(context)
            sweepExpiredStagingFiles(context)

            var cleanUrl = url.trim()
            if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
                cleanUrl = "https://$cleanUrl"
            }

            val isAudio = isAudioOnlyUrl(cleanUrl)
            val stagingDir = getStagingDir(context)
            val token = System.currentTimeMillis()
            val outputTemplate = File(stagingDir, "%(title).40B_${token}.%(ext)s").absolutePath

            val request = YoutubeDLRequest(cleanUrl).apply {
                addOption("--no-playlist")
                addOption("-o", outputTemplate)
                if (isAudio) {
                    addOption("-x")
                    addOption("--audio-format", "mp3")
                } else {
                    addOption("-f", "bv*[ext=mp4]+ba[ext=m4a]/b[ext=mp4]/bv*+ba/b")
                    addOption("--merge-output-format", "mp4")
                }
            }

            YoutubeDL.getInstance().execute(request) { progress, etaInSeconds, line ->
                onProgress(progress, etaInSeconds, line)
            }

            val downloaded = stagingDir.listFiles()?.firstOrNull { file ->
                file.isFile &&
                    file.name.contains("_${token}.") &&
                    !file.name.endsWith(".part") &&
                    !file.name.endsWith(".ytdl")
            } ?: return Result.failure(Exception("Download finished but output file was not found"))

            Result.success(downloaded)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun updateYtDlp(context: Context): Result<YoutubeDL.UpdateStatus?> {
        return try {
            ensureInitialized(context)
            val status = YoutubeDL.getInstance().updateYoutubeDL(
                context.applicationContext,
                YoutubeDL.UpdateChannel.STABLE
            )
            Result.success(status)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Moves a staged file into Downloads/sage/ (or MediaStore.Downloads on Android 10+ if needed).
     */
    fun saveToDownloads(context: Context, stagedFile: File): Result<String> {
        if (!stagedFile.exists()) {
            return Result.failure(Exception("Temporary file has already been cleared"))
        }
        return try {
            val sageDir = StoragePermissionManager.getSageDownloadDir()
            val destFile = File(sageDir, stagedFile.name)
            try {
                stagedFile.copyTo(destFile, overwrite = true)
                stagedFile.delete()
                MediaScannerConnection.scanFile(
                    context.applicationContext,
                    arrayOf(destFile.absolutePath),
                    null,
                    null
                )
                return Result.success(destFile.name)
            } catch (_: Exception) {
                // Fall back to MediaStore.Downloads on Android 10+ when direct file write is restricted
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val mimeType = mimeTypeFor(stagedFile)
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, stagedFile.name)
                        put(MediaStore.Downloads.MIME_TYPE, mimeType)
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/sage")
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: return Result.failure(Exception("Could not create file in Downloads"))
                    resolver.openOutputStream(uri)?.use { out ->
                        stagedFile.inputStream().use { input -> input.copyTo(out) }
                    } ?: return Result.failure(Exception("Could not write to Downloads"))
                    stagedFile.delete()
                    return Result.success(stagedFile.name)
                }
                throw Exception("Storage permission required to save file")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun mimeTypeFor(file: File): String {
        return when (file.extension.lowercase()) {
            "mp4" -> "video/mp4"
            "webm" -> "video/webm"
            "mkv" -> "video/x-matroska"
            "m4a" -> "audio/mp4"
            "opus" -> "audio/opus"
            "mp3" -> "audio/mpeg"
            else -> "*/*"
        }
    }
}
