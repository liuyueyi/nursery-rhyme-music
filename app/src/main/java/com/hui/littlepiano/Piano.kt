package com.hui.littlepiano

import android.content.Context
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.SystemClock
import android.content.pm.ApplicationInfo
import android.util.Log

enum class Instrument(val labelRes: Int, val resources: IntArray) {
    KEY(R.string.piano, intArrayOf(R.raw.key1, R.raw.key2, R.raw.key3, R.raw.key4, R.raw.key5, R.raw.key6, R.raw.key7, R.raw.key8)),
    DRUM(R.string.drum, intArrayOf(R.raw.drum1, R.raw.drum2, R.raw.drum3, R.raw.drum4, R.raw.drum5, R.raw.drum6, R.raw.drum7, R.raw.drum8)),
    VIOLIN(R.string.violin, intArrayOf(R.raw.violin1, R.raw.violin2, R.raw.violin3, R.raw.violin4, R.raw.violin5, R.raw.violin6, R.raw.violin7, R.raw.violin8)),
    GUITAR(R.string.guitar, intArrayOf(R.raw.guitar1, R.raw.guitar2, R.raw.guitar3, R.raw.guitar4, R.raw.guitar5, R.raw.guitar6, R.raw.guitar7, R.raw.guitar8)),
    SUONA(R.string.suona, intArrayOf(R.raw.suona1, R.raw.suona2, R.raw.suona3, R.raw.suona4, R.raw.suona5, R.raw.suona6, R.raw.suona7, R.raw.suona8)),
    DIZI(R.string.dizi, intArrayOf(R.raw.dizi1, R.raw.dizi2, R.raw.dizi3, R.raw.dizi4, R.raw.dizi5, R.raw.dizi6, R.raw.dizi7, R.raw.dizi8)),
    XIAO(R.string.xiao, intArrayOf(R.raw.xiao1, R.raw.xiao2, R.raw.xiao3, R.raw.xiao4, R.raw.xiao5, R.raw.xiao6, R.raw.xiao7, R.raw.xiao8)),
    BOX(R.string.box, intArrayOf(R.raw.box1, R.raw.box2, R.raw.box3, R.raw.box4, R.raw.box5, R.raw.box6, R.raw.box7, R.raw.box8)),
    MARIMBA(R.string.marimba, intArrayOf(R.raw.marimba1, R.raw.marimba2, R.raw.marimba3, R.raw.marimba4, R.raw.marimba5, R.raw.marimba6, R.raw.marimba7, R.raw.marimba8))
}

class Piano(private val context: Context, onLoaded: (Boolean) -> Unit, private val onInterrupted: () -> Unit) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(12)
        .setAudioAttributes(AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
        .build()
    private val app = context.applicationContext
    private val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var hasFocus = false
    private var listeningForRoute = false
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change < 0 && hasFocus) {
            abandonFocus()
            onInterrupted()
        }
    }
    private val focusRequest = if (Build.VERSION.SDK_INT >= 26) AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
        .setWillPauseWhenDucked(true).setOnAudioFocusChangeListener(focusListener).build() else null
    private val routeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                onInterrupted()
                abandonFocus()
            }
        }
    }
    @Suppress("DEPRECATION")
    fun acquireFocus(): Boolean {
        if (hasFocus) return true
        val result = if (Build.VERSION.SDK_INT >= 26) audio.requestAudioFocus(focusRequest!!)
            else audio.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        hasFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasFocus
    }
    @Suppress("DEPRECATION")
    fun abandonFocus() {
        if (!hasFocus) return
        hasFocus = false
        if (Build.VERSION.SDK_INT >= 26) audio.abandonAudioFocusRequest(focusRequest!!)
        else audio.abandonAudioFocus(focusListener)
    }
    private val prefs = context.getSharedPreferences("practice", Context.MODE_PRIVATE)
    val voices = Tone.entries.map { tone ->
        Instrument.entries.find { it.name == prefs.getString("voice_${tone.symbol}", null) } ?: Instrument.KEY
    }.toMutableList()
    val mixed get() = voices.any { it != voices.first() }
    val label get() = context.getString(if (mixed) R.string.mixed else voices.first().labelRes)
    private val ids = mutableMapOf<Int,Int>()
    private val loaded = mutableSetOf<Int>()
    private val failed = mutableSetOf<Int>()
    private var preview: Tone? = null
    private var closed = false
    private val notifyReady = onLoaded
    private val fast = FastAudio(context, { checkSelection() }, { onInterrupted() })
    private var reported: Boolean? = null
    private val debug = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    private var selectionStarted = SystemClock.elapsedRealtime()
    private var waiting: Pair<Set<Int>, (Boolean) -> Unit>? = null

    // A recording can use instruments outside the current eight-key configuration.
    fun prepareVoices(notes: List<Stroke>, done: (Boolean) -> Unit) {
        if (fast.active) { done(true); return }
        val needed = notes.mapTo(mutableSetOf()) { it.voice.resources[it.tone.ordinal] }
        val sounds = needed.mapTo(mutableSetOf()) { resource ->
            ids.getOrPut(resource) { pool.load(app,resource,1) }
        }
        waiting = sounds to done
        checkVoices()
    }

    private fun checkVoices() {
        val (sounds, done) = waiting ?: return
        val ok = fast.active || sounds.all { it in loaded }
        if (!ok && sounds.none { it == 0 || it in failed }) return
        waiting = null
        done(ok)
    }

    init {
        pool.setOnLoadCompleteListener { _, id, status ->
            if (!closed) {
                if (status == 0) loaded.add(id) else failed.add(id)
                checkSelection()
            }
        }
        loadSelection()
        if (0 in ids.values) android.os.Handler(context.mainLooper).post { if (!closed) checkSelection() }
    }

    // Decode only the eight selected samples, keeping previously used sounds for instant switching.
    private fun soundId(tone: Tone) =
        ids.getValue(voices[tone.ordinal].resources[tone.ordinal])

    private fun loadSelection() {
        Tone.entries.forEach { key ->
            val resource = voices[key.ordinal].resources[key.ordinal]
            ids.getOrPut(resource) { pool.load(app,resource,1) }
        }
    }

    private fun checkSelection() {
        checkVoices()
        val selected = Tone.entries.map(::soundId)
        val ready = when {
            fast.active || selected.all { it in loaded } -> true
            selected.any { it == 0 || it in failed } -> false
            else -> return
        }
        if (reported != ready) {
            if (debug) Log.d("LittlePiano", "audio selection: ready=$ready native=${fast.active} elapsedMs=${SystemClock.elapsedRealtime()-selectionStarted}")
            notifyReady(ready)
        }
        reported = ready
        if (ready) preview?.let { if (acquireFocus()) play(it) }
        preview = null
    }

    fun assign(tone: Tone?, instrument: Instrument) {
        val editor = prefs.edit()
        for (key in Tone.entries) {
            if (tone != null && tone != key) continue
            voices[key.ordinal] = instrument
            editor.putString("voice_${key.symbol}", instrument.name)
        }
        editor.apply()
        silence()
        selectionStarted = SystemClock.elapsedRealtime()
        reported = null
        preview = tone ?: Tone.DO
        loadSelection()
        checkSelection()
    }

    private val streams = IntArray(8)
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    fun releaseKey(tone: Tone) {
        fast.releaseKey(tone)
        val stream = streams[tone.ordinal]
        streams[tone.ordinal] = 0
        if (stream == 0) return
        for (n in 1..12) handler.postDelayed({
            if (!closed) {
                val gain = .86f * (1f-n/12f)
                if (n == 12) pool.stop(stream) else pool.setVolume(stream,gain,gain)
            }
        }, n*15L)
    }

    fun play(tone: Tone, eventTime: Long = 0L, held: Boolean = false, voice: Instrument = voices[tone.ordinal]) {
        if (fast.play(voice,tone,eventTime,held)) return
        val id = ids[voice.resources[tone.ordinal]] ?: return
        if (id in loaded) {
            val loop = held && (voice == Instrument.VIOLIN || voice.ordinal in 4..6)
            val stream = pool.play(id,.86f,.86f,1,if (loop) -1 else 0,1f)
            if (held) streams[tone.ordinal] = stream
        }
    }

    fun silence() {
        waiting = null
        preview = null
        fast.silence()
        streams.forEach { if (it != 0) pool.stop(it) }
        streams.fill(0)
        pool.autoPause()
    }

    @Suppress("DEPRECATION")
    fun resume() {
        if (!listeningForRoute) {
            val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            if (Build.VERSION.SDK_INT >= 33) app.registerReceiver(routeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            else app.registerReceiver(routeReceiver, filter)
            listeningForRoute = true
        }
        fast.resume()
    }
    fun pause() {
        silence()
        abandonFocus()
        if (listeningForRoute) { app.unregisterReceiver(routeReceiver); listeningForRoute = false }
        fast.pause()
    }

    fun release() {
        closed = true
        waiting = null
        handler.removeCallbacksAndMessages(null)
        fast.release()
        pool.release()
    }
}
