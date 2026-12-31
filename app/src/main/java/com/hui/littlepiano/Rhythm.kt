package com.hui.littlepiano

import kotlin.math.abs
import kotlin.math.roundToLong

// All timing is relative to active play time. No wall clock or render-frame dependencies.
class Rhythm(val song: Song, val rate: Double) {
    enum class Result { PERFECT, GOOD, MISS, WRONG }
    val lead = 1850L
    private val tick = 30000.0 / (song.bpm * rate)
    val times = LongArray(song.notes.size)
    init {
        var ticks = 0
        song.notes.forEachIndexed { i, note ->
            times[i] = lead + (ticks * tick).roundToLong()
            ticks += note.ticks
        }
    }
    val window = minOf(240L, (tick * .78).roundToLong())
    var cursor = 0
        private set
    var points = 0
        private set
    var lastGain = 0
        private set
    var hits = 0
        private set
    var combo = 0
        private set
    var bestCombo = 0
        private set
    val finished get() = cursor == times.size
    var feedback: Result? = null
        private set
    var flashAt = -1000L
        private set
    var flashTone = Tone.DO
        private set

    private fun mark(result: Result, time: Long, tone: Tone) {
        feedback = result
        flashAt = time
        flashTone = tone
        if (result == Result.PERFECT || result == Result.GOOD) {
            combo++
            hits++
            lastGain = (if (result == Result.PERFECT) 100 else 60) + minOf(combo-1, 10)*5
            points += lastGain
            bestCombo = maxOf(bestCombo, combo)
        } else combo = 0
        if (result != Result.WRONG) cursor++
    }

    fun advance(time: Long) {
        while (!finished && time > times[cursor] + window) {
            mark(Result.MISS, time, song.notes[cursor].tone)
        }
    }

    fun press(tone: Tone, time: Long) {
        advance(time)
        if (finished) return
        val distance = abs(time - times[cursor])
        val result = when {
            distance > window || tone != song.notes[cursor].tone -> Result.WRONG
            distance <= 95 -> Result.PERFECT
            else -> Result.GOOD
        }
        mark(result, time, tone)
    }
}

// Keep adjacent eighth notes separated. The note center crosses the target exactly at dt=0.
internal fun fallDuration(round:Rhythm,line:Float,radius:Float):Float =
    minOf(round.lead.toFloat(),((line+radius)*30000.0/
        (round.song.bpm*round.rate*(2*radius+5))).toFloat())

internal fun noteY(dt:Long,line:Float,radius:Float,travel:Float,window:Long):Float =
    if(dt>=0) line-(line+radius)*dt/travel
    else line+radius*.6f*(-dt.toFloat()/window).coerceAtMost(1f)
