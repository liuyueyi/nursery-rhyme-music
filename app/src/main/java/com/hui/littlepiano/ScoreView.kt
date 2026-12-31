package com.hui.littlepiano

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import android.view.MotionEvent
import android.graphics.Bitmap
import android.os.SystemClock
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import kotlin.math.sin
import kotlin.math.min

class ScoreView(context: Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density = resources.displayMetrics.density
    private val scaleNotes = Tone.entries.associateWith { Note(it, 2) }
    var staff = false
    var free = false
    val history = mutableListOf<Tone>()
    private val language = resources.configuration.locales[0]
    private var captions = emptyList<String>()
    private lateinit var selectedSong: Song
    var song: Song
        get() = selectedSong
        set(value) {
            if (::selectedSong.isInitialized && selectedSong === value) return
            selectedSong = value
            captions = value.words.map { word ->
                when {
                    language.language != "zh" -> ""
                    language.country == "TW" -> traditionalLyrics[word] ?: word
                    else -> word
                }
            }
        }
    var cursor = 0
    var replay = -1
    private var hitAt = -1000L
    private var mistake = false
    private var energy = 0f
    private val clefPath = Path()
    private val flag = Path()
    private val previewNotes = ArrayList<Note>(8)
    private var lastRow = -1
    private var turnAt = -1000L

    // Cache the complete performance as a piano roll. Repainting the playhead costs the
    // same for a short scale and for a long piece with thousands of notes.
    private var rollNotes: List<Stroke>? = null
    private var rollImage: Bitmap? = null
    private var rollDuration = 1L
    private var rollPosition = 0L
    private var rollStart: Long? = null
    private var rollHeight = 0f
    var seek: ((Long) -> Unit)? = null
    var seekEnabled = false
    private val accessiblePosition get() = (rollStart?.let { SystemClock.uptimeMillis() - it } ?: rollPosition)
        .coerceIn(0, rollDuration)

    init { isFocusable = true }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        if (free && seekEnabled && rollNotes != null && seek != null && rollDuration > 0) {
            info.className = android.widget.SeekBar::class.java.name
            info.rangeInfo = AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_FLOAT,
                0f, rollDuration.toFloat(), accessiblePosition.toFloat())
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
        }
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        val jump = seek
        if (free && seekEnabled && rollNotes != null && rollDuration > 0 && jump != null &&
            (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD || action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)) {
            val step = maxOf(1000L, rollDuration / 10)
            val target = if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) accessiblePosition + step else accessiblePosition - step
            jump(target.coerceIn(0, rollDuration - 1))
            return true
        }
        return super.performAccessibilityAction(action, arguments)
    }

    fun showRoll(notes: List<Stroke>?, duration: Long, position: Long, start: Long?) {
        if (notes !== rollNotes) {
            rollNotes = notes
            rollImage = null
        }
        rollDuration = duration.coerceAtLeast(1)
        rollPosition = position
        rollStart = start
    }

    private fun drawRoll(c: Canvas, w: Float, h: Float, notes: List<Stroke>) {
        val pixels = (h*density).toInt().coerceAtLeast(1)
        var image = rollImage
        if (image == null || image.width != width || image.height != pixels) {
            image = Bitmap.createBitmap(width, pixels, Bitmap.Config.ARGB_8888)
            rollImage = image
            val chart = Canvas(image)
            chart.scale(density, density)
            p.color = 0xff23345a.toInt()
            chart.drawRoundRect(0f,0f,w,h,16f,16f,p)
            val lane = (h-16)/8
            val span = w-24
            for (i in 0..7) {
                val y = 8 + (7.5f-i)*lane
                p.color = 0x18ffffff
                chart.drawRoundRect(10f,y-lane*.36f,w-10,y+lane*.36f,3f,3f,p)
            }
            for (note in notes) {
                val y = 8 + (7.5f-note.tone.ordinal)*lane
                val x = 12+span*note.start/rollDuration
                val end = maxOf(x+3,12+span*note.end/rollDuration)
                p.color = colors[note.tone.ordinal]
                chart.drawRoundRect(x,y-lane*.38f,end,y+lane*.38f,3f,3f,p)
            }
        }
        c.save()
        c.scale(1/density,1/density)
        c.drawBitmap(image,0f,0f,null)
        c.restore()
        val time = rollStart?.let { SystemClock.uptimeMillis() - it } ?: rollPosition
        val x = 12+(w-24)*time.coerceIn(0,rollDuration)/rollDuration
        p.color = Color.WHITE
        p.strokeWidth = 1.8f
        c.drawLine(x,6f,x,h-6,p)
        c.drawCircle(x,7f,3.3f,p)
        if (rollStart != null && time < rollDuration) postInvalidateOnAnimation()
    }

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val jump = seek ?: return false
        if (!free || !seekEnabled || rollNotes == null || rollHeight <= 0) return false
        if (event.actionMasked == MotionEvent.ACTION_DOWN) return event.y < rollHeight*density
        if (event.actionMasked == MotionEvent.ACTION_UP && event.y in 0f..(rollHeight*density)) {
            val fraction = ((event.x/density-12)/(width/density-24)).coerceIn(0f,1f)
            jump((fraction*rollDuration).toLong().coerceAtMost(rollDuration-1))
        }
        return true
    }

    fun pulse(miss:Boolean = false) {
        mistake = miss
        hitAt = if (motionEnabled()) SystemClock.uptimeMillis() else -1000L
        invalidate()
    }

    private fun soundscape(c: Canvas,w: Float,h: Float,tone:Tone?) {
        val fill = if(tone==null) 0xff98e1cd.toInt() else colors[tone.ordinal]
        p.color = (fill and 0xffffff) or 0x40_000000
        c.drawRoundRect(0f,0f,w,h,18f,18f,p)
        val mid = h*.5f
        val r = min(h*.36f,w*.105f)
        for (i in 0..15) {
            val half = w*.5f-r-20
            val offset = r+10+(i+.5f)*half/16
            val beat = sin(i*.84f+energy*6f)
            val amp = 1.4f + r*(.18f + .49f*energy)*(.52f+.48f*beat)*(1-i/22f)
            p.color=fill
            p.alpha=210-6*i
            val thick=min(2.5f,half/50)
            for(side in -1..1 step 2) {
                val x=w*.5f+offset*side
                c.drawRoundRect(x-thick,mid-amp,x+thick,mid+amp,thick,thick,p)
            }
        }
        c.save()
        c.translate(w*.5f,mid)
        val scale=r/32*(1+energy*.09f)
        c.scale(scale,scale)
        p.color=fill
        c.drawCircle(0f,2f,32f,p)
        p.color=Color.WHITE
        c.drawCircle(0f,-1f,29f,p)
        p.label(c,tone?.syllable ?: "♫",0f,-3f,if (tone==null) 30f else 25f,ink,true)
        c.restore()
    }

    override fun onDraw(c: Canvas) {
        c.scale(density, density)
        val w = width / density
        val h = height / density
        if(w <= 0 || h <= 0) return
        val now = SystemClock.uptimeMillis()
        energy = (1-(now-hitAt)/360f).coerceIn(0f,1f)
        if (energy>0f) postInvalidateOnAnimation()
        if (free) {
            val tones = history.ifEmpty { Tone.entries }
            val current = if(replay>=0) tones.getOrNull(replay) else history.lastOrNull()
            val band = if(h>=185) min(113f,h*.40f) else 0f
            rollHeight = band-6
            val roll = rollNotes
            if (band>0) {
                if (roll == null) soundscape(c,w,rollHeight,current)
                else drawRoll(c,w,rollHeight,roll)
            }
            c.translate(0f,band)
            previewNotes.clear()
            for(tone in tones) previewNotes.add(scaleNotes.getValue(tone))
            drawStaff(c, previewNotes, 0, w, h-band, true)
            return
        }
        // Keep whole phrases on screen. Advance the window only at a phrase boundary.
        val perRow = if (staff && w < 440) 1 else 2
        val rows = (song.phrases.size + perRow - 1) / perRow
        val count = (h / (if (staff) 94 else 51)).toInt().coerceIn(1, rows)
        val current = song.phraseAt(cursor) / perRow
        val first = (current - (count - 1) / 2).coerceIn(0, rows - count)
        val step = h / count
        if (first != lastRow) {
            lastRow = first
            turnAt = if(energy>0) now else -1000L
        }
        val transition = (1f-(now-turnAt)/180f).coerceAtLeast(0f)
        if(transition>0) {
            c.translate(0f,min(14f,step*.2f)*transition*transition)
            postInvalidateOnAnimation()
        }
        for (row in first until first + count) {
            c.save()
            c.translate(0f, (row - first) * step)
            val a = row * perRow
            val b = min(a + perRow, song.phrases.size)
            if (row == current && cursor < song.notes.size) {
                val half = w/(b-a)
                val left = if(staff) 0f else (song.phraseAt(cursor)-a)*half
                val right = if(staff) w else left+half
                val margin = maxOf(1f,(step - if(staff) 144 else 98)*.5f)
                p.color = if(mistake && energy>.3f) 0xffffede3.toInt() else 0xfff2f0ff.toInt()
                c.drawRoundRect(left+1,margin,right-1,step-margin,14f,14f,p)
            }
            if (staff) {
                drawStaff(c, song.notes.subList(song.starts[a], song.starts[b]), song.starts[a], w, step, false)
            } else {
                for (group in a until b) {
                    c.save()
                    val span = w / (b - a)
                    c.translate(span * (group - a), 0f)
                    drawPhrase(c, group, span, step)
                    c.restore()
                }
                if (b - a == 2) {
                    p.color = 0xffd7e6eb.toInt()
                    p.strokeWidth = 1.5f
                    c.drawLine(w/2, step*.36f-8, w/2, step*.36f+8, p)
                }
            }
            c.restore()
        }
    }

    private fun drawPhrase(c: Canvas, group: Int, w: Float, h: Float) {
        val phrase = song.phrases[group]
        val start = song.starts[group]
        val gap = min(36f, (w - 6) / phrase.length)
        val size = min(24f, min(gap * .86f, h * .4f))
        val center = h/2 - size*.46f
        for ((i, symbol) in phrase.withIndex()) {
            val x = w/2 + gap * (i - (phrase.length-1)/2f)
            val active = start+i == cursor
            val tint = when {
                active -> ink
                start+i < cursor -> teal
                else -> ink
            }
            if (active) {
                val r = min(size * .66f, gap * .48f)
                if (energy>0) {
                    p.color = if(mistake) 0xfff48355.toInt() else violet
                    p.alpha=(energy*160).toInt()
                    p.strokeWidth=1.8f
                    p.style=Paint.Style.STROKE
                    c.drawCircle(x,center,r+6*(1-energy),p)
                    p.style=Paint.Style.FILL
                }
                p.color = colors[song.notes[start+i].tone.ordinal]
                c.drawCircle(x, center, r, p)
            }
            p.label(c, symbol.toString(), x, center, size, tint, true)
            if (captions[group].isEmpty()) {
                val syllable = song.notes[start+i].tone.syllable
                val small = minOf(13f,h*.23f,gap*.56f)
                p.label(c,syllable,x,center+size*.78f+small*.69f,small,if (active) teal else muted)
            }
        }
        val lyrics = captions[group]
        if (lyrics.isEmpty()) return
        val caption = min(15f, min(h * .26f, (w-5) / lyrics.length))
        p.label(c, lyrics, w/2, center + size*.78f + caption*.69f, caption,
            if (song.phraseAt(cursor) == group) teal else muted)
    }

    private fun drawStaff(c: Canvas, notes: List<Note>, start: Int, w: Float, h: Float, preview: Boolean) {
        val s = min(if (preview) 18f else 12f, min(h / (if (preview) 11 else 9), w / (if (preview) 21 else 5 + 2*notes.size)))
        val top = h/2 - s * (if (preview) 4f else 3.1f)
        val left = 4.3f*s
        val step = (w - left - 6) / (if(preview) 8 else notes.size)
        p.strokeWidth = 1f
        p.color = 0xff89a3b4.toInt()
        for (i in 0..4) c.drawLine(4f, top+s*i, w-4, top+s*i, p)
        c.drawLine(w-4, top, w-4, top+s*4, p)
        clef(c, 2.25f*s, top + 3*s, s)
        if (preview) {
            p.color = 0xffd9e9e6.toInt()
            for (index in notes.size until 8) {
                c.drawCircle(left + step*(index+.5f), top + 7*s, .31f*s, p)
            }
        }
        for ((index, note) in notes.withIndex()) {
            val x = left + step*(index+.5f)
            val y = top + s * (5f - note.tone.ordinal * .5f)
            val active = if (preview) {
                if (replay >= 0) index == replay else history.isNotEmpty() && index == notes.lastIndex
            } else start+index == cursor
            val tint = when {
                active -> ink
                !preview && start + index < cursor -> teal
                else -> ink
            }
            if (active) {
                p.color = colors[note.tone.ordinal]
                p.alpha=130
                c.drawCircle(x,y,min(step*.53f,s*(1.12f+energy*.27f)),p)
            }
            p.color = tint
            p.strokeWidth = s*.14f
            if (note.tone == Tone.DO) c.drawLine(x-s, y, x+s, y, p)
            c.save()
            c.rotate(-22f, x, y)
            if (note.ticks >= 4) p.style = Paint.Style.STROKE
            c.drawOval(x-.64f*s, y-.434f*s, x+.64f*s, y+.434f*s, p)
            p.style = Paint.Style.FILL
            c.restore()
            if (note.ticks < 8) {
                val d = if (note.tone.ordinal >= 6) -s else s
                val stem = x+.56f*d
                val end = y-3*d
                c.drawLine(stem, y, stem, end, p)
                if (note.ticks == 1) {
                    p.style = Paint.Style.STROKE
                    c.drawPath(flag.apply {
                        rewind()
                        moveTo(stem, end)
                        cubicTo(stem, end+d*.65f, stem+s, end+d*.8f, stem+s*.6f, end+1.6f*d)
                    }, p)
                    p.style = Paint.Style.FILL
                }
            }
            if (note.ticks == 3 || note.ticks == 6) {
                val dotY = if (note.tone.ordinal % 2 == 0) y - .5f*s else y
                c.drawCircle(x+.95f*s, dotY, .13f*s, p)
            }
            val base = top + 7*s
            if(active || preview) {
                p.color = colors[note.tone.ordinal]
                p.alpha = if(active) 255 else 110
                c.drawCircle(x,base,min(s*.94f,step*.46f),p)
            }
            p.label(c, note.tone.symbol.toString(), x, base, min(s*1.36f,step*.74f), tint, true)
            if (preview && h >= 95) p.label(c, note.tone.syllable, x, base+1.55f*s, min(s, step*.63f), muted)
        }
    }

    private fun clef(c: Canvas, x: Float, y: Float, s: Float) {
        // Anchor the treble clef spiral on the second line from the bottom (G4).
        c.save()
        c.translate(x, y)
        c.scale(s, s)
        p.color = ink
        p.style = Paint.Style.STROKE
        p.strokeWidth = .22f
        c.drawPath(clefPath.apply {
            rewind()
            moveTo(-.29f, .42f)
            cubicTo(-1.22f, -.56f, .86f, -1.6f, 1.06f, -.08f)
            cubicTo(1.3f, 1.41f, -1.28f, 1.68f, -1.32f, -.12f)
            cubicTo(-1.4f, -1.46f, 1.7f, -2.95f, .32f, -4.25f)
            cubicTo(-.78f, -3.35f, .24f, -.37f, .45f, 1.65f)
            cubicTo(.61f, 2.86f, -.84f, 2.82f, -.68f, 2.08f)
        }, p)
        p.style = Paint.Style.FILL
        c.drawCircle(-.55f, 2.05f, .32f, p)
        c.restore()
    }
}
