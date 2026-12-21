package eg.train;

/* loaded from: classes.dex */
final class Flags {
    private Flags() {
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static boolean test(android.content.Context context) {
        try {
            return context.getPackageName().endsWith(".test");
        } catch (java.lang.Throwable unused) {
            return false;
        }
    }
}
