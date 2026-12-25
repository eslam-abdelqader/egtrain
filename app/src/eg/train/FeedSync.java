package eg.train;

import android.os.Handler;
import android.os.Looper;

/**
 * Keeps the timetable current without asking the user for anything.
 *
 * One conditional request for the manifest; only when the manifest names a revision newer
 * than the one we hold do we download the payload. Everything is verified before it is
 * applied, so a bad download is dropped and the working timetable stays.
 */
final class FeedSync {

    static final int SAME = 0;
    static final int UPDATED = 1;
    static final int FAILED = 2;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static boolean busy;

    private FeedSync() {
    }

    interface Done {
        void done(int result, int lines, int changes);
    }

    static boolean busy() {
        return busy;
    }

    static void sync(Store store, Done done) {
        sync(store, false, done);
    }

    /**
     * @param force ignore the stored ETag and re-download the manifest
     */
    static void sync(final Store store, boolean force, final Done done) {
        if (busy) return;
        busy = true;
        Http.get(FeedSpec.MANIFEST_URL, force ? null : store.manifestEtag(), new Http.TaggedCallback() {
            @Override
            public void done(int code, String body, String etag) {
                store.feedCheckedAt(System.currentTimeMillis());
                if (code == 304) {
                    finish(done, SAME, 0, 0);
                    return;
                }
                if (code != 200) {
                    finish(done, FAILED, 0, 0);
                    return;
                }
                try {
                    FeedSpec.Manifest manifest = FeedSpec.manifest(body);
                    if (manifest.dataVersion > store.bestRev()) {
                        download(store, manifest, etag, done);
                    } else {
                        store.manifestEtag(etag);
                        finish(done, SAME, 0, 0);
                    }
                } catch (Throwable bad) {
                    finish(done, FAILED, 0, 0);
                }
            }
        });
    }

    // ------------------------------------------------------------------ verification

    /** The four answers the update button can give about the timetable. */
    static final int V_OK = 10;
    static final int V_NEWER = 11;
    static final int V_CORRUPT = 12;
    static final int V_UNKNOWN = 13;
    static final int V_OFFLINE = 14;
    static final int V_AHEAD = 15;

    interface Verify {
        void done(int state, int serverRev, int localRev);
    }

    /**
     * Answers "is the timetable on this device the newest one, and is it intact?" without
     * changing anything: the manifest is read, its revision compared with the local one, and when
     * the two match the local payload is hashed and compared with the manifest's own SHA-256.
     */
    static void verify(final Store store, final Verify done) {
        Http.get(bust(FeedSpec.MANIFEST_URL), null, new Http.TaggedCallback() {
            @Override
            public void done(int code, String body, String etag) {
                int state = V_OFFLINE;
                int serverRev = 0;
                final int localRev = store.bestRev();
                if (code == 200) {
                    try {
                        FeedSpec.Manifest manifest = FeedSpec.manifest(body);
                        serverRev = manifest.dataVersion;
                        int side = States.compare(manifest.dataVersion, localRev);
                        if (side == States.NEWER) {
                            state = V_NEWER;
                        } else if (side == States.AHEAD) {
                            // The device holds a newer revision than the published manifest.
                            state = V_AHEAD;
                        } else {
                            byte[] local = store.downloadedPayload();
                            if (local == null) {
                                // Still on the baseline that ships inside the APK; its integrity
                                // is the APK signature, not a download.
                                state = V_OK;
                            } else {
                                state = manifest.sha256.equalsIgnoreCase(eg.train.Verify.sha256(local))
                                        ? V_OK : V_CORRUPT;
                            }
                        }
                    } catch (Throwable bad) {
                        state = V_UNKNOWN;
                    }
                }
                final int answer = state;
                final int rev = serverRev;
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        done.done(answer, rev, localRev);
                    }
                });
            }
        });
    }

    private static void download(final Store store, final FeedSpec.Manifest manifest,
                                 final String manifestEtag, final Done done) {
        Http.get(bust(manifest.url), null, new Http.TaggedCallback() {
            @Override
            public void done(int code, final String body, String payloadEtag) {
                if (code != 200 || body == null || body.length() == 0) {
                    finish(done, FAILED, 0, 0);
                    return;
                }
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        int[] applied = null;
                        Throwable failure = null;
                        try {
                            applied = store.applyFeed(body, manifest);
                        } catch (Throwable t) {
                            failure = t;
                        }
                        if (failure == null) store.manifestEtag(manifestEtag);
                        final int[] counts = applied;
                        final Throwable error = failure;
                        MAIN.post(new Runnable() {
                            @Override
                            public void run() {
                                busy = false;
                                if (error != null || counts == null) {
                                    done.done(FAILED, 0, 0);
                                } else if (counts[0] == 0) {
                                    done.done(SAME, 0, 0);
                                } else {
                                    WidgetBase.refreshAll(store.context());
                                    done.done(UPDATED, counts[0], counts[1]);
                                }
                            }
                        });
                    }
                }).start();
            }
        });
    }

    /**
     * Adds a timestamp to the payload URL. GitHub's release download served the previous
     * data.json for a while after a new revision was uploaded unless the request carried a
     * unique query, so every fetch asks for its own cache key.
     */
    private static String bust(String url) {
        if (url == null || url.length() == 0) return url;
        return url + (url.indexOf('?') >= 0 ? "&" : "?") + "t=" + System.currentTimeMillis();
    }

    private static void finish(final Done done, final int result, final int lines, final int changes) {
        busy = false;
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                done.done(result, lines, changes);
            }
        });
    }
}
