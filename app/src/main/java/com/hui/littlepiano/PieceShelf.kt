package com.hui.littlepiano

import android.graphics.Color
import android.text.InputFilter
import android.text.TextUtils
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Named works and automatically recovered drafts share the same shelf and file identity. */
class PieceShelf(private val host: MainActivity, private val studio: Studio) {
    private var page = 0
    private val green = 0xff196859.toInt()
    private val pale = 0xffe1f7ef.toInt()
    private val danger = 0xffac2846.toInt()
    private val blush = 0xffffe6ea.toInt()
    private fun date(ms: Long, pattern: String) = SimpleDateFormat(pattern, host.resources.configuration.locales[0]).format(Date(ms))
    private fun LinearLayout.row(height: Int) = LinearLayout(host).also {
        it.gravity = Gravity.CENTER_VERTICAL
        put(it, -1, height)
    }
    private fun LinearLayout.action(label: String, bg: Int, fg: Int, click: () -> Unit): TextView {
        val button = host.caption(label, 15, fg).apply {
            tint(bg, fg)
            isFocusable = true
            setOnClickListener { click() }
        }
        put(button, heightDp = 48, weight = 1f)
        (button.layoutParams as LinearLayout.LayoutParams).setMargins(host.dp(3),0,host.dp(3),0)
        return button
    }
    private fun details(info: PieceInfo) =
        date(info.created, "MM/dd HH:mm") + "   ·   " + host.getString(R.string.duration_count, clockText(info.duration), info.count)

    fun name(draft: Piece) = host.panel(host.getString(R.string.save_piece)) { dialog ->
        val field = EditText(host).apply {
            setSingleLine()
            filters = arrayOf(InputFilter.LengthFilter(40))
            hint = host.getString(R.string.name_hint)
            contentDescription = host.getString(R.string.piece_name)
            imeOptions = EditorInfo.IME_ACTION_DONE
            setTextColor(ink)
            setHintTextColor(muted)
            setText(host.getString(R.string.piece_title, date(draft.info.created, "MMdd-HHmm")))
            setSelectAllOnFocus(true)
        }
        put(field,-1,56)
        val voices = draft.notes.mapTo(linkedSetOf()) { host.getString(it.voice.labelRes) }.joinToString(", ")
        put(host.caption(host.getString(R.string.piece_details, clockText(draft.info.duration), draft.notes.size, voices), 14, muted),-1,-2)
        fun commit() {
            val title = field.text.toString().trim()
            if (title.isEmpty()) {
                field.error = host.getString(R.string.name_required)
                return
            }
            dialog.dismiss()
            studio.save(draft, title)
        }
        field.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_DONE) { commit(); true } else false
        }
        row(62).action(host.getString(R.string.save_to),green,Color.WHITE) { commit() }
    }

    private fun confirmDelete(info: PieceInfo) {
        host.panel(host.getString(R.string.delete_title)) { dialog ->
            val name = info.title.ifEmpty { host.getString(R.string.untitled) }
            put(host.caption(host.getString(R.string.delete_message, name), 15, ink), -1, -2)
            val actions = row(62)
            actions.action(host.getString(R.string.cancel),mint,teal) { dialog.dismiss(); studio.library() }
            actions.action(host.getString(R.string.delete_piece),danger,Color.WHITE) { dialog.dismiss(); studio.delete(info) }
        }
    }

    fun list(works: List<PieceInfo>): Unit = host.panel(host.getString(R.string.pieces)) { dialog ->
        val pages = PiecePages(works, page)
        page = pages.page
        row(52).action(host.getString(R.string.import_piece),mint,teal) {
            dialog.dismiss()
            host.importPiece()
        }
        if (pages.count > 1) {
            val controls = row(52)
            controls.action(host.getString(R.string.previous_page), mint, teal) {
                page--; dialog.dismiss(); list(works)
            }.apply { isEnabled = page > 0; alpha = if (isEnabled) 1f else .45f }
            controls.put(host.caption(host.getString(R.string.page_count, page + 1, pages.count), 14), weight = 1f)
            controls.action(host.getString(R.string.next_page), mint, teal) {
                page++; dialog.dismiss(); list(works)
            }.apply { isEnabled = page + 1 < pages.count; alpha = if (isEnabled) 1f else .45f }
        }
        if (works.isEmpty()) {
            put(host.caption("♫",44,green),-1,68)
            put(host.caption(host.getString(R.string.empty_shelf),15,muted),-1,72)
            row(56).action(host.getString(R.string.go_play),green,Color.WHITE) { dialog.dismiss() }
        }
        for (info in pages.visible) {
            val draft = info.title.isEmpty()
            val name = info.title.ifEmpty { host.getString(R.string.untitled) }
            val card = LinearLayout(host).apply {
                orientation = LinearLayout.VERTICAL
                background = host.shape(if (draft) 0xfffff5e4.toInt() else 0xfff2f8f6.toInt(), 18)
                setPadding(host.dp(10),host.dp(8),host.dp(10),host.dp(8))
            }
            put(card,-1,-2)
            (card.layoutParams as LinearLayout.LayoutParams).bottomMargin = host.dp(10)
            val heading = card.row(36)
            heading.put(host.caption(name,17).apply {
                gravity = Gravity.CENTER_VERTICAL
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }, weight = 1f)
            val at = studio.progressOf(info)
            if (at > 0) heading.put(host.caption(if (at == info.count) host.getString(R.string.practiced) else host.getString(R.string.trained_notes, at),12,green),82)
            card.put(host.caption(details(info),13,muted).apply { gravity = Gravity.CENTER_VERTICAL },-1,26)
            val actions = card.row(52)
            actions.action(host.getString(R.string.preview_btn),green,Color.WHITE) {
                dialog.dismiss()
                studio.open(info, false)
            }.contentDescription = host.getString(R.string.listen_named, name)
            actions.action(if (draft) host.getString(R.string.give_name) else host.getString(R.string.practice), if (draft) mint else pale, if (draft) teal else green) {
                dialog.dismiss()
                studio.open(info, true)
            }.contentDescription = if (draft) host.getString(R.string.draft_name) else host.getString(R.string.practice_named, name)
            actions.action(host.getString(R.string.delete_piece),blush,danger) {
                dialog.dismiss()
                confirmDelete(info)
            }.contentDescription = host.getString(R.string.delete_named, name)
            card.row(48).action(host.getString(R.string.export_piece),mint,teal) {
                dialog.dismiss()
                host.exportPiece(info)
            }.contentDescription = host.getString(R.string.export_named, name)
        }
    }
}
