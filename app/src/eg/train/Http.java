package eg.train;

import android.os.Handler;
import android.os.Looper;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * The app's one HTTP helper: GET and POST on a worker thread, results delivered on the
 * main thread, ETag supported, cookies remembered per host.
 *
 * Only text responses are handled here; the APK download has its own streaming path in
 * {@link HttpFetch} because it must hash and verify while it writes.
 */
final class Http {

    static final String USER_AGENT =
            "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36";

    private static final Map<String, Map<String, String>> COOKIES = new HashMap<String, Map<String, String>>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private Http() {
    }

    /** Callback with the response body (or the error text when the request failed). */
    interface Callback {
        void done(int code, String body);
    }

    /** Callback that also gets the ETag, for conditional requests. */
    interface TaggedCallback {
        void done(int code, String body, String etag);
    }

    static void get(String url, Callback callback) {
        request(url, "GET", null, null, callback, 25000, 70000);
    }

    static void get(String url, String etag, TaggedCallback callback) {
        requestTagged(url, "GET", null, etag, callback, 25000, 70000);
    }

    private static void request(final String url, final String method, final String body,
                                final String etag, final Callback callback, final int connectMs, final int readMs) {
        requestTagged(url, method, body, etag, new TaggedCallback() {
            @Override
            public void done(int code, String text, String tag) {
                callback.done(code, text);
            }
        }, connectMs, readMs);
    }

    private static void requestTagged(final String url, final String method, final String body,
                                      final String etag, final TaggedCallback callback,
                                      final int connectMs, final int readMs) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                int code = -1;
                String text = null;
                String tag = null;
                HttpURLConnection connection = null;
                try {
                    connection = (HttpURLConnection) new URL(url).openConnection();
                    connection.setConnectTimeout(connectMs);
                    connection.setReadTimeout(readMs);
                    connection.setInstanceFollowRedirects(true);
                    connection.setRequestProperty("User-Agent", USER_AGENT);
                    connection.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
                    connection.setRequestProperty("Accept-Language", "ar,en;q=0.8");
                    connection.setRequestProperty("Accept-Encoding", "gzip");
                    connection.setRequestProperty("Cache-Control", "no-cache");
                    if (etag != null && etag.length() > 0) connection.setRequestProperty("If-None-Match", etag);
                    String cookie = cookieHeader(url);
                    if (cookie.length() > 0) connection.setRequestProperty("Cookie", cookie);
                    if ("POST".equalsIgnoreCase(method)) {
                        byte[] payload = body.getBytes("UTF-8");
                        connection.setRequestMethod("POST");
                        connection.setDoOutput(true);
                        connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=utf-8");
                        connection.setFixedLengthStreamingMode(payload.length);
                        OutputStream out = connection.getOutputStream();
                        out.write(payload);
                        out.flush();
                        out.close();
                    }
                    code = connection.getResponseCode();
                    storeCookies(url, connection.getHeaderFields());
                    tag = connection.getHeaderField("ETag");
                    InputStream in = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
                    if (in != null) {
                        String encoding = connection.getContentEncoding();
                        if (encoding != null && encoding.toLowerCase().contains("gzip")) {
                            in = new GZIPInputStream(in);
                        }
                        text = readAll(in);
                    }
                } catch (Throwable t) {
                    code = -1;
                    text = t.getClass().getSimpleName() + ": " + t.getMessage();
                    tag = null;
                } finally {
                    if (connection != null) connection.disconnect();
                }
                final int finalCode = code;
                final String finalText = text;
                final String finalTag = tag;
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        callback.done(finalCode, finalText, finalTag);
                    }
                });
            }
        }).start();
    }

    static String readAll(InputStream in) throws Exception {
        if (in == null) return "";
        ByteArrayOutputStream out = new ByteArrayOutputStream(65536);
        byte[] buffer = new byte[16384];
        int n;
        while ((n = in.read(buffer)) > 0) {
            out.write(buffer, 0, n);
        }
        in.close();
        return new String(out.toByteArray(), "UTF-8");
    }

    private static String host(String url) {
        try {
            return new URL(url).getHost();
        } catch (Exception ignored) {
            return "";
        }
    }

    private static synchronized String cookieHeader(String url) {
        Map<String, String> jar = COOKIES.get(host(url));
        if (jar == null || jar.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : jar.entrySet()) {
            if (sb.length() > 0) sb.append("; ");
            sb.append(entry.getKey()).append('=').append(entry.getValue());
        }
        return sb.toString();
    }

    private static synchronized void storeCookies(String url, Map<String, List<String>> headers) {
        if (headers == null) return;
        String host = host(url);
        Map<String, String> jar = COOKIES.get(host);
        if (jar == null) {
            jar = new HashMap<String, String>();
            COOKIES.put(host, jar);
        }
        for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
            if (entry.getKey() == null || !entry.getKey().equalsIgnoreCase("Set-Cookie")) continue;
            if (entry.getValue() == null) continue;
            for (String raw : entry.getValue()) {
                if (raw == null) continue;
                int semicolon = raw.indexOf(';');
                if (semicolon >= 0) raw = raw.substring(0, semicolon);
                int equals = raw.indexOf('=');
                if (equals <= 0) continue;
                String name = raw.substring(0, equals).trim();
                if (name.length() > 0) jar.put(name, raw.substring(equals + 1).trim());
            }
        }
    }
}
