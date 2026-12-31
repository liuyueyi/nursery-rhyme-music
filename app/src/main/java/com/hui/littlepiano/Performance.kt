package com.hui.littlepiano

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

const val MAX_PIECE_BYTES = 16L * 1024 * 1024
class PieceTooLargeException : IOException("Work exceeds the 16 MiB transfer limit")

/** All times are milliseconds of monotonic uptime, relative to the first strike. */
data class Stroke(val tone: Tone, val voice: Instrument, val start: Long, val length: Long) {
    val end get() = start + length
}

class TakeRecorder(private val limit: Int = Int.MAX_VALUE) {
    private val strikes = ArrayList<Stroke>()
    private val down = mutableMapOf<Tone, Int>()
    private var origin = 0L
    val size get() = strikes.size
    fun elapsed(now: Long) = if (size == 0) 0L else (now - origin).coerceAtLeast(0)
    fun press(tone: Tone, voice: Instrument, now: Long, held: Boolean) {
        if (strikes.isEmpty()) origin = now
        release(tone, now)
        if (size == limit) {
            strikes.removeAt(0)
            down.entries.removeAll { it.value == 0 }
            down.entries.forEach { it.setValue(it.value - 1) }
        }
        val start = maxOf(elapsed(now), strikes.lastOrNull()?.start ?: 0)
        if (held) down[tone] = size
        strikes.add(Stroke(tone, voice, start, if (held) 0 else 300))
    }
    fun release(tone: Tone, now: Long) {
        val index = down.remove(tone) ?: return
        val note = strikes[index]
        strikes[index] = note.copy(length = (elapsed(now) - note.start).coerceAtLeast(0))
    }
    fun finish(now: Long): List<Stroke> {
        for (tone in down.keys.toList()) release(tone, now)
        return snapshot(now)
    }
    // A checkpoint closes held notes only in the copy, leaving the live take untouched.
    fun snapshot(now: Long): List<Stroke> {
        if (strikes.isEmpty()) return emptyList()
        val offset = strikes.first().start
        val held = down.values.toSet()
        val at = elapsed(now)
        return strikes.mapIndexed { index, note ->
            note.copy(start = note.start - offset,
                length = if (index in held) (at - note.start).coerceAtLeast(0) else note.length)
        }
    }
}

data class StrokeEvent(val at: Long, val index: Int, val down: Boolean)

// The index breaks ties: release an old strike before repeating it, including same-ms glides.
class Timeline(val notes: List<Stroke>) {
    val events = notes.flatMapIndexed { index, note ->
        listOf(StrokeEvent(note.start, index, true), StrokeEvent(note.end, index, false))
    }.sortedWith(compareBy({ it.at }, { it.index }))
    val duration = events.last().at
    val active = mutableMapOf<Tone, Stroke>()
    var last = 0
        private set
    private var cursor = 0
    val next get() = events.getOrNull(cursor)?.at

    fun seek(position: Long) {
        active.clear()
        last = 0
        cursor = 0
        advance(position) { _, _ -> }
    }

    fun advance(position: Long, emit: (Stroke, Boolean) -> Unit) {
        while (cursor < events.size && events[cursor].at <= position) {
            val event = events[cursor++]
            val note = notes[event.index]
            if (event.down) {
                active[note.tone] = note
                last = event.index
            } else active.remove(note.tone)
            emit(note, event.down)
        }
    }
}

data class PieceInfo(val id: UUID, val title: String, val created: Long, val count: Int, val duration: Long)
data class Piece(val info: PieceInfo, val notes: List<Stroke>) {
    companion object {
        fun draft(notes: List<Stroke>, id: UUID = UUID.randomUUID(), created: Long = System.currentTimeMillis()) = Piece(PieceInfo(id, "", created,
            notes.size, notes.maxOf { it.end }), notes)
    }
}

/** One versioned file per work. Titles never become paths. Only headers are read for the shelf. */
class PieceStore(private val dir: File, private val replace: (File, File) -> Unit) {
    private fun file(id: UUID) = File(dir, "$id.piano")
    private val magic = 0x50494101
    fun write(piece: Piece) {
        if (!dir.isDirectory && !dir.mkdirs()) throw IOException("无法创建作品目录")
        val meta = piece.info
        val temp = File.createTempFile("piece-", ".tmp", dir)
        try {
            temp.outputStream().use { raw ->
                val out = DataOutputStream(raw.buffered())
                out.writeInt(magic)
                out.writeUTF(meta.title)
                out.writeLong(meta.created)
                out.writeInt(meta.count)
                out.writeLong(meta.duration)
                for (note in piece.notes) {
                    out.writeByte(note.tone.symbol.code)
                    out.writeUTF(note.voice.name)
                    out.writeLong(note.start)
                    out.writeLong(note.length)
                }
                out.flush()
                raw.fd.sync()
            }
            // On Android both files are on the same filesystem; rename atomically replaces the draft.
            replace(temp, file(meta.id))
        } finally {
            temp.delete()
        }
    }
    private fun header(input: DataInputStream, id: UUID, size: Long): PieceInfo {
        require(input.readInt() == magic)
        val meta = PieceInfo(id, input.readUTF(), input.readLong(), input.readInt(), input.readLong())
        require(meta.count > 0 && meta.duration >= 0 && meta.count <= size / 20)
        return meta
    }
    fun list(): List<PieceInfo> = dir.listFiles().orEmpty().filter { it.extension == "piano" }
        .mapNotNull { f ->
            runCatching {
                f.inputStream().buffered().let(::DataInputStream).use { header(it, UUID.fromString(f.nameWithoutExtension), f.length()) }
            }.getOrNull()
        }.sortedByDescending { it.created }

    fun read(id: UUID): Piece = readFile(file(id), id)
    private fun readFile(source: File, id: UUID): Piece = DataInputStream(source.inputStream().buffered()).use { input ->
        val meta = header(input, id, source.length())
        var previous = 0L
        val notes = List(meta.count) {
            val symbol = input.readUnsignedByte().toChar()
            val tone = Tone.entries.first { it.symbol == symbol }
            val note = Stroke(tone, Instrument.valueOf(input.readUTF()), input.readLong(), input.readLong())
            require(note.start >= previous && note.length >= 0 && note.length <= meta.duration - note.start)
            previous = note.start
            note
        }
        require(notes.first().start == 0L && notes.maxOf { it.end } == meta.duration)
        require(input.read() == -1)
        Piece(meta, notes)
    }
    fun validateExport(id: UUID) {
        if (file(id).length() > MAX_PIECE_BYTES) throw PieceTooLargeException()
        read(id) // Do not export damaged files.
    }
    fun export(id: UUID, openOutput: () -> OutputStream) {
        // Validate before opening the destination, which may truncate an existing file.
        validateExport(id)
        openOutput().use { output -> file(id).inputStream().use { it.copyTo(output) } }
    }
    fun importPiece(input: InputStream): PieceInfo {
        if (!dir.isDirectory && !dir.mkdirs()) throw IOException("Cannot create works directory")
        val temp = File.createTempFile("import-", ".tmp", dir)
        try {
            temp.outputStream().use { output ->
                val buffer = ByteArray(8192)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (count == 0) continue
                    total += count
                    if (total > MAX_PIECE_BYTES) throw PieceTooLargeException()
                    output.write(buffer, 0, count)
                }
                output.fd.sync()
            }
            val id = UUID.randomUUID()
            val piece = readFile(temp, id)
            replace(temp, file(id))
            return piece.info
        } finally { temp.delete() }
    }
    fun delete(id: UUID) {
        if (!file(id).delete()) throw IOException("无法删除作品")
    }
}
