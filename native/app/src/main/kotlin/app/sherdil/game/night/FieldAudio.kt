package app.sherdil.game.night

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.util.Log

private const val RATE = 48_000
private const val FRAMES = 240 // 5 ms. Return to the focus callback queue between short writes.
private const val TAG = "SherdilAudio"

/** All methods execute serially on the sound thread. A paused request loses its key. */
internal class FieldPump(private val enable: (Boolean) -> Unit, private val render: (ShortArray) -> Unit) {
    interface Device {
        fun write(pcm: ShortArray, offset: Int): Int
        fun release()
    }

    private val samples = ShortArray(FRAMES * 2)
    private var owner: Any? = null
    private var device: Device? = null

    fun request(key: Any) {
        cancel()
        owner = key
    }

    fun gain(key: Any, open: () -> Device): Boolean {
        if (owner !== key || device != null) return false
        device = open()
        enable(true)
        return true
    }

    fun block(): Boolean {
        val stream = device ?: return false
        render(samples)
        var offset = 0
        while (offset < samples.size) {
            val written = stream.write(samples, offset)
            if (written <= 0) {
                silence()
                return false
            }
            offset += written
        }
        return true
    }

    fun silence() {
        val stream = device ?: return
        device = null
        enable(false)
        stream.release()
    }

    fun cancel() {
        owner = null
        silence()
    }
}

/** Android 8 or later. The UI posts intent only. Focus, rendering and track ownership
 * share a single queue, including asynchronous gain after a phone call. */
internal class FieldAudio(
    context: Context,
    render: (ShortArray) -> Unit,
    private val enable: (Boolean) -> Unit,
    private val prepare: () -> Unit = {},
) {
    constructor(context: Context, mix: FieldMix) : this(context, mix::render, mix::enable, mix::prepare)
    private val app = context.applicationContext
    private val thread = HandlerThread(TAG, Process.THREAD_PRIORITY_AUDIO).apply { start() }
    private val worker = Handler(thread.looper)
    private val manager by lazy { checkNotNull(app.getSystemService(AudioManager::class.java)) }
    private val attributes by lazy {
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    }
    private val pump = FieldPump(enable, render)
    private var request: AudioFocusRequest? = null
    private var playing: Any? = null
    private var prepared = false
    private var closed = false
    @Volatile private var ticket: Any? = null

    fun resume() {
        if (closed || ticket != null) return
        val key = Any()
        ticket = key
        worker.post {
            if (ticket !== key) return@post
            safely {
                if (!prepared) {
                    enable(false)
                    prepare()
                    prepared = true
                }
                if (ticket !== key) return@safely
                pump.request(key)
                val ask = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(attributes)
                    .setWillPauseWhenDucked(true)
                    .setAcceptsDelayedFocusGain(true)
                    .setOnAudioFocusChangeListener({ change ->
                        if (ticket === key) safely {
                            when (change) {
                                AudioManager.AUDIOFOCUS_GAIN -> gain(key)
                                AudioManager.AUDIOFOCUS_LOSS -> drop()
                                else -> mute()
                            }
                        }
                    }, worker).build()
                request = ask
                when (manager.requestAudioFocus(ask)) {
                    AudioManager.AUDIOFOCUS_REQUEST_GRANTED -> gain(key)
                    AudioManager.AUDIOFOCUS_REQUEST_DELAYED -> Unit
                    else -> drop()
                }
            }
        }
    }

    fun pause() {
        if (ticket == null) return
        ticket = null
        worker.post { safely { drop() } }
    }

    fun close() {
        if (closed) return
        closed = true
        pause()
        thread.quitSafely()
    }

    private fun gain(key: Any) {
        if (ticket === key && pump.gain(key) { Track(attributes) }) {
            playing = key
            worker.post(write)
        }
    }

    private val write = object : Runnable {
        override fun run() {
            if (playing == null || playing !== ticket) return
            safely {
                if (pump.block()) worker.post(this) else drop()
            }
        }
    }

    private fun mute() {
        playing = null
        worker.removeCallbacks(write)
        pump.silence()
    }

    private fun drop() {
        val old = request
        request = null
        playing = null
        worker.removeCallbacks(write)
        try {
            pump.cancel()
        } finally {
            if (old != null) manager.abandonAudioFocusRequest(old)
        }
    }

    private inline fun safely(action: () -> Unit) {
        try {
            action()
        } catch (error: RuntimeException) {
            Log.w(TAG, "Field output unavailable", error)
            try { drop() } catch (cleanup: RuntimeException) { Log.w(TAG, "Audio cleanup", cleanup) }
        }
    }

    private class Track(attributes: AudioAttributes) : FieldPump.Device {
        private val output: AudioTrack
        private var blocks = 0L

        init {
            val channels = AudioFormat.CHANNEL_OUT_STEREO
            val encoding = AudioFormat.ENCODING_PCM_16BIT
            val minBytes = AudioTrack.getMinBufferSize(RATE, channels, encoding)
            check(minBytes > 0)
            val format = AudioFormat.Builder().setChannelMask(channels)
                .setSampleRate(RATE).setEncoding(encoding).build()
            output = AudioTrack.Builder().setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(maxOf(minBytes, FRAMES * 4 * 2))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY).build()
            try {
                check(output.state == AudioTrack.STATE_INITIALIZED)
                output.play()
            } catch (error: RuntimeException) {
                output.release()
                throw error
            }
        }

        override fun write(pcm: ShortArray, offset: Int): Int {
            val left = pcm.size - offset
            val written = output.write(pcm, offset, left, AudioTrack.WRITE_BLOCKING)
            if (written == left) blocks++
            if (written == left && (blocks == 1L || blocks % 12_000L == 0L)) {
                Log.i(TAG, "active=${output.playState == AudioTrack.PLAYSTATE_PLAYING} rate=${output.sampleRate} " +
                    "bufferFrames=${output.bufferSizeInFrames} mode=${output.performanceMode} callbacks=$blocks")
            }
            if (written <= 0) Log.w(TAG, "Audio write returned $written")
            return written
        }

        override fun release() {
            try {
                output.pause()
                output.flush()
                Log.i(TAG, "active=false callbacks=$blocks underruns=${output.underrunCount}")
            } finally {
                output.release()
            }
        }
    }
}
