package com.hui.littlepiano

import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.widget.Toast
import java.util.concurrent.Executors
import java.util.UUID
import android.net.Uri

internal fun clockText(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    return (seconds / 60).toString().padStart(2,'0') + ":" + (seconds % 60).toString().padStart(2,'0')
}

/** Owns only the free-play screen. Built-in lessons never share a cursor or audio queue with it. */
class Studio(private val host: MainActivity, private val ui: PianoLayout,
             private val piano: Piano, private val storeDirectory: java.io.File = host.filesDir.resolve("pieces"),
             private val ready: () -> Boolean) {
    private val store = PieceStore(storeDirectory) { from, to ->
        android.system.Os.rename(from.path, to.path)
    }
    private val progress = host.getSharedPreferences("studio", 0)
    private val main = Handler(Looper.getMainLooper())
    private val transport = Handler(Looper.getMainLooper())
    private val shelf = PieceShelf(host, this)
    private var closed = false
    private var visible = false
    private var quick = TakeRecorder(8)
    private var capture: TakeRecorder? = null
    private var captureId: UUID? = null
    private var captureCreated = 0L
    private var checkpointBusy = false
    private var checkpointAt = 0L
    private var piece: Piece? = null
    private var practice = false
    private var position = 0
    private var wrong = false
    private var timeline: Timeline? = null
    private var loading = false
    private var pausedAt: Long? = null
    private var started = 0L
    private val now get() = SystemClock.uptimeMillis()
    private val recent = mutableListOf<Tone>()
    private val playing get() = timeline != null
    private val target get() = if (practice) piece?.notes?.getOrNull(position) else null
    private val recording get() = capture != null

    init {
        ui.score.seek = { at ->
            if (!practice && !loading && piece != null) {
                val track = timeline
                if (track == null) listen(at) else {
                    transport.removeCallbacksAndMessages(null)
                    piano.silence()
                    track.seek(at)
                    val paused = pausedAt != null
                    pausedAt = at
                    if (paused) render() else resume()
                }
            }
        }
        ui.myPieces.setOnClickListener { library() }
        ui.replay.setOnClickListener {
            when {
                !playing -> listen()
                loading -> stopPlayback()
                pausedAt != null -> resume()
                else -> pause()
            }
        }
        ui.studioAction.setOnClickListener {
            when {
                playing -> stopPlayback()
                recording -> finishRecording()
                piece == null -> startRecording()
                piece!!.info.title.isEmpty() -> shelf.name(piece!!)
                practice -> { practice = false; wrong = false; render() }
                else -> startPractice()
            }
        }
    }

    private fun message(text: String) = Toast.makeText(host, text, Toast.LENGTH_SHORT).show()
    // Serialize draft, rename and deletion even when the activity is recreated.
    private companion object { val disk = Executors.newSingleThreadExecutor() }
    private fun <T> io(work: () -> T, done: (T) -> Unit) {
        disk.execute {
            val result = runCatching(work)
            main.post {
                if (!closed) result.fold(done) {
                    android.util.Log.e("LittlePiano","Piece storage",it)
                    message(host.getString(if (it is PieceTooLargeException) R.string.piece_too_large else R.string.piece_error))
                }
            }
        }
    }
    fun library() {
        stopPlayback()
        io({ store.list() }) { if (visible && !recording) shelf.list(it) }
    }
    fun save(draft: Piece, title: String) {
        val named = draft.copy(info = draft.info.copy(title = title))
        io({ store.write(named) }) {
            if (piece?.info?.id == named.info.id) {
                piece = named
                if (visible) render()
            }
            message(host.getString(R.string.saved))
        }
    }
    fun progressOf(info: PieceInfo) = progress.getInt(info.id.toString(), 0).coerceIn(0, info.count)
    fun prepareExport(info: PieceInfo, done: () -> Unit) {
        io({ store.validateExport(info.id) }) { if (visible && !recording) done() }
    }
    fun importPiece(uri: Uri) {
        io({
            host.contentResolver.openInputStream(uri)?.use { store.importPiece(it) }
                ?: throw java.io.IOException("Cannot open selected file")
        }) {
            message(host.getString(R.string.piece_imported))
            if (visible && !recording) library()
        }
    }
    fun exportPiece(id: UUID, uri: Uri) {
        io({
            store.export(id) {
                host.contentResolver.openOutputStream(uri, "w")
                    ?: throw java.io.IOException("Cannot open selected file")
            }
        }) { message(host.getString(R.string.piece_exported)) }
    }
    fun delete(info: PieceInfo) {
        io({ store.delete(info.id) }) {
            progress.edit().remove(info.id.toString()).apply()
            if (piece?.info?.id == info.id) {
                piece = null
                practice = false
                if (visible) render()
            }
            if (visible && !recording) library()
        }
    }

    fun open(info: PieceInfo, train: Boolean) {
        io({ store.read(info.id) }) { saved ->
            if (!visible || recording) return@io
            stopPlayback()
            piece = saved
            practice = false
            wrong = false
            render()
            when {
                !train -> listen()
                saved.info.title.isEmpty() -> shelf.name(saved)
                else -> startPractice()
            }
        }
    }

    private fun startPractice() {
        val saved = piece ?: return
        practice = true
        wrong = false
        position = progressOf(saved.info).let { if (it == saved.notes.size) 0 else it }
        piano.prepareVoices(saved.notes) { ok ->
            if (!ok) message(host.getString(R.string.missing_audio))
        }
        render()
    }

    private fun startRecording() {
        ui.keyboard.releaseAll()
        piano.silence()
        capture = TakeRecorder()
        captureId = UUID.randomUUID()
        captureCreated = System.currentTimeMillis()
        checkpointAt = 0L
        piece = null
        practice = false
        wrong = false
        recent.clear()
        quick = TakeRecorder(8)
        render()
        tick()
    }
    private fun finishRecording() {
        val take = capture ?: return
        ui.keyboard.releaseAll()
        transport.removeCallbacksAndMessages(null)
        capture = null
        val notes = take.finish(now)
        if (notes.isNotEmpty()) {
            val draft = Piece.draft(notes, captureId!!, captureCreated)
            piece = draft
            io({ store.write(draft) }) {}
        } else message(host.getString(R.string.no_draft))
        captureId = null
        render()
    }

    private fun checkpoint(time: Long) {
        val take = capture ?: return
        val id = captureId ?: return
        if (take.size == 0 || checkpointBusy) return
        val draft = Piece.draft(take.snapshot(time), id, captureCreated)
        checkpointBusy = true
        checkpointAt = time
        disk.execute {
            val result = runCatching { store.write(draft) }
            main.post {
                checkpointBusy = false
                if (!closed && result.isFailure) {
                    android.util.Log.e("LittlePiano", "Draft checkpoint", result.exceptionOrNull())
                    message(host.getString(R.string.piece_error))
                }
            }
        }
    }

    fun reset() {
        stopPlayback()
        when {
            recording -> return
            practice -> {
                position = 0
                wrong = false
                progress.edit().remove(piece!!.info.id.toString()).apply()
            }
            else -> {
                piece = null
                recent.clear()
                quick = TakeRecorder(8)
            }
        }
        render()
    }

    fun press(tone: Tone, time: Long, held: Boolean) {
        if (playing) stopPlayback()
        val expected = target
        val voice = if (expected?.tone == tone) expected.voice else piano.voices[tone.ordinal]
        piano.play(tone, time, held, voice)
        wrong = false
        if (practice && expected != null) {
            wrong = tone != expected.tone
            if (!wrong) {
                position++
                progress.edit().putInt(piece!!.info.id.toString(), position).apply()
            }
        } else if (piece == null) {
            (capture ?: quick).press(tone, voice, time, held)
            if (capture?.size == 1 && checkpointAt == 0L) checkpoint(time)
            if (recent.size == 8) recent.removeAt(0)
            recent.add(tone)
        }
        ui.keys[tone.ordinal].pulse(wrong)
        ui.score.pulse(wrong)
        render()
    }
    fun release(tone: Tone, time: Long) {
        (capture ?: quick).release(tone, time)
    }

    private fun listen(at: Long = 0) {
        if (!ready() || !piano.acquireFocus()) { message(host.getString(R.string.not_ready)); return }
        ui.keyboard.releaseAll()
        piano.silence()
        val notes = piece?.notes ?: quick.finish(now).ifEmpty {
            Tone.entries.mapIndexed { i, tone -> Stroke(tone, piano.voices[i], i * 420L, 320) }
        }
        val track = Timeline(notes)
        timeline = track
        wrong = false
        loading = true
        render()
        piano.prepareVoices(notes) { ok ->
            if (timeline !== track) return@prepareVoices
            if (!ok) {
                stopPlayback()
                message(host.getString(R.string.audio_retry))
            } else {
                loading = false
                if (at > 0) track.seek(at)
                pausedAt = at
                resume()
            }
        }
    }

    // Schedule only the next deadline against one clock. Long rests and overlapping holds stay intact.
    private fun dispatch() {
        val track = timeline ?: return
        track.advance(now - started) { note, down ->
            if (down) {
                piano.play(note.tone, held = true, voice = note.voice)
                ui.keys[note.tone.ordinal].pulse()
                ui.score.pulse()
            } else piano.releaseKey(note.tone)
        }
        val due = track.next
        if (due == null) {
            transport.removeCallbacksAndMessages(null)
            timeline = null
        } else transport.postAtTime({ dispatch() }, started + due)
        render()
    }
    private fun pause() {
        pausedAt = now - started
        transport.removeCallbacksAndMessages(null)
        piano.silence()
        render()
    }
    private fun resume() {
        val track = timeline ?: return
        if (!piano.acquireFocus()) { message(host.getString(R.string.not_ready)); return }
        started = now - (pausedAt ?: return)
        pausedAt = null
        for (note in track.active.values) piano.play(note.tone, held = true, voice = note.voice)
        dispatch()
        tick()
    }
    fun stopPlayback() {
        if (!playing) return
        transport.removeCallbacksAndMessages(null)
        piano.silence()
        timeline = null
        pausedAt = null
        loading = false
        render()
    }
    fun interruptPlayback() {
        if (loading) stopPlayback() else if (playing && pausedAt == null) pause()
    }
    private fun tick() {
        if (playing || recording) {
            if (recording && now - checkpointAt >= 2000L) checkpoint(now)
            updateTime()
            transport.postDelayed({ tick() }, 200L)
        }
    }
    private fun updateTime() {
        capture?.let {
            ui.freeCaption.text = if (it.size == 0) host.getString(R.string.waiting) else host.getString(R.string.duration_count, clockText(it.elapsed(now)), it.size)
        }
        timeline?.let {
            ui.hint.text = if (loading) host.getString(R.string.load_voice) else
                "${clockText(pausedAt ?: (now - started))} / ${clockText(it.duration)}"
        }
    }
    fun enter() { visible = true }
    fun leave() {
        stopPlayback()
        if (recording) finishRecording()
        visible = false
    }
    fun close() {
        closed = true
        transport.removeCallbacksAndMessages(null)
        main.removeCallbacksAndMessages(null)
    }


    fun render() {
        ui.keepScreenOn = recording || (playing && pausedAt == null)
        val saved = piece
        val track = timeline
        val expected = target
        val index = track?.last ?: if (practice) position else 0
        val notes = track?.notes ?: saved?.notes
        val score = ui.score
        score.seekEnabled = !practice && !loading && saved != null
        score.history.clear()
        score.replay = -1
        if (notes == null) score.history.addAll(recent) else {
            val first = minOf(index / 8 * 8, (notes.size - 1) / 8 * 8)
            for (n in first until minOf(notes.size, first + 8)) score.history.add(notes[n].tone)
            if (playing || expected != null) score.replay = index - first
        }
        score.showRoll(saved?.notes, saved?.info?.duration ?: 0,
            pausedAt ?: expected?.start ?: if (practice && !playing) saved?.info?.duration ?: 0 else 0,
            if (playing && !loading && pausedAt == null) started else null)
        score.contentDescription = score.history.joinToString { host.spoken(it) }.ifEmpty { host.getString(R.string.eight_notes) }
        score.invalidate()
        ui.showResult(false)
        ui.hint.setOnClickListener(null)
        ui.hint.isClickable = false
        ui.hint.setTextColor(if (wrong) 0xffa34228.toInt() else ink)
        ui.hint.text = when {
            !ready() -> host.getString(R.string.preparing)
            expected != null -> {
                val length = if (expected.length >= 500) host.getString(R.string.hold_seconds, (expected.length+50)/100/10.0) else ""
                host.getString(if (wrong) R.string.try_this else R.string.hit_this,host.spoken(expected.tone)) + length
            }
            practice -> host.getString(R.string.practice_done)
            saved != null -> host.getString(R.string.duration_count, clockText(saved.info.duration), saved.notes.size)
            else -> recent.lastOrNull()?.let { host.spoken(it) } ?: if (recording) host.getString(R.string.first_note) else host.getString(R.string.glide)
        }
        ui.freeCaption.setTextColor(if (recording) 0xffad3543.toInt() else ink)
        ui.freeCaption.text = when {
            practice && !playing -> host.getString(R.string.practice_progress, position, saved!!.notes.size)
            saved != null -> saved.info.title.ifEmpty { host.getString(R.string.untitled) }
            playing -> host.getString(R.string.playing)
            recent.isEmpty() -> host.getString(R.string.learn_scale)
            else -> host.getString(R.string.improv, recent.size)
        }
        ui.studioAction.text = when {
            playing || recording -> host.getString(R.string.stop)
            saved == null -> host.getString(R.string.record)
            saved.info.title.isEmpty() -> host.getString(R.string.save)
            practice -> host.getString(R.string.end)
            else -> host.getString(R.string.practice)
        }
        val tint = when {
            recording -> 0xffb12d44.toInt()
            playing -> ink
            saved == null -> 0xffffe6ea.toInt()
            else -> 0xff196859.toInt()
        }
        if (ui.studioAction.tag != tint) {
            ui.studioAction.tint(tint, if (saved == null && !recording && !playing) 0xffac2846.toInt() else Color.WHITE)
            ui.studioAction.tag = tint
        }
        ui.replay.visibility = if (recording) View.GONE else View.VISIBLE
        ui.replay.text = when {
            loading -> host.getString(R.string.cancel)
            pausedAt != null -> host.getString(R.string.resume_piece)
            playing -> host.getString(R.string.pause_piece)
            practice -> host.getString(R.string.demo_piece)
            saved == null && recent.isEmpty() -> host.getString(R.string.scale)
            else -> host.getString(R.string.play_piece)
        }
        ui.myPieces.isEnabled = !recording
        ui.myPieces.alpha = if (recording) .45f else 1f
        ui.reset.text = when {
            practice -> host.getString(R.string.restart)
            saved != null -> host.getString(R.string.back_free)
            else -> host.getString(R.string.clear)
        }
        ui.reset.isEnabled = !recording
        ui.reset.alpha = if (recording) 0f else 1f
        val currentVoice = track?.notes?.getOrNull(index)?.voice ?: expected?.voice
        ui.instrument.isEnabled = !playing && !practice
        ui.instrument.text = host.getString(R.string.instrument, currentVoice?.let { host.getString(it.labelRes) } ?: piano.label)
        ui.instrument.contentDescription = ui.instrument.text
        for (key in ui.keys) {
            key.guided = !playing && key.tone == expected?.tone
            key.isActivated = !loading && pausedAt == null && track?.active?.containsKey(key.tone) == true
            key.voice = when {
                playing -> track?.active?.get(key.tone)?.voice?.let { host.getString(it.labelRes) }.orEmpty()
                practice -> if (key.guided) expected?.voice?.let { host.getString(it.labelRes) }.orEmpty() else ""
                piano.mixed -> host.getString(piano.voices[key.tone.ordinal].labelRes)
                else -> ""
            }
        }
        updateTime()
    }
}
