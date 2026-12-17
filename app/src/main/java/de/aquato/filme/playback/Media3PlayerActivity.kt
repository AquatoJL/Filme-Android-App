package de.aquato.filme.playback

import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.launch

class Media3PlayerActivity : ComponentActivity() {
    private var player: ExoPlayer? = null
    private var playerView: PlayerView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val source = intent.getStringExtra(EXTRA_URL).orEmpty()
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        if (source.isBlank()) {
            Toast.makeText(this, "Keine Medienquelle angegeben.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        val view = PlayerView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            useController = true
            setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS)
        }
        playerView = view
        setContentView(FrameLayout(this).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            addView(view)
        })

        lifecycleScope.launch {
            runCatching {
                DirectMediaSourceResolver().resolve(source, title)
            }.onSuccess { resolved ->
                val exoPlayer = ExoPlayer.Builder(this@Media3PlayerActivity).build()
                player = exoPlayer
                view.player = exoPlayer
                exoPlayer.addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        Toast.makeText(
                            this@Media3PlayerActivity,
                            "Wiedergabefehler: ${error.errorCodeName}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                })
                val itemBuilder = MediaItem.Builder()
                    .setUri(resolved.uri)
                    .setMediaId(resolved.title)
                resolved.mimeType?.let { mime ->
                    val mediaMime = when (mime) {
                        "application/x-mpegURL" -> MimeTypes.APPLICATION_M3U8
                        "application/dash+xml" -> MimeTypes.APPLICATION_MPD
                        else -> mime
                    }
                    itemBuilder.setMimeType(mediaMime)
                }
                exoPlayer.setMediaItem(itemBuilder.build())
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
            }.onFailure { error ->
                Toast.makeText(
                    this@Media3PlayerActivity,
                    error.message ?: "Quelle konnte nicht geöffnet werden.",
                    Toast.LENGTH_LONG
                ).show()
                finish()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        player?.playWhenReady = true
    }

    override fun onStop() {
        player?.pause()
        super.onStop()
    }

    override fun onDestroy() {
        playerView?.player = null
        player?.release()
        player = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_URL = "de.aquato.filme.playback.URL"
        const val EXTRA_TITLE = "de.aquato.filme.playback.TITLE"
    }
}
