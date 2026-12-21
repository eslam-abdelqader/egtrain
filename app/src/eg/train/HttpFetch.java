package eg.train;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/**
 * Streams a file to disk, following redirects (GitHub release links redirect to a CDN) and
 * checking what arrived: the byte count when the server sent one, and the SHA-256 when the
 * caller knows it.
 *
 * The bytes go to {@code name.part} and are renamed only after everything matched, so a
 * half-downloaded or tampered file can never replace a good one.
 */
final class HttpFetch {

    private static final int CONNECT_MS = 15000;
    private static final int READ_MS = 30000;
    private static final int MAX_REDIRECTS = 6;
    private static final String USER_AGENT = "Mozilla/5.0 (Linux; Android 13; Mobile)";

    private HttpFetch() {
    }

    interface Progress {
        void on(long done, long total);
    }

    static final class Result {
        boolean ok;
        long bytes;
        String sha;
        String why;
    }

    static Result fetch(String url, File out, String expectedSha, Progress progress) {
        Result result = new Result();
        File part = new File(out.getAbsolutePath() + ".part");
        String current = url;
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(current).openConnection();
                connection.setInstanceFollowRedirects(false);
                connection.setConnectTimeout(CONNECT_MS);
                connection.setReadTimeout(READ_MS);
                connection.setUseCaches(false);
                connection.setRequestProperty("User-Agent", USER_AGENT);
                int code = connection.getResponseCode();
                if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                    String location = connection.getHeaderField("Location");
                    connection.disconnect();
                    connection = null;
                    if (location == null || location.length() == 0) {
                        result.why = "redirect";
                        break;
                    }
                    current = new URL(new URL(current), location).toString();
                    continue;
                }
                if (code != 200) {
                    result.why = "http " + code;
                    break;
                }
                long total;
                try {
                    total = connection.getContentLengthLong();
                } catch (Throwable ignored) {
                    total = -1L;
                }
                if (total <= 0) total = connection.getContentLength();

                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                File parent = out.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                InputStream in = connection.getInputStream();
                FileOutputStream fos = new FileOutputStream(part);
                byte[] buffer = new byte[16384];
                long done = 0;
                int lastPercent = -2;
                int n;
                while ((n = in.read(buffer)) > 0) {
                    fos.write(buffer, 0, n);
                    digest.update(buffer, 0, n);
                    done += n;
                    if (progress != null) {
                        int percent = total > 0 ? (int) ((100 * done) / total) : -1;
                        if (percent != lastPercent) {
                            progress.on(done, total);
                            lastPercent = percent;
                        }
                    }
                }
                fos.flush();
                fos.close();
                in.close();
                result.bytes = done;
                result.sha = hex(digest.digest());
                if (total > 0 && done != total) {
                    result.why = "size";
                    break;
                }
                if (expectedSha != null && expectedSha.trim().length() > 0 && !sameSha(expectedSha, result.sha)) {
                    result.why = "sha";
                    break;
                }
                if (!part.renameTo(out)) {
                    out.delete();
                    if (!part.renameTo(out)) {
                        result.why = "write";
                        break;
                    }
                }
                result.ok = true;
                break;
            } catch (Throwable t) {
                result.why = t.getClass().getSimpleName() + ": " + t.getMessage();
                break;
            } finally {
                if (connection != null) {
                    try {
                        connection.disconnect();
                    } catch (Throwable ignored) {
                    }
                }
            }
        }
        if (!result.ok) part.delete();
        return result;
    }

    static boolean sameSha(String expected, String actual) {
        if (expected == null || actual == null) return false;
        String a = expected.trim().toLowerCase();
        String b = actual.trim().toLowerCase();
        return a.length() == 64 && b.length() == 64 && a.equals(b);
    }

    static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(64);
        for (byte b : bytes) {
            int value = b & 255;
            if (value < 16) sb.append('0');
            sb.append(Integer.toHexString(value));
        }
        return sb.toString();
    }
}
