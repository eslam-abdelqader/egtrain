package eg.train;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.HashSet;
import java.util.Map;

/**
 * Push messages from the owner to everyone who has the app.
 *
 * Firebase is initialised by hand (the app is built without the Google Services plugin), and
 * the device subscribes to the topic {@code broadcast}. A message with a title/body is shown
 * as a notification; an {@code id} makes it show once even if it arrives twice.
 */
public class Fcm extends FirebaseMessagingService {

    static final String APP_ID = "1:462647577309:android:8ec107f1b121ddaf65e934";
    static final String API_KEY = "AIzaSyAxKyr2CvRMBby9KOmLRBZdt5LvRf45W5M";
    static final String SENDER_ID = "462647577309";
    static final String PROJECT_ID = "eg-train";
    static final String TOPIC = "broadcast";

    private static final int NOTIFICATION_DEFAULT = 7002;

    /** Safe to call repeatedly; does nothing once Firebase is up. */
    static void init(Context context) {
        try {
            if (FirebaseApp.getApps(context).size() > 0) return;
            FirebaseApp.initializeApp(context, new FirebaseOptions.Builder()
                    .setApplicationId(APP_ID)
                    .setApiKey(API_KEY)
                    .setGcmSenderId(SENDER_ID)
                    .setProjectId(PROJECT_ID)
                    .build());
        } catch (Throwable ignored) {
        }
    }

    /** Initialises Firebase and makes sure this device is on the broadcast topic. */
    static void start(final Context context) {
        try {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    init(context);
                    try {
                        FirebaseMessaging.getInstance().subscribeToTopic(TOPIC);
                    } catch (Throwable ignored) {
                    }
                    try {
                        FirebaseMessaging.getInstance().getToken();
                    } catch (Throwable ignored) {
                    }
                }
            }).start();
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onMessageReceived(RemoteMessage message) {
        init(this);
        try {
            Map<String, String> data = message.getData();
            String title = data.get("title");
            if (title == null || title.length() == 0) title = "EG.Train";
            String body = data.get("body");
            if (body == null || body.length() == 0) return;
            String id = data.get("id");
            int notificationId = NOTIFICATION_DEFAULT;
            if (id != null && id.length() > 0) {
                SharedPreferences prefs = getSharedPreferences("egt_upd", 0);
                HashSet<String> shown = new HashSet<String>(prefs.getStringSet("fcm_shown", new HashSet<String>()));
                if (shown.contains(id)) return;
                shown.add(id);
                prefs.edit().putStringSet("fcm_shown", shown).apply();
                notificationId = id.hashCode();
            }
            Notifs.post(this, notificationId, title, body, data.get("url"));
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onNewToken(String token) {
        init(this);
        try {
            FirebaseMessaging.getInstance().subscribeToTopic(TOPIC);
        } catch (Throwable ignored) {
        }
    }
}
