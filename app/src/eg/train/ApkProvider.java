package eg.train;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Hands the downloaded update APK to the system installer.
 *
 * Android's installer cannot read a plain file path from the app's private storage, and the
 * app must not ask for broad storage permission to work around that. A one-file provider with
 * a grant per intent is the supported way: the installer gets read access to this one file
 * and nothing else.
 */
public final class ApkProvider extends ContentProvider {

    static final String AUTHORITY = "eg.train.apk";
    static final String NAME = "EG.Train-update.apk";

    static File dir(Context context) {
        return new File(context.getCacheDir(), "upd");
    }

    static File file(Context context) {
        return new File(dir(context), NAME);
    }

    static Uri uri() {
        return Uri.parse("content://" + AUTHORITY + "/" + NAME);
    }

    private File resolve(Uri uri) {
        if (uri == null || !AUTHORITY.equals(uri.getAuthority()) || !("/" + NAME).equals(uri.getPath())) return null;
        Context context = getContext();
        return context == null ? null : file(context);
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File target = resolve(uri);
        if (target == null || !target.exists()) throw new FileNotFoundException(String.valueOf(uri));
        return ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public String getType(Uri uri) {
        return "application/vnd.android.package-archive";
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sortOrder) {
        File target = resolve(uri);
        if (target == null) return null;
        String[] columns = projection == null ? new String[]{"_display_name", "_size"} : projection;
        MatrixCursor cursor = new MatrixCursor(columns, 1);
        Object[] row = new Object[columns.length];
        for (int i = 0; i < columns.length; i++) {
            if ("_display_name".equals(columns[i])) {
                row[i] = NAME;
            } else if ("_size".equals(columns[i])) {
                row[i] = Long.valueOf(target.length());
            } else {
                row[i] = null;
            }
        }
        cursor.addRow(row);
        return cursor;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] args) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] args) {
        return 0;
    }
}
