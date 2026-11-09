package com.orthodox.charity.payment

import android.content.Context
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.util.Log
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import com.orthodox.charity.R

@Composable
internal fun RedCrossCardVideo(modifier: Modifier, playbackActive: Boolean) {
    val context = LocalContext.current
    val video = remember(context) { MutedCardVideoView(context) }
    DisposableEffect(video) { onDispose { video.dispose() } }
    Box(modifier.clipToBounds()) {
        Image(painterResource(R.drawable.red_cross_card_video_poster), null,
            Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        AndroidView(factory = { video }, modifier = Modifier.fillMaxSize(),
            update = { it.playbackActive = playbackActive })
    }
}

/** No audio focus request: the decorative clip must not interrupt payment sounds. */
private class MutedCardVideoView(context: Context) : TextureView(context), TextureView.SurfaceTextureListener {
    private var player: MediaPlayer? = null
    private var surface: Surface? = null
    private var prepared = false
    var playbackActive = false
        set(value) {
            if (field == value) return
            field = value
            val current = player ?: return
            if (prepared) {
                try {
                    if (value && !current.isPlaying) current.start()
                    else if (!value && current.isPlaying) current.pause()
                } catch (error: RuntimeException) {
                    Log.w("RedCrossCardVideo", "Cannot change video playback", error)
                    releasePlayback()
                }
            }
        }

    init {
        isOpaque = true
        alpha = 0f
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        surfaceTextureListener = this
    }

    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
        try {
            val output = Surface(texture)
            surface = output
            val current = MediaPlayer()
            player = current
            current.setVolume(0f, 0f)
            current.isLooping = true
            current.setSurface(output)
            current.setOnPreparedListener { ready ->
                if (player === ready) {
                    prepared = true
                    ready.setVolume(0f, 0f)
                    if (playbackActive) ready.start() else ready.seekTo(0)
                }
            }
            current.setOnInfoListener { ready, what, _ ->
                if (player === ready && what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) alpha = 1f
                false
            }
            current.setOnErrorListener { failed, what, extra ->
                Log.w("RedCrossCardVideo", "Video unavailable: $what/$extra")
                if (player === failed) releasePlayback()
                true
            }
            resources.openRawResourceFd(R.raw.red_cross_card_video).use { file ->
                current.setDataSource(file.fileDescriptor, file.startOffset, file.declaredLength)
            }
            current.prepareAsync()
        } catch (error: java.io.IOException) {
            Log.w("RedCrossCardVideo", "Cannot open card video", error)
            releasePlayback()
        } catch (error: RuntimeException) {
            Log.w("RedCrossCardVideo", "Cannot prepare card video", error)
            releasePlayback()
        }
    }

    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = Unit
    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
        releasePlayback()
        return true
    }

    private fun releasePlayback() {
        prepared = false
        val current = player
        player = null
        current?.release()
        surface?.release()
        surface = null
        alpha = 0f
    }

    fun dispose() {
        surfaceTextureListener = null
        releasePlayback()
    }
}
