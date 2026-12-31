package com.hui.littlepiano

import android.os.SystemClock
import android.os.Bundle
import android.content.Intent
import android.app.Activity
import android.net.Uri
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class InteractionTest {
    private fun View.descendants(): Sequence<View> = sequence {
        yield(this@descendants)
        if (this@descendants is ViewGroup) for (i in 0 until childCount) yieldAll(getChildAt(i).descendants())
    }

    @Test fun freePlaySurvivesRecreationAndBackground() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val root = activity.window.decorView
                val label = activity.getString(R.string.free_play)
                val free = root.descendants().first { it.isClickable && it.contentDescription?.toString()?.startsWith(label) == true }
                assertTrue(free.performClick())
                assertTrue(root.descendants().any { it is PianoLayout })
            }
            scenario.recreate()
            scenario.onActivity { activity ->
                val piano = activity.window.decorView.descendants().filterIsInstance<PianoLayout>().first()
                assertEquals(View.VISIBLE, piano.myPieces.visibility)
            }
            scenario.moveToState(Lifecycle.State.CREATED)
            scenario.moveToState(Lifecycle.State.RESUMED)
            scenario.onActivity { activity ->
                val piano = activity.window.decorView.descendants().filterIsInstance<PianoLayout>().first()
                assertEquals(View.VISIBLE, piano.myPieces.visibility)
                assertTrue(piano.home.performClick())
                assertTrue(activity.window.decorView.descendants().any { it is MusicHome })
            }
        }
    }

    @Test fun twoFingersSlideAndCancelReleaseEveryKey() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val events = mutableListOf<String>()
            val keyboard = Keyboard(instrumentation.targetContext,
                { tone, _, _ -> events.add("down:$tone") }, { tone, _ -> events.add("up:$tone") })
            keyboard.slide = true
            keyboard.measure(View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY))
            keyboard.layout(0, 0, 800, 200)
            val start = SystemClock.uptimeMillis()
            fun send(action: Int, points: List<Pair<Int, Float>>, offset: Long) {
                val properties = points.map { (id, _) -> MotionEvent.PointerProperties().apply { this.id = id; toolType = MotionEvent.TOOL_TYPE_FINGER } }.toTypedArray()
                val coords = points.map { (_, x) -> MotionEvent.PointerCoords().apply { this.x = x; y = 100f; pressure = 1f; size = 1f } }.toTypedArray()
                val event = MotionEvent.obtain(start, start + offset, action, points.size, properties, coords,
                    0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0)
                keyboard.dispatchTouchEvent(event)
                event.recycle()
            }
            send(MotionEvent.ACTION_DOWN, listOf(0 to 50f), 0)
            send(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), listOf(0 to 50f, 1 to 150f), 10)
            send(MotionEvent.ACTION_MOVE, listOf(0 to 250f, 1 to 150f), 20)
            send(MotionEvent.ACTION_POINTER_UP or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), listOf(0 to 250f, 1 to 150f), 30)
            send(MotionEvent.ACTION_CANCEL, listOf(0 to 250f), 40)
            assertEquals(listOf("down:DO", "down:RE", "up:DO", "down:MI", "up:RE", "up:MI"), events)
        }
    }

    @Test fun pendingExportIsRestoredAndConsumedOnce() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val id = UUID.randomUUID()
                val saved = Bundle().apply { putString("exportId", id.toString()) }
                val calls = mutableListOf<Pair<UUID, Uri>>()
                val transfer = PieceTransfer(activity, saved, {}, { work, uri -> calls.add(work to uri) })
                val restored = Bundle()
                transfer.save(restored)
                assertEquals(id.toString(), restored.getString("exportId"))
                val uri = Uri.parse("content://test/work")
                val data = Intent().setData(uri)
                transfer.result(702, Activity.RESULT_OK, data)
                transfer.result(702, Activity.RESULT_OK, data)
                assertEquals(listOf(id to uri), calls)
            }
        }
    }

    @Test fun soundPoolCanLoadPlayAndReleaseWithoutNativeStream() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val loaded = CountDownLatch(1)
            lateinit var piano: Piano
            scenario.onActivity { activity ->
                // Never resume FastAudio, so Piano must use its SoundPool path.
                piano = Piano(activity, { if (it) loaded.countDown() }, {})
            }
            try {
                assertTrue("SoundPool samples did not load", loaded.await(15, TimeUnit.SECONDS))
                scenario.onActivity {
                    assertTrue("Audio focus unavailable", piano.acquireFocus())
                    piano.play(Tone.DO, held = true)
                    piano.releaseKey(Tone.DO)
                    piano.silence()
                }
            } finally {
                scenario.onActivity { piano.pause(); piano.release() }
            }
        }
    }

    @Test fun gameControlsAndLanesFitBothOrientations() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val context = instrumentation.targetContext
            val layout = PianoLayout(context)
            layout.mode(false, false, true)
            layout.rhythm.prepare(songs.first(), 1.0, 0)
            fun measure(w: Int, h: Int) {
                val width = context.dp(w)
                val height = context.dp(h)
                layout.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
                layout.layout(0, 0, width, height)
                assertEquals(layout.keyboard.left, layout.rhythm.left)
                assertEquals(layout.keyboard.width, layout.rhythm.width)
                assertTrue(layout.rhythm.height > 0)
                assertTrue(layout.keyboard.height >= context.dp(65))
                assertTrue(layout.playGame.width >= context.dp(48))
            }
            for ((w,h) in listOf(720 to 360, 360 to 720, 320 to 480)) {
                layout.focusOnGame(false)
                measure(w,h)
                assertEquals(View.VISIBLE, layout.gameSpeed.visibility)
                assertEquals(View.GONE, layout.points.visibility)
                layout.focusOnGame(true)
                measure(w,h)
                assertEquals(View.GONE, layout.gameSpeed.visibility)
                assertEquals(View.VISIBLE, layout.points.visibility)
                assertEquals(context.dp(72), layout.playGame.width)
            }
        }
    }
}
