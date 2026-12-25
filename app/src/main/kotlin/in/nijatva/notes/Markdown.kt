package `in`.nijatva.notes

import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan

/**
 * A deliberately small CommonMark-ish renderer: headings, bold, italic, code, highlight,
 * quotes, bullets, checklists and rules. Enough to read a note, not a full CommonMark
 * implementation.
 */
object Markdown {

    @JvmStatic
    fun render(md: String?): CharSequence {
        val out = SpannableStringBuilder()
        if (md == null) return out

        val lines = md.split("\n").toTypedArray()
        for (i in lines.indices) {
            val line = lines[i]
            val start = out.length
            when {
                line.startsWith("### ") -> {
                    inline(line.substring(4), out)
                    size(out, start, 1.05f)
                    bold(out, start)
                }
                line.startsWith("## ") -> {
                    inline(line.substring(3), out)
                    size(out, start, 1.18f)
                    bold(out, start)
                }
                line.startsWith("# ") -> {
                    inline(line.substring(2), out)
                    size(out, start, 1.35f)
                    bold(out, start)
                }
                line == "---" || line == "***" -> {
                    out.append("\u2014\u2014\u2014\u2014\u2014\u2014\u2014\u2014")
                    out.setSpan(
                        ForegroundColorSpan(Ui.LINE), start, out.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                }
                line.startsWith("> ") -> {
                    out.append("  ")
                    val qs = out.length
                    inline(line.substring(2), out)
                    out.setSpan(
                        ForegroundColorSpan(Ui.MUTED), qs, out.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                    out.setSpan(
                        StyleSpan(Typeface.ITALIC), qs, out.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                }
                line.trim().startsWith("- [ ] ") ||
                    line.trim().startsWith("- [x] ") ||
                    line.trim().startsWith("- [X] ") -> {
                    val done = !line.contains("[ ]")
                    out.append(if (done) "\u2611  " else "\u2610  ")
                    val cs = out.length
                    inline(line.trim().substring(6), out)
                    if (done) {
                        out.setSpan(
                            ForegroundColorSpan(Ui.MUTED), cs, out.length,
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                        )
                    }
                }
                line.startsWith("- ") || line.startsWith("* ") -> {
                    out.append("\u2022  ")
                    inline(line.substring(2), out)
                }
                line.matches(Regex("^\\d+\\. .*")) -> {
                    val dot = line.indexOf('.')
                    out.append(line.substring(0, dot + 1)).append("  ")
                    inline(line.substring(dot + 2), out)
                }
                else -> inline(line, out)
            }
            if (i < lines.size - 1) out.append("\n")
        }
        return out
    }

    private fun size(sb: SpannableStringBuilder, start: Int, mult: Float) {
        sb.setSpan(
            RelativeSizeSpan(mult), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
    }

    private fun bold(sb: SpannableStringBuilder, start: Int) {
        sb.setSpan(
            StyleSpan(Typeface.BOLD), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
    }

    /** Handles `**bold**`, `*italic*`, `` `code` `` and `==highlight==` inline. */
    private fun inline(s: String, out: SpannableStringBuilder) {
        var i = 0
        while (i < s.length) {
            if (s.startsWith("**", i)) {
                val end = s.indexOf("**", i + 2)
                if (end > i + 2) {
                    val st = out.length
                    out.append(s, i + 2, end)
                    out.setSpan(
                        StyleSpan(Typeface.BOLD), st, out.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                    i = end + 2
                    continue
                }
            }
            if (s.startsWith("==", i)) {
                val end = s.indexOf("==", i + 2)
                if (end > i + 2) {
                    val st = out.length
                    out.append(s, i + 2, end)
                    out.setSpan(
                        BackgroundColorSpan(0x55F5B841), st, out.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                    i = end + 2
                    continue
                }
            }
            if (s[i] == '`') {
                val end = s.indexOf('`', i + 1)
                if (end > i + 1) {
                    val st = out.length
                    out.append(s, i + 1, end)
                    out.setSpan(
                        TypefaceSpan("monospace"), st, out.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                    out.setSpan(
                        ForegroundColorSpan(Ui.ACCENT), st, out.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                    i = end + 1
                    continue
                }
            }
            if (s[i] == '*') {
                val end = s.indexOf('*', i + 1)
                if (end > i + 1) {
                    val st = out.length
                    out.append(s, i + 1, end)
                    out.setSpan(
                        StyleSpan(Typeface.ITALIC), st, out.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                    i = end + 1
                    continue
                }
            }
            out.append(s[i])
            i++
        }
    }
}
