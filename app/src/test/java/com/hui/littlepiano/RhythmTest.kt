package com.hui.littlepiano

import org.junit.Assert.*
import org.junit.Test

class RhythmTest {
    private val tiger = songs.first()

    @Test fun loopsWithoutExtraKeyOrLostRounds() {
        val practice = Practice(tiger)
        repeat(4) { index ->
            tiger.notes.forEach { assertTrue(practice.play(it.tone,loop = true)) }
            assertEquals(index+1,practice.rounds)
            assertEquals(0,practice.position)
            assertFalse(practice.play(Tone.MI,loop = true))
            assertEquals(Tone.DO,practice.target)
        }
        tiger.notes.forEach { practice.play(it.tone) }
        assertTrue(practice.complete)
        assertEquals(5,practice.rounds)
    }

    @Test fun missesAndWrongKeysCannotEarnPoints() {
        val game = Rhythm(tiger,1.0)
        game.press(Tone.DO,0)
        game.press(Tone.LA,game.lead)
        assertEquals(0, game.points)
        game.advance(game.times[1])
        assertEquals(1,game.cursor)
        assertEquals(Rhythm.Result.MISS,game.feedback)
        game.press(Tone.RE,game.times[1]+130)
        assertEquals(60,game.points)
        game.press(Tone.MI,game.times[2])
        assertEquals(165,game.points)
        game.advance(game.times.last()+500)
        assertTrue(game.finished)
        assertEquals(0,game.combo)
        assertEquals(2,game.bestCombo)
        assertEquals(2,game.hits)
        game.press(Tone.DO,game.times.last()+1000)
        assertEquals(165,game.points)
    }

    @Test fun everySongCanBePlayedAtAllSpeeds() {
        assertTrue(songs.size >= 40)
        assertEquals(songs.size,songs.map { it.notes.map(Note::tone) }.distinct().size)
        for (song in songs) {
            assertTrue(song.phrases.all { it.length <= 8 })
            for (speed in listOf(.5,.75,1.0)) {
                val game = Rhythm(song,speed)
                song.notes.forEachIndexed { i,note ->
                    assertEquals(i,game.cursor)
                    game.press(note.tone, game.times[i])
                }
                assertTrue(game.finished)
                assertEquals(song.notes.size,game.hits)
                assertEquals(game.hits,game.bestCombo)
                assertTrue(game.points >= 100*game.hits)
            }
        }
    }

    @Test fun fallingNotesCrossTargetOnBeatAndStayVisibleThroughLateWindow() {
        for (song in songs) for (speed in listOf(.5, .75, 1.0)) {
            val round = Rhythm(song, speed)
            for (line in listOf(172f, 850f)) {
                val radius = 17f
                val travel = fallDuration(round, line, radius)
                assertTrue(travel > 0 && travel <= round.lead)
                fun center(dt: Long) = noteY(dt, line, radius, travel, round.window)
                assertTrue(center(round.lead) <= -radius + .001f)
                assertTrue(center(1) < line)
                assertEquals(line, center(0), .001f)
                assertTrue(center(-round.window) in line..(line + radius))
            }
        }
    }

    @Test fun allVoiceSamplesAreDistinctAndAudible() {
        val raw = java.io.File("src/main/res/raw")
        val signatures = mutableSetOf<Int>()
        for (name in listOf("key","drum","guitar","violin","dizi","suona","xiao","marimba","box")) {
            for (key in 1..8) {
                val file = raw.resolve("$name$key.wav")
                val bytes = file.readBytes()
                assertTrue(signatures.add(bytes.contentHashCode()))
                val data = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                var peak = 0
                for (i in 44 until bytes.size step 2) peak = maxOf(peak,kotlin.math.abs(data.getShort(i).toInt()))
                assertTrue("$file peak $peak",peak in 6000..32766)
            }
        }
    }
}
