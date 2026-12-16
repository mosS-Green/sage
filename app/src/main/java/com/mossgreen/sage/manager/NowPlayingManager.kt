package com.mossgreen.sage.manager

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.mossgreen.sage.model.PrefKeys
import com.mossgreen.sage.service.MediaNotificationListenerService

data class NowPlayingTrackInfo(
    val trackName: String,
    val artistName: String,
    val isPlaying: Boolean
)

class NowPlayingManager(private val context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    companion object {
        fun formatOutput(
            shownName: String,
            verb: String,
            trackInfo: NowPlayingTrackInfo
        ): String {
            val cleanVerb = verb.trim().ifEmpty { "listening" }
            val cleanName = shownName.trim().ifEmpty { "I" }
            val verbConjugated = if (cleanVerb.endsWith("ing", ignoreCase = true)) cleanVerb else "${cleanVerb}ing"

            val header = if (trackInfo.isPlaying) {
                val copula = if (cleanName.equals("I", ignoreCase = true)) "am" else "is"
                "$cleanName $copula $verbConjugated to"
            } else {
                "$cleanName was $verbConjugated to"
            }

            val trackLine = if (trackInfo.artistName.isNotBlank()) {
                "> *${trackInfo.trackName}* by _${trackInfo.artistName}_"
            } else {
                "> *${trackInfo.trackName}*"
            }

            return "$header\n$trackLine"
        }
    }

    fun getShownName(): String {
        val custom = prefs.getString(PrefKeys.RN_SHOWN_NAME, "")?.trim() ?: ""
        return custom.ifEmpty { "I" }
    }

    fun setShownName(name: String) {
        prefs.edit().putString(PrefKeys.RN_SHOWN_NAME, name.trim()).apply()
    }

    fun getVerb(): String {
        val verb = prefs.getString(PrefKeys.RN_VERB, "")?.trim() ?: ""
        return verb.ifEmpty { "listening" }
    }

    fun setVerb(verb: String) {
        prefs.edit().putString(PrefKeys.RN_VERB, verb.trim()).apply()
    }

    fun hasNotificationAccess(): Boolean {
        return NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
    }

    fun openNotificationAccessSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun getCurrentTrack(): Result<NowPlayingTrackInfo> {
        if (!hasNotificationAccess()) {
            return Result.failure(Exception("Notification access required for ?rn. Enable it in Settings."))
        }

        return try {
            val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val component = ComponentName(context, MediaNotificationListenerService::class.java)
            val controllers = msm.getActiveSessions(component)
            if (controllers.isEmpty()) {
                return Result.failure(Exception("No active media session found"))
            }

            val playingController = controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING && hasTitle(it)
            }
            val selected = playingController ?: controllers.firstOrNull { hasTitle(it) }
                ?: return Result.failure(Exception("No media metadata available"))

            val meta = selected.metadata ?: return Result.failure(Exception("No media metadata available"))
            val title = meta.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim().orEmpty()
            if (title.isEmpty()) {
                return Result.failure(Exception("No track title found"))
            }

            val artist = (meta.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?: meta.getString(MediaMetadata.METADATA_KEY_AUTHOR)
                ?: "").trim()

            val isPlaying = selected.playbackState?.state == PlaybackState.STATE_PLAYING
            Result.success(NowPlayingTrackInfo(trackName = title, artistName = artist, isPlaying = isPlaying))
        } catch (e: SecurityException) {
            Result.failure(Exception("Notification access required for ?rn. Enable it in Settings."))
        } catch (e: Exception) {
            Result.failure(Exception("Could not read media session: ${e.message}"))
        }
    }

    private fun hasTitle(controller: MediaController): Boolean {
        val title = controller.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
        return !title.isNullOrBlank()
    }
}
