package com.hui.littlepiano

import android.content.Context
import android.graphics.*

import android.view.Gravity
import android.view.View
import android.widget.*

/** The large shortcut always points to the practice song, even after a game. */
@android.annotation.SuppressLint("ViewConstructor")
class MusicHome(
    context: Context, lesson: Practice, completed: Int,
    resume: () -> Unit, library: () -> Unit, free: () -> Unit,
    challenge: () -> Unit, records: () -> Unit, help: () -> Unit, language: () -> Unit
) : ScrollView(context) {
    private val column = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
    }
    private val pages = LinearLayout(context).apply { gravity = Gravity.CENTER }
    private val paths = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
    }
    private val action = when {
        lesson.complete -> context.getString(R.string.play_again)
        lesson.position > 0 || lesson.rounds > 0 -> context.getString(R.string.resume_song)
        else -> context.getString(R.string.start_song)
    }
    private val progress = when {
        lesson.complete -> context.getString(R.string.finished_rounds, lesson.rounds)
        lesson.position > 0 -> resources.getQuantityString(R.plurals.played_notes, lesson.song.notes.size, lesson.position, lesson.song.notes.size)
        else -> context.getString(R.string.tiger_lesson)
    }

    private fun View.pressable(description: String, action: () -> Unit) {
        isFocusable = true
        contentDescription = description
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        if (this is LinearLayout) descendantFocusability = FOCUS_BLOCK_DESCENDANTS
        setOnClickListener { action() }
        tactile()
    }

    private val feature = FrameLayout(context).apply {
        background = context.wash(Picture.TIGER.light,Picture.TIGER.deep,28)
        clipToOutline = true
        addView(StoryArt(context,Picture.TIGER))
        val words = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(context.dp(20),0,0,0)
            put(context.caption(progress,13,0xffeeeaff.toInt()).apply {
                maxLines = 1
                fitText(10,13)
                gravity = Gravity.CENTER_VERTICAL
            }, -1, 24)
            val title = context.titleOf(lesson.song)
            put(context.caption(title, when {
                title.length <= 4 -> 28
                title.length <= 8 -> 21
                else -> 16
            },Color.WHITE).apply {
                gravity = Gravity.CENTER_VERTICAL
                fitText(12,if (title.length in 6..8 && title.all { it.code > 255 }) 19 else 26)
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
            }, -1, 62)
            put(Space(context),-1,10)
            put(context.caption("▶  $action",16).apply {
                background = context.shape(0xffffdf70.toInt())
            },126,46)
        }
        addView(words, FrameLayout.LayoutParams(-2,-1))
        pressable("${context.titleOf(lesson.song)}, $progress, $action",resume)
    }

    private val bar = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        put(context.caption("♫",26,Color.WHITE).apply { background = context.shape(teal,14) },42,42)
        put(Space(context),10)
        put(context.caption(context.getString(R.string.app_name),24).apply { gravity = Gravity.CENTER_VERTICAL; maxLines = 1; fitText(15,24) },weight=1f)
        put(context.caption("文/A",14,teal).apply {
            tint(0xffece9fa.toInt(),teal)
            pressable(context.getString(R.string.language)) { language() }
        },44,44)
        put(Space(context),6)
        put(context.caption(context.getString(R.string.settings),13).apply {
            tint(0xffece9fa.toInt(),teal)
            maxLines = 1
            fitText(10,13)
            isFocusable = true
            setOnClickListener { help() }
        },88,44)
    }
    private val gap = Space(context)
    private val rows = List(2) { LinearLayout(context) }
    private val spacers = List(2) { Space(context) }
    private val destinations = mutableListOf<LinearLayout>()

    private fun path(title: String, subtitle: String, picture: Picture, open: () -> Unit) {
        val tile = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = context.wash(picture.light,picture.deep,24)
            val heading = LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                put(context.caption(title,19,picture.text).apply {
                    maxLines = 1
                    fitText(12,19)
                    gravity = Gravity.CENTER_VERTICAL
                },weight=1f)
                put(context.caption("›",22,picture.text).apply {
                    background = context.shape(0x85ffffff.toInt())
                },25,25)
            }
            put(heading,-1,31)
            put(context.caption(subtitle,13,picture.text).apply {
                gravity = Gravity.CENTER_VERTICAL
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                typeface = Typeface.DEFAULT
            },-1,23)
            put(StoryArt(context,picture),-1,0,1f)
            pressable("$title, $subtitle",open)
        }
        val index = destinations.size
        val row = rows[index/2]
        if (index%2 == 1) row.put(spacers[index/2],12)
        row.put(tile,weight=1f)
        destinations.add(tile)
    }

    init {
        isFillViewport = true
        isVerticalScrollBarEnabled = false
        setBackgroundColor(parchment)
        addView(column,LayoutParams(-1,-2))
        column.put(bar,-1,72)
        column.put(pages,-1,-2,1f)
        pages.put(feature,-1,210)
        pages.put(gap,16,16)
        pages.put(paths,-1,-2)
        rows.forEach { paths.put(it,-1,150) }
        path(context.getString(R.string.library),resources.getQuantityString(R.plurals.library_count, songs.size, songs.size),Picture.BOOK,library)
        path(context.getString(R.string.records),if (completed==0) context.getString(R.string.my_progress) else context.getString(R.string.learned_count, completed),Picture.CUP,records)
        path(context.getString(R.string.free_play),context.getString(R.string.voice_options),Picture.KEYS,free)
        path(context.getString(R.string.game),context.getString(R.string.catch_notes),Picture.PLANET,challenge)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val density = resources.displayMetrics.density
        val w = (MeasureSpec.getSize(widthMeasureSpec)/density).toInt()
        val h = (MeasureSpec.getSize(heightMeasureSpec)/density).toInt()
        val wide = w >= 660 && w > h
        val pad = maxOf((w - if (wide) 960 else 480)/2, if (w < 360) 12 else 20)
        val room = w - pad*2
        val spacing = if (h < 620) 8 else 12
        val head = if (h < 480) 58 else 76
        val available = h-head-2*spacing
        val hero = if (wide) available.coerceIn(248,460) else (available*36/100).coerceIn(168,274)
        val row = if (wide) (hero-spacing)/2 else ((available-hero-2*spacing)/2).coerceIn(140,214)
        val cover = if (wide) (room-spacing)/2 else room
        column.setPadding(context.dp(pad),0,context.dp(pad),context.dp(spacing))
        bar.layoutParams.height = context.dp(head)
        pages.orientation = if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        gap.layoutParams.apply { width = context.dp(spacing); height = width }
        feature.layoutParams.apply { width = context.dp(cover); height = context.dp(hero) }
        feature.getChildAt(1).layoutParams.width = context.dp(maxOf(150,cover*53/100))
        paths.layoutParams.width = context.dp(if (wide) room-spacing-cover else room)
        val tileSide = if (paths.layoutParams.width < context.dp(320)) 9 else 14
        destinations.forEach {
            it.setPadding(context.dp(tileSide), context.dp(if(row < 150) 7 else 14),
                context.dp(tileSide),context.dp(4))
        }
        spacers.forEach { it.layoutParams.width = context.dp(spacing) }
        rows.forEachIndexed { i,v ->
            (v.layoutParams as LinearLayout.LayoutParams).apply {
                height = context.dp(row)
                topMargin = if (i == 0) 0 else context.dp(spacing)
            }
        }
        super.onMeasure(widthMeasureSpec,heightMeasureSpec)
    }
}
