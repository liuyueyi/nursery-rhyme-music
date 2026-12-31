package com.hui.littlepiano

/** Difficulty describes this arrangement, not the original work. */
fun Song.level(): String {
    val leaps = notes.zipWithNext().count { (a,b) ->
        kotlin.math.abs(a.tone.ordinal - b.tone.ordinal) >= 4
    }
    val quick = notes.count { it.ticks == 1 }
    val effort = notes.size + 3 * leaps + quick / 2 + if (bpm >= 104) 5 else 0
    return when {
        effort <= 32 -> "入门"
        effort <= 54 -> "基础"
        else -> "进阶"
    }
}

data class Track(
    val song: Song, val at: Int, val rounds: Int, val best: Int,
    val lastPractice: Long, var favorite: Boolean
) {
    val learned get() = rounds > 0
    val active get() = at in 1 until song.notes.size
    val studied get() = at > 0 || learned || lastPractice > 0
    val added = song in songbook35
    val level = song.level()
    val region = if (song.region == "启蒙") "通用" else song.region
    val keywords = songTerms(song, level, region)
}

class CatalogFilter {
    private var search = ""
    var query = ""
        set(value) { field = value; search = searchKey(value) }
    var tab = 0
    var level = ""
    var region = ""
    var kind = ""
    var first = 0
    var offset = 0

    fun matches(t: Track): Boolean {
        if (level.isNotEmpty() && level != t.level ||
            region.isNotEmpty() && region != t.region ||
            kind.isNotEmpty() && kind != t.song.kind) return false
        if (!t.keywords.contains(search)) return false
        return when (tab) {
            1 -> t.favorite
            2 -> t.song.notes.size <= 24
            3 -> t.studied || t.best > 0
            4 -> t.learned
            5 -> t.added
            else -> true
        }
    }
}

fun studyList(tracks: List<Track>, tab: Int) = tracks.filter {
    when (tab) {
        1 -> it.active
        2 -> it.learned
        else -> it.studied
    }
}.sortedByDescending { it.lastPractice }

