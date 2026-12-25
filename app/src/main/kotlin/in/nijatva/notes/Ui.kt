package `in`.nijatva.notes

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.nijatva.signature.SignatureTheme
import java.util.Calendar
import kotlin.jvm.JvmName
import kotlin.math.max

/**
 * The palette and the small view builders.
 *
 * Every colour comes from the signature kit, so a note matches the rest of the suite; nothing
 * here invents a hex value except the two fallbacks for dark and light danger.
 */
object Ui {

    @JvmField var BG = 0xFF0E0E0E.toInt()
    @JvmField var CARD = 0xFF1C1C1C.toInt()
    @JvmField var CARD_HI = 0xFF262626.toInt()
    @JvmField var TEXT = 0xFFEDEDED.toInt()
    @JvmField var MUTED = 0xFF8C8C8C.toInt()
    @JvmField var ACCENT = 0xFFF5B841.toInt()
    @JvmField var LINE = 0xFF2C2C2C.toInt()
    @JvmField var DANGER = 0xFFE0645A.toInt()
    @JvmField var ON_ACCENT = 0xFF10130F.toInt()

    @JvmStatic
    fun apply(activity: Activity) {
        SignatureTheme.applyTo(activity)
        BG = SignatureTheme.background(activity)
        CARD = SignatureTheme.surface(activity)
        CARD_HI = SignatureTheme.soft(SignatureTheme.accent(activity), 0x1F)
        TEXT = SignatureTheme.onSurface(activity)
        MUTED = SignatureTheme.muted(activity)
        ACCENT = SignatureTheme.accent(activity)
        LINE = SignatureTheme.hairline(activity)
        DANGER = if (SignatureTheme.isDark(activity)) 0xFFE0645A.toInt() else 0xFFC0392B.toInt()
        ON_ACCENT = SignatureTheme.onAccent(ACCENT)

        // SignatureTheme handles the status bar; the navigation bar icons follow here.
        val decor = activity.window.decorView
        var flags = decor.systemUiVisibility
        flags = if (SignatureTheme.isDark(activity)) {
            flags and View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR.inv()
        } else {
            flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
        decor.systemUiVisibility = flags
    }

    @JvmStatic
    fun dp(context: Context, value: Float): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics,
    ).toInt()

    @JvmStatic
    fun round(context: Context, color: Int, radiusDp: Float): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(context, radiusDp).toFloat()
        }

    @JvmStatic
    fun outline(context: Context, color: Int, stroke: Int, radiusDp: Float): GradientDrawable =
        round(context, Color.TRANSPARENT, radiusDp).apply {
            setStroke(dp(context, stroke.toFloat()), color)
        }

    @JvmStatic
    fun circle(context: Context, color: Int): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
    }

    @JvmStatic
    fun text(context: Context, s: String, sp: Float, color: Int): TextView = TextView(context).apply {
        text = s
        textSize = sp
        setTextColor(color)
        setIncludeFontPadding(false)
    }

    @JvmStatic
    fun button(context: Context, label: String): TextView =
        text(context, label, 14f, TEXT).apply {
            gravity = Gravity.CENTER
            val px = dp(context, 14f)
            val py = dp(context, 8f)
            setPadding(px, py, px, py)
            background = round(context, CARD, 18f)
            isClickable = true
            isFocusable = true
        }

    @JvmStatic
    fun chip(context: Context, label: String, selected: Boolean): TextView =
        text(context, label, 13f, if (selected) ON_ACCENT else TEXT).apply {
            gravity = Gravity.CENTER
            val px = dp(context, 14f)
            val py = dp(context, 7f)
            setPadding(px, py, px, py)
            background = if (selected) round(context, ACCENT, 16f)
            else outline(context, LINE, 1, 16f)
            isClickable = true
            isFocusable = true
        }

    @JvmStatic
    fun divider(context: Context): View = View(context).apply {
        setBackgroundColor(LINE)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            max(1, dp(context, 0.7f)),
        )
    }

    @JvmStatic
    fun spacer(context: Context, heightDp: Int): View = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(context, heightDp.toFloat()),
        )
    }

    @JvmStatic
    @JvmName("when")
    fun when_(millis: Long): String {
        val now = Calendar.getInstance()
        val then = Calendar.getInstance().apply { timeInMillis = millis }
        val sameYear = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
        return DateFormat.format(if (sameYear) "d/M" else "d/M/yyyy", millis).toString()
    }

    @JvmStatic
    fun stamp(millis: Long): String =
        DateFormat.format("d/M/yyyy, h:mm a", millis).toString()

    @JvmStatic
    fun mono(): Typeface = Typeface.MONOSPACE
}
