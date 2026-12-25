package eg.train;

import android.content.Context;

import java.io.FileInputStream;
import java.io.InputStream;
import java.security.MessageDigest;

/**
 * SHA-256 checks for the two things the update button verifies: the timetable payload on the
 * device and the installed APK.
 */
final class Verify {

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private Verify() {
    }

    /** SHA-256 of some bytes as lowercase hex, or "" when it cannot be computed. */
    static String sha256(byte[] data) {
        if (data == null) return "";
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data);
            StringBuilder out = new StringBuilder(hash.length * 2);
            for (int i = 0; i < hash.length; i++) {
                int value = hash[i] & 0xff;
                out.append(HEX[value >> 4]).append(HEX[value & 0x0f]);
            }
            return out.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    /** SHA-256 of a file, streamed so a large APK is not held in memory. */
    static String sha256OfFile(String path) {
        if (path == null || path.length() == 0) return "";
        InputStream in = null;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            in = new FileInputStream(path);
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) > 0) digest.update(buffer, 0, read);
            byte[] hash = digest.digest();
            StringBuilder out = new StringBuilder(hash.length * 2);
            for (int i = 0; i < hash.length; i++) {
                int value = hash[i] & 0xff;
                out.append(HEX[value >> 4]).append(HEX[value & 0x0f]);
            }
            return out.toString();
        } catch (Throwable ignored) {
            return "";
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** SHA-256 of the APK this process was installed from, or "" when it cannot be read. */
    static String installedApkSha(Context context) {
        try {
            return sha256OfFile(context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0).applicationInfo.sourceDir);
        } catch (Throwable ignored) {
            return "";
        }
    }
}
