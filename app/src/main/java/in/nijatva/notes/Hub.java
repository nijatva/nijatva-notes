package in.nijatva.notes;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;

/**
 * Publishes a note to the Nijatva hub so the launcher's search box can find it.
 *
 * The hub is a separate app. If it is not installed, or refuses the call, the note is still
 * saved — search simply will not find it. Nothing here can fail a save.
 *
 * The constants mirror nijatva-core's :contract module, which is the owner of this protocol.
 * They are copied rather than imported so Notes keeps building without the shared module;
 * if the protocol changes there, it has to change here too.
 */
final class Hub {

    private static final String AUTHORITY = "com.nijatva.hub";
    private static final String METHOD_PUBLISH = "publish";
    private static final String METHOD_REMOVE = "remove";

    private static final String KEY_TYPE = "type";
    private static final String KEY_TITLE = "title";
    private static final String KEY_SNIPPET = "snippet";
    private static final String KEY_URI = "uri";
    private static final String KEY_MODIFIED = "modified";

    private static final Uri ENDPOINT = Uri.parse("content://" + AUTHORITY + "/search");
    private static final String SCHEME = "nijatva://notes/";

    private Hub() { }

    /** A locked note is never published: the hub holds a title and a line, and a locked note
     *  has neither that belongs outside the vault. */
    static void publish(Context c, Store.Note n) {
        if (c == null || n == null || n.locked || n.deleted || n.id == null || n.id.isEmpty()) return;

        Bundle b = new Bundle();
        b.putString(KEY_TYPE, "note");
        b.putString(KEY_TITLE, clip(n.title, 200));
        b.putString(KEY_SNIPPET, snippet(n.body));
        b.putString(KEY_URI, SCHEME + n.id);
        b.putLong(KEY_MODIFIED, n.modified);
        call(c, METHOD_PUBLISH, b);
    }

    static void remove(Context c, String id) {
        if (c == null || id == null || id.isEmpty()) return;
        Bundle b = new Bundle();
        b.putString(KEY_URI, SCHEME + id);
        call(c, METHOD_REMOVE, b);
    }

    private static void call(Context c, String method, Bundle b) {
        try {
            ContentResolver r = c.getContentResolver();
            r.call(ENDPOINT, method, null, b);
        } catch (Exception ignored) {
            // No hub, no permission, an older hub: the note is unaffected either way.
        }
    }

    private static String snippet(String body) {
        if (body == null) return "";
        String flat = body.replace('\n', ' ').replace('\r', ' ').trim();
        while (flat.contains("  ")) flat = flat.replace("  ", " ");
        return flat.length() <= 200 ? flat : flat.substring(0, 197) + "...";
    }

    private static String clip(String s, int max) {
        if (s == null) return "";
        s = s.trim();
        return s.length() <= max ? s : s.substring(0, max);
    }
}
