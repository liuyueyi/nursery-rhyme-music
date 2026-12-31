package com.hui.littlepiano

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Space
import android.widget.TextView
import kotlin.math.min

fun Context.shape(color: Int, radius: Int = 24) = GradientDrawable().apply {
    setColor(color)
    cornerRadius = dp(radius).toFloat()
}

fun Context.caption(value: String, size: Int, color: Int = ink) = TextView(this).apply {
    text = value
    setTextSize(TypedValue.COMPLEX_UNIT_SP, size.toFloat())
    setTextColor(color)
    gravity = Gravity.CENTER
    typeface = Typeface.DEFAULT_BOLD
    includeFontPadding = false
}

fun TextView.fitText(min: Int, max: Int) {
    if (android.os.Build.VERSION.SDK_INT >= 26) {
        setAutoSizeTextTypeUniformWithConfiguration(min,max,1,TypedValue.COMPLEX_UNIT_SP)
    }
}

fun TextView.tint(bg: Int, fg: Int) {
    setTextColor(fg)
    background = RippleDrawable(ColorStateList.valueOf(0x25205266), context.shape(bg), context.shape(Color.WHITE))
}

fun LinearLayout.put(child: View, widthDp: Int = 0, heightDp: Int = -1, weight: Float = 0f) {
    fun px(n: Int) = if (n <= 0) n else context.dp(n)
    addView(child, LinearLayout.LayoutParams(px(widthDp), px(heightDp), weight))
}

@SuppressLint("ClickableViewAccessibility")
class PianoLayout @JvmOverloads constructor(context: Context, play: (Tone, Long, Boolean) -> Unit = { _, _, _ -> }, release: (Tone, Long) -> Unit = { _, _ -> }) : LinearLayout(context) {
    private fun button(title: String, size: Int = 15) = context.caption(title, size).apply {
        isFocusable = true
        isClickable = true
        maxLines = 1
        fitText(10,size)
        accessibilityDelegate = object : AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: android.view.accessibility.AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.className = Button::class.java.name
            }
        }
        tint(Color.WHITE, ink)
        tactile()
    }
    private fun line() = LinearLayout(context).apply { gravity = Gravity.CENTER }
    private fun tabs(vararg items: TextView) = line().apply {
        val pad = context.dp(4)
        setPadding(pad, pad, pad, pad)
        background = context.shape(0xffeeeefe.toInt())
        items.forEach { put(it, weight = 1f) }
    }

    val home = button(context.getString(R.string.home))
    val like = button("♡",23).apply { tactile() }
    val library = button(context.getString(R.string.switch_song))
    val rotate = button(context.getString(R.string.landscape), 14)
    val modeTitle = context.caption("", 18).apply { maxLines = 1; fitText(11,18) }
    val header = SongHeader(context)
    val smallTitle = context.caption("", 15).apply {
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
    }
    val numbers = button(context.getString(R.string.numbers), 14)
    val staff = button(context.getString(R.string.staff), 14)
    val demo = button(context.getString(R.string.demo), 14)
    val speed = button("1.0×", 14).apply { tint(mint, teal) }
    val score = ScoreView(context)
    val progress = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
        progressTintList = ColorStateList.valueOf(0xff8771ed.toInt())
        progressBackgroundTintList = ColorStateList.valueOf(0xffebe7ff.toInt())
    }
    val count = context.caption("", 13, muted)
    val reset = button(context.getString(R.string.restart), 14)
    val loop = button(context.getString(R.string.once), 14)
    val instrument = button("", 14)
    val hint = context.caption("", 16).apply { maxLines = 2; fitText(10,16) }
    val keyboard = Keyboard(context,play,release)
    val keys get() = keyboard.keys
    val rhythm = RhythmView(context)
    val playGame = button(context.getString(R.string.start), 16).apply { tint(0xffffdc70.toInt(), ink) }
    val gameSpeed = button(context.getString(R.string.slow), 14)
    val restartGame = button(context.getString(R.string.replay_game), 14)
    val gameVoice = button(context.getString(R.string.piano), 14)
    val points = context.caption("", 15, Color.WHITE).apply { maxLines = 1; fitText(10,15) }
    val combo = context.caption("", 14, 0xffffe079.toInt()).apply { maxLines = 1; fitText(10,14) }
    val liveTitle = context.caption("", 15, 0xffe0ddff.toInt()).apply {
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        setPadding(context.dp(8),0,context.dp(4),0)
        visibility = GONE
    }
    private val gameGaps = List(4) { Space(context) }
    private val gameBar = line().apply {
        background = context.shape(0x99302b65.toInt(),18)
        setPadding(context.dp(4),context.dp(3),context.dp(4),context.dp(3))
        put(liveTitle, weight = 1.4f)
        put(points, weight = .8f)
        put(combo, weight = .8f)
        for ((index,item) in listOf(gameVoice,gameSpeed,restartGame,playGame).withIndex()) {
            put(gameGaps[index], 4)
            put(item, weight = 1f)
        }
    }
    val myPieces = button(context.getString(R.string.pieces), 14).apply { tint(0xff196859.toInt(), Color.WHITE) }
    private val toolbar = line().apply {
        put(home, 58, 40)
        put(modeTitle, weight = 1f)
        put(smallTitle, weight = 1f)
        put(myPieces,82,40)
        put(like,42,42)
        put(Space(context),6)
        put(library, 58, 40)
        put(Space(context), 6)
        put(rotate, 54, 40)
    }
    private val sheetActions = line().apply {
        put(tabs(numbers, staff), weight = 1.45f)
        put(Space(context), weight = .16f)
        put(demo, weight = .85f)
        put(Space(context), 6)
        put(speed, weight = .60f)
    }
    val freeCaption = context.caption("", 15, ink).apply {
        gravity = Gravity.CENTER_VERTICAL
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
    }
    val replay = button(context.getString(R.string.replay),14).apply { tint(teal,Color.WHITE) }
    val studioAction = button(context.getString(R.string.record),14)
    private val transport = line().apply {
        put(replay,weight=1f)
        put(Space(context),5)
        put(studioAction,weight=1f)
    }
    private val freeTools = line().apply {
        put(freeCaption,weight=1f)
        put(transport,148,38)
    }
    private val footer = line().apply {
        put(progress, heightDp = 16, weight = 1f)
        put(count, 68)
        put(loop, 94)
    }
    val again = button(context.getString(R.string.play_again),15).apply { tint(teal,Color.WHITE) }
    val viewRecords = button(context.getString(R.string.records),15).apply { tint(mint,teal) }
    val reward = context.caption("",16)
    private val result = LinearLayout(context).apply {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        visibility = GONE
        put(StoryArt(context,Picture.CUP),206,0,1f)
        put(reward,-1,40)
        put(line().apply {
            put(viewRecords,weight=1f)
            put(Space(context),10)
            put(again,weight=1f)
        },-1,44)
    }
    private var complete = false
    fun showResult(done:Boolean) {
        if (complete == done) return
        complete = done
        requestLayout()
    }
    private val sheet = LinearLayout(context).apply {
        orientation = VERTICAL
        background = context.shape(Color.WHITE, 26)
        elevation = context.dp(2).toFloat()
        put(sheetActions, -1, 42)
        put(freeTools, -1, 42)
        put(score, -1, 0, 1f)
        put(result,-1,0,1f)
        put(footer, -1, 40)
    }
    private val coach = line().apply {
        put(instrument, 86, 42)
        put(hint, weight = 1f)
        put(reset, 64, 42)
    }
    private var gaming = false

    init {
        orientation = VERTICAL
        put(toolbar, -1, 60)
        put(header, -1, 90)
        put(sheet, -1, 0, 1f)
        put(coach, -1, 62)
        put(gameBar,-1,42)
        put(rhythm,-1,0,1f)
        put(keyboard, -1, 186)
    }

    fun focusOnGame(running: Boolean) {
        val visibility = if (running) GONE else VISIBLE
        liveTitle.visibility = if (running) VISIBLE else GONE
        points.visibility = if (running) VISIBLE else GONE
        combo.visibility = points.visibility
        toolbar.visibility = visibility
        gameVoice.visibility = visibility
        gameSpeed.visibility = visibility
        restartGame.visibility = visibility
        gameGaps.take(3).forEach { it.visibility = visibility }
        (playGame.layoutParams as LayoutParams).apply {
            width = if (running) context.dp(72) else 0
            weight = if (running) 0f else 1f
        }
    }

    fun mode(isFree: Boolean, isStaff: Boolean, isGame: Boolean) {
        gaming = isGame
        focusOnGame(false)
        val gradient = when {
            gaming -> intArrayOf(0xff211c53.toInt(),0xff373174.toInt(),0xff141437.toInt())
            isFree -> intArrayOf(0xffcdf6e9.toInt(),0xffeffbf2.toInt(),parchment)
            else -> intArrayOf(0xffe6e3ff.toInt(),0xfff2f1ff.toInt(),parchment)
        }
        background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, gradient)
        keyboard.slide = isFree
        score.free = isFree
        score.staff = isStaff
        modeTitle.text = when {
            gaming -> context.getString(R.string.game)
            isFree -> context.getString(R.string.free_play)
            else -> context.getString(R.string.lesson)
        }
        modeTitle.setTextColor(if (gaming) Color.WHITE else ink)
        instrument.tint(if (isFree) 0xff196859.toInt() else violet,Color.WHITE)
        like.tint(if(gaming) 0xff433e7e.toInt() else Color.WHITE,like.currentTextColor)
        for (control in listOf(home,rotate,library,gameSpeed,gameVoice,restartGame)) {
            control.tint(if (gaming) 0xff423a79.toInt() else Color.WHITE,if(gaming) Color.WHITE else ink)
        }
        myPieces.visibility = if (isFree) VISIBLE else GONE
        library.visibility = if (isFree) GONE else VISIBLE
        like.visibility = library.visibility
        numbers.tint(if (isStaff) Color.TRANSPARENT else Color.WHITE, if (isStaff) muted else teal)
        staff.tint(if (isStaff) Color.WHITE else Color.TRANSPARENT, if (isStaff) teal else muted)
        sheetActions.visibility = if (isFree) GONE else VISIBLE
        freeTools.visibility = if (isFree) VISIBLE else GONE
        footer.visibility = if (isFree) GONE else VISIBLE
        reset.text = if (isFree) context.getString(R.string.clear) else context.getString(R.string.restart)
        sheet.visibility = if (gaming) GONE else VISIBLE
        coach.visibility = sheet.visibility
        rhythm.visibility = if (gaming) VISIBLE else GONE
        gameBar.visibility = rhythm.visibility
        smallTitle.setTextColor(if (gaming) Color.WHITE else ink)
        requestLayout()
    }

    // A side column leaves the entire sheet height available for the staff on short screens.
    private fun layoutFreeTools(sideBySide: Boolean) {
        if (sideBySide == (sheet.orientation == HORIZONTAL)) return
        sheet.orientation = if (sideBySide) HORIZONTAL else VERTICAL
        freeTools.orientation = if (sideBySide) VERTICAL else HORIZONTAL
        freeCaption.gravity = if (sideBySide) Gravity.CENTER else Gravity.CENTER_VERTICAL
        freeTools.layoutParams.width = if (sideBySide) context.dp(152) else LayoutParams.MATCH_PARENT
        freeCaption.layoutParams.apply {
            width = if (sideBySide) LayoutParams.MATCH_PARENT else 0
            height = if (sideBySide) 0 else LayoutParams.MATCH_PARENT
        }
        score.layoutParams.apply {
            width = if (sideBySide) 0 else LayoutParams.MATCH_PARENT
            height = if (sideBySide) LayoutParams.MATCH_PARENT else 0
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val d = resources.displayMetrics.density
        val h = ((MeasureSpec.getSize(heightMeasureSpec)-paddingTop-paddingBottom)/d).toInt()
        val w = ((MeasureSpec.getSize(widthMeasureSpec)-paddingLeft-paddingRight)/d).toInt()
        val compact = h < 510
        val side = maxOf((w-710)/2, if (w < 360) 8 else 14)
        val keySide = maxOf((w-880)/2, 5)
        fun View.frame(height: Int, margin: Int, bottom: Int = 0) {
            val lp = layoutParams as LayoutParams
            lp.height = context.dp(height)
            lp.setMargins(context.dp(margin), 0, context.dp(margin), context.dp(bottom))
        }
        val label = if (w > h) context.getString(R.string.portrait) else context.getString(R.string.landscape)
        if (rotate.text != label) rotate.text = label
        toolbar.frame(if (gaming && compact) 46 else if (compact) 50 else 64, side, if (compact) 3 else 0)
        val celebrating = complete && !compact && h > 596 && !gaming && !score.free
        sheetActions.visibility = if (score.free || celebrating) GONE else VISIBLE
        val showReward = if (celebrating) VISIBLE else GONE
        if (result.visibility != showReward) {
            result.visibility = showReward
            if (celebrating) {
                result.alpha = .3f
                result.animate().alpha(1f).setDuration(320).start()
            }
        }
        score.visibility = if (celebrating) GONE else VISIBLE
        if (celebrating) {
            reset.visibility = INVISIBLE
            instrument.visibility = INVISIBLE
        } else {
            reset.visibility = VISIBLE
            instrument.visibility = VISIBLE
        }
        val inlineTitle = (compact || gaming) && !score.free
        modeTitle.visibility = if (inlineTitle) GONE else VISIBLE
        smallTitle.visibility = if (inlineTitle) VISIBLE else GONE
        header.visibility = if (compact || gaming || score.free) GONE else VISIBLE
        header.frame(min(103, h/7), 0)
        sheet.frame(0, side)
        val pad = context.dp(if (w < 360) 9 else 14)
        sheet.setPadding(pad, context.dp(if (compact) 5 else 13), pad, context.dp(if (compact) 4 else 11))
        sheetActions.frame(if (compact) 36 else 42, 0, if (compact) 2 else 8)
        footer.frame(if (compact) 30 else 38, 0)
        coach.frame(if (compact) 44 else (h/11).coerceIn(48,72),side)
        gameBar.frame(if (compact) 44 else 50,keySide,6)
        rhythm.frame(0,keySide)
        val sideTools = score.free && compact && w >= 475
        layoutFreeTools(sideTools)
        if (sideTools) freeTools.layoutParams.height = LayoutParams.MATCH_PARENT
        else freeTools.frame(if (compact) 38 else 48,0)
        val keysHeight = when {
            gaming -> minOf(200, h*25/100)
            compact && score.free -> minOf(195,h*39/100,(h - if (sideTools) 188 else 226).coerceAtLeast(66))
            compact -> minOf(135,h*27/100,(h-221).coerceAtLeast(58))
            score.free -> min(295,h*36/100)
            else -> min(227,h*25/100)
        }
        keyboard.frame(keysHeight,keySide,if (compact) 6 else 14)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}
