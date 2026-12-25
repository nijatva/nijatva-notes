package `in`.nijatva.notes

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Bundle

/**
 * Publishes a note to the Nijatva hub so the launcher's search box can find it.
 *
 * The hub is a separate app. If it is not installed, or refuses the call, the note is still
 * saved — search simply will not find it. Nothing here can fail a save.
 *
 * The constants mirror nijatva-core's :contract module, which is the owner of this protocol.
 * They are copied rather than imported so Notes keeps building without the shared module; if the
 * protocol changes there, it has to change here too.
 */
internal object Hub {

    private const val AUTHORITY = "com.nijatva.hub"
    private const val METHOD_PUBLISH = "publish"
    private const val METHOD_REMOVE = "remove"

    private const val KEY_TYPE = "type"
    private const val KEY_TITLE = "title"
    private const val KEY_SNIPPET = "snippet"
    private const val KEY_URI = "uri"
    private const val KEY_MODIFIED = "modified"

    private val ENDPOINT: Uri = Uri.parse("content://$AUTHORITY/search")
    private const val SCHEME = "nijatva://notes/"

    /**
     * A locked note is never published: the hub holds a title and a line, and a locked note has
     * neither that belongs outside the vault.
     */
    @JvmStatic
    fun publish(context: Context?, note: Store.Note?) {
        if (context == null || note == null || note.locked || note.deleted) return
        if (note.id.isEmpty()) return

        val body = Bundle().apply {
            putString(KEY_TYPE, "note")
            putString(KEY_TITLE, clip(note.title, 200))
            putString(KEY_SNIPPET, snippet(note.body))
            putString(KEY_URI, SCHEME + note.id)
            putLong(KEY_MODIFIED, note.modified)
        }
        call(context, METHOD_PUBLISH, body)
    }

    @JvmStatic
    fun remove(context: Context?, id: String?) {
        if (context == null || id.isNullOrEmpty()) return
        val body = Bundle().apply { putString(KEY_URI, SCHEME + id) }
        call(context, METHOD_REMOVE, body)
    }

    private fun call(context: Context, method: String, body: Bundle) {
        try {
            val resolver: ContentResolver = context.contentResolver
            resolver.call(ENDPOINT, method, null, body)
        } catch (ignored: Exception) {
            // No hub, no permission, an older hub: the note is unaffected either way.
        }
    }

    private fun snippet(body: String?): String {
        if (body == null) return ""
        var flat = body.replace('\n', ' ').replace('\r', ' ').trim()
        while (flat.contains("  ")) flat = flat.replace("  ", " ")
        return if (flat.length <= 200) flat else flat.substring(0, 197) + "..."
    }

    private fun clip(text: String?, max: Int): String {
        val value = text?.trim() ?: return ""
        return if (value.length <= max) value else value.substring(0, max)
    }
}
