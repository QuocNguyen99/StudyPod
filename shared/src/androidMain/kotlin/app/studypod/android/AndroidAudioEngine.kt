package app.studypod.android

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingSimpleBasePlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import app.studypod.core.AudioEngine
import app.studypod.core.PlayableItem
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

@OptIn(UnstableApi::class)
class AndroidAudioEngine(private val context: Context) : AudioEngine {
    override var listener: AudioEngine.Listener? = null
    override val positionMs: Long get() = player.currentPosition
    override val durationMs: Long get() = player.duration.takeIf { it != C.TIME_UNSET } ?: 0

    private val player: ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
            /* handleAudioFocus = */ true,
        )
        // Headphones pulled out: never continue through the loudspeaker.
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_LOCAL)
        .build()

    /** What the notification, the lock screen and headphones control. */
    val remote: Player = RemotePlayer()

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                listener?.onPlayingChanged(isPlaying)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) listener?.onEnded()
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.w("StudyPod", "Cannot play", error)
                listener?.onError(error.errorCodeName)
            }
        })
    }

    override fun load(item: PlayableItem, autoPlay: Boolean) {
        val about = MediaMetadata.Builder()
            .setTitle(item.title)
            .setArtist(item.artist)
            .setAlbumTitle(item.album)
            .setArtworkUri(item.artPath?.let { Uri.fromFile(it.toFile()) })
            .build()
        player.setMediaItem(MediaItem.Builder().setUri(Uri.fromFile(item.path.toFile())).setMediaMetadata(about).build())
        player.repeatMode = if (item.loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        player.prepare()
        if (autoPlay) play() else player.pause()
    }

    override fun play() {
        // An empty player would report the end of a song that never was.
        if (player.mediaItemCount == 0) return
        try {
            // Keeps the process alive while music plays, and shows the media notification.
            context.startService(Intent(context, PlaybackService::class.java))
        } catch (e: IllegalStateException) {
            // Not allowed from the background. The music still plays for as long as the process lives.
            Log.w("StudyPod", "Playback service not started", e)
        }
        // After an error the player rests until it is prepared again.
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
        player.play()
    }

    override fun pause() = player.pause()
    override fun seekTo(positionMs: Long) = player.seekTo(positionMs)

    override fun setVolume(volume: Float) {
        player.volume = volume
    }

    override fun stop() {
        player.stop()
        player.clearMediaItems()
        context.stopService(Intent(context, PlaybackService::class.java))
    }

    /**
     * The player holds one song at a time, so by itself it would offer no "next" button.
     * This adds the buttons and passes them to the queue.
     */
    private inner class RemotePlayer : ForwardingSimpleBasePlayer(player) {
        override fun getState(): State {
            val state = super.getState()
            val commands = state.availableCommands.buildUpon().addAll(
                COMMAND_SEEK_TO_NEXT, COMMAND_SEEK_TO_NEXT_MEDIA_ITEM, COMMAND_SEEK_TO_PREVIOUS, COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
            )
            return state.buildUpon().setAvailableCommands(commands.build()).build()
        }

        override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
            when (seekCommand) {
                COMMAND_SEEK_TO_NEXT, COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> listener?.onRemoteNext()
                COMMAND_SEEK_TO_PREVIOUS, COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> listener?.onRemotePrevious()
                else -> return super.handleSeek(mediaItemIndex, positionMs, seekCommand)
            }
            return Futures.immediateVoidFuture()
        }
    }
}
