package `in`.nijatva.notes

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * The Nijatva family, as intents.
 *
 * Notes does not edit photos, but it links to the apps that do, so a note can point at a picture
 * and open it in whatever the device has. Every call targets one package first and reports
 * failure instead of throwing: a missing sibling is a normal state, not an error.
 *
 * The package names match `com.nijatva.signature` and the suite's queries blocks.
 */
object NijatvaMediaIntents {

    const val PHOTOS = "com.nijatva.photos"
    const val GALLERY = "com.nijatva.gallery"
    const val CAMERA = "com.nijatva.camera"
    const val PHOTO_EDITOR = "com.nijatva.photo.editor"
    const val VIDEO_PLAYER = "com.nijatva.videoplayer"
    const val MUSIC_PLAYER = "com.nijatva.music.player"
    const val FILE_MANAGER = "com.nijatva.file"
    const val BROWSER = "in.nijatva.browser"
    const val NOTES = "in.nijatva.notes"

    /** True when the app is installed and launchable. */
    @JvmStatic
    fun isInstalled(context: Context, pkg: String): Boolean = try {
        context.packageManager.getLaunchIntentForPackage(pkg) != null
    } catch (e: Exception) {
        false
    }

    private fun startOn(context: Context, intent: Intent, pkg: String): Boolean = try {
        context.startActivity(Intent(intent).setPackage(pkg))
        true
    } catch (e: Exception) {
        false
    }

    private fun viewOf(uri: String, mime: String?): Intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(Uri.parse(uri), mime ?: "image/*")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    /** Opens a picture in Nijatva Gallery. */
    @JvmStatic
    fun openInGallery(context: Context, uri: String, mime: String?): Boolean =
        startOn(context, viewOf(uri, mime ?: "image/*"), GALLERY)

    /** Opens a picture in Nijatva Photos. */
    @JvmStatic
    fun openInPhotos(context: Context, uri: String, mime: String?): Boolean =
        startOn(context, viewOf(uri, mime ?: "image/*"), PHOTOS)

    /** Hands a picture to Nijatva Photo Editor. */
    @JvmStatic
    fun editPhoto(context: Context, uri: String, mime: String?): Boolean {
        val intent = Intent(Intent.ACTION_EDIT).apply {
            setDataAndType(Uri.parse(uri), mime ?: "image/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }
        return startOn(context, intent, PHOTO_EDITOR)
    }

    /** Plays a video in Nijatva Video Player. */
    @JvmStatic
    fun playVideo(context: Context, uri: String, mime: String?): Boolean =
        startOn(context, viewOf(uri, mime ?: "video/*"), VIDEO_PLAYER)

    /** Plays audio in Nijatva Music Player. */
    @JvmStatic
    fun playAudio(context: Context, uri: String, mime: String?): Boolean =
        startOn(context, viewOf(uri, mime ?: "audio/*"), MUSIC_PLAYER)

    /** Opens Nijatva File Manager at its home screen. */
    @JvmStatic
    fun openFileManager(context: Context): Boolean {
        val launch = context.packageManager.getLaunchIntentForPackage(FILE_MANAGER) ?: return false
        return startOn(context, launch, FILE_MANAGER)
    }

    /** Opens a link in Nijatva Browser. */
    @JvmStatic
    fun openBrowser(context: Context, url: String): Boolean =
        startOn(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)), BROWSER)
}
