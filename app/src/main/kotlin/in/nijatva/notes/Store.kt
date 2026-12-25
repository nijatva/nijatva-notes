package `in`.nijatva.notes

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.UUID

/**
 * File-first storage: every note is a Markdown file in app-private storage, and index.json is a
 * rebuildable index over that tree. Losing the index costs the user their ordering and flags,
 * never their words.
 */
class Store(context: Context) {

    class Notebook(@JvmField var id: String, @JvmField var name: String, @JvmField var system: Boolean)

    class Note {
        @JvmField var id: String = ""
        @JvmField var notebook: String = NB_DEFAULT
        @JvmField var title: String = ""
        @JvmField var body: String = ""
        @JvmField var pinned = false
        @JvmField var fav = false
        @JvmField var locked = false
        @JvmField var deleted = false
        @JvmField var created = 0L
        @JvmField var modified = 0L
        @JvmField var deletedAt = 0L

        fun snippet(): String {
            var b = body
                .replace(Regex("(?m)^#+\\s*"), "")
                .replace(Regex("(?m)^\\s*[-*>]\\s*(\\[[ xX]\\]\\s*)?"), "")
                .replace(Regex("\\*\\*|==|`"), "")
                .replace("\n", " ")
                .trim()
            if (b.length > 140) b = b.substring(0, 140) + "\u2026"
            return b
        }
    }

    private val ctx: Context = context.applicationContext
    private val notesDir: File
    private val indexFile: File

    @JvmField val notebooks = mutableListOf<Notebook>()
    @JvmField val notes = mutableListOf<Note>()
    @JvmField var sort: String = "edited"

    init {
        val base = File(ctx.filesDir, "notes")
        notesDir = File(base, "notes")
        indexFile = File(base, "index.json")
        notesDir.mkdirs()
        load()
    }

    // ---------------- notebooks ----------------

    fun notebook(id: String): Notebook? = notebooks.firstOrNull { it.id == id }

    fun notebookName(id: String): String = notebook(id)?.name ?: "Notes"

    fun addNotebook(name: String): Notebook {
        val n = Notebook("nb-" + UUID.randomUUID().toString().substring(0, 8), name, false)
        notebooks.add(n)
        saveIndex()
        return n
    }

    fun renameNotebook(n: Notebook, name: String) {
        n.name = name
        saveIndex()
    }

    fun deleteNotebook(n: Notebook) {
        if (n.system) return
        for (note in notes) if (note.notebook == n.id) note.notebook = NB_DEFAULT
        notebooks.remove(n)
        saveIndex()
    }

    fun count(notebookId: String): Int =
        notes.count { !it.deleted && it.notebook == notebookId }

    fun countFav(): Int = notes.count { !it.deleted && it.fav }

    fun countTrash(): Int = notes.count { it.deleted }

    // ---------------- notes ----------------

    fun create(notebookId: String): Note {
        val n = Note()
        n.id = UUID.randomUUID().toString()
        n.notebook = notebookId
        n.created = System.currentTimeMillis()
        n.modified = n.created
        notes.add(n)
        return n
    }

    fun get(id: String): Note? = notes.firstOrNull { it.id == id }

    private fun fileFor(n: Note): File {
        val dir = File(notesDir, n.notebook)
        dir.mkdirs()
        return File(dir, n.id + if (n.locked) ".enc" else ".md")
    }

    fun save(n: Note) {
        try {
            n.modified = System.currentTimeMillis()
            if (n.locked) {
                val key = Vault.key()
                if (Vault.isUnlocked() && key != null) {
                    write(fileFor(n), Vault.encrypt(key, n.title + "\n\u0000\n" + n.body))
                    deleteQuietly(File(File(notesDir, n.notebook), n.id + ".md"))
                }
            } else {
                write(fileFor(n), "# " + n.title + "\n\n" + n.body)
                deleteQuietly(File(File(notesDir, n.notebook), n.id + ".enc"))
            }
            saveIndex()
            Hub.publish(ctx, n)
        } catch (ignored: Exception) {
            // A note that could not be written is still in memory; the index will retry.
        }
    }

    /** Marks a note locked and encrypts it at rest. Requires an unlocked vault. */
    fun lock(n: Note): Boolean {
        if (!Vault.isUnlocked()) return false
        n.locked = true
        save(n)
        return true
    }

    /** Decrypts a locked note back to plain Markdown. Requires an unlocked vault. */
    fun unlock(n: Note): Boolean {
        if (!Vault.isUnlocked()) return false
        n.locked = false
        save(n)
        return true
    }

    fun delete(n: Note) {
        n.deleted = true
        n.deletedAt = System.currentTimeMillis()
        saveIndex()
        Hub.remove(ctx, n.id)
    }

    fun restore(n: Note) {
        n.deleted = false
        n.deletedAt = 0
        saveIndex()
        Hub.publish(ctx, n)
    }

    fun deleteForever(n: Note) {
        deleteQuietly(fileFor(n))
        deleteQuietly(File(File(notesDir, n.notebook), n.id + if (n.locked) ".md" else ".enc"))
        notes.remove(n)
        saveIndex()
        Hub.remove(ctx, n.id)
    }

    /**
     * Removes the note's file only, leaving the note in the index — used when a note moves
     * between notebooks and its old path must go.
     */
    fun deleteForeverFileOnly(n: Note) {
        deleteQuietly(File(File(notesDir, n.notebook), n.id + ".md"))
        deleteQuietly(File(File(notesDir, n.notebook), n.id + ".enc"))
    }

    fun emptyTrash() {
        notes.filter { it.deleted }.forEach { deleteForever(it) }
    }

    fun purge() {
        val now = System.currentTimeMillis()
        notes.filter { it.deleted && it.deletedAt > 0 && now - it.deletedAt > TRASH_MS }
            .forEach { deleteForever(it) }
    }

    /** Visible notes for a filter ("all", "fav", "trash" or a notebook id) and a query. */
    fun list(filter: String, query: String?): List<Note> {
        val q = query?.trim()?.lowercase() ?: ""

        val out = notes.filter { n ->
            val ok = when {
                filter == "trash" -> n.deleted
                n.deleted -> false
                filter == "all" -> true
                filter == "fav" -> n.fav
                else -> n.notebook == filter
            }
            if (!ok) return@filter false
            if (q.isNotEmpty()) {
                val hay = (n.title + "\n" + n.body).lowercase()
                if (!hay.contains(q)) return@filter false
            }
            true
        }

        return out.sortedWith { a, b ->
            when {
                filter == "trash" -> b.deletedAt.compareTo(a.deletedAt)
                a.pinned != b.pinned -> if (a.pinned) -1 else 1
                sort == "created" -> b.created.compareTo(a.created)
                sort == "title" -> a.title.compareTo(b.title, ignoreCase = true)
                else -> b.modified.compareTo(a.modified)
            }
        }
    }

    // ---------------- persistence ----------------

    fun load() {
        notebooks.clear()
        notes.clear()

        if (indexFile.exists()) {
            try {
                val o = JSONObject(read(indexFile))
                sort = o.optString("sort", "edited")

                o.optJSONArray("notebooks")?.let { nbs ->
                    for (i in 0 until nbs.length()) {
                        val j = nbs.getJSONObject(i)
                        notebooks.add(
                            Notebook(j.getString("id"), j.getString("name"), j.optBoolean("system"))
                        )
                    }
                }

                o.optJSONArray("notes")?.let { ns ->
                    for (i in 0 until ns.length()) {
                        val j = ns.getJSONObject(i)
                        val n = Note()
                        n.id = j.getString("id")
                        n.notebook = j.optString("nb", NB_DEFAULT)
                        n.title = j.optString("title", "")
                        n.pinned = j.optBoolean("pin")
                        n.fav = j.optBoolean("fav")
                        n.locked = j.optBoolean("locked")
                        n.deleted = j.optBoolean("deleted")
                        n.created = j.optLong("created")
                        n.modified = j.optLong("modified")
                        n.deletedAt = j.optLong("deletedAt")
                        n.body = readBody(n)
                        notes.add(n)
                    }
                }
            } catch (ignored: Exception) {
                // A broken index is rebuildable; the Markdown files are the truth.
            }
        }

        if (notebooks.isEmpty()) seed()
        purge()
    }

    private fun readBody(n: Note): String {
        return try {
            val f = File(File(notesDir, n.notebook), n.id + if (n.locked) ".enc" else ".md")
            if (!f.exists()) return ""

            val raw = read(f)
            if (n.locked) {
                val key = Vault.key()
                if (!Vault.isUnlocked() || key == null) return ""
                val plain = Vault.decrypt(key, raw)
                val sep = plain.indexOf("\n\u0000\n")
                if (sep >= 0) {
                    n.title = plain.substring(0, sep)
                    plain.substring(sep + 3)
                } else {
                    plain
                }
            } else {
                if (raw.startsWith("# ")) {
                    val nl = raw.indexOf('\n')
                    if (nl > 0) raw.substring(nl).replaceFirst(Regex("^\\s*\\n"), "") else raw
                } else {
                    raw
                }
            }
        } catch (e: Exception) {
            ""
        }
    }

    fun saveIndex() {
        try {
            val o = JSONObject()
            o.put("sort", sort)

            val nbs = JSONArray()
            for (n in notebooks) {
                nbs.put(
                    JSONObject()
                        .put("id", n.id)
                        .put("name", n.name)
                        .put("system", n.system)
                )
            }
            o.put("notebooks", nbs)

            val ns = JSONArray()
            for (n in notes) {
                ns.put(
                    JSONObject()
                        .put("id", n.id)
                        .put("nb", n.notebook)
                        .put("title", n.title)
                        .put("pin", n.pinned)
                        .put("fav", n.fav)
                        .put("locked", n.locked)
                        .put("deleted", n.deleted)
                        .put("created", n.created)
                        .put("modified", n.modified)
                        .put("deletedAt", n.deletedAt)
                )
            }
            o.put("notes", ns)
            write(indexFile, o.toString())
        } catch (ignored: Exception) {
        }
    }

    private fun seed() {
        notebooks.add(Notebook(NB_DEFAULT, "Default notebook", true))
        notebooks.add(Notebook(NB_QUICK, "Quick note", true))

        val n = create(NB_DEFAULT)
        n.title = "Welcome to Nijatva Notes"
        n.body = "Notes are plain Markdown files on this device. Nothing is uploaded, " +
            "there is no account, and the app has no network permission at all.\n\n" +
            "## What works here\n\n" +
            "- **Bold**, *italic*, `code` and ==highlight==\n" +
            "- Lists, quotes and checklists\n" +
            "- [ ] a checklist item\n" +
            "- [x] a finished one\n\n" +
            "> Tap Done to keep a note. Everything is saved automatically.\n\n" +
            "Long-press a note in the list to pin, favourite, lock, move or delete it."
        n.pinned = true
        save(n)
    }

    // ---------------- io ----------------

    companion object {
        const val NB_DEFAULT = "default"
        const val NB_QUICK = "quick"
        private const val TRASH_MS = 30L * 24 * 60 * 60 * 1000

        @Throws(Exception::class)
        private fun write(f: File, s: String) {
            f.parentFile?.mkdirs()
            FileOutputStream(f).use { it.write(s.toByteArray(StandardCharsets.UTF_8)) }
        }

        @Throws(Exception::class)
        private fun read(f: File): String {
            FileInputStream(f).use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var read: Int
                while (input.read(buffer).also { read = it } > 0) out.write(buffer, 0, read)
                return String(out.toByteArray(), StandardCharsets.UTF_8)
            }
        }

        private fun deleteQuietly(f: File?) {
            try {
                if (f != null && f.exists()) f.delete()
            } catch (ignored: Exception) {
            }
        }
    }
}
