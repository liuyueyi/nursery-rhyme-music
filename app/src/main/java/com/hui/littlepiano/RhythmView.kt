package com.hui.littlepiano

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.SystemClock
import android.os.Handler
import android.os.Looper
import android.view.View
import android.text.TextPaint
import android.text.TextUtils
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class RhythmView(context: Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fitPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val star = Path().apply {
        for (i in 0..9) {
            val d = if (i%2 == 0) 1f else .5f
            val x = sin(PI*i/5).toFloat()*d
            val y = -cos(PI*i/5).toFloat()*d
            if (i==0) moveTo(x,y) else lineTo(x,y)
        }
        close()
    }
    private val density = resources.displayMetrics.density
    private val ice = 0xff72ffe0.toInt()
    private val gold = 0xffffdf70.toInt()
    lateinit var round: Rhythm
        private set
    var running = false
        private set
    var started = false
        private set
    var best = 0
    var onChange: () -> Unit = {}
    private var elapsed = 0L
    private val timer = Handler(Looper.getMainLooper())
    private val pulse = object : Runnable {
        override fun run() {
            if (!running) return
            advanceClock()
            if (running) timer.postDelayed(this, 16L)
        }
    }
    private var effects = true
    private var sky: Shader? = null
    private val symbols = Tone.entries.map { it.symbol.toString() }
    private val trails = colors.map {
        LinearGradient(0f,-1f,0f,0f,it and 0xffffff,(it and 0xffffff) or 0x90000000.toInt(),Shader.TileMode.CLAMP)
    }
    private val glows = colors.map {
        RadialGradient(0f,0f,1f,(it and 0xffffff) or 0x98000000.toInt(),it and 0xffffff,Shader.TileMode.CLAMP)
    }
    private val burstAt = LongArray(8) { -2000L }
    private val bonuses = IntArray(8)
    private val laneText = Array(8) { "" }
    private var planet: StoryArt? = null
    private var endText = ""
    private var pausedText = ""
    private var stageLabel = ""
    private var summaryScore = -1

    override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int) {
        if (h == 0 || w == 0) return
        sky = RadialGradient(w*.65f/density,h*1.25f/density,maxOf(w*.76f,h*1.33f)/density,
            intArrayOf(0xff564da2.toInt(),0xff292b68.toInt(),0xff151638.toInt()),null,Shader.TileMode.CLAMP)
        val icon = planet ?: StoryArt(context,Picture.PLANET).also { planet = it }
        val size = minOf(h*.68f,w*.25f,154*density).toInt()
        icon.layout(0,0,size,(size*.65f).toInt())
    }
    private var start = 0L

    fun prepare(song: Song, rate: Double, record: Int) {
        timer.removeCallbacks(pulse)
        running = false
        started = false
        elapsed = 0
        best = record
        round = Rhythm(song,rate)
        burstAt.fill(-2000L)
        summaryScore = -1
        stageLabel = resources.getQuantityString(R.plurals.game_intro, song.notes.size, song.notes.size, best)
        invalidate()
    }

    fun resume() {
        if (running || round.finished) return
        effects = motionEnabled()
        started = true
        running = true
        start = SystemClock.uptimeMillis() - elapsed
        onChange()
        timer.post(pulse)
        invalidate()
    }

    fun pause() {
        if (!running) return
        advanceClock()
        running = false
        timer.removeCallbacks(pulse)
        onChange()
        invalidate()
    }

    fun hit(tone: Tone, eventTime: Long) {
        if (!running) return
        val time = (eventTime - start).coerceAtLeast(0)
        round.press(tone,time)
        if (round.flashAt == time && round.flashTone == tone) pop()
        elapsed = SystemClock.uptimeMillis() - start
        changed()
    }

    private fun pop() {
        val i = round.flashTone.ordinal
        burstAt[i] = round.flashAt
        bonuses[i] = if (round.feedback == Rhythm.Result.PERFECT || round.feedback == Rhythm.Result.GOOD) round.lastGain else 0
        laneText[i] = when(round.feedback) {
            Rhythm.Result.PERFECT -> context.getString(R.string.perfect, round.lastGain)
            Rhythm.Result.GOOD -> context.getString(R.string.good, round.lastGain)
            Rhythm.Result.MISS -> context.getString(R.string.miss)
            else -> context.getString(R.string.try_again)
        }
    }

    private fun changed() {
        if (round.finished) { running = false; timer.removeCallbacks(pulse) }
        onChange()
        invalidate()
    }

    private fun advanceClock() {
        val before = round.cursor
        elapsed = (SystemClock.uptimeMillis() - start).coerceAtLeast(0)
        round.advance(elapsed)
        if (before != round.cursor) { pop(); changed() } else invalidate()
    }

    override fun onDetachedFromWindow() {
        pause()
        timer.removeCallbacks(pulse)
        super.onDetachedFromWindow()
    }

    private fun sparkle(c: Canvas, x: Float, y: Float, r: Float, tint: Int) {
        c.save()
        c.translate(x,y)
        c.scale(r,r)
        p.color = tint
        c.drawPath(star,p)
        c.restore()
    }

    private fun glow(c:Canvas,i:Int,x:Float,y:Float,w:Float,h:Float) {
        c.save()
        c.translate(x,y)
        c.scale(w,h)
        p.color=Color.WHITE
        p.shader=glows[i]
        c.drawCircle(0f,0f,1f,p)
        p.shader=null
        c.restore()
    }

    private fun comet(c:Canvas,i:Int,x:Float,y:Float,r:Float,span:Float,near:Boolean,t:Float,tail:Float) {
        if (effects) {
            glow(c,i,x,y,span*1.7f,r*2.35f)
            c.save()
            c.translate(x,y)
            c.scale(span,tail)
            p.color=Color.WHITE
            p.shader=trails[i]
            c.drawRoundRect(-.69f,-1f,.69f,0f,.68f,.32f,p)
            p.shader=null
            c.restore()
            for (k in 0..4) {
                val phase = (t*1.95f+k*.215f+i*.072f)%1f
                val side = if(k%2==0) -1 else 1
                val sx = x + side*span*(.45f+.38f*phase)
                sparkle(c,sx,y-r*.6f-tail*phase, (1-phase)*r*.25f,0xbaffffff.toInt())
            }
        }
        p.color=if(near) Color.WHITE else 0x75252550
        c.drawRoundRect(x-span-2,y-r-2,x+span+2,y+r+3,r+2,r+2,p)
        p.color=colors[i]
        c.drawRoundRect(x-span,y-r,x+span,y+r,r,r,p)
        p.color=0x96ffffff.toInt()
        c.drawRoundRect(x-span*.62f,y-r*.84f,x+span*.62f,y-r*.69f,r*.16f,r*.16f,p)
        if (near) {
            p.color=0x77ffffff
            c.drawRoundRect(x-span,y-r,x+span,y+r,r,r,p)
        }
        p.label(c,symbols[i],x,y+r*.04f,r*1.4f,ink,true)
    }

    private fun impact(c:Canvas,i:Int,x:Float,line:Float,lane:Float,w:Float,r:Float) {
        val age=(elapsed-burstAt[i])/530f
        if (age !in 0f..1f) return
        val hit=bonuses[i]>0
        if(hit && effects) {
            val spread=1-(1-age)*(1-age)
            val reach=minOf(68f,lane*.92f)
            glow(c,i,x,line,lane*.9f,r*3*(1-age)+1)
            p.style=Paint.Style.STROKE
            p.color=Color.WHITE
            p.alpha=((1-age)*230).toInt()
            p.strokeWidth=2.6f*(1-age)
            c.drawCircle(x,line,reach*spread,p)
            p.style=Paint.Style.FILL
            for (k in 0..10) {
                val a=k*PI/10
                val d=reach*spread*(if(k%2==0) 1.1f else .69f)
                val sx=x+cos(a).toFloat()*d
                val sy=line-sin(a).toFloat()*d-32*age+22*age*age
                sparkle(c,sx,sy,(if(k%2==0) 6f else 4f)*(1-age),if(k%3==0) gold else Color.WHITE)
            }
        }
        if (!running) return
        val textY = line-r-16-(if(effects) 24*age else 0f)
        val textX = x.coerceIn(45f,w-45f)
        val size = minOf(15f,r*1.15f)
        p.color=0xd5211947.toInt()
        c.drawRoundRect(textX-42,textY-size*.92f,textX+42,textY+size*.92f,14f,14f,p)
        p.label(c,laneText[i],textX,textY,size,if(hit) gold else Color.WHITE,true)
    }

    private fun fittedLabel(c: Canvas, text: String, x: Float, y: Float, size: Float,
                            width: Float, color: Int, bold: Boolean = false) {
        fitPaint.typeface = if (bold) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
        fitPaint.textSize = size
        val fitted = (size * (width / fitPaint.measureText(text).coerceAtLeast(1f)).coerceAtMost(1f)).coerceAtLeast(10f)
        fitPaint.textSize = fitted
        val label = TextUtils.ellipsize(text, fitPaint, width.coerceAtLeast(1f), TextUtils.TruncateAt.END).toString()
        p.label(c,label,x,y,fitted,color,bold)
    }

    private fun overlay(c:Canvas,w:Float,h:Float) {
        p.color=0x99100f2e.toInt()
        c.drawRoundRect(0f,0f,w,h,18f,18f,p)
        val cardWidth = (w-24f).coerceIn(1f,510f)
        val cardHeight = (h-20f).coerceIn(1f, if (h>220f) 178f else 150f)
        val left = (w-cardWidth)/2f
        val top = (h-cardHeight)/2f
        val right = left+cardWidth
        val bottom = top+cardHeight
        p.style=Paint.Style.FILL
        p.color=0xe61d1c49.toInt()
        c.drawRoundRect(left,top,right,bottom,18f,18f,p)
        p.style=Paint.Style.STROKE
        p.strokeWidth=1f
        p.color=0x668e8be3
        c.drawRoundRect(left+.5f,top+.5f,right-.5f,bottom-.5f,18f,18f,p)
        p.style=Paint.Style.FILL
        val icon = planet
        val showIcon = icon != null && icon.width > 0 && cardWidth > 370f && cardHeight > 112f
        val inset = if (showIcon) minOf(112f,cardWidth*.25f) else 0f
        if (showIcon && icon != null) {
            val size = minOf(78f,cardHeight*.58f)
            val scale = size/icon.width
            val x = left+inset*.5f
            val y = top+cardHeight*.5f
            glow(c,6,x,y,size*.8f,size*.8f)
            c.save()
            c.translate(x-size*.5f,y-icon.height*scale*.5f)
            c.scale(scale,scale)
            icon.draw(c)
            c.restore()
        }
        if (round.finished && summaryScore!=round.points) {
            summaryScore=round.points
            endText=context.getString(R.string.game_score, round.points, round.hits, round.times.size)
            pausedText=context.getString(R.string.game_end, round.bestCombo, maxOf(best,round.points))
        }
        val title = when {
            round.finished -> endText
            started -> context.getString(R.string.paused)
            else -> context.titleOf(round.song)
        }
        val caption = when {
            round.finished -> pausedText
            started -> context.getString(R.string.points,round.points) + "   ·   " + context.getString(R.string.combo,round.combo)
            else -> context.getString(R.string.game_prompt)
        }
        val detail = when { round.finished -> ""; started -> context.getString(R.string.unpause); else -> stageLabel }
        val center = (left+inset+right)/2f
        val available = (cardWidth-inset-28f).coerceAtLeast(1f)
        val threeLines = cardHeight >= 100f && detail.isNotEmpty()
        val titleY = top+cardHeight*(if (threeLines) .29f else .38f)
        val captionY = top+cardHeight*(if (threeLines) .54f else .67f)
        fittedLabel(c,title,center,titleY,minOf(25f,cardHeight*.22f),available,gold,true)
        fittedLabel(c,caption,center,captionY,minOf(15f,cardHeight*.15f),available,Color.WHITE)
        if (threeLines) fittedLabel(c,detail,center,top+cardHeight*.78f,minOf(13f,cardHeight*.13f),available,0xffcbc9f5.toInt())
    }

    override fun onDraw(c:Canvas) {
        if (!::round.isInitialized || width<1 || height<1) return
        c.scale(density,density)
        val w=width/density
        val h=height/density
        val lane=w/8
        val r=minOf(18f,lane*.38f,h*.10f)
        val line=h-minOf(32f,h*.17f)
        val span=minOf(lane*.38f, r*1.94f)
        val travel=fallDuration(round,line,r)
        val time=elapsed/1000f
        p.color=Color.WHITE
        p.shader=sky
        c.drawRoundRect(0f,0f,w,h,18f,18f,p)
        p.shader=null
        for(i in 0..7) {
            val x=(i+.5f)*lane
            p.color=if(i%2==0) 0x08ffffff else 0x14101339
            c.drawRoundRect(x-lane*.5f+1,0f,x+lane*.5f-1,h,10f,10f,p)
            for(j in 0..6) {
                val f=(i*41+j*29+9)%97
                val y=(h*f/97f+(if (effects) time*(3+j%4) else 0f))%h
                val sx=x+lane*((i*29+j*7)%13-6)/15
                sparkle(c,sx,y,if(j%3==0) 2.7f else 1.5f,0x67eee9ff)
            }
            val tone=colors[i]
            val active=running && !round.finished && round.song.notes[round.cursor].tone.ordinal==i &&
                kotlin.math.abs(round.times[round.cursor]-elapsed)<=round.window
            glow(c,i,x,line,lane*.68f,if(active) 68f else 30f)
            p.color=tone
            c.drawRoundRect(x-lane*.48f,line-1.6f,x+lane*.48f,line+1.6f,2f,2f,p)
            p.color=0xff312855.toInt()
            c.drawRoundRect(x-span,line-r,x+span,line+r,r,r,p)
            p.style=Paint.Style.STROKE
            p.color=if(active) Color.WHITE else tone
            p.strokeWidth=if(active) 3f else 1.8f
            c.drawRoundRect(x-span,line-r,x+span,line+r,r,r,p)
            p.style=Paint.Style.FILL
            p.color=tone
            c.drawCircle(x,line,r*.24f,p)
        }
        if(!running) {
            // Leave the final hit visible as the results appear, without postponing score saving.
            if (round.finished && effects && bonuses[round.flashTone.ordinal] > 0) {
                elapsed = SystemClock.uptimeMillis() - start
                if (elapsed - round.flashAt < 530) {
                    val last = round.flashTone.ordinal
                    impact(c,last,(last+.5f)*lane,line,lane,w,r)
                    postInvalidateOnAnimation()
                }
            }
            overlay(c,w,h)
            return
        }
        for(index in round.cursor until round.times.size) {
            val dt=round.times[index]-elapsed
            if(dt>travel) break
            val i=round.song.notes[index].tone.ordinal
            val y=noteY(dt,line,r,travel,round.window)
            comet(c,i,(i+.5f)*lane,y,r,span,kotlin.math.abs(dt)<=round.window,time,minOf(r*3.9f,h*.32f))
        }
        for(i in 0..7) impact(c,i,(i+.5f)*lane,line,lane,w,r)
        if(elapsed<round.lead-travel) p.label(c,context.getString(R.string.ready),w*.5f,h*.42f,minOf(24f,h*.19f),gold,true)
        p.color=0x4bffffff
        c.drawRoundRect(0f,0f,w,3f,2f,2f,p)
        p.color=ice
        c.drawRoundRect(0f,0f,w*round.cursor/round.times.size,3f,2f,2f,p)
    }
}
