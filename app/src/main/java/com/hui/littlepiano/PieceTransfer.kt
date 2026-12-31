package com.hui.littlepiano

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import java.util.UUID

/** Owns document picker requests and the export identity across activity recreation. */
internal class PieceTransfer(private val host: Activity, state: Bundle?,
                             private val onImport: (Uri) -> Unit, private val onExport: (UUID, Uri) -> Unit) {
    private var exportId = state?.getString("exportId")?.let { runCatching { UUID.fromString(it) }.getOrNull() }
    fun save(out: Bundle) { exportId?.let { out.putString("exportId", it.toString()) } }

    @Suppress("DEPRECATION")
    fun importPiece() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
        launch(intent, IMPORT)
    }

    @Suppress("DEPRECATION")
    fun exportPiece(info: PieceInfo) {
        exportId = info.id
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE, "LittlePiano-${info.id}.piano")
        if (!launch(intent, EXPORT)) exportId = null
    }

    @Suppress("DEPRECATION")
    private fun launch(intent: Intent, request: Int): Boolean = try {
        host.startActivityForResult(intent, request)
        true
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(host, R.string.piece_error, Toast.LENGTH_SHORT).show()
        false
    }

    fun result(request: Int, result: Int, data: Intent?) {
        val uri = if (result == Activity.RESULT_OK) data?.data else null
        when (request) {
            IMPORT -> if (uri != null) onImport(uri)
            EXPORT -> { val id = exportId; exportId = null; if (id != null && uri != null) onExport(id, uri) }
        }
    }

    private companion object { const val IMPORT = 701; const val EXPORT = 702 }
}
