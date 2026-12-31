package com.hui.littlepiano

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowInsets
import android.widget.LinearLayout
import android.widget.FrameLayout
import android.os.Build
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.roundToLong

class MainActivity : Activity() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.inAppLanguage())

    private lateinit var ui: PianoLayout
    private lateinit var piano: Piano
    private val prefs by lazy { getSharedPreferences("practice", Context.MODE_PRIVATE) }
    private lateinit var lesson: Practice
    private var ready = false
    private var loadFailed = false
    private enum class Page { HOME, LIBRARY, LEARN, FREE, GAME, RECORDS }
    private lateinit var root: FrameLayout
    private var page = Page.HOME
    private var libraryFrom = Page.HOME
    private val free get() = page == Page.FREE
    private val gaming get() = page == Page.GAME
    private lateinit var catalog: CatalogFilter
    private lateinit var challengeCatalog: CatalogFilter
    private lateinit var recordsFilter: CatalogFilter
    private var practiceOrigin = Page.HOME
    private lateinit var practiceSong: Song
    private var backCallback: android.window.OnBackInvokedCallback? = null
    private var looping = false
    private var gameRate = .75
    private var panelDialog: Dialog? = null
    private val game get() = ui.rhythm
    private var staff = false
    private val speeds = listOf("1.0×", "0.75×", "0.5×")
    private var speed = 0
    private val timer = Handler(Looper.getMainLooper())
    private var demoIndex = -1
    private lateinit var studio: Studio
    private val playing get() = demoIndex >= 0
    private var retry = false
    private lateinit var transfer: PieceTransfer

    @Suppress("DEPRECATION")
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        volumeControlStream = AudioManager.STREAM_MUSIC
        val navFlag = if (android.os.Build.VERSION.SDK_INT >= 26) {
            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        } else {
            window.navigationBarColor = ink
            0
        }
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or navFlag
        val current = songs.find { it.title == prefs.getString("song", null) } ?: songs.first()
        looping = prefs.getBoolean("loop", false)
        lesson = practiceFor(current)
        staff = prefs.getBoolean("staff", false)
        practiceSong = current
        libraryFrom = Page.entries[state?.getInt("origin") ?: 0]
        catalog = state?.getBundle("catalog").restoreFilter()
        challengeCatalog = state?.getBundle("challengeCatalog").restoreFilter()
        recordsFilter = state?.getBundle("recordsFilter").restoreFilter()
        practiceOrigin = Page.entries[state?.getInt("practiceOrigin") ?: 0]
        val initial = Page.entries[state?.getInt("page") ?: 0]
        if (initial == Page.GAME || initial == Page.LIBRARY && libraryFrom == Page.GAME)
            lesson = practiceFor(gameSong())
        gameRate = prefs.getFloat("gameRate",.75f).toDouble()
        speed = prefs.getInt("speed", 0).coerceIn(speeds.indices)
        ui = PianoLayout(this, ::press) { tone, time ->
            if (free) studio.release(tone, time)
            piano.releaseKey(tone)
        }
        root = FrameLayout(this)
        root.setOnApplyWindowInsetsListener { view, insets ->
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            } else {
                view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            }
            insets
        }
        setContentView(root)
        ui.home.setOnClickListener { showHome() }
        ui.like.setOnClickListener {
            val key = "fav_" + lesson.song.title
            val marked = !prefs.getBoolean(key,false)
            prefs.edit().putBoolean(key,marked).apply()
            it.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
            updateHeart()
        }
        ui.again.setOnClickListener { ui.reset.performClick() }
        ui.viewRecords.setOnClickListener { showRecords() }
        ui.library.setOnClickListener { showLibrary(page) }
        ui.header.setOnClickListener { showLibrary(page) }
        ui.smallTitle.setOnClickListener { showLibrary(page) }
        ui.instrument.setOnClickListener { ui.keyboard.releaseAll(); showInstruments() }
        ui.gameVoice.setOnClickListener { showInstruments() }
        ui.rotate.setOnClickListener {
            val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            rotateTo(if (landscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)
        }
        ui.loop.setOnClickListener {
            looping = !looping
            prefs.edit().putBoolean("loop",looping).apply()
            if (looping && lesson.complete) { lesson.restart(); save() }
            render()
        }
        game.onChange = ::updateGame
        ui.playGame.setOnClickListener {
            if (!ready || !piano.acquireFocus()) return@setOnClickListener
            if (game.running) game.pause() else {
                if (game.round.finished) prepareGame()
                game.resume()
            }
        }
        ui.restartGame.setOnClickListener { prepareGame() }
        ui.gameSpeed.setOnClickListener {
            gameRate = when (gameRate) { .75 -> 1.0; 1.0 -> .5; else -> .75 }
            prefs.edit().putFloat("gameRate",gameRate.toFloat()).apply()
            prepareGame()
        }
        ui.numbers.setOnClickListener { changeNotation(false) }
        ui.staff.setOnClickListener { changeNotation(true) }
        ui.reset.setOnClickListener {
            stopDemo()
            if (free) {
                studio.reset()
                return@setOnClickListener
            }
            lesson.restart()
            save()
            retry = false
            render()
        }
        val playPreview = View.OnClickListener {
            if (playing) {
                stopDemo()
                render()
            } else if (ready && piano.acquireFocus()) {
                retry = false
                demoIndex = 0
                nextDemoNote(SystemClock.uptimeMillis())
            }
        }
        ui.demo.setOnClickListener(playPreview)
        ui.speed.setOnClickListener {
            speed = (speed + 1) % speeds.size
            prefs.edit().putInt("speed", speed).apply()
            render()
        }
        piano = Piano(this, { ok ->
            ready = ok
            loadFailed = !ok
            render()
        }, {
            ui.keyboard.releaseAll()
            if (free) studio.interruptPlayback()
            stopDemo()
            game.pause()
            piano.silence()
            render()
        })
        studio = Studio(this, ui, piano) { ready }
        transfer = PieceTransfer(this, state, studio::importPiece, studio::exportPiece)
        when (initial) {
            Page.HOME -> showHome()
            Page.RECORDS -> showRecords()
            Page.LIBRARY -> {
                if (libraryFrom == Page.GAME) prepareGame()
                showLibrary(libraryFrom)
            }
            else -> setMode(initial)
        }
    }

    private fun practiceFor(song: Song): Practice {
        val at = prefs.getInt("at_" + song.title, 0)
        val rounds = prefs.getInt("rounds_" + song.title,
            if (prefs.getBoolean("done_" + song.title,false)) 1 else 0)
        return Practice(song, if (looping && at >= song.notes.size) 0 else at, rounds)
    }

    private val orientationKey get() = if (gaming) "gameOrientation" else "orientation"
    private fun rotateTo(value: Int) {
        prefs.edit().putInt(orientationKey,value).apply()
        requestedOrientation = value
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        panelDialog?.window?.let { panel ->
            val height = if (panel.attributes.height > 0)
                minOf(dp(800),(resources.displayMetrics.heightPixels*.86f).toInt()) else -2
            panel.setLayout(minOf(dp(460), resources.displayMetrics.widthPixels - dp(24)), height)
        }
        root.requestApplyInsets()
        ui.requestLayout()
    }

    private fun prepareGame() {
        game.prepare(lesson.song,gameRate,prefs.getInt("best_" + lesson.song.title,0))
        updateGame()
    }

    private fun updateGame() {
        ui.focusOnGame(game.running)
        val round = game.round
        if (ui.liveTitle.text != titleOf(round.song)) ui.liveTitle.text = titleOf(round.song)
        ui.smallTitle.text = if (game.started) titleOf(round.song) else getString(R.string.game)
        if (round.finished && round.points > game.best) {
            game.best = round.points
            prefs.edit().putInt("best_" + lesson.song.title,game.best).apply()
        }
        ui.points.text = getString(R.string.points,round.points)
        ui.combo.text = getString(R.string.combo,round.combo)
        game.contentDescription = when {
            game.running -> null
            round.finished -> getString(R.string.game_score, round.points, round.hits, round.times.size) + ". " +
                getString(R.string.game_end, round.bestCombo, maxOf(game.best,round.points))
            game.started -> getString(R.string.paused) + ". " + ui.points.text + ". " + ui.combo.text + ". " + getString(R.string.unpause)
            else -> titleOf(round.song) + ". " + getString(R.string.game_prompt)
        }
        ui.gameSpeed.text = when (gameRate) { .75 -> getString(R.string.slow); .5 -> getString(R.string.easy_speed); else -> getString(R.string.normal_speed) }
        ui.gameSpeed.isEnabled = !game.started || round.finished
        ui.gameSpeed.alpha = if (ui.gameSpeed.isEnabled) 1f else .6f
        ui.playGame.text = when {
            loadFailed -> getString(R.string.audio_error)
            !ready -> getString(R.string.loading)
            game.running -> getString(R.string.pause)
            round.finished -> getString(R.string.again)
            game.started -> getString(R.string.continue_play)
            else -> getString(R.string.start)
        }
    }

    private fun save(practiced: Boolean = false) {
        practiceSong = lesson.song
        val editor = prefs.edit().putString("song", lesson.song.title)
            .putInt("at_" + lesson.song.title, lesson.position)
            .putInt("rounds_" + lesson.song.title,lesson.rounds)
        if (practiced) editor.putLong("last_" + lesson.song.title,System.currentTimeMillis())
        if (lesson.rounds > 0) editor.putBoolean("done_" + lesson.song.title, true)
        editor.apply()
    }

    private fun changeNotation(showStaff: Boolean) {
        staff = showStaff
        prefs.edit().putBoolean("staff", staff).apply()
        ui.mode(free, staff, gaming)
        render()
    }

    private fun gameSong() = songs.find { it.title == prefs.getString("gameSong",null) } ?: practiceSong

    private fun showHome() {
        lesson = practiceFor(practiceSong)
        practiceOrigin = Page.HOME
        val completed = songs.count { prefs.getBoolean("done_" + it.title, false) }
        navigate(Page.HOME, MusicHome(this,lesson,completed,
            resume = {
                if (lesson.complete) { lesson.restart(); save() }
                setMode(Page.LEARN)
            },
            library = { showLibrary(Page.HOME) },
            free = { setMode(Page.FREE) },
            challenge = { lesson = practiceFor(gameSong()); setMode(Page.GAME) },
            records = ::showRecords,
            help = ::showHelp, language = ::showLanguages))
    }

    private fun goBack() {
        if (gaming && game.running) {
            game.pause()
        } else if (page == Page.LIBRARY && libraryFrom != Page.HOME) {
            setMode(libraryFrom, resetGame = false)
        } else if (page == Page.LEARN && practiceOrigin == Page.RECORDS) {
            showRecords()
        } else if (page == Page.LEARN && practiceOrigin == Page.LIBRARY) {
            showLibrary(Page.HOME)
        } else showHome()
    }

    // Legacy fallback through API 32. On API 33+ navigate registers the platform gesture callback.
    @android.annotation.SuppressLint("GestureBackNavigation")
    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        if (page == Page.HOME) super.onBackPressed() else goBack()
    }

    @Suppress("DEPRECATION")
    private fun navigate(next: Page, content: View) {
        if (free) studio.leave()
        stopDemo()
        game.pause()
        piano.silence()
        piano.abandonFocus()
        retry = false
        if (page == Page.LIBRARY) {
            getSystemService(android.view.inputmethod.InputMethodManager::class.java)
                .hideSoftInputFromWindow(root.windowToken,0)
            root.clearFocus()
        }
        page = next
        if (Build.VERSION.SDK_INT >= 33) {
            if (page == Page.HOME) {
                backCallback?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }
                backCallback = null
            } else if (backCallback == null) {
                backCallback = android.window.OnBackInvokedCallback { goBack() }.also {
                    onBackInvokedDispatcher.registerOnBackInvokedCallback(
                        android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,it)
                }
            }
        }
        root.removeAllViews()
        root.addView(content,FrameLayout.LayoutParams(-1,-1))
        content.animate().cancel()
        content.alpha = .65f
        content.translationY = dp(9).toFloat()
        content.animate().alpha(1f).translationY(0f).setDuration(185).start()
        root.setBackgroundColor(when (page) {
            Page.GAME -> 0xff211c53.toInt()
            Page.LEARN -> 0xffe6e3ff.toInt()
            Page.FREE -> 0xffcdf6e9.toInt()
            Page.HOME, Page.LIBRARY, Page.RECORDS -> parchment
        })
        root.requestApplyInsets()
        val flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
            (if (android.os.Build.VERSION.SDK_INT >= 26) View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0)
        val decor = window.decorView
        decor.systemUiVisibility = if (gaming) decor.systemUiVisibility and flags.inv()
            else decor.systemUiVisibility or flags
        window.navigationBarColor = if (gaming || android.os.Build.VERSION.SDK_INT < 26)
            0xff141437.toInt() else parchment
        val useGameOrientation = gaming || page == Page.LIBRARY && libraryFrom == Page.GAME
        requestedOrientation = if (useGameOrientation)
            prefs.getInt("gameOrientation",ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)
        else prefs.getInt("orientation",ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
    }

    private fun setMode(next: Page, resetGame: Boolean = true) {
        navigate(next,ui)
        ui.mode(free, staff, gaming)
        if (free) studio.enter()
        updateHeart()
        if (gaming && resetGame) prepareGame()
        render()
    }

    private fun press(tone: Tone, eventTime: Long, held: Boolean) {
        if (!ready || !piano.acquireFocus()) return
        if (free) {
            studio.press(tone, eventTime, held)
            return
        }
        stopDemo()
        piano.play(tone,eventTime,held)
        if (gaming) {
            game.hit(tone, eventTime)
            ui.keys[tone.ordinal].pulse(game.running && game.round.feedback == Rhythm.Result.WRONG)
            return
        }
        if (!lesson.complete) {
            retry = !lesson.play(tone,looping)
            if (!retry) save(practiced = true)
        }
        ui.keys[tone.ordinal].pulse(retry)
        ui.score.pulse(retry)
        render()
    }

    // Demonstration has its own cursor. Listening never advances the learner's progress.
    private fun nextDemoNote(time: Long) {
        val note = lesson.song.notes.getOrNull(demoIndex)
        if (note == null) {
            demoIndex = -1
            render()
            return
        }
        piano.play(note.tone)
        ui.keys[note.tone.ordinal].pulse()
        ui.score.pulse()
        render()
        timer.postDelayed({ ui.keys[note.tone.ordinal].isActivated = false }, 135)
        val rate = speeds[speed].dropLast(1).toDouble()
        val next = time + (30000.0 * note.ticks / (lesson.song.bpm * rate)).roundToLong()
        timer.postAtTime({
            demoIndex++
            nextDemoNote(next)
        }, next)
    }

    private fun stopDemo() {
        if (!playing) return
        timer.removeCallbacksAndMessages(null)
        demoIndex = -1
        piano.silence()
    }

    private fun updateHeart() {
        val marked = prefs.getBoolean("fav_" + lesson.song.title,false)
        ui.like.text = if (marked) "♥︎" else "♡"
        ui.like.setTextColor(if (marked) { if(gaming) 0xffff95bb.toInt() else 0xffcb315e.toInt() } else if(gaming) Color.WHITE else teal)
        ui.like.contentDescription = if (marked) getString(R.string.unlike) else getString(R.string.like)
    }

    private fun render() {
        if (free) {
            studio.render()
            return
        }
        ui.instrument.isEnabled = true
        ui.reset.isEnabled = true
        ui.reset.alpha = 1f
        val song = lesson.song
        val pos = if (playing) demoIndex else lesson.position
        val target = if (gaming) null else song.notes.getOrNull(pos)?.tone
        ui.score.replay = -1
        val title = titleOf(song)
        ui.header.title = title
        ui.header.subtitle = getString(R.string.tempo, local(song.region), song.bpm)
        ui.smallTitle.text = title
        ui.instrument.text = getString(R.string.instrument,piano.label)
        if (gaming) updateGame()
        ui.instrument.contentDescription = getString(R.string.audio_settings, piano.label)
        ui.gameVoice.text = piano.label
        ui.gameVoice.contentDescription = ui.instrument.contentDescription
        ui.loop.text = if (looping) getString(R.string.round, lesson.rounds+1) else getString(R.string.loop_on)
        if (ui.loop.tag != looping) {
            ui.loop.tag = looping
            ui.loop.tint(if (looping) teal else mint, if (looping) Color.WHITE else teal)
        }
        ui.score.song = song
        ui.score.cursor = pos
        ui.score.contentDescription = song.phrases[song.phraseAt(pos)].toList().joinToString(" ")
        ui.score.invalidate()
        ui.progress.max = song.notes.size
        ui.progress.progress = if (playing) pos + 1 else pos
        ui.count.text = getString(R.string.progress, ui.progress.progress, song.notes.size)
        ui.speed.text = speeds[speed]
        ui.speed.contentDescription = getString(R.string.demo_speed, speeds[speed])
        val demoLabel = if (playing) getString(R.string.stop_demo) else getString(R.string.demo)
        if (ui.demo.text != demoLabel || ui.demo.tag == null) {
            ui.demo.text = demoLabel
            ui.demo.tag = playing
            ui.demo.tint(if (playing) 0xffbc5039.toInt() else teal, Color.WHITE)
        }
        ui.keys.forEach {
            it.voice = if (piano.mixed) getString(piano.voices[it.tone.ordinal].labelRes) else ""
            it.guided = it.tone == target
            it.isActivated = playing && it.guided
        }
        ui.hint.text = when {
            loadFailed -> getString(R.string.reload)
            !ready -> getString(R.string.preparing)
            playing -> getString(R.string.demo_now, spoken(target))
            lesson.complete -> getString(R.string.mastered)
            retry -> getString(R.string.retry_key, spoken(target))
            else -> getString(R.string.play_key, spoken(target))
        }
        val done = !free && !gaming && !playing && lesson.complete
        ui.showResult(done)
        if (done) ui.reward.text = getString(R.string.reward,lesson.rounds)
        ui.hint.setTextColor(if (retry) 0xffa34228.toInt() else if (done) teal else ink)
        ui.hint.setOnClickListener(if (done) View.OnClickListener { showRecords() } else null)
        ui.hint.isClickable = done
    }

    @Suppress("DEPRECATION")
    internal fun panel(title: String, content: LinearLayout.(Dialog) -> Unit) {
        if (free) studio.stopPlayback()
        stopDemo()
        game.pause()
        render()
        val dialog = Dialog(this)
        panelDialog = dialog
        dialog.setOnDismissListener { if (panelDialog == dialog) panelDialog = null }
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = shape(Color.WHITE)
            setPadding(dp(16), dp(12), dp(16), dp(16))
            val bar = LinearLayout(this@MainActivity).apply {
                gravity = Gravity.CENTER_VERTICAL
                put(caption(title, 21).apply { gravity = Gravity.START or Gravity.CENTER_VERTICAL }, 0, 48, 1f)
                put(caption("×", 24, muted).apply {
                    tint(0xffeef6f9.toInt(), muted)
                    contentDescription = getString(R.string.close)
                    setOnClickListener { dialog.dismiss() }
                }, 42, 42)
            }
            put(bar, -1, 56)
            val body = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                content(dialog)
            }
            put(ScrollView(this@MainActivity).apply { addView(body) }, -1, -2)
        }
        dialog.setContentView(box)
        dialog.window?.apply {
            setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN or
                android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            setGravity(Gravity.BOTTOM)
            attributes = attributes.apply { y = dp(10); dimAmount = .35f }
            setWindowAnimations(android.R.style.Animation_InputMethod)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(minOf(dp(460), resources.displayMetrics.widthPixels - dp(24)), -2)
        }
        dialog.show()
    }

    private fun LinearLayout.row(height: Int) = LinearLayout(this@MainActivity).also {
        it.gravity = Gravity.CENTER
        put(it, -1, height)
    }

    private fun LinearLayout.option(title: String, size: Int = 14, action: () -> Unit): TextView {
        val cell = caption(title,size).apply { maxLines = 2; fitText(11,size) }
        cell.tint(mint,teal)
        cell.isFocusable = true
        cell.setOnClickListener { action() }
        put(cell,weight=1f)
        (cell.layoutParams as LinearLayout.LayoutParams).setMargins(dp(2),dp(3),dp(2),dp(3))
        return cell
    }

    private fun showInstruments() = panel(getString(R.string.instruments)) { dialog ->
        var selected: Tone? = null
        val choices = mutableMapOf<Instrument,TextView>()
        val selectors = mutableMapOf<Tone?,TextView>()
        val hint = caption("",14,muted)
        fun refresh() {
            val voice = selected?.let { piano.voices[it.ordinal] }
                ?: piano.voices.distinct().singleOrNull()
            selectors.forEach { (tone,cell) ->
                val bg = if (tone == null) mint else colors[tone.ordinal]
                cell.tint(if (tone == selected) ink else bg,if (tone == selected) Color.WHITE else ink)
            }
            choices.forEach { (instrument,cell) ->
                cell.tint(if (instrument == voice) teal else mint, if (instrument == voice) Color.WHITE else teal)
            }
            val scope = selected?.let { getString(R.string.key_number, it.symbol) } ?: getString(R.string.all_keys)
            hint.text = getString(R.string.preview,scope,voice?.let { getString(it.labelRes) } ?: getString(R.string.mixed))
        }
        val line = row(46)
        for (tone in listOf(null) + Tone.entries) {
            selectors[tone] = line.option(tone?.symbol?.toString() ?: getString(R.string.every_key),15) {
                selected = tone
                if (tone != null) piano.play(tone)
                refresh()
            }.apply { contentDescription = tone?.let { spoken(it) } ?: getString(R.string.all_keys) }
        }
        put(hint,-1,34)
        for (group in Instrument.entries.chunked(3)) {
            val bar = row(49)
            for (instrument in group) {
                choices[instrument] = bar.option(getString(instrument.labelRes),16) {
                    ready = false
                    loadFailed = false
                    piano.assign(selected,instrument)
                    render()
                    refresh()
                }
            }
        }
        refresh()
        row(50).option(getString(R.string.done),16) { dialog.dismiss() }.tint(ink,Color.WHITE)
    }

    private fun showLibrary(origin: Page) {
        libraryFrom = origin
        openBrowser(records = false, challenge = origin == Page.GAME)
    }

    private fun showRecords() = openBrowser(records = true, challenge = false)

    private fun openBrowser(records: Boolean, challenge: Boolean) {
        val tracks = songs.map { song ->
            val key = song.title
            Track(song, prefs.getInt("at_$key",0).coerceIn(0,song.notes.size),
                practiceFor(song).rounds, prefs.getInt("best_$key",0),
                prefs.getLong("last_$key",0L), prefs.getBoolean("fav_$key",false))
        }
        val filter = when {
            records -> recordsFilter
            challenge -> challengeCatalog
            else -> catalog
        }
        val browser = SongBrowser(this,tracks,filter,records,challenge,::goBack,::chooseFilter,
            startLearning = { showLibrary(Page.HOME) },
            favorite = { prefs.edit().putBoolean("fav_" + it.song.title,it.favorite).apply() },
            play = { song ->
                practiceOrigin = if (records) Page.RECORDS else Page.LIBRARY
                lesson = practiceFor(song)
                if (challenge) {
                    prefs.edit().putString("gameSong",song.title).apply()
                    setMode(Page.GAME)
                } else {
                    if (lesson.complete) lesson.restart()
                    save()
                    setMode(Page.LEARN)
                }
            })
        navigate(if (records) Page.RECORDS else Page.LIBRARY,browser)
        browser.requestFocus()
    }

    private fun chooseFilter(tracks:List<Track>, current:CatalogFilter, applySelection:()->Unit) {
        val draft = current.saveState().restoreFilter()
        val dialog = Dialog(this)
        panelDialog = dialog
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setOnDismissListener { if (panelDialog == dialog) panelDialog = null }
        val sheet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = shape(Color.WHITE,26)
            setPadding(dp(16),dp(8),dp(16),dp(12))
        }
        val title = sheet.row(50)
        title.put(caption(getString(R.string.choose_filters),20).apply { gravity = Gravity.CENTER_VERTICAL },weight=1f)
        val reset = caption(getString(R.string.reset),15,teal).apply { tint(mint,teal); isFocusable = true }
        title.put(reset,66,40)
        title.put(caption("×",26,muted).apply {
            contentDescription = getString(R.string.cancel_filters)
            setOnClickListener { dialog.dismiss() }
        },46)
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        sheet.put(ScrollView(this).apply { addView(body) },-1,0,1f)
        val done = sheet.row(54).option("",16) {
            current.level = draft.level
            current.region = draft.region
            current.kind = draft.kind
            dialog.dismiss()
            applySelection()
        }
        val updates = mutableListOf<()->Unit>()
        fun refresh() {
            updates.forEach { it() }
            val count = tracks.count(draft::matches)
            done.isEnabled = count > 0
            done.text = if (count == 0) getString(R.string.no_matches) else getString(R.string.filter_count,count)
            done.tint(if(count > 0) violet else mint,if(count > 0) Color.WHITE else muted)
        }
        fun section(label:String, options:List<String>, selected:()->String, select:(String)->Unit) {
            body.put(caption(label,15).apply { gravity = Gravity.CENTER_VERTICAL },-1,38)
            options.chunked(3).forEach { group ->
                val line = body.row(48)
                group.forEach { value ->
                    val cell = line.option(local(value)) {
                        select(if(selected()==value) "" else value)
                        refresh()
                    }
                    updates.add {
                        val active = value == selected()
                        cell.isSelected = active
                        cell.tint(if(active) violet else 0xfff4f3f9.toInt(),if(active) Color.WHITE else ink)
                    }
                }
                repeat(3-group.size) { line.put(android.widget.Space(this),weight=1f) }
            }
        }
        reset.setOnClickListener {
            draft.level = ""; draft.region = ""; draft.kind = ""
            refresh()
        }
        section(getString(R.string.difficulty),listOf("入门","基础","进阶"),{draft.level}) {draft.level=it}
        section(getString(R.string.song_type),tracks.map {it.song.kind}.distinct().sortedBy { if(it=="世界名曲") 0 else 1 },
            {draft.kind}) {draft.kind=it}
        section(getString(R.string.region),tracks.map {it.region}.distinct().sortedBy { local(it) },
            {draft.region}) {draft.region=it}
        refresh()
        dialog.setContentView(sheet)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setGravity(Gravity.BOTTOM)
            attributes = attributes.apply { y = dp(8); dimAmount = .35f }
            setWindowAnimations(android.R.style.Animation_InputMethod)
            setLayout(minOf(dp(460),resources.displayMetrics.widthPixels-dp(16)),
                minOf(dp(800),(resources.displayMetrics.heightPixels*.86f).toInt()))
        }
        dialog.show()
    }

    private fun showLanguages() = panel(getString(R.string.language)) { dialog ->
        val current = prefs.getString(LANGUAGE_KEY,"zh-CN")
        for ((code, nativeName) in languages) {
            val name = nativeName.ifEmpty { getString(R.string.system_locale) }
            val selected = code == current
            val item = row(54).option(if (selected) "✓  $name" else name,16) {
                dialog.dismiss()
                if (!selected) {
                    prefs.edit().putString(LANGUAGE_KEY,code).apply()
                    recreate()
                }
            }
            if (selected) item.tint(teal,Color.WHITE)
        }
    }

    private fun showHelp() = panel(getString(R.string.settings)) { dialog ->
        val label = getString(R.string.language)
        row(52).option(if (label == "Language") "Language  ›" else "$label  ·  Language  ›",16) {
            dialog.dismiss()
            showLanguages()
        }.tint(teal,Color.WHITE)
        row(48).option(getString(R.string.system_orientation)) {
            dialog.dismiss()
            prefs.edit().putInt("gameOrientation",ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED).apply()
            rotateTo(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
        }
        row(48).option(getString(R.string.privacy_policy)) {
            dialog.dismiss()
            panel(getString(R.string.privacy_policy)) {
                put(caption(getString(R.string.privacy_body),15,ink).apply {
                    gravity = Gravity.START
                    typeface = android.graphics.Typeface.DEFAULT
                    setTextIsSelectable(true)
                    setLineSpacing(dp(4).toFloat(),1f)
                },-1,-2)
            }
        }
        row(48).option(getString(R.string.credits)) {
            dialog.dismiss()
            panel(getString(R.string.credits)) {
                val credits = resources.openRawResource(R.raw.sample_credits).bufferedReader().use { it.readText() }
                put(caption(credits,14,ink).apply {
                    gravity = Gravity.START
                    typeface = android.graphics.Typeface.DEFAULT
                    setTextIsSelectable(true)
                    setLineSpacing(dp(4).toFloat(),1f)
                },-1,-2)
            }
        }
        val sections = listOf(
            getString(R.string.help_search) to getString(R.string.help_body_0),
            getString(R.string.records) to getString(R.string.help_body_1),
            getString(R.string.help_practice) to getString(R.string.help_body_2),
            getString(R.string.help_keys) to getString(R.string.help_body_3),
            getString(R.string.help_rec) to getString(R.string.help_body_4),
            getString(R.string.help_demo) to getString(R.string.help_body_5),
            getString(R.string.help_tip) to getString(R.string.help_body_6),
            getString(R.string.game) to getString(R.string.help_body_7),
            getString(R.string.help_rotate) to getString(R.string.help_body_8)
        )
        for ((heading, body) in sections) {
            put(caption(heading,16,teal).apply { gravity = Gravity.CENTER_VERTICAL },-1,40)
            put(caption(body,15,muted).apply {
                typeface = android.graphics.Typeface.DEFAULT
                gravity = Gravity.START
                setLineSpacing(dp(4).toFloat(),1f)
            },-1,-2)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("page",page.ordinal)
        outState.putInt("origin",libraryFrom.ordinal)
        outState.putBundle("catalog",catalog.saveState())
        outState.putBundle("challengeCatalog",challengeCatalog.saveState())
        outState.putBundle("recordsFilter",recordsFilter.saveState())
        outState.putInt("practiceOrigin",practiceOrigin.ordinal)
        transfer.save(outState)
    }

    internal fun importPiece() = transfer.importPiece()
    internal fun exportPiece(info: PieceInfo) = studio.prepareExport(info) { transfer.exportPiece(info) }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        transfer.result(requestCode, resultCode, data)
    }

    override fun onResume() {
        super.onResume()
        piano.resume()
        if (free) studio.enter()
    }

    override fun onPause() {
        super.onPause()
        ui.keyboard.releaseAll()
        if (free) studio.leave()
        stopDemo()
        game.pause()
        piano.pause()
        render()
    }

    override fun onDestroy() {
        panelDialog?.dismiss()
        timer.removeCallbacksAndMessages(null)
        studio.close()
        piano.release()
        super.onDestroy()
    }
}
