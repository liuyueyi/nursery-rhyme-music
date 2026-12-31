package com.hui.littlepiano

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*

fun CatalogFilter.saveState() = Bundle().apply {
    putStringArrayList("filters", arrayListOf(query,level,region,kind))
    putInt("tab",tab)
    putInt("first",first)
    putInt("offset",offset)
}

fun Bundle?.restoreFilter() = CatalogFilter().also { f ->
    this?.getStringArrayList("filters")?.let {
        f.query = it[0]; f.level = it[1]; f.region = it[2]; f.kind = it[3]
        f.tab = getInt("tab"); f.first = getInt("first"); f.offset = getInt("offset")
    }
}

private val berry = 0xffce385e.toInt()
private val paper = parchment

/** Both pages use the same track rows, with separate histories for search and scroll. */
@android.annotation.SuppressLint("ViewConstructor")
class SongBrowser(
    context: Context,
    private val tracks: List<Track>,
    private val filter: CatalogFilter,
    private val records: Boolean,
    private val challenge: Boolean,
    back: () -> Unit,
    private val choose: (List<Track>,CatalogFilter,()->Unit)->Unit,
    private val startLearning: ()->Unit,
    private val favorite: (Track)->Unit,
    private val play: (Song)->Unit
) : LinearLayout(context) {
    private fun line() = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
    private val header = line()
    private val searchBar = line()
    private val stackedSearch = LayoutParams(-1,context.dp(46))
    private val search = EditText(context)
    private val clear = context.caption("×",22,muted)
    private val tabs = line()
    private val filters = context.caption(context.getString(R.string.filters),15,teal)
    private val criteria = context.caption("",14,teal)
    private val promotion = FrameLayout(context)
    private val navTitle = context.caption("",22)
    private val spotlight = if(records) tracks.filter { it.active }.maxByOrNull { it.lastPractice } else null
    private val firstSong = spotlight?.song ?: songs.first()
    private val count = context.caption("",14,muted)
    private val allTabs = if (records) listOf(context.getString(R.string.all_records),context.getString(R.string.ongoing),context.getString(R.string.learned))
        else listOf(context.getString(R.string.all),context.getString(R.string.favorites),context.getString(R.string.short_songs),context.getString(R.string.tried),context.getString(R.string.learned),context.getString(R.string.new_tracks))
    private val data = Rows()
    private val list = ListView(context)
    private val summary = line()
    private val empty = LinearLayout(context).apply {
        orientation = VERTICAL
        gravity = Gravity.CENTER
    }
    private val message = context.caption("",15,muted)
    private val reset = context.caption(context.getString(R.string.show_all),15).apply {
        tint(mint,teal)
        isFocusable = true
        setOnClickListener {
            if (records && tracks.none { it.studied }) {
                startLearning()
                return@setOnClickListener
            }
            filter.tab = 0
            filter.kind = ""; filter.level = ""; filter.region = ""
            if (search.text.isNotEmpty()) search.text.clear() else refresh()
        }
    }

    private fun stat(label: String, value: Int) {
        val col = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            put(context.caption(value.toString(),24,0xffffe381.toInt()),-1,32)
            put(context.caption(label,13,Color.WHITE),-1,22)
        }
        summary.put(col,weight=1f)
    }

    init {
        orientation = VERTICAL
        isFocusableInTouchMode = true
        setBackgroundColor(paper)
        header.put(context.caption(context.getString(R.string.back),15).apply {
            tint(Color.WHITE,teal)
            isFocusable = true
            setOnClickListener { back() }
        },68,42)
        val title = when {
            records -> context.getString(R.string.records)
            challenge -> context.getString(R.string.game_pick)
            else -> context.getString(R.string.library)
        }
        navTitle.text = title
        header.put(navTitle,weight=1f)
        header.put(count,68)
        put(header,-1,62)
        if (records) {
            summary.background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xff5846bc.toInt(),0xff7964da.toInt())).apply {
                cornerRadius = context.dp(22).toFloat()
            }
            stat(context.getString(R.string.tried_count),tracks.count { it.studied })
            stat(context.getString(R.string.learned),tracks.count { it.learned })
            stat(context.getString(R.string.completions),tracks.sumOf { it.rounds })
            put(summary,-1,82)
        } else {
            searchBar.background = context.shape(Color.WHITE,15)
            searchBar.put(SearchMark(context),34,34)
            search.apply {
                hint = context.getString(R.string.search)
                background = null
                setHintTextColor(muted)
                setTextColor(ink)
                textSize = 15f
                setSingleLine()
                setPadding(0,0,0,0)
                setText(filter.query)
                setSelection(text.length)
                imeOptions = EditorInfo.IME_ACTION_SEARCH
                setOnEditorActionListener { view,_,_ ->
                    context.getSystemService(InputMethodManager::class.java)
                        .hideSoftInputFromWindow(view.windowToken,0)
                    true
                }
                addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int) {}
                    override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int) {}
                    override fun afterTextChanged(s: Editable?) {
                        filter.query = s.toString()
                        refresh()
                    }
                })
            }
            searchBar.put(search,weight=1f)
            clear.apply {
                contentDescription = context.getString(R.string.clear_search)
                isFocusable = true
                setOnClickListener { search.text.clear() }
            }
            searchBar.put(clear,36)
            filters.apply {
                isFocusable = true
                tactile(14)
                setOnClickListener {
                    context.getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(windowToken,0)
                    this@SongBrowser.requestFocus()
                    choose(tracks,filter) { refresh() }
                }
            }
            searchBar.put(filters,72,40)
            put(searchBar,-1,46)
            criteria.apply {
                gravity = Gravity.CENTER_VERTICAL
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setOnClickListener { this@SongBrowser.filters.performClick() }
            }
            put(criteria,-1,42)
        }
        val promoPic = if (records) Picture.KEYS else Picture.STAGE
        promotion.apply {
            background = context.wash(promoPic.light,promoPic.deep,22)
            clipToOutline = true
            isFocusable = true
            tactile()
            val words = LinearLayout(context).apply {
                orientation = VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(context.dp(18),0,0,0)
                val sub = if (records) context.getString(R.string.next_note, (spotlight?.at ?: 0)+1) else
                    tracks.count { it.song.kind=="世界名曲" }.let { resources.getQuantityString(R.plurals.featured,it,it) }
                val name = if (records) context.titleOf(firstSong) else context.getString(R.string.classical)
                put(context.caption(sub,13,promoPic.text).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    typeface = Typeface.DEFAULT
                },-1,24)
                put(context.caption("$name  ›",if (name.length>6) 17 else 21,promoPic.text).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                },-1,34)
            }
            if (records) {
                val line = line()
                line.put(words,weight=1f)
                line.put(StoryArt(context,promoPic),120)
                addView(line)
            } else {
                addView(StoryArt(context,promoPic))
                addView(words)
            }
            setOnClickListener {
                if (records) play(firstSong) else {
                    filter.kind = "世界名曲"
                    refresh()
                }
            }
        }
        put(promotion,-1,if (records) 88 else 108)
        (promotion.layoutParams as LayoutParams).topMargin = context.dp(14)
        allTabs.forEachIndexed { i,label ->
            tabs.put(context.caption(label,if(records) 14 else 13).apply {
                maxLines = 1
                fitText(10,if (records) 14 else 13)
                isFocusable = true
                setOnClickListener { filter.tab = i; refresh() }
            }, heightDp=44,weight=1f)
        }
        put(tabs,-1,54)
        empty.put(StoryArt(context,if(records) Picture.CUP else Picture.BOOK),128,86)
        empty.put(message,-1,52)
        empty.put(reset,124,42)
        val holder = FrameLayout(context)
        holder.addView(list,FrameLayout.LayoutParams(-1,-2))
        holder.addView(empty)
        put(holder,-1,0,1f)
        list.apply {
            divider = android.graphics.drawable.ColorDrawable(0xfff1eef6.toInt())
            dividerHeight = context.dp(1)
            background = context.shape(Color.WHITE,21)
            clipToOutline = true
            setPadding(0,context.dp(5),0,context.dp(10))
            clipToPadding = false
            isVerticalScrollBarEnabled = false
            selector = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
            adapter = data
            emptyView = empty
        }
        refresh(true)
        list.setOnScrollListener(object : AbsListView.OnScrollListener {
            override fun onScrollStateChanged(v:AbsListView,state:Int) {}
            override fun onScroll(v:AbsListView,first:Int,visible:Int,total:Int) {
                if (visible > 0) {
                    filter.first = first
                    filter.offset = v.getChildAt(0).top - v.paddingTop
                }
            }
        })
    }

    private fun refresh(restore: Boolean = false) {
        for (i in allTabs.indices) {
            val active = i == filter.tab
            (tabs.getChildAt(i) as TextView).apply {
                isSelected = active
                setTextColor(if (active) violet else muted)
                typeface = if(active) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                background = if (active) TabIndicator(context.dp(3)) else null
            }
        }
        clear.visibility = if (filter.query.isEmpty()) GONE else VISIBLE
        val chosen = listOf(filter.level,filter.kind,filter.region).filter { it.isNotEmpty() }
        if (!records) {
            filters.text = if (chosen.isEmpty()) context.getString(R.string.filter_open) else context.getString(R.string.filter_total, chosen.size)
            filters.tint(if (chosen.isEmpty()) mint else violet,if (chosen.isEmpty()) teal else Color.WHITE)
            criteria.text = chosen.joinToString("   /   ") { context.local(it) }
            criteria.visibility = if (chosen.isEmpty()) GONE else VISIBLE
        }
        requestLayout()
        data.items = if (records) studyList(tracks,filter.tab) else tracks.filter(filter::matches)
        val restricted = !records && (filter.level + filter.kind + filter.region + filter.query).isNotBlank()
        count.text = context.getString(if (restricted) R.string.clear_filters else R.string.songs_count,data.count)
        count.setTextColor(if (restricted) teal else muted)
        count.setOnClickListener(if (restricted) OnClickListener { reset.performClick() } else null)
        count.isClickable = restricted
        count.isFocusable = restricted
        message.text = when {
            records && filter.tab == 2 -> context.getString(R.string.empty_done)
            records && filter.tab == 1 -> context.getString(R.string.empty_progress)
            records -> context.getString(R.string.empty_records)
            filter.tab == 1 && tracks.none { it.favorite } -> context.getString(R.string.empty_favorites)
            else -> context.getString(R.string.empty_search)
        }
        reset.text = if (records && tracks.none { it.studied }) context.getString(R.string.pick_song) else context.getString(R.string.show_all)
        data.notifyDataSetChanged()
        if (!restore) { filter.first = 0; filter.offset = 0 }
        list.setSelectionFromTop(filter.first.coerceAtMost((data.count-1).coerceAtLeast(0)),filter.offset)
    }

    override fun onMeasure(widthMeasureSpec:Int,heightMeasureSpec:Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val compact = MeasureSpec.getSize(heightMeasureSpec) < context.dp(435)
        val enough = MeasureSpec.getSize(heightMeasureSpec) > context.dp(530)
        val showHero = if (records) spotlight != null && filter.tab == 0
            else !challenge && filter.tab==0 && criteria.visibility==GONE && filter.query.isEmpty()
        promotion.visibility = if(enough && showHero) VISIBLE else GONE
        empty.getChildAt(0).visibility = if (compact) GONE else VISIBLE
        val side = maxOf(context.dp(15),(w-context.dp(680))/2)
        setPadding(side,0,side,0)
        header.layoutParams.height = context.dp(if(compact) 50 else 64)
        if (records) summary.layoutParams.height = context.dp(if(compact) 60 else 86)
        else {
            val inline = compact && w >= context.dp(600)
            if (inline && searchBar.parent != header) {
                removeView(searchBar)
                header.put(searchBar,295,42)
            } else if (!inline && searchBar.parent == header) {
                header.removeView(searchBar)
                addView(searchBar,1,stackedSearch)
            }
        }
        super.onMeasure(widthMeasureSpec,heightMeasureSpec)
    }

    private inner class Rows : BaseAdapter() {
        var items: List<Track> = emptyList()
        override fun getCount() = items.size
        override fun getItem(position:Int) = items[position]
        override fun getItemId(position:Int) = position.toLong()
        override fun getView(position:Int, old:View?, parent:ViewGroup):View {
            val row = old as? SongRow ?: SongRow(context,records)
            val track = items[position]
            row.bind(track,challenge,{ play(track.song) }) {
                track.favorite = !track.favorite
                favorite(track)
                if (!records && filter.tab == 1) refresh(true) else notifyDataSetChanged()
            }
            return row
        }
    }
}

@android.annotation.SuppressLint("ViewConstructor")
private class SongRow(context: Context, val records:Boolean) : LinearLayout(context) {
    private val badge = LevelBadge(context)
    private val name = context.caption("",17)
    private val info = context.caption("",12,muted)
    private val state = context.caption("",12,teal)
    private val heart = context.caption("",26)
    private val bar = ProgressBar(context,null,android.R.attr.progressBarStyleHorizontal)
    init {
        val h = context.dp(if(records) 92 else 78)
        layoutParams = AbsListView.LayoutParams(-1,h)
        foreground = android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x1b5743b0),null,context.shape(Color.WHITE,9))
        gravity = Gravity.CENTER_VERTICAL
        setPadding(context.dp(10),0,0,0)
        isFocusable = true
        put(badge,44,49)
        put(Space(context),9)
        val details = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            for (label in listOf(name,info)) {
                label.gravity = Gravity.CENTER_VERTICAL
                label.maxLines = 1
                label.ellipsize = TextUtils.TruncateAt.END
            }
            info.typeface = Typeface.DEFAULT
            name.fitText(12,17)
            put(name,-1,27)
            put(info,-1,22)
            if (records) put(bar,-1,14)
        }
        put(details,weight=1f)
        state.fitText(9,12)
        put(state,if(records) 56 else 55,32)
        heart.isFocusable = true
        heart.tactile()
        put(heart,48,56)
    }

    fun bind(t:Track, challenge:Boolean, open:()->Unit, toggle:()->Unit) {
        val song = t.song
        val total = song.notes.size
        val (fill,fg) = when(t.level) {
            "入门" -> 0xffd3f6ed.toInt() to 0xff146555.toInt()
            "基础" -> mint to teal
            else -> 0xffffe8d1.toInt() to 0xff994517.toInt()
        }
        badge.bind(t.level,fill,fg)
        name.text = context.titleOf(song)
        val subtitle = when {
            records && t.learned && t.active -> context.getString(R.string.relearning, t.at, total, t.rounds)
            records && t.learned -> context.getString(R.string.play_count, t.rounds)
            records -> resources.getQuantityString(R.plurals.played_notes, total, t.at, total)
            song.kind == "世界名曲" -> context.getString(R.string.classical_detail,context.local(t.region), context.local(song.alias.substringBefore(" · ")))
            else -> "${context.local(t.region)}  ·  ${context.local(song.kind)}"
        }
        info.text = subtitle
        val status = when {
            records && t.active -> context.getString(R.string.resume)
            challenge && t.best > 0 -> "★ ${t.best}"
            challenge -> context.getString(R.string.note_count, total)
            t.active -> "${t.at}/$total"
            t.learned -> context.getString(R.string.learned)
            records -> context.getString(R.string.from_start)
            else -> context.getString(R.string.note_count, total)
        }
        state.text = status
        if (records) {
            state.background = context.shape(if(t.active) mint else 0xffd3f6ed.toInt(),14)
            state.setTextColor(if(t.active) teal else 0xff146555.toInt())
        }
        bar.max = total
        bar.progress = if (t.learned && !t.active) total else t.at
        setOnClickListener { open() }
        heart.text = if (t.favorite) "♥︎" else "♡"
        heart.setTextColor(if (t.favorite) berry else 0xff7478a2.toInt())
        heart.contentDescription = if (t.favorite) context.getString(R.string.unlike_named, context.titleOf(song)) else context.getString(R.string.like_named, context.titleOf(song))
        heart.setOnClickListener {
            toggle()
            if(t.favorite) it.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }
}
