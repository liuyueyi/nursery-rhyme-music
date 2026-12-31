package com.hui.littlepiano

import android.system.Os
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import android.os.SystemClock

@RunWith(AndroidJUnit4::class)
class PieceStorageDeviceTest {
    @Test fun leavingDuringRecordingPersistsDraftInIsolatedDirectory() {
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val dir = File.createTempFile("studio-test-", ".dir", cache)
        assertTrue(dir.delete())
        assertTrue(dir.mkdir())
        val store = PieceStore(dir) { from, to -> Os.rename(from.path, to.path) }
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { activity ->
                    val layout = PianoLayout(activity)
                    val piano = Piano(activity, {}, {})
                    val studio = Studio(activity, layout, piano, dir) { true }
                    studio.enter()
                    layout.studioAction.performClick()
                    val start = SystemClock.uptimeMillis()
                    studio.press(Tone.MI, start, true)
                    studio.release(Tone.MI, start + 50)
                    studio.leave()
                    studio.close()
                    piano.release()
                }
                val deadline = SystemClock.uptimeMillis() + 10000
                var saved: Piece? = null
                while (SystemClock.uptimeMillis() < deadline) {
                    val id = store.list().firstOrNull()?.id
                    val piece = id?.let { runCatching { store.read(it) }.getOrNull() }
                    if (piece?.notes?.singleOrNull()?.length == 50L) { saved = piece; break }
                    Thread.sleep(50)
                }
                assertNotNull("The final draft was not saved", saved)
                assertEquals(Tone.MI, saved!!.notes.single().tone)
                assertEquals("", saved!!.info.title)
            }
        } finally { dir.deleteRecursively() }
    }

    @Test fun checkpointSurvivesStoreRecreationAndAtomicReplacement() {
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val dir = File.createTempFile("piece-test-", ".dir", cache)
        assertTrue(dir.delete())
        assertTrue(dir.mkdir())
        try {
            fun store() = PieceStore(dir) { from, to -> Os.rename(from.path, to.path) }
            val take = TakeRecorder()
            take.press(Tone.DO, Instrument.DIZI, 1000, true)
            val checkpoint = Piece.draft(take.snapshot(1200))
            store().write(checkpoint)
            assertEquals(checkpoint, store().read(checkpoint.info.id))
            take.release(Tone.DO, 1800)
            val finished = Piece.draft(take.finish(1800), checkpoint.info.id, checkpoint.info.created)
            store().write(finished)
            assertEquals(finished, store().read(checkpoint.info.id))
            assertEquals(1, store().list().size)
        } finally { dir.deleteRecursively() }
    }
}
