package eg.train;

/* loaded from: classes.dex */
public final class ApkProvider extends android.content.ContentProvider {
    static final java.lang.String AUTHORITY = "eg.train.apk";
    static final java.lang.String NAME = "EG.Train-update.apk";

    static java.io.File dir(android.content.Context context) {
        return new java.io.File(context.getCacheDir(), "upd");
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static java.io.File file(android.content.Context context) {
        return new java.io.File(dir(context), NAME);
    }

    private java.io.File resolve(android.net.Uri uri) {
        android.content.Context context;
        if (uri == null || !AUTHORITY.equals(uri.getAuthority()) || !"/EG.Train-update.apk".equals(uri.getPath()) || (context = getContext()) == null) {
            return null;
        }
        return file(context);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static android.net.Uri uri() {
        return android.net.Uri.parse("content://eg.train.apk/EG.Train-update.apk");
    }

    @Override // android.content.ContentProvider
    public int delete(android.net.Uri uri, java.lang.String str, java.lang.String[] strArr) {
        return 0;
    }

    @Override // android.content.ContentProvider
    public java.lang.String getType(android.net.Uri uri) {
        return "application/vnd.android.package-archive";
    }

    @Override // android.content.ContentProvider
    public android.net.Uri insert(android.net.Uri uri, android.content.ContentValues contentValues) {
        return null;
    }

    @Override // android.content.ContentProvider
    public boolean onCreate() {
        return true;
    }

    @Override // android.content.ContentProvider
    public android.os.ParcelFileDescriptor openFile(android.net.Uri uri, java.lang.String str) throws java.io.FileNotFoundException {
        java.io.File resolve = resolve(uri);
        if (resolve == null || !resolve.exists()) {
            throw new java.io.FileNotFoundException(java.lang.String.valueOf(uri));
        }
        return android.os.ParcelFileDescriptor.open(resolve, 268435456);
    }

    @Override // android.content.ContentProvider
    public android.database.Cursor query(android.net.Uri uri, java.lang.String[] strArr, java.lang.String str, java.lang.String[] strArr2, java.lang.String str2) {
        java.io.File resolve = resolve(uri);
        if (resolve == null) {
            return null;
        }
        if (strArr == null) {
            strArr = new java.lang.String[]{"_display_name", "_size"};
        }
        android.database.MatrixCursor matrixCursor = new android.database.MatrixCursor(strArr, 1);
        java.lang.Object[] objArr = new java.lang.Object[strArr.length];
        for (int i2 = 0; i2 < strArr.length; i2++) {
            if ("_display_name".equals(strArr[i2])) {
                objArr[i2] = NAME;
            } else if ("_size".equals(strArr[i2])) {
                objArr[i2] = java.lang.Long.valueOf(resolve.length());
            } else {
                objArr[i2] = null;
            }
        }
        matrixCursor.addRow(objArr);
        return matrixCursor;
    }

    @Override // android.content.ContentProvider
    public int update(android.net.Uri uri, android.content.ContentValues contentValues, java.lang.String str, java.lang.String[] strArr) {
        return 0;
    }
}
