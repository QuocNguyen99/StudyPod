package app.studypod.ios

import app.studypod.core.AudioEngine
import app.studypod.core.PlayableItem
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import okio.Path
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioPlayerDelegateProtocol
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionInterruptionNotification
import platform.AVFAudio.AVAudioSessionInterruptionOptionKey
import platform.AVFAudio.AVAudioSessionInterruptionOptionShouldResume
import platform.AVFAudio.AVAudioSessionInterruptionTypeBegan
import platform.AVFAudio.AVAudioSessionInterruptionTypeKey
import platform.AVFAudio.AVAudioSessionMediaServicesWereResetNotification
import platform.AVFAudio.AVAudioSessionRouteChangeNotification
import platform.AVFAudio.AVAudioSessionRouteChangeReasonKey
import platform.AVFAudio.AVAudioSessionRouteChangeReasonOldDeviceUnavailable
import platform.AVFAudio.setActive
import platform.Foundation.NSError
import platform.Foundation.NSNotification
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.MediaPlayer.MPChangePlaybackPositionCommandEvent
import platform.MediaPlayer.MPMediaItemArtwork
import platform.MediaPlayer.MPMediaItemPropertyAlbumTitle
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyArtwork
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommand
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandEvent
import platform.MediaPlayer.MPRemoteCommandHandlerStatusCommandFailed
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess
import platform.UIKit.UIImage
import platform.darwin.NSObject

/** Plays files with AVAudioPlayer and answers the lock screen, headphones and incoming calls. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosAudioEngine : AudioEngine {
    override var listener: AudioEngine.Listener? = null
    override val positionMs: Long get() = player?.let { (it.currentTime * 1000).toLong() } ?: 0
    override val durationMs: Long get() = player?.let { (it.duration * 1000).toLong() } ?: 0

    private var player: AVAudioPlayer? = null
    private var item: PlayableItem? = null
    private var artwork: MPMediaItemArtwork? = null
    private var volume = 1f

    /** What the user asked for. The player itself already reads as stopped when an interruption is announced. */
    private var wantsToPlay = false

    /** True when a phone call or another app paused the music, so it may continue by itself. */
    private var interrupted = false

    private val delegate = object : NSObject(), AVAudioPlayerDelegateProtocol {
        override fun audioPlayerDidFinishPlaying(player: AVAudioPlayer, successfully: Boolean) {
            if (player == this@IosAudioEngine.player) listener?.onEnded()
        }

        override fun audioPlayerDecodeErrorDidOccur(player: AVAudioPlayer, error: NSError?) {
            if (player == this@IosAudioEngine.player) fail(error?.localizedDescription)
        }
    }

    init {
        AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryPlayback, null)
        observeSystem()
        connectRemote()
    }

    override fun load(item: PlayableItem, autoPlay: Boolean) {
        player?.stop()
        this.item = item
        interrupted = false
        artwork = item.artPath?.let(::readArtwork)
        val next = openPlayer(item.path)
        if (next == null || !next.prepareToPlay()) {
            player = null
            fail(null)
            return
        }
        next.delegate = delegate
        next.numberOfLoops = if (item.loop) -1 else 0
        next.volume = volume
        player = next
        if (autoPlay) play() else publish()
    }

    override fun play() {
        val player = player ?: item?.let { return load(it, autoPlay = true) } ?: return
        AVAudioSession.sharedInstance().setActive(true, null)
        val started = player.play()
        wantsToPlay = started
        interrupted = false
        listener?.onPlayingChanged(started)
        publish()
    }

    override fun pause() {
        player?.pause()
        wantsToPlay = false
        interrupted = false
        listener?.onPlayingChanged(false)
        publish()
    }

    override fun seekTo(positionMs: Long) {
        player?.currentTime = positionMs / 1000.0
        publish()
    }

    override fun setVolume(volume: Float) {
        this.volume = volume
        player?.volume = volume
    }

    override fun stop() {
        player?.stop()
        player = null
        item = null
        artwork = null
        wantsToPlay = false
        listener?.onPlayingChanged(false)
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = null
        AVAudioSession.sharedInstance().setActive(false, null)
    }

    private fun fail(reason: String?) {
        listener?.onError(reason ?: "AVAudioPlayer")
    }

    private fun observeSystem() {
        val center = NSNotificationCenter.defaultCenter
        fun observe(name: String?, action: (NSNotification?) -> Unit) {
            center.addObserverForName(name, null, NSOperationQueue.mainQueue, action)
        }
        observe(AVAudioSessionInterruptionNotification) { note ->
            val info = note?.userInfo
            val type = (info?.get(AVAudioSessionInterruptionTypeKey) as? NSNumber)?.unsignedIntegerValue
            if (type == AVAudioSessionInterruptionTypeBegan) {
                // The system has already silenced the player, so only the state follows.
                if (wantsToPlay) {
                    pause()
                    interrupted = true
                }
            } else {
                val options = (info?.get(AVAudioSessionInterruptionOptionKey) as? NSNumber)?.unsignedIntegerValue ?: 0u
                if (interrupted && options and AVAudioSessionInterruptionOptionShouldResume != 0uL) play()
            }
        }
        observe(AVAudioSessionRouteChangeNotification) { note ->
            val reason = (note?.userInfo?.get(AVAudioSessionRouteChangeReasonKey) as? NSNumber)?.unsignedIntegerValue
            // Headphones pulled out: never continue through the loudspeaker.
            if (reason == AVAudioSessionRouteChangeReasonOldDeviceUnavailable) pause()
        }
        observe(AVAudioSessionMediaServicesWereResetNotification) {
            // Every audio object is dead after this rare event.
            player = null
            AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryPlayback, null)
            listener?.onPlayingChanged(false)
        }
    }

    private fun connectRemote() {
        val center = MPRemoteCommandCenter.sharedCommandCenter()
        fun on(command: MPRemoteCommand, action: (MPRemoteCommandEvent?) -> Unit) {
            command.addTargetWithHandler { event ->
                if (item == null) {
                    MPRemoteCommandHandlerStatusCommandFailed
                } else {
                    action(event)
                    MPRemoteCommandHandlerStatusSuccess
                }
            }
        }
        on(center.playCommand) { play() }
        on(center.pauseCommand) { pause() }
        on(center.togglePlayPauseCommand) { if (player?.playing == true) pause() else play() }
        on(center.nextTrackCommand) { listener?.onRemoteNext() }
        on(center.previousTrackCommand) { listener?.onRemotePrevious() }
        on(center.changePlaybackPositionCommand) { event ->
            (event as? MPChangePlaybackPositionCommandEvent)?.let { seekTo((it.positionTime * 1000).toLong()) }
        }
    }

    private fun readArtwork(path: Path): MPMediaItemArtwork? {
        val image = UIImage.imageWithContentsOfFile(path.toString()) ?: return null
        return MPMediaItemArtwork(boundsSize = image.size, requestHandler = { image })
    }

    /** Fills the player on the lock screen. */
    private fun publish() {
        val item = item ?: return
        val info = mutableMapOf<Any?, Any?>(
            MPMediaItemPropertyTitle to item.title,
            MPMediaItemPropertyArtist to item.artist,
            MPMediaItemPropertyAlbumTitle to item.album,
            MPNowPlayingInfoPropertyPlaybackRate to if (player?.playing == true) 1.0 else 0.0,
        )
        // A looping sound has no meaningful position.
        if (!item.loop) {
            info[MPMediaItemPropertyPlaybackDuration] = player?.duration ?: 0.0
            info[MPNowPlayingInfoPropertyElapsedPlaybackTime] = player?.currentTime ?: 0.0
        }
        artwork?.let { info[MPMediaItemPropertyArtwork] = it }
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = info
    }
}

/** Null when the phone cannot read the file as audio. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun openPlayer(path: Path): AVAudioPlayer? = memScoped {
    val error = alloc<ObjCObjectVar<NSError?>>()
    try {
        AVAudioPlayer(contentsOfURL = path.toUrl(), error = error.ptr).takeIf { error.value == null }
    } catch (_: NullPointerException) {
        // An Apple initialiser that gives back nothing arrives in Kotlin as this exception.
        null
    }
}

internal fun Path.toUrl(): NSURL = NSURL.fileURLWithPath(toString())
