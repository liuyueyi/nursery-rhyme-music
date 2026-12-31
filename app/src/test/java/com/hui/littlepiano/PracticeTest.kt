package com.hui.littlepiano

import org.junit.Assert.*
import org.junit.Test

class PracticeTest {
    @Test fun matchesRequestedSequence() {
        val tiger = songs.first()
        assertEquals("两只老虎", tiger.title)
        assertEquals("1231 1231 345 345 665431 665431 151 151", tiger.phrases.joinToString(" "))
        assertEquals(32, tiger.notes.size)
        assertEquals(64, tiger.notes.sumOf { it.ticks })
        val attempt = Practice(tiger, 14)
        assertTrue(attempt.play(Tone.LA))
        assertEquals(Tone.LA, attempt.target)
        assertFalse(attempt.play(Tone.SOL))
        assertTrue(attempt.play(Tone.LA))
        assertEquals(Tone.SOL, attempt.target)
    }

    @Test fun completeEverySongAndRestart() {
        assertEquals(songs.size, songs.map { it.title }.distinct().size)
        for (song in songs) {
            val attempt = Practice(song)
            for ((i, note) in song.notes.withIndex()) {
                assertEquals(note.tone, attempt.target)
                assertEquals(note.tone, Practice(song, i).target)
                val phrase = song.phraseAt(i)
                assertEquals(note.tone.symbol, song.phrases[phrase][i-song.starts[phrase]])
                assertFalse(attempt.play(Tone.entries[(note.tone.ordinal+1)%8]))
                assertEquals(i, attempt.position)
                assertTrue(attempt.play(note.tone))
            }
            assertTrue(attempt.complete)
            assertNull(attempt.target)
            assertFalse(attempt.play(Tone.DO))
            attempt.restart()
            assertEquals(0, attempt.position)
            assertFalse(attempt.complete)
        }
    }

    @Test fun scaleAndSavedBounds() {
        assertEquals("1234567i", Tone.entries.joinToString("") { it.symbol.toString() })
        assertEquals(listOf(0, 2, 4, 5, 7, 9, 11, 12), Tone.entries.map { it.semitones })
        assertEquals(0, Practice(songs.first(), -1).position)
        assertTrue(Practice(songs.first(), 10000).complete)
    }

    @Test fun recordedSamplesAreTunedAndHavePromptAttacks() {
        for (name in listOf("key","guitar","violin","suona","dizi","xiao")) {
            for (tone in Tone.entries) {
                val file = java.io.File("src/main/res/raw/$name${tone.ordinal+1}.wav")
                val bytes = file.readBytes()
                val data = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                val rate = data.getInt(24)
                assertEquals(48000,rate)
                assertEquals(1,data.getShort(22).toInt())
                assertEquals(16,data.getShort(34).toInt())
                assertEquals(bytes.size-44,data.getInt(40))
                val pcm = ShortArray((bytes.size-44)/2)
                data.position(44)
                data.asShortBuffer().get(pcm)
                val onset = pcm.indexOfFirst { kotlin.math.abs(it.toInt()) >= 1311 }
                assertTrue("$file onset $onset",onset in 0 until rate/100)
                // A bowed string or reed can have a stronger overtone than fundamental.
                // Compare normalized periodicity near the nominal period for each note.
                val hz = 440 * Math.pow(2.0, (tone.semitones - 9) / 12.0)
                val period = rate / hz
                fun similarity(lag: Int): Double {
                    var dot = 0.0
                    var norm = 0.0
                    for (i in rate/10 until rate/2 step 3) {
                        val x = pcm[i].toDouble()
                        val y = pcm[i+lag].toDouble()
                        dot += x*y
                        norm += x*x+y*y
                    }
                    return 2*dot/norm
                }
                val best = ((period*.90).toInt()..(period*1.10).toInt()).maxBy { similarity(it) }
                assertTrue("$file expected period $period got $best",kotlin.math.abs(best/period - 1) < .023)
                assertTrue("$file periodicity",similarity(best) > .74)
                assertTrue("$file abrupt tail",kotlin.math.abs(pcm.last().toInt()) < 10)
            }
        }
    }
}
