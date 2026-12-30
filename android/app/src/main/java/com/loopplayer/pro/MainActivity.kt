package com.loopplayer.pro

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import android.text.InputType
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.ui.PlayerView
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.ListenableFuture
import android.content.ComponentName

@UnstableApi
class MainActivity : Activity() {

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null

    private lateinit var urlInput: EditText
    private lateinit var status: TextView
    private lateinit var playerView: PlayerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 35, 24, 20)
            setBackgroundColor(Color.rgb(16, 16, 28))
        }

        fun text(value: String, size: Float): TextView {
            return TextView(this).apply {
                text = value
                textSize = size
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(8, 12, 8, 12)
            }
        }

        layout.addView(text("∞ LOOP PLAYER PRO", 27f))
        layout.addView(text("Continuous media playback", 14f))

        urlInput = EditText(this).apply {
            hint = "Paste MP3 or MP4 media URL"
            setHintTextColor(Color.LTGRAY)
            setTextColor(Color.WHITE)
            inputType = InputType.TYPE_TEXT_VARIATION_URI
            setSingleLine(true)
            setPadding(15, 12, 15, 12)
        }

        layout.addView(urlInput)

        val loadButton = Button(this).apply {
            text = "LOAD MEDIA"
        }
        layout.addView(loadButton)

        playerView = PlayerView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                230
            )
            useController = true
        }
        layout.addView(playerView)

        val loopSwitch = Switch(this).apply {
            text = "Infinite repeat"
            setTextColor(Color.WHITE)
            isChecked = true
        }
        layout.addView(loopSwitch)

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val play = Button(this).apply { text = "▶ Play" }
        val pause = Button(this).apply { text = "Ⅱ Pause" }
        val restart = Button(this).apply { text = "↻ Restart" }

        controls.addView(play)
        controls.addView(pause)
        controls.addView(restart)
        layout.addView(controls)

        status = text("Connecting to playback service...", 14f)
        layout.addView(status)

        setContentView(layout)

        connectToService()

        loadButton.setOnClickListener {
            val url = urlInput.text.toString().trim()

            if (url.isEmpty()) {
                status.text = "Please paste a media URL."
            } else if (!url.startsWith("https://") &&
                !url.startsWith("http://")) {
                status.text = "Please enter a valid HTTP or HTTPS URL."
            } else {
                loadMedia(url)
            }
        }

        play.setOnClickListener {
            controller?.play()
                ?: run { status.text = "Player is connecting..." }
        }

        pause.setOnClickListener {
            controller?.pause()
        }

        restart.setOnClickListener {
            controller?.seekTo(0)
            controller?.play()
        }

        loopSwitch.setOnCheckedChangeListener { _, checked ->
            controller?.repeatMode =
                if (checked) Player.REPEAT_MODE_ONE
                else Player.REPEAT_MODE_OFF
        }
    }

    private fun connectToService() {

        val token = SessionToken(
            this,
            ComponentName(this, PlaybackService::class.java)
        )

        controllerFuture =
            MediaController.Builder(this, token).buildAsync()

        controllerFuture?.addListener({

            try {
                controller = controllerFuture?.get()
                playerView.player = controller

                controller?.repeatMode = Player.REPEAT_MODE_ONE

                status.text = "Player connected. Ready!"

            } catch (e: Exception) {
                status.text = "Connection failed: ${e.message}"
            }

        }, ContextCompat.getMainExecutor(this))
    }

    private fun loadMedia(url: String) {

        val player = controller

        if (player == null) {
            status.text = "Please wait for player connection."
            return
        }

        try {
            val item = MediaItem.fromUri(Uri.parse(url))

            player.setMediaItem(item)
            player.prepare()
            player.play()

            status.text = "Playing your media."

        } catch (e: Exception) {
            status.text = "Unable to load this media."
        }
    }

    override fun onDestroy() {
        playerView.player = null
        controllerFuture?.let {
            MediaController.releaseFuture(it)
        }
        controller = null
        super.onDestroy()
    }
}
