package eg.train;

import java.security.MessageDigest;

/**
 * The monthly person count: one anonymous value per device per month, and nothing else.
 *
 * <p>The device makes a random id of its own the first time it runs. That id is never the Android
 * device id, never the advertising id, and never anything taken from the phone or from Google: it
 * is a plain random UUID kept in the app's own storage.
 *
 * <p>What leaves the device is {@code SHA-256(id + ":" + YYYY-MM)}, cut to twelve hex characters.
 * The month is part of the input, so the same phone sends a different value every month, and two
 * months cannot be joined back into one person.
 */
final class UserCount {

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private UserCount() {
    }

    /** The value for one device in one month, or "" when it cannot be made. */
    static String token(String installId, String month) {
        if (installId == null || installId.length() == 0) return "";
        if (month == null || month.length() == 0) return "";
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((installId + ":" + month).getBytes("UTF-8"));
            StringBuilder out = new StringBuilder(12);
            for (int i = 0; i < 6; i++) {
                int value = hash[i] & 0xff;
                out.append(HEX[value >> 4]).append(HEX[value & 0x0f]);
            }
            return out.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }
}
