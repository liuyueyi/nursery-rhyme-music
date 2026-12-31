package com.hui.littlepiano

enum class Tone(val symbol: Char, val syllable: String, val semitones: Int) {
    DO('1', "do", 0), RE('2', "re", 2), MI('3', "mi", 4), FA('4', "fa", 5),
    SOL('5', "sol", 7), LA('6', "la", 9), SI('7', "si", 11), HIGH_DO('i', "do", 12)
}

data class Note(val tone: Tone, val ticks: Int)

// A tick is half a beat. Spaces separate phrases, not rests.
class Song(val title: String, val bpm: Int, score: String, rhythm: String, lyrics: String,
           val region: String = "启蒙", val alias: String = "", val kind: String = "经典童谣") {
    val phrases = score.split(" ")
    val words = if (lyrics.isNotEmpty()) lyrics.split(" ") else List(phrases.size) { "" }
    val starts = phrases.runningFold(0) { count, s -> count + s.length }
    val notes: List<Note>

    init {
        val durations = rhythm.split(" ")
        require(phrases.size == words.size && durations.size == phrases.size)
        notes = phrases.flatMapIndexed { i, phrase ->
            require(phrase.isNotEmpty() && phrase.length == durations[i].length) { title }
            phrase.mapIndexed { j, c ->
                val ticks = durations[i][j].digitToInt()
                require(ticks > 0)
                Note(Tone.entries.first { it.symbol == c }, ticks)
            }
        }
    }

    fun phraseAt(index: Int) = starts.indexOfFirst { it > index }.let {
        if (it < 0) phrases.lastIndex else it - 1
    }
}

val songs = listOf(
    Song("两只老虎", 100,
        "1231 1231 345 345 665431 665431 151 151",
        "2222 2222 224 224 111122 111122 224 224",
        "两只老虎 两只老虎 跑得快 跑得快 一只没有眼睛 一只没有尾巴 真奇怪 真奇怪", "法国", "Frère Jacques", kind = "动物童谣"),
    Song("小星星", 96,
        "1155665 4433221 5544332 5544332 1155665 4433221",
        "2222224 2222224 2222224 2222224 2222224 2222224",
        "一闪一闪亮晶晶 满天都是小星星 挂在天上放光明 好像许多小眼睛 一闪一闪亮晶晶 满天都是小星星", "法国", "Twinkle Twinkle Little Star"),
    Song("玛丽有只小羊羔", 104,
        "3212333 222 355 3212333 322321",
        "2222224 224 224 2222222 222228",
        "玛丽有只小羊羔 小羊羔 小羊羔 玛丽有只小羊羔 羊毛白得像雪", "美国", "Mary Had a Little Lamb", kind = "动物童谣"),
    Song("粉刷匠", 92,
        "5353531 24325 5353531 24321 2222435 3333453 5353531 24321",
        "1111112 11114 1111112 11114 1111112 1111112 1111112 11114",
        "我是一个粉刷匠 粉刷本领强 我要把那新房子 刷得更漂亮 刷了房顶又刷墙 刷子飞舞忙 哎呀我的小鼻子 变呀变了样", "波兰"),
    Song("小蜜蜂", 106,
        "543 2342 1355 543 2222 3432 3333 4543 543 2342 1355 543",
        "224 2222 2222 224 1111 1111 1111 1111 224 2222 2222 224",
        "嗡嗡嗡 小小蜜蜂 飞来飞去 嗡嗡嗡 飞到花丛 采集花蜜 飞过草地 飞回家里 嗡嗡嗡 小小蜜蜂 飞来飞去 嗡嗡嗡", "德国", "Summ summ summ", kind = "动物童谣"),
    Song("欢乐颂", 108,
        "3345 5432 1123 322 3345 5432 1123 211",
        "2222 2222 2222 314 2222 2222 2222 314",
        "mi·mi·fa·sol sol·fa·mi·re do·do·re·mi mi·re·re mi·mi·fa·sol sol·fa·mi·re do·do·re·mi re·do·do", "德国", "贝多芬 · Ode to Joy", kind = "世界名曲"),
    Song("伦敦桥", 100,
        "56543 234 345 234 56543 234 3521",
        "31222 224 224 224 31222 224 2446",
        "伦敦大桥要 倒下来 倒下来 倒下来 伦敦大桥要 倒下来 我的朋友", "英国", "London Bridge", kind = "游戏童谣"),
    Song("铃儿响叮当", 120,
        "333 333 35123 44444 33333 22325 333 333 35123 44444 3333 55421",
        "224 224 22228 22222 22211 22244 224 224 22228 22222 2222 22226",
        "叮叮当 叮叮当 铃儿响叮当 雪橇跑得快 铃声多响亮 我们齐歌唱 叮叮当 叮叮当 铃儿响叮当 雪橇跑得快 穿过雪地 我们齐歌唱", "美国", "Jingle Bells", kind = "节日歌曲"),
    Song("划小船", 108,
        "11123 32345 iii 555 333 111 54321",
        "33213 21216 111 111 111 111 21216",
        "划呀划小船 顺着溪流走 多快乐 多快乐 多快乐 多快乐 生活像场梦", "美国", "Row Row Row Your Boat"),
    *songbook35.toTypedArray(),
    *repertoire.toTypedArray(),
    *encore.toTypedArray(),
    *worldSongs.toTypedArray(),
    Song("音阶练习", 88,
        "1234 567i i765 4321",
        "2222 2224 2222 2224",
        "do·re·mi·fa sol·la·si·do do·si·la·sol fa·mi·re·do", kind = "基础练习")
)

class Practice(val song: Song, from: Int = 0, rounds: Int = 0) {
    var rounds = rounds.coerceAtLeast(0)
        private set
    var position = from.coerceIn(0, song.notes.size)
        private set
    val target get() = song.notes.getOrNull(position)?.tone
    val complete get() = position == song.notes.size

    fun play(tone: Tone, loop: Boolean = false): Boolean {
        if (tone != target) return false
        position++
        if (complete) {
            rounds++
            if (loop) position = 0
        }
        return true
    }

    fun restart() { position = 0 }
}
