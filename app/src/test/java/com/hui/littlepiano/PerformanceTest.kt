package com.hui.littlepiano

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PerformanceTest {
    @get:Rule val files = TemporaryFolder()

    // JVM equivalent of Android's Os.rename, including atomic replacement of the original draft.
    private fun openStore(dir: java.io.File) = PieceStore(dir) { from, to ->
        java.nio.file.Files.move(from.toPath(), to.toPath(),
            java.nio.file.StandardCopyOption.ATOMIC_MOVE, java.nio.file.StandardCopyOption.REPLACE_EXISTING)
    }

    @Test fun holdsAcrossChordAndSilenceSurviveRecording() {
        val take = TakeRecorder()
        take.press(Tone.MI, Instrument.SUONA, 1500, true)
        take.press(Tone.DO, Instrument.KEY, 1500, true)
        take.release(Tone.DO, 1630)
        take.press(Tone.RE, Instrument.DIZI, 2100, true)
        take.release(Tone.RE, 2130)
        take.release(Tone.MI, 3500)
        take.press(Tone.DO, Instrument.GUITAR, 9000, true)
        val notes = take.finish(10500)
        assertEquals(listOf(
            Stroke(Tone.MI, Instrument.SUONA, 0, 2000),
            Stroke(Tone.DO, Instrument.KEY, 0, 130),
            Stroke(Tone.RE, Instrument.DIZI, 600, 30),
            Stroke(Tone.DO, Instrument.GUITAR, 7500, 1500)
        ), notes)
        val player = Timeline(notes)
        player.advance(0) { _, down -> assertTrue(down) }
        assertEquals(setOf(Tone.MI, Tone.DO), player.active.keys)
        player.advance(635) { _, _ -> }
        assertEquals(setOf(Tone.MI), player.active.keys)
        player.advance(7200) { _, _ -> }
        assertTrue(player.active.isEmpty())
        assertEquals(7500L, player.next)
        player.advance(9000) { note, _ -> assertEquals(Instrument.GUITAR, note.voice) }
        assertNull(player.next)
        assertTrue(player.active.isEmpty())
    }

    @Test fun sameMillisecondRetriggerReleasesOldKeyFirst() {
        val track = Timeline(listOf(
            Stroke(Tone.DO,Instrument.KEY,0,40),
            Stroke(Tone.DO,Instrument.XIAO,40,0),
            Stroke(Tone.DO,Instrument.DIZI,40,900)
        ))
        val events = mutableListOf<Boolean>()
        track.advance(42) { _, down -> events.add(down) }
        assertEquals(listOf(true,false,true,false,true), events)
        assertEquals(Instrument.DIZI,track.active[Tone.DO]?.voice)
        track.advance(941) { _, down -> assertFalse(down) }
        assertTrue(track.active.isEmpty())
    }

    @Test fun seekRestoresOnlySoundingKeysAndKeepsReleaseDeadlines() {
        val track = Timeline(listOf(
            Stroke(Tone.DO,Instrument.DIZI,0,1600),
            Stroke(Tone.MI,Instrument.KEY,150,200),
            Stroke(Tone.SOL,Instrument.VIOLIN,200,1800)
        ))
        track.seek(1800)
        assertEquals(setOf(Tone.SOL),track.active.keys)
        track.seek(250)
        assertEquals(3,track.active.size)
        assertEquals(350L,track.next)
        track.advance(1600) { _, down -> assertFalse(down) }
        assertEquals(setOf(Tone.SOL),track.active.keys)
        track.seek(0)
        assertEquals(setOf(Tone.DO),track.active.keys)
    }

    @Test fun failedSavePreservesRecoverableDraft() {
        val dir = files.newFolder()
        val draft = Piece.draft(listOf(Stroke(Tone.DO,Instrument.KEY,0,100)))
        val store = openStore(dir)
        store.write(draft)
        val failing = PieceStore(dir) { _, _ -> throw java.io.IOException("full") }
        assertThrows(java.io.IOException::class.java) {
            failing.write(draft.copy(info = draft.info.copy(title = "作品")))
        }
        assertEquals(draft, store.read(draft.info.id))
        assertEquals(1, dir.listFiles()!!.size)
    }

    @Test fun checkpointRecoversHeldNotesWithoutEndingTheLiveTake() {
        val take = TakeRecorder()
        take.press(Tone.DO, Instrument.DIZI, 1000, true)
        take.press(Tone.MI, Instrument.KEY, 1200, true)
        val dir = files.newFolder()
        val store = openStore(dir)
        val checkpoint = Piece.draft(take.snapshot(1500))
        store.write(checkpoint)
        assertEquals(listOf(500L, 300L), openStore(dir).read(checkpoint.info.id).notes.map { it.length })
        take.release(Tone.MI, 1800)
        take.release(Tone.DO, 2300)
        val finished = Piece.draft(take.finish(2300), checkpoint.info.id, checkpoint.info.created)
        store.write(finished)
        assertEquals(listOf(1300L, 600L), store.read(checkpoint.info.id).notes.map { it.length })
        assertEquals(1, store.list().size)
    }

    @Test fun exportedWorkImportsAsIndependentValidatedCopy() {
        val store = openStore(files.newFolder())
        val original = Piece.draft(listOf(Stroke(Tone.DO, Instrument.DIZI, 0, 800)))
        store.write(original)
        val bytes = java.io.ByteArrayOutputStream().also { output -> store.export(original.info.id) { output } }.toByteArray()
        val imported = store.importPiece(bytes.inputStream())
        assertNotEquals(original.info.id, imported.id)
        assertEquals(original.notes, store.read(imported.id).notes)
        assertEquals(2, store.list().size)
        assertThrows(Exception::class.java) { store.importPiece(bytes.copyOf(bytes.size - 1).inputStream()) }
        assertThrows(Exception::class.java) { store.importPiece((bytes + byteArrayOf(1)).inputStream()) }
        assertEquals(2, store.list().size)
        assertTrue(files.root.walkTopDown().none { it.extension == "tmp" })
    }

    @Test fun oversizeImportDoesNotCreateAWork() {
        val dir = files.newFolder()
        val store = openStore(dir)
        val oversized = object : java.io.InputStream() {
            var remaining = 16 * 1024 * 1024 + 1
            override fun read(): Int = if (remaining-- > 0) 0 else -1
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (remaining <= 0) return -1
                val n = minOf(remaining, len)
                java.util.Arrays.fill(b, off, off + n, 0.toByte())
                remaining -= n
                return n
            }
        }
        assertThrows(java.io.IOException::class.java) { store.importPiece(oversized) }
        assertTrue(store.list().isEmpty())
        assertEquals(0, dir.listFiles()!!.size)
    }

    @Test fun oversizeExportDoesNotOpenOrTruncateDestination() {
        val dir = files.newFolder()
        val store = openStore(dir)
        val piece = Piece.draft(listOf(Stroke(Tone.DO, Instrument.KEY, 0, 100)))
        store.write(piece)
        java.io.RandomAccessFile(dir.resolve("${piece.info.id}.piano"), "rw").use { it.setLength(MAX_PIECE_BYTES + 1) }
        val destination = files.newFile().apply { writeText("keep") }
        var opened = false
        assertThrows(PieceTooLargeException::class.java) {
            store.export(piece.info.id) { opened = true; destination.outputStream() }
        }
        assertFalse(opened)
        assertEquals("keep", destination.readText())
    }

    @Test fun longTakeSurvivesNewStoreAndKeepsIndependentIdentity() {
        val take = TakeRecorder()
        repeat(10000) { i ->
            val tone = Tone.entries[i%8]
            take.press(tone, Instrument.entries[i%9], 200L*i, true)
            take.release(tone, 200L*i + 93)
        }
        val draft = Piece.draft(take.finish(2000000))
        val named = draft.copy(info = draft.info.copy(title = "河边 / 秋天 🎶"))
        val dir = files.newFolder()
        val store = openStore(dir)
        store.write(draft)
        assertEquals(draft, openStore(dir).read(draft.info.id))
        store.write(named)
        assertEquals(listOf(named.info), store.list())
        assertEquals(named, openStore(dir).read(named.info.id))
        assertEquals(10000,named.notes.size)
        val other = Piece.draft(named.notes.take(5))
        store.write(other.copy(info=other.info.copy(title=named.info.title)))
        store.delete(named.info.id)
        assertEquals(other.info.id,store.list().single().id)
    }

    @Test fun quickBufferAndEarlyStopCloseAllHeldNotes() {
        val take = TakeRecorder(8)
        repeat(11) { i -> take.press(Tone.entries[i%8],Instrument.VIOLIN,i*100L,true) }
        val notes = take.finish(1200)
        assertEquals(8,notes.size)
        assertEquals(0L, notes.first().start)
        assertEquals(900L, notes.first().length)
        assertEquals(200L, notes.last().length)
        assertTrue(TakeRecorder().finish(0).isEmpty())
    }
}
