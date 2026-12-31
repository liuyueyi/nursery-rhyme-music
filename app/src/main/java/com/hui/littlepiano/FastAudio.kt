package com.hui.littlepiano

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Handler
import android.os.Looper
import android.os.Debug
import android.os.SystemClock
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors

/** Opens and closes on a serial worker. Only the main thread can publish/use the live handle. */
class FastAudio(context: Context, private val onReady: () -> Unit, private val onDisconnected: () -> Unit) {
    private val resources = context.applicationContext.resources
    private val debug = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var engine = 0L // worker only
    private var live = 0L // main thread only
    private var generation = 0
    val active get() = live != 0L

    private external fun create(): Long
    private external fun load(ptr: Long, id: Int, bytes: ByteArray, rate: Int)
    private external fun start(ptr: Long): Boolean
    private external fun stop(ptr: Long)
    private external fun destroy(ptr: Long)
    private external fun post(ptr: Long, id: Int, timeNs: Long): Boolean
    private external fun status(ptr: Long): Int

    private fun prepare() {
        val began = if (debug) SystemClock.elapsedRealtime() else 0L
        val heapBefore = if (debug) Debug.getNativeHeapAllocatedSize() else 0L
        var bytes = 0L
        System.loadLibrary("pianovoice")
        val ptr = create()
        try {
            for (voice in Instrument.entries) {
                voice.resources.forEachIndexed { i, res ->
                    val data = resources.openRawResource(res).use { it.readBytes() }
                    bytes += data.size
                    // Project WAVs are generated as canonical, uncompressed mono PCM16.
                    val wav = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
                    require(data.size > 46 && data.size % 2 == 0 && wav.getShort(20).toInt() == 1 &&
                        wav.getShort(22).toInt() == 1 && wav.getShort(34).toInt() == 16 &&
                        wav.getInt(40) == data.size - 44 && wav.getInt(24) in 8000..96000)
                    load(ptr, voice.ordinal * 8 + i, data, wav.getInt(24))
                }
            }
            engine = ptr
            if (debug) Log.d(TAG, "audio samples: bytes=$bytes prepareMs=${SystemClock.elapsedRealtime()-began} nativeHeapDelta=${Debug.getNativeHeapAllocatedSize()-heapBefore}")
        } finally {
            if (engine == 0L) destroy(ptr)
        }
    }

    fun resume() {
        val request = ++generation
        live = 0L
        worker.execute {
            try {
                if (engine == 0L) prepare()
                val began = if (debug) SystemClock.elapsedRealtime() else 0L
                if (start(engine)) {
                    if (debug) Log.d(TAG, "audio stream: openMs=${SystemClock.elapsedRealtime()-began}")
                    val ptr = engine
                    main.post {
                        if (request == generation) {
                            live = ptr
                            onReady()
                            monitor(request)
                        }
                    }
                } else Log.w(TAG, "Audio stream unavailable, using SoundPool")
            } catch (error: LinkageError) {
                Log.w(TAG, "Native library unavailable, using SoundPool",error)
            } catch (error: Exception) {
                Log.w(TAG, "Could not initialize audio, using SoundPool",error)
            }
        }
    }

    // Do not log or reopen a disconnected device on the real-time audio thread.
    private fun monitor(request: Int) {
        main.postDelayed({
            if (request == generation && active) {
                val us = status(live)
                if (us == -2) {
                    onDisconnected()
                    resume()
                } else {
                    if (debug && us >= 0) Log.d(TAG,"touch-to-mix: $us us")
                    monitor(request)
                }
            }
        }, 350L)
    }

    fun play(voice: Instrument, tone: Tone, eventTime: Long, held: Boolean): Boolean =
        active && post(live,(if (held) 72 else 0)+voice.ordinal*8+tone.ordinal,if (debug) eventTime*1_000_000L else 0L)

    fun releaseKey(tone: Tone) { if (active) post(live,-2-tone.ordinal,0L) }

    fun silence() { if (active) post(live,-1,0L) }

    fun pause() {
        generation++
        live = 0L
        worker.execute { if (engine != 0L) stop(engine) }
    }

    fun release() {
        generation++
        live = 0L
        worker.execute { if (engine != 0L) destroy(engine) }
        worker.shutdown()
    }

    private companion object { const val TAG = "LittlePiano" }
}
