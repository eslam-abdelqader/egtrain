package eg.train;

import android.content.Context;

/** Small build-time switches. A test build uses the package suffix ".test". */
final class BuildFlags {

    private BuildFlags() {
    }

    /** True for a test build: no analytics, no update checks, a badge in the header. */
    static boolean isTestBuild(Context context) {
        try {
            return context.getPackageName().endsWith(".test");
        } catch (Throwable ignored) {
            return false;
        }
    }
}
