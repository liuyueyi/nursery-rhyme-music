package com.hui.littlepiano

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.StateListAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.View
import kotlin.math.*

val parchment = 0xfffaf9f5.toInt()
val violet = 0xff5b48c5.toInt()

fun Context.wash(a:Int,b:Int,r:Int) = GradientDrawable(
    GradientDrawable.Orientation.TL_BR,intArrayOf(a,b)
).apply { cornerRadius = dp(r).toFloat() }

// State animators also respect the system animator duration scale.
fun View.tactile(radius:Int = 22) {
    foreground = RippleDrawable(ColorStateList.valueOf(0x23252254),null,context.shape(Color.WHITE,radius))
    fun scaleTo(k:Float,ms:Long) = ObjectAnimator.ofPropertyValuesHolder(this,
        PropertyValuesHolder.ofFloat("scaleX",k),PropertyValuesHolder.ofFloat("scaleY",k)).setDuration(ms)
    stateListAnimator = StateListAnimator().apply {
        addState(intArrayOf(android.R.attr.state_pressed),scaleTo(.968f,85))
        addState(intArrayOf(),scaleTo(1f,165))
    }
}

enum class Picture(val light:Int, val deep:Int, val text:Int) {
    BOOK(0xffffefc9.toInt(),0xffffd39b.toInt(),0xff69371e.toInt()),
    KEYS(0xffdbf9ea.toInt(),0xff99e4d5.toInt(),0xff125650.toInt()),
    PLANET(0xffeee7ff.toInt(),0xffc2b4ff.toInt(),0xff402c8e.toInt()),
    CUP(0xffffe6ee.toInt(),0xffffbed3.toInt(),0xff872d4b.toInt()),
    STAGE(0xff5442b7.toInt(),0xff8870e3.toInt(),Color.WHITE),
    TIGER(0xff5140ae.toInt(),0xff8979ec.toInt(),Color.WHITE)
}

/** Art is drawn in a 160 x 100 space; labels and touch targets live outside it. */
@android.annotation.SuppressLint("ViewConstructor")
class StoryArt(context:Context,var picture:Picture) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val gold = 0xffffc348.toInt()
    private val lemon = 0xffffea91.toInt()
    private val coral = 0xffef6555.toInt()
    private val wine = 0xff953755.toInt()
    private val plum = 0xff35286b.toInt()
    private val ice = 0xff74e2d1.toInt()
    private val snow = 0xfffff9ea.toInt()
    private fun fill(color:Int) { p.style = Paint.Style.FILL; p.color = color }
    private fun pen(color:Int, w:Float) { p.style=Paint.Style.STROKE; p.strokeWidth=w; p.color=color }
    private fun Canvas.dot(x:Float,y:Float,r:Float,color:Int) {
        fill(color); drawCircle(x,y,r,p)
    }
    private fun Canvas.box(x:Float,y:Float,w:Float,h:Float,r:Float,color:Int) {
        fill(color); drawRoundRect(x,y,x+w,y+h,r,r,p)
    }
    private fun Canvas.line(x:Float,y:Float,a:Float,b:Float,w:Float,color:Int) {
        pen(color,w); drawLine(x,y,a,b,p)
    }
    private fun Canvas.star(x:Float,y:Float,r:Float,color:Int,n:Int=4) {
        path.rewind()
        for(i in 0 until n*2) {
            val a = PI*i/n
            val d = if (i%2==0) r else r*(if(n==5) .56f else .34f)
            if (i==0) path.moveTo(x,y-d) else path.lineTo(x+d*sin(a).toFloat(),y-d*cos(a).toFloat())
        }
        path.close()
        fill(color); drawPath(path,p)
    }
    private fun Canvas.note(x:Float,y:Float,s:Float,color:Int) {
        save(); translate(x,y); rotate(10f); scale(s,s)
        line(0f,0f,0f,-14f,3f,color); line(0f,-14f,6f,-12f,3f,color)
        fill(color); drawOval(-7f,-3f,1f,3f,p)
        restore()
    }
    private fun Canvas.face(x:Float,y:Float,r:Float) {
        for (side in listOf(-1,1)) {
            dot(x+side*r,y,1.65f,ink)
            dot(x+side*r*1.45f,y+3.5f,2.1f,0xffff9679.toInt())
        }
        pen(ink,1.7f); drawArc(x-3,y,x+3,y+5,0f,180f,false,p)
    }
    private fun Canvas.keyboard() {
        box(-51f,0f,102f,38f,7f,plum)
        for(i in colors.indices) {
            val x = -47f+i*12f
            box(x,5f,10.5f,28f,3f,if (picture==Picture.TIGER) colors[i] else snow)
            if (picture!=Picture.TIGER && i in listOf(1,2,4,5,6)) box(x-4f,5f,6f,16f,1.8f,ink)
            if (picture==Picture.TIGER) box(x+1,7f,8.5f,3f,1.5f,0x77ffffff)
        }
    }
    private fun Canvas.book() {
        save(); rotate(-5f,80f,60f)
        for (sign in listOf(1f,-1f)) {
            save(); translate(80f,67f); scale(sign,1f)
            box(-2f,-27f,54f,47f,5f,wine)
            box(-2f,-30f,54f,46f,5f,coral)
            for(i in 0..1) {
                path.rewind(); path.moveTo(0f,-34f-i*5)
                path.quadTo(18f,-45f-i*5,45f,-38f-i*5)
                path.lineTo(45f,10f-i*4)
                path.quadTo(18f,4f-i*4,0f,14f-i*4)
                path.close()
                fill(if(i==0) lemon else snow); drawPath(path,p)
            }
            for(k in 0..3) {
                val h = -27f+k*6
                path.rewind();path.moveTo(8f,h);path.quadTo(21f,h-5,38f,h-3)
                pen(0xffe4b791.toInt(),1.1f);drawPath(path,p)
            }
            restore()
        }
        note(62f,54f,1.35f,violet);note(99f,49f,1.05f,coral); note(116f,55f,.83f,ink)
        line(80f,32f,80f,76f,1.5f,0xffffd298.toInt())
        box(102f,64f,7f,22f,2f,violet)
        restore()
        note(24f,34f,.85f,wine); star(136f,50f,8f,coral);star(97f,12f,6f,Color.WHITE)
    }
    private fun Canvas.cup() {
        for(i in listOf(-1,1)) {
            pen(wine,8f);drawCircle(80f+i*27,35f,15f,p)
            pen(gold,5f);drawCircle(80f+i*27,35f,15f,p)
        }
        box(74f,49f,12f,27f,4f,0xffe08c2b.toInt())
        box(60f,69f,40f,10f,5f,gold);box(55f,76f,50f,12f,5f,wine)
        box(69f,79f,22f,5f,2f,lemon)
        box(50f,14f,60f,48f,23f,0xfff09534.toInt())
        box(50f,11f,60f,46f,23f,gold)
        box(46f,9f,68f,10f,5f,0xffea8839.toInt())
        box(46f,7f,68f,8f,4f,lemon)
        box(57f,21f,5f,15f,3f,lemon)
        face(80f,34f,10f)
        star(124f,13f,7f,Color.WHITE);star(25f,58f,10f,wine,5)
        line(37f,12f,31f,6f,4f,coral);line(116f,69f,122f,62f,4f,violet)
        dot(18f,29f,3f,violet);dot(130f,52f,3f,coral)
    }
    private fun Canvas.keys() {
        save();rotate(-8f,80f,65f)
        box(26f,27f,108f,56f,9f,0xff277e81.toInt())
        box(26f,24f,108f,54f,9f,0xff42b4ac.toInt())
        for(i in 0..3) dot(37f+i*8,33f,2.6f,colors[i])
        box(92f,30f,32f,5f,2f,ink)
        translate(80f,39f); keyboard()
        restore()
        star(16f,61f,9f,Color.WHITE);note(43f,23f,1f,violet);note(137f,25f,.82f,ink)
        dot(83f,21f,14f,gold);dot(87f,13f,10f,gold)
        dot(90f,11f,1.5f,ink);dot(98f,15f,3f,coral);dot(77f,24f,6f,lemon)
    }
    private fun Canvas.planet() {
        save();rotate(-22f,80f,48f)
        pen(plum,9f);drawOval(17f,36f,143f,66f,p)
        dot(80f,48f,36f,violet);dot(80f,45f,33f,0xff9479ef.toInt())
        dot(80f,42f,30f,0xffad94fc.toInt())
        pen(lemon,7f);drawArc(17f,36f,143f,66f,169f,-158f,false,p)
        star(81f,35f,21f,gold,5);star(81f,33f,18.5f,lemon,5)
        restore()
        star(28f,23f,10f,Color.WHITE);star(130f,70f,8f,violet);note(128f,21f,.9f,plum)
        dot(43f,79f,4f,coral);dot(135f,48f,2f,snow)
    }
    private fun Canvas.stage() {
        for(i in 0..10) {
            val x = i*10f+30
            val h = (i-5)*(i-5)*.95f+7
            box(x,h,8f,66-h,4f,0x53fff7d6)
            dot(x+4,h+4,2f,lemon)
        }
        box(24f,59f,111f,22f,6f,plum)
        for(i in 0..10) box(29f+9.3f*i,63f,8f,15f,2f,snow)
        for(i in listOf(1,2,4,5,6,8,9)) box(26f+9.3f*i,63f,5f,9f,1f,ink)
        box(36f,80f,7f,14f,2f,plum);box(116f,80f,7f,14f,2f,plum)
        note(69f,49f,1.8f,lemon);note(94f,42f,1.35f,ice)
        star(126f,15f,7f,lemon);star(26f,27f,5f,snow)
    }
    private fun Canvas.tiger() {
        for(i in 0..3) {
            pen(colors[i],5.2f)
            drawArc(21f+i*5,-10f+i*5,139f-i*5,108f-i*5,192f,156f,false,p)
        }
        fill(snow);p.strokeCap = Paint.Cap.BUTT
        save();translate(81f,72f);scale(1.1f,1.1f);p.tiger(this,0f);restore()
        save();rotate(-6f,80f,70f);translate(80f,64f);scale(1.24f,1f);keyboard();restore()
        note(17f,41f,1f,ice);star(136f,43f,9f,snow);star(60f,-19f,6f,lemon)
    }

    override fun onDraw(c:Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val hero = picture == Picture.TIGER
        val banner = hero || picture == Picture.STAGE
        val unit = min(w/(if(banner) 328f else 164f),h/(if(hero) 153f else 104f))
        if (hero) {
            fill(0x268dbaff);c.drawCircle(w*.93f,h*.8f,w*.49f,p)
            fill(0x28432894);c.drawOval(-w*.25f,h*.88f,w*.75f,h*1.56f,p)
            c.star(w*.46f,h*.22f,6f*unit,lemon)
            for (i in 0..5) c.dot(w-i*23*unit,h+(i%3-1)*7*unit,unit*25,0xffc4c2ff.toInt())
        }
        c.translate(if (banner) w*.755f else w*.5f, if (hero) h*.56f else h*.5f)
        c.scale(unit,unit);c.translate(-80f,-50f)
        if(!hero) {
            fill(0x161a235e);c.drawOval(24f,79f,136f,94f,p)
        }
        when(picture) {
            Picture.TIGER -> c.tiger()
            Picture.BOOK -> c.book()
            Picture.KEYS -> c.keys()
            Picture.CUP -> c.cup()
            Picture.PLANET -> c.planet()
            Picture.STAGE -> c.stage()
        }
    }
}

class LevelBadge(context:Context):View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var label = ""
    private var accent = ink
    private var bars = 1
    fun bind(value:String,bg:Int,fg:Int) {
        label=context.local(value)
        accent=fg
        bars=when(value) { "入门" -> 1; "基础" -> 2; else -> 3 }
        background=context.shape(bg,13)
        contentDescription=label
        invalidate()
    }
    override fun onDraw(canvas:Canvas) {
        canvas.scale(width/44f,height/49f)
        p.style=Paint.Style.FILL
        for(i in 0..2) {
            p.color=accent
            p.alpha=if(i<bars) 255 else 49
            val x=12f+7.5f*i
            canvas.drawRoundRect(x,15f-4*i,x+5,21f,2f,2f,p)
        }
        p.label(canvas,label,22f,33f,if (label.length > 5) 10f else 12f,accent,true)
    }
}

class SearchMark(context:Context):View(context) {
    private val p=Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color=muted; strokeCap=Paint.Cap.ROUND; style=Paint.Style.STROKE; strokeWidth=2f
    }
    override fun onDraw(canvas:Canvas) {
        canvas.scale(width/34f,height/34f)
        canvas.drawCircle(16f,15f,6.3f,p)
        canvas.drawLine(21f,20f,26f,25f,p)
    }
}

class TabIndicator(private val h:Int):android.graphics.drawable.Drawable() {
    private val p=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=violet }
    override fun draw(canvas:Canvas) {
        val x=bounds.exactCenterX()
        canvas.drawRoundRect(x-4*h,bounds.bottom-h*1.2f,x+4*h,bounds.bottom.toFloat(),h.toFloat(),h.toFloat(),p)
    }
    override fun setAlpha(alpha:Int) { p.alpha=alpha }
    override fun setColorFilter(filter:ColorFilter?) { p.colorFilter=filter }
    @Deprecated("Required by Drawable")
    override fun getOpacity()=PixelFormat.TRANSLUCENT
}
