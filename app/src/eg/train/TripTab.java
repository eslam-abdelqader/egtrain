package eg.train;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The "رحلتي" tab: find where you are, pick your direction and your station, start the alert.
 *
 * Everything the alert needs (permission, GPS, notifications, no battery restriction) is
 * checked here first, because a rider who starts the alert and gets nothing would be worse
 * off than one who never used it.
 */
final class TripTab extends LinearLayout {

    private final MainActivity activity;
    private final Store store;
    private final Handler ui = new Handler(Looper.getMainLooper());

    private LinearLayout setup;
    private LinearLayout steps;
    private LinearLayout runBox;
    private TextView locate;
    private TextView message;

    private List<Option> options = new ArrayList<Option>();
    private Option chosen;
    private int destinationIndex = -1;
    private String nearName;
    private double nearDistance;
    private boolean locating;
    private Runnable poll;

    /** One direction the rider could take from the station they are standing in. */
    private static final class Option {
        Model.Line line;
        List<String> seq;
        int index;
        int[] days;
        boolean nf;
    }

    TripTab(MainActivity activity, Store store) {
        super(activity);
        this.activity = activity;
        this.store = store;
        setOrientation(VERTICAL);
        setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        build();
    }

    private SharedPreferences prefs() {
        return activity.getSharedPreferences("egt_trip", 0);
    }

    private boolean running() {
        return prefs().getBoolean("active", false);
    }

    // ------------------------------------------------------------------ layout

    private void build() {
        TextView intro = Theme.tv(activity,
                "اركب القطر وخلي التطبيق يتابع الـGPS. هنبهك قبل محطتك بمحطة، وأول ما توصل.",
                12.5f, Theme.MUTED, 400);
        intro.setLineSpacing(Theme.dp(activity, 3f), 1f);
        Theme.margin(intro, activity, 2f, 2f, 2f, 0f);
        addView(intro);

        setup = Theme.column(activity);
        addView(setup);

        locate = Theme.tv(activity, "حدد موقعي", 15.5f, Theme.ON_FILL, 700);
        locate.setGravity(android.view.Gravity.CENTER);
        locate.setBackground(Theme.fill(Theme.color(Theme.FILL), Theme.dp(activity, 14f)));
        Theme.pad(locate, activity, 15f, 15f, 15f, 15f);
        Theme.margin(locate, activity, 0f, 12f, 0f, 12f);
        locate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                startLocate();
            }
        });
        addView(locate);

        message = Theme.tv(activity, "", 12.5f, Theme.MUTED, 500);
        message.setLineSpacing(Theme.dp(activity, 3f), 1f);
        Theme.margin(message, activity, 2f, 0f, 2f, 8f);
        addView(message);

        steps = Theme.column(activity);
        addView(steps);

        runBox = Theme.column(activity);
        runBox.setVisibility(GONE);
        addView(runBox);
    }

    /** A checklist row: a tick when the setting is on, a "فعّل" button when it is not. */
    private void addCheck(LinearLayout box, String label, boolean done, final String setting) {
        LinearLayout row = Theme.row(activity);
        Theme.pad(row, activity, 0f, 10f, 0f, 10f);
        row.addView(Theme.tv(activity, label, 14f, Theme.TEXT, 600), Theme.lpm(0, -2, 1f));
        if (done) {
            row.addView(Theme.tv(activity, "✓", 16f, Theme.TICK, 700));
        } else {
            TextView button = Theme.tv(activity, "فعّل", 13f, Theme.ON_FILL, 700);
            button.setGravity(android.view.Gravity.CENTER);
            button.setBackground(Theme.fill(Theme.color(Theme.FILL), Theme.dp(activity, 10f)));
            Theme.pad(button, activity, 16f, 8f, 16f, 8f);
            button.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    activity.fixSetting(setting);
                }
            });
            row.addView(button);
        }
        if (box.getChildCount() > 0) {
            View divider = new View(activity);
            divider.setBackgroundColor(Theme.color(Theme.LINE));
            box.addView(divider, Theme.lp(-1, Math.max(1, Theme.dp(activity, 0.6f))));
        }
        box.addView(row);
    }

    private void addRow(LinearLayout box, View row) {
        if (box.getChildCount() > 0) {
            View divider = new View(activity);
            divider.setBackgroundColor(Theme.color(Theme.LINE));
            box.addView(divider, Theme.lp(-1, Math.max(1, Theme.dp(activity, 0.6f))));
        }
        box.addView(row);
    }

    private LinearLayout listBox() {
        LinearLayout box = Theme.column(activity);
        box.setBackground(Theme.box(Theme.color(Theme.PANEL), Theme.dp(activity, 16f),
                Math.max(1, Theme.dp(activity, 0.6f)), Theme.color(Theme.LINE)));
        return box;
    }

    private View smallCard(String caption, String value) {
        LinearLayout card = Theme.card(activity, caption, value, 17f);
        Theme.margin(card, activity, 0f, 10f, 0f, 10f);
        return card;
    }

    // ------------------------------------------------------------------ state machine

    void refresh() {
        if (!running()) {
            runBox.setVisibility(GONE);
            setup.setVisibility(VISIBLE);
            steps.setVisibility(VISIBLE);
            renderSetup();
            renderSteps();
            return;
        }
        runBox.setVisibility(VISIBLE);
        setup.setVisibility(GONE);
        locate.setVisibility(GONE);
        steps.setVisibility(GONE);
        renderRun();
        startPoll();
    }

    void pause() {
        stopPoll();
    }

    void onPermission(boolean granted) {
        renderSetup();
        if (granted) {
            startLocate();
        } else {
            message.setText("لازم تسمح بالموقع عشان التنبيه يشتغل.");
        }
    }

    private void renderSetup() {
        setup.removeAllViews();
        boolean permission = activity.hasLocationPerm();
        boolean gps = activity.gpsOn();
        boolean notifications = activity.notificationsOn();
        boolean battery = activity.batteryFree();
        if (permission && gps && notifications && battery) {
            locate.setVisibility(VISIBLE);
            return;
        }
        locate.setVisibility(GONE);
        TextView intro = Theme.tv(activity, "فعّل الحاجات دي الأول عشان التنبيه يشتغل:", 12.5f, Theme.MUTED, 400);
        Theme.margin(intro, activity, 2f, 12f, 2f, 0f);
        setup.addView(intro);
        LinearLayout box = Theme.column(activity);
        box.setBackground(Theme.box(Theme.color(Theme.PANEL), Theme.dp(activity, 14f),
                Math.max(1, Theme.dp(activity, 0.6f)), Theme.color(Theme.LINE)));
        Theme.pad(box, activity, 14f, 4f, 14f, 4f);
        addCheck(box, "إذن الموقع", permission, "loc");
        addCheck(box, "تشغيل الـGPS", gps, "gps");
        addCheck(box, "إذن الإشعارات", notifications, "notif");
        addCheck(box, "البطارية: بدون قيود (اختار EG.Train ← غير مقيّد)", battery, "batt");
        setup.addView(box);
        Theme.margin(box, activity, 0f, 10f, 0f, 10f);
    }

    private void renderSteps() {
        steps.removeAllViews();
        boolean ready = activity.hasLocationPerm() && activity.gpsOn()
                && activity.notificationsOn() && activity.batteryFree();
        if (!ready || nearName == null) return;
        steps.addView(smallCard("انت عند", Fmt.disp(nearName)));

        if (chosen == null) {
            TextView prompt = Theme.tv(activity, "اختار اتجاه القطر:", 12.5f, Theme.MUTED, 400);
            Theme.margin(prompt, activity, 2f, 8f, 2f, 8f);
            steps.addView(prompt);
            LinearLayout box = listBox();
            for (final Option option : options) {
                LinearLayout row = Theme.row(activity);
                Theme.pad(row, activity, 15f, 13f, 15f, 13f);
                LinearLayout text = Theme.column(activity);
                text.addView(Theme.tv(activity, "ناحية " + Fmt.disp(option.line.to), 15f, Theme.TEXT, 600));
                text.addView(Theme.tv(activity, Fmt.disp(option.line.from) + " ← " + Fmt.disp(option.line.to),
                        12.5f, Theme.MUTED, 400));
                String note = Fmt.daysNote(option.days, option.nf);
                if (note != null) text.addView(Theme.tv(activity, note, 11.5f, Theme.GOLD, 500));
                row.addView(text, Theme.lpm(0, -2, 1f));
                row.addView(Theme.tv(activity, "‹", 12f, Theme.MUTED, 400));
                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        chosen = option;
                        renderSteps();
                    }
                });
                addRow(box, row);
            }
            steps.addView(box);
            resetButton();
            return;
        }

        steps.addView(smallCard("الاتجاه", "ناحية " + Fmt.disp(chosen.line.to)));
        String note = Fmt.daysNote(chosen.days, chosen.nf);
        if (note != null) {
            TextView noteView = Theme.tv(activity, note, 11.5f, Theme.GOLD, 500);
            Theme.margin(noteView, activity, 2f, 0f, 2f, 4f);
            steps.addView(noteView);
        }
        if (destinationIndex >= 0) {
            final String destination = chosen.seq.get(destinationIndex);
            steps.addView(smallCard("هتنزل في", Fmt.disp(destination)));
            TextView start = Theme.tv(activity, "ابدأ التنبيه", 15.5f, Theme.ON_FILL, 700);
            start.setGravity(android.view.Gravity.CENTER);
            start.setBackground(Theme.fill(Theme.color(Theme.FILL), Theme.dp(activity, 14f)));
            Theme.pad(start, activity, 15f, 15f, 15f, 15f);
            Theme.margin(start, activity, 0f, 4f, 0f, 8f);
            start.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    begin();
                }
            });
            steps.addView(start);
            double[] point = store.coord(destination);
            if (point != null && point[2] == 1d) {
                TextView approximate = Theme.tv(activity,
                        "مكان المحطة دي تقريبي، فالتنبيه ممكن يتأخر أو يسبق شوية.", 12.5f, Theme.MUTED, 400);
                approximate.setLineSpacing(Theme.dp(activity, 3f), 1f);
                Theme.margin(approximate, activity, 2f, 0f, 2f, 6f);
                steps.addView(approximate);
            }
            resetButton();
            return;
        }

        TextView prompt = Theme.tv(activity, "اختار المحطة اللي هتنزل فيها:", 12.5f, Theme.MUTED, 400);
        Theme.margin(prompt, activity, 2f, 8f, 2f, 8f);
        steps.addView(prompt);
        LinearLayout box = listBox();
        for (int i = chosen.index + 1; i < chosen.seq.size(); i++) {
            final int index = i;
            final String station = chosen.seq.get(i);
            if (store.coord(station) == null) continue;
            LinearLayout row = Theme.row(activity);
            Theme.pad(row, activity, 15f, 13f, 15f, 13f);
            row.addView(Theme.tv(activity, Fmt.disp(station), 15f, Theme.TEXT, 500), Theme.lpm(0, -2, 1f));
            row.addView(Theme.tv(activity, "‹", 12f, Theme.MUTED, 400));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    destinationIndex = index;
                    renderSteps();
                }
            });
            addRow(box, row);
        }
        steps.addView(box);
        resetButton();
    }

    private void resetButton() {
        TextView reset = Theme.tv(activity, "ابدأ من الأول", 13.5f, Theme.GOLD, 700);
        reset.setGravity(android.view.Gravity.CENTER);
        reset.setBackground(Theme.box(Theme.color(Theme.PANEL), Theme.dp(activity, 12f),
                Math.max(1, Theme.dp(activity, 0.6f)), Theme.color(Theme.LINE)));
        Theme.pad(reset, activity, 10f, 10f, 10f, 10f);
        Theme.margin(reset, activity, 0f, 10f, 0f, 4f);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                nearName = null;
                chosen = null;
                destinationIndex = -1;
                options = new ArrayList<Option>();
                message.setText("");
                renderSteps();
            }
        });
        steps.addView(reset);
    }

    // ------------------------------------------------------------------ location

    private void startLocate() {
        if (locating) return;
        if (!activity.hasLocationPerm()) {
            activity.askLocation();
            return;
        }
        locating = true;
        message.setText("بحدد موقعك...");
        locate.setEnabled(false);
        activity.oneFix(new MainActivity.Fix() {
            @Override
            public void on(Double lat, Double lon, float accuracy) {
                locating = false;
                locate.setEnabled(true);
                if (lat == null) {
                    message.setText("معرفتش أحدد موقعك. شغل الـGPS وجرب تاني.");
                } else {
                    locate(lat.doubleValue(), lon.doubleValue());
                }
            }
        });
    }

    private static double haversine(double lat1, double lon1, double lat2, double lon2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double dPhi = (phi2 - phi1) / 2d;
        double dLambda = Math.toRadians(lon2 - lon1) / 2d;
        return Math.asin(Math.sqrt(Math.sin(dLambda) * Math.sin(dLambda) * Math.cos(phi2) * Math.cos(phi1)
                + Math.sin(dPhi) * Math.sin(dPhi))) * 1.2742E7d;
    }

    private void locate(double lat, double lon) {
        double best = Double.MAX_VALUE;
        String nearest = null;
        for (Map.Entry<String, double[]> entry : store.coords().entrySet()) {
            double[] point = entry.getValue();
            double distance = haversine(lat, lon, point[0], point[1]);
            if (point[2] == 1d) distance *= 1.35d;   // approximate station coordinates
            if (distance < best) {
                nearest = entry.getKey();
                best = distance;
            }
        }
        if (nearest == null || best > 12000d) {
            message.setText("مفيش محطة قريبة منك" + (nearest != null ? " (أقرب واحدة بعيدة " + Fmt.dist(best) + ")" : "") + ".");
            return;
        }
        nearName = nearest;
        nearDistance = best;
        chosen = null;
        destinationIndex = -1;
        options = optionsFor(nearest);
        if (options.isEmpty()) {
            message.setText("المحطة دي مش على خط عندي.");
            nearName = null;
            renderSteps();
            return;
        }
        message.setText(best > 2500d ? "أقرب محطة ليك على بعد " + Fmt.dist(best) + "." : "");
        renderSteps();
    }

    private List<Option> optionsFor(String station) {
        List<Option> found = new ArrayList<Option>();
        List<String> seen = new ArrayList<String>();
        String key = Fmt.norm(station);
        for (Model.Line line : store.lines) {
            List<String> seq = store.seqOf(line);
            int at = -1;
            for (int i = 0; i < seq.size(); i++) {
                if (Fmt.norm(seq.get(i)).equals(key)) {
                    at = i;
                    break;
                }
            }
            if (at < 0 || at >= seq.size() - 1) continue;
            boolean hasNext = false;
            for (int i = at + 1; i < seq.size(); i++) {
                if (store.coord(seq.get(i)) != null) {
                    hasNext = true;
                    break;
                }
            }
            if (!hasNext) continue;
            String direction = Fmt.norm(line.to) + ">" + Fmt.norm(line.from);
            if (seen.contains(direction)) continue;
            seen.add(direction);
            Option option = new Option();
            option.line = line;
            option.seq = seq;
            option.index = at;
            Planner.Timed next = nextToward(station, line.to);
            if (next != null) {
                option.days = next.days;
                option.nf = next.nf;
            }
            found.add(option);
        }
        return found;
    }

    private Planner.Timed nextToward(String from, String to) {
        try {
            Calendar now = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo"));
            int minutes = now.get(11) * 60 + now.get(12);
            List<Planner.Timed> direct = Planner.direct(store.lines, from, to, now.get(7) - 1, store.dataStamp());
            if (direct.isEmpty()) return null;
            for (Planner.Timed timed : direct) {
                if (Fmt.mins(timed.dep) >= minutes) return timed;
            }
            return direct.get(0);
        } catch (Throwable ignored) {
            return null;
        }
    }

    // ------------------------------------------------------------------ starting the alert

    private void begin() {
        if (chosen == null || destinationIndex < 0) return;
        try {
            JSONArray stops = new JSONArray();
            for (int i = chosen.index; i <= destinationIndex; i++) {
                String station = chosen.seq.get(i);
                double[] point = store.coord(station);
                if (point == null) continue;
                JSONObject stop = new JSONObject();
                stop.put("n", Fmt.disp(station));
                stop.put("lat", point[0]);
                stop.put("lon", point[1]);
                stop.put("a", (int) point[2]);
                stops.put(stop);
            }
            if (stops.length() < 2) {
                message.setText("مش قادر أجهز الرحلة دي.");
                return;
            }
            JSONObject trip = new JSONObject();
            trip.put("dest", Fmt.disp(chosen.seq.get(destinationIndex)));
            trip.put("stops", stops);
            activity.startTrip(trip.toString());
            message.setText("");
            ui.postDelayed(new Runnable() {
                @Override
                public void run() {
                    refresh();
                }
            }, 700L);
        } catch (Throwable ignored) {
            message.setText("التنبيه ماقدرش يبدأ.");
        }
    }

    // ------------------------------------------------------------------ live run view

    private void renderRun() {
        runBox.removeAllViews();
        SharedPreferences prefs = prefs();
        String destination = prefs.getString("dest", "");
        String stage = prefs.getString("stage", "");
        long distance = prefs.getLong("dist", -1L);

        LinearLayout card = Theme.column(activity);
        card.setBackground(Theme.box(Theme.color(Theme.PANEL), Theme.dp(activity, 14f),
                Math.max(1, Theme.dp(activity, 0.6f)), Theme.color(Theme.LINE)));
        Theme.pad(card, activity, 15f, 22f, 15f, 22f);
        card.setGravity(android.view.Gravity.CENTER);
        card.addView(Theme.tv(activity, "هتنزل في", 11.5f, Theme.MUTED, 600));
        card.addView(Theme.tv(activity, destination, 24f, Theme.TEXT, 700));

        int colorSlot;
        String status;
        if ("arrived".equals(stage)) {
            colorSlot = Theme.RED;
            status = "وصلت. انزل";
        } else if ("warned".equals(stage)) {
            colorSlot = Theme.GOLD;
            status = "فاضل محطة واحدة. استعد";
        } else if ("nogps".equals(stage)) {
            colorSlot = Theme.GOLD;
            status = "شغل الـGPS";
        } else {
            colorSlot = Theme.GREEN;
            status = "القطر ماشي";
        }
        TextView statusView = Theme.tv(activity, status, 16f, colorSlot, 700);
        Theme.margin(statusView, activity, 0f, 12f, 0f, 0f);
        card.addView(statusView);

        String between = prefs.getString("between", "");
        int stationsLeft = (int) prefs.getLong("left", -1L);
        long eta = prefs.getLong("eta", -1L);
        if (between.length() > 0) {
            TextView betweenView = Theme.tv(activity, between, 13.5f, Theme.MUTED, 600);
            Theme.margin(betweenView, activity, 0f, 10f, 0f, 0f);
            card.addView(betweenView);
        }
        if (stationsLeft > 0 && !"warned".equals(stage) && !"arrived".equals(stage)) {
            String left;
            if (stationsLeft == 1) {
                left = "فاضل محطة واحدة";
            } else if (stationsLeft == 2) {
                left = "فاضل محطتين";
            } else if (stationsLeft <= 10) {
                left = "فاضل " + stationsLeft + " محطات";
            } else {
                left = "فاضل " + stationsLeft + " محطة";
            }
            TextView leftView = Theme.tv(activity, left, 15f, Theme.TEXT, 700);
            Theme.margin(leftView, activity, 0f, 6f, 0f, 0f);
            card.addView(leftView);
        }
        if (eta > 0) {
            TextView etaView = Theme.tv(activity, "فاضلك حوالي " + eta + " دقيقة", 13.5f, Theme.MUTED, 400);
            Theme.margin(etaView, activity, 0f, 4f, 0f, 0f);
            card.addView(etaView);
        }
        if (distance < 0) {
            TextView waiting = Theme.tv(activity, "بدور على الـGPS...", 13.5f, Theme.MUTED, 400);
            Theme.margin(waiting, activity, 0f, 6f, 0f, 0f);
            card.addView(waiting);
        }
        Theme.margin(card, activity, 0f, 10f, 0f, 10f);
        runBox.addView(card);

        TextView stop = Theme.tv(activity, "وقف التنبيه", 13.5f, Theme.GOLD, 700);
        stop.setGravity(android.view.Gravity.CENTER);
        stop.setBackground(Theme.box(Theme.color(Theme.PANEL), Theme.dp(activity, 12f),
                Math.max(1, Theme.dp(activity, 0.6f)), Theme.color(Theme.LINE)));
        Theme.pad(stop, activity, 10f, 10f, 10f, 10f);
        stop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                activity.stopTrip();
                ui.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        refresh();
                    }
                }, 400L);
            }
        });
        runBox.addView(stop);
    }

    private void startPoll() {
        stopPoll();
        poll = new Runnable() {
            @Override
            public void run() {
                if (!running()) {
                    refresh();
                } else {
                    renderRun();
                    ui.postDelayed(this, 2000L);
                }
            }
        };
        ui.postDelayed(poll, 2000L);
    }

    private void stopPoll() {
        if (poll != null) {
            ui.removeCallbacks(poll);
            poll = null;
        }
    }
}
