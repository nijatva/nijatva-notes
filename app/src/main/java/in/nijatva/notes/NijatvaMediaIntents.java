package in.nijatva.notes;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

/**
 * The Nijatva family, as intents.
 *
 * <p>Notes does not edit photos, but it links to the apps that do, so a note can point at a
 * picture and open it in whatever the device has. Every call targets one package first and
 * reports failure instead of throwing: a missing sibling is a normal state, not an error.
 *
 * <p>The package names match {@code com.nijatva.signature} and the suite's queries blocks.
 */
public final class NijatvaMediaIntents {

    public static final String PHOTOS = "com.nijatva.photos";
    public static final String GALLERY = "com.nijatva.gallery";
    public static final String CAMERA = "com.nijatva.camera";
    public static final String PHOTO_EDITOR = "com.nijatva.photo.editor";
    public static final String VIDEO_PLAYER = "com.nijatva.videoplayer";
    public static final String MUSIC_PLAYER = "com.nijatva.music.player";
    public static final String FILE_MANAGER = "com.nijatva.file";
    public static final String BROWSER = "in.nijatva.browser";
    public static final String NOTES = "in.nijatva.notes";

    private NijatvaMediaIntents() {
    }

    /** True when the app is installed and launchable. */
    public static boolean isInstalled(Context context, String pkg) {
        try {
            return context.getPackageManager().getLaunchIntentForPackage(pkg) != null;
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean startOn(Context context, Intent intent, String pkg) {
        try {
            context.startActivity(new Intent(intent).setPackage(pkg));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static Intent viewOf(String uri, String mime) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(Uri.parse(uri), mime);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return intent;
    }

    /** Opens a picture in Nijatva Gallery. */
    public static boolean openInGallery(Context context, String uri, String mime) {
        return startOn(context, viewOf(uri, mime == null ? "image/*" : mime), GALLERY);
    }

    /** Opens a picture in Nijatva Photos. */
    public static boolean openInPhotos(Context context, String uri, String mime) {
        return startOn(context, viewOf(uri, mime == null ? "image/*" : mime), PHOTOS);
    }

    /** Hands a picture to Nijatva Photo Editor. */
    public static boolean editPhoto(Context context, String uri, String mime) {
        Intent intent = new Intent(Intent.ACTION_EDIT);
        intent.setDataAndType(Uri.parse(uri), mime == null ? "image/*" : mime);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        return startOn(context, intent, PHOTO_EDITOR);
    }

    /** Plays a video in Nijatva Video Player. */
    public static boolean playVideo(Context context, String uri, String mime) {
        return startOn(context, viewOf(uri, mime == null ? "video/*" : mime), VIDEO_PLAYER);
    }

    /** Plays audio in Nijatva Music Player. */
    public static boolean playAudio(Context context, String uri, String mime) {
        return startOn(context, viewOf(uri, mime == null ? "audio/*" : mime), MUSIC_PLAYER);
    }

    /** Opens Nijatva File Manager at its home screen. */
    public static boolean openFileManager(Context context) {
        Intent launch = context.getPackageManager().getLaunchIntentForPackage(FILE_MANAGER);
        return launch != null && startOn(context, launch, FILE_MANAGER);
    }

    /** Opens a link in Nijatva Browser. */
    public static boolean openBrowser(Context context, String url) {
        return startOn(context, new Intent(Intent.ACTION_VIEW, Uri.parse(url)), BROWSER);
    }
}
