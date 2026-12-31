package com.hui.littlepiano

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.os.Build
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import kotlin.math.*

internal fun motionEnabled() = Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled()

/** A single owner tracks all fingers, including two fingers resting on the same key. */
@SuppressLint("ViewConstructor","ClickableViewAccessibility")
class Keyboard(context:Context, private val play:(Tone,Long,Boolean)->Unit,
               private val release:(Tone,Long)->Unit) : LinearLayout(context) {
    val keys = Tone.entries.map { tone ->
        PianoKey(context,tone).also { key ->
            key.setOnClickListener { play(tone,SystemClock.uptimeMillis(),false) }
            put(key,weight=1f)
        }
    }
    var slide = false
        set(value) {
            field = value
            protectEdgeKeys(width, height)
        }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        releaseAll()
        protectEdgeKeys(w, h)
    }

    // Keep system Back available above the keys and outside the free-play gesture.
    private fun protectEdgeKeys(w: Int, h: Int) {
        if (Build.VERSION.SDK_INT < 29) return
        val margin = ((h - context.dp(200)) / 2).coerceAtLeast(0)
        val edge = minOf(w / 8, context.dp(36))
        systemGestureExclusionRects = if (slide && edge > 0 && h > 0) listOf(
            Rect(0, margin, edge, h - margin),
            Rect(w - edge, margin, w, h - margin)
        ) else emptyList()
    }

    private val fingers = IntArray(32) { -1 }
    private val owners = IntArray(8)
    private val slop = context.dp(3)

    override fun onInterceptTouchEvent(ev:MotionEvent) = true
    private fun lift(id:Int, time:Long) {
        val index = fingers[id]
        fingers[id] = -1
        if (index >= 0 && --owners[index] == 0) {
            keys[index].isPressed = false
            release(keys[index].tone, time)
        }
    }
    private fun touch(id:Int,x:Float,y:Float,time:Long) {
        val old = fingers[id]
        if (old >= 0 && y >= -slop && y <= height+slop &&
            x >= keys[old].left-slop && x < keys[old].right+slop) return
        lift(id,time)
        if (x < 0 || x >= width || y < 0 || y >= height) return
        val index = keys.indexOfFirst { x < it.right }
        if (index < 0) return
        fingers[id] = index
        if (owners[index]++ == 0) {
            val key = keys[index]
            key.isPressed = true
            play(key.tone,time,true)
        }
    }
    override fun onTouchEvent(event:MotionEvent):Boolean {
        val i = event.actionIndex
        when(event.actionMasked) {
            MotionEvent.ACTION_DOWN,MotionEvent.ACTION_POINTER_DOWN ->
                touch(event.getPointerId(i),event.getX(i),event.getY(i),event.eventTime)
            MotionEvent.ACTION_MOVE -> if (slide) {
                // Android batches moves between frames. Preserve keys crossed during a fast glide.
                for (sample in 0 until event.historySize) {
                    for (j in 0 until event.pointerCount) {
                        touch(event.getPointerId(j), event.getHistoricalX(j, sample),
                            event.getHistoricalY(j, sample), event.getHistoricalEventTime(sample))
                    }
                }
                for (j in 0 until event.pointerCount)
                    touch(event.getPointerId(j),event.getX(j),event.getY(j),event.eventTime)
            }
            MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_UP -> lift(event.getPointerId(i),event.eventTime)
            MotionEvent.ACTION_CANCEL -> releaseAll()
        }
        return true
    }
    fun releaseAll() { for (i in fingers.indices) if (fingers[i]>=0) lift(i,SystemClock.uptimeMillis()) }
    override fun onDetachedFromWindow() {
        releaseAll()
        super.onDetachedFromWindow()
    }
}

@SuppressLint("ViewConstructor")
class PianoKey(context:Context,val tone:Tone) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fill = colors[tone.ordinal]
    private val dark = Color.rgb(Color.red(fill)*74/100,Color.green(fill)*68/100,Color.blue(fill)*81/100)
    private val number = tone.symbol.toString()
    private val arrow = Path()
    private var gloss: Shader? = null
    private var strike = -1000L
    private var cue = -1000L
    private var wrong = false
    private var moving = true
    var voice = ""
        set(value) { if (value != field) { field = value; invalidate() } }
    var guided = false
        set(value) {
            if (field == value) return
            field = value
            if (value) cue = SystemClock.uptimeMillis()
            contentDescription = context.spoken(tone) + if (value) context.getString(R.string.prompt_key) else ""
            invalidate()
        }

    init {
        isFocusable = true
        isSoundEffectsEnabled = false
        contentDescription = context.spoken(tone)
        accessibilityDelegate = object : AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: android.view.accessibility.AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.className = android.widget.Button::class.java.name
            }
        }
    }

    fun pulse(missed:Boolean=false) {
        strike = SystemClock.uptimeMillis()
        moving = motionEnabled()
        wrong = missed
        invalidate()
    }
    override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int) {
        gloss = LinearGradient(0f,0f,w*.25f,h.toFloat(),
            intArrayOf(0x63ffffff,0x18ffffff,0x00ffffff,0x23ffffff),null,Shader.TileMode.CLAMP)
    }
    override fun drawableStateChanged() { super.drawableStateChanged(); invalidate() }

    override fun onDraw(c:Canvas) {
        val now = SystemClock.uptimeMillis()
        val age = (now-strike).toFloat()
        val guideAge = (now-cue).toFloat()
        val u = min(width/46f,height/96f).coerceAtMost(resources.displayMetrics.density*1.45f)
        val h = height.toFloat()
        val mid = width/2f
        val down = isPressed || isActivated
        val depth = when {
            down -> 1f
            !moving || age>=215 -> 0f
            age<55 -> 1f
            else -> (1f-(age-55)/160).pow(3)
        }
        val lift = if(guided) 7*u else 0f
        val top = (9+6*depth)*u-lift
        val bottom = h-(7-5*depth)*u
        val center = (top+bottom)*.5f
        val pad = 2*u
        val r = min(13*u,mid*.53f)
        paint.style=Paint.Style.FILL
        paint.color=dark
        c.drawRoundRect(pad,top,width-pad,h,r,r,paint)
        paint.color=fill
        c.drawRoundRect(pad,top,width-pad,bottom,r,r,paint)
        paint.shader=gloss
        c.drawRoundRect(pad,top,width-pad,bottom,r,r,paint)
        paint.shader=null
        if (guided || isFocused || down) {
            paint.color=if(wrong && age<230) 0xfffff1d8.toInt() else Color.WHITE
            paint.strokeWidth=2.3f*u
            paint.style=Paint.Style.STROKE
            c.drawRoundRect(5*u,top+3*u,width-5*u,bottom-3*u,r*.8f,r*.8f,paint)
            paint.style=Paint.Style.FILL
        }
        val y = center-7*u
        if (down || age<180) {
            paint.color=Color.argb(if(down) 95 else (90*(1-age/180)).toInt(),255,255,255)
            c.drawRoundRect(pad,top,width-pad,bottom,r,r,paint)
        }
        val radius = (if(guided || down) 16.3f else 14.8f)*u
        paint.color=if(guided||down) Color.WHITE else 0xb0ffffff.toInt()
        c.drawCircle(mid,y,radius,paint)
        val shake = if(moving && wrong && age<235) sin(age*.074f)*3*u*(1-age/235) else 0f
        paint.label(c,number,mid+shake,y,22*u,ink,true)
        paint.label(c,tone.syllable,mid,center+19*u,13*u,ink,true)
        if (voice.isNotEmpty() && bottom-top>116*u)
            paint.label(c,voice,mid,bottom-13*u,10*u,ink,true)
        if (guided) {
            val bounce = if(guideAge<600 && motionEnabled()) abs(sin(guideAge*.011f))*3*u else 0f
            val tip = top+17*u+bounce
            arrow.rewind();arrow.moveTo(mid-5*u,tip-5*u);arrow.lineTo(mid,tip);arrow.lineTo(mid+5*u,tip-5*u)
            paint.style=Paint.Style.STROKE; paint.strokeCap=Paint.Cap.ROUND
            paint.strokeWidth=3*u;paint.color=ink
            c.drawPath(arrow,paint);paint.style=Paint.Style.FILL
        } else {
            paint.color=0xaaffffff.toInt()
            c.drawRoundRect(mid-7*u,top+8*u,mid+7*u,top+11*u,2*u,2*u,paint)
        }
        if (moving && age<360 && !wrong) {
            val t=age/360f
            paint.color=Color.argb((230*(1-t)).toInt(),255,255,255)
            paint.style=Paint.Style.STROKE;paint.strokeWidth=u*2
            c.drawCircle(mid,y,(14+10*t)*u,paint)
            paint.style=Paint.Style.FILL
            for (i in -1..1) {
                val x=mid+i*(9+7*t)*u
                val py=y-u*(19+(1-(1-t)*(1-t))*min(34f,(y-top)/u-20)*(1-.32f*abs(i)))
                c.drawCircle(x,py,(2.6f-t)*u,paint)
            }
        }
        if (age<360 || guided && guideAge<600) postInvalidateOnAnimation()
    }
}
