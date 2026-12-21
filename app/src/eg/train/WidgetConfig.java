package eg.train;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.view.Window;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Configuration screen shown when a widget is added: pick the two stations.
 *
 * The widget itself only stores the pair; the timetable lives in the app.
 */
public class WidgetConfig extends Activity {

    private LinearLayout root;
    private Store store;
    private TextView fromValue;
    private TextView toValue;
    private int widgetId;
    private String from = "";
    private String to = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResult(RESULT_CANCELED);
        Bundle extras = getIntent() == null ? null : getIntent().getExtras();
        if (extras != null) widgetId = extras.getInt("appWidgetId", 0);
        Theme.fonts(this);
        Theme.loadTheme(this);
        store = new Store(this);
        root = Theme.column(this);
        root.setBackgroundColor(Theme.color(Theme.BG));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Theme.pad(root, this, 16f, 16f, 16f, 0f);
        setContentView(root);
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    store.load();
                } catch (Throwable ignored) {
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        build();
                    }
                });
            }
        }).start();
    }

    private void build() {
        root.removeAllViews();
        LinearLayout card = Theme.column(this);
        card.setBackground(Theme.box(Theme.color(Theme.PANEL), Theme.dp(this, 16f),
                Math.max(1, Theme.dp(this, 0.6f)), Theme.color(Theme.LINE)));
        Theme.margin(card, this, 0f, 4f, 0f, 14f);
        card.addView(pickRow("من", true));
        View divider = new View(this);
        divider.setBackgroundColor(Theme.color(Theme.LINE));
        card.addView(divider, Theme.lp(-1, Math.max(1, Theme.dp(this, 0.6f))));
        card.addView(pickRow("إلى", false));
        root.addView(card);
    }

    private View pickRow(String label, final boolean isFrom) {
        LinearLayout row = Theme.row(this);
        Theme.pad(row, this, 16f, 15f, 16f, 15f);
        row.addView(Theme.tv(this, label, 12f, Theme.MUTED, 500), Theme.lp(Theme.dp(this, 32f), -2));
        TextView value = Theme.tv(this, "اختار المحطة", 15f, Theme.MUTED, 400);
        if (isFrom) {
            fromValue = value;
        } else {
            toValue = value;
        }
        row.addView(value, Theme.lpm(0, -2, 1f));
        row.addView(Theme.tv(this, "‹", 14f, Theme.MUTED, 400));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                pick(isFrom);
            }
        });
        return row;
    }

    private void pick(final boolean isFrom) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout column = Theme.column(this);
        column.setBackground(Theme.fill(Theme.color(Theme.PANEL), Theme.dp(this, 20f)));
        Theme.pad(column, this, 16f, 16f, 16f, 16f);
        LinearLayout header = Theme.row(this);
        header.addView(Theme.tv(this, isFrom ? "محطة القيام" : "محطة الوصول", 16f, Theme.TEXT, 700),
                Theme.lpm(0, -2, 1f));
        TextView cancel = Theme.tv(this, "إلغاء", 14f, Theme.GOLD, 700);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                dialog.dismiss();
            }
        });
        header.addView(cancel);
        column.addView(header);

        final EditText search = new EditText(this);
        search.setHint("اكتب اسم المحطة");
        search.setTextSize(14.5f);
        search.setTypeface(Theme.face(400));
        search.setTextColor(Theme.color(Theme.TEXT));
        search.setHintTextColor(Theme.color(Theme.MUTED));
        search.setBackground(Theme.box(Theme.color(Theme.PANEL2), Theme.dp(this, 12f),
                Math.max(1, Theme.dp(this, 0.6f)), Theme.color(Theme.LINE)));
        search.setSingleLine(true);
        search.setPadding(Theme.dp(this, 14f), Theme.dp(this, 10f), Theme.dp(this, 14f), Theme.dp(this, 10f));
        Theme.margin(search, this, 0f, 12f, 0f, 8f);
        column.addView(search);

        ScrollView scroll = new ScrollView(this);
        final LinearLayout list = Theme.column(this);
        scroll.addView(list);
        column.addView(scroll, Theme.lpm(-1, 0, 1f));

        final Runnable rebuild = new Runnable() {
            @Override
            public void run() {
                String query = Fmt.norm(search.getText().toString());
                list.removeAllViews();
                for (final String station : store.stations) {
                    if (query.length() > 0 && !Fmt.nameHit(station, query)) continue;
                    TextView item = Theme.tv(WidgetConfig.this, Fmt.disp(station), 15f, Theme.TEXT, 500);
                    item.setGravity(android.view.Gravity.CENTER_VERTICAL);
                    Theme.pad(item, WidgetConfig.this, 10f, 13f, 10f, 13f);
                    item.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View view) {
                            if (isFrom) {
                                from = station;
                                fromValue.setText(Fmt.disp(station));
                                fromValue.setTextColor(Theme.color(Theme.TEXT));
                            } else {
                                to = station;
                                toValue.setText(Fmt.disp(station));
                                toValue.setTextColor(Theme.color(Theme.TEXT));
                            }
                            dialog.dismiss();
                            if (from.length() > 0 && to.length() > 0) save();
                        }
                    });
                    list.addView(item);
                }
            }
        };
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                rebuild.run();
            }
        });
        rebuild.run();
        dialog.setContentView(column);
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(Theme.fill(0, 0));
            dialog.getWindow().setLayout(-1, (int) (getResources().getDisplayMetrics().heightPixels * 0.8d));
        }
    }

    private void save() {
        WidgetBase.trip(this, widgetId, from, to);
        WidgetBase.refreshAll(this);
        Intent result = new Intent();
        result.putExtra("appWidgetId", widgetId);
        setResult(RESULT_OK, result);
        finish();
    }
}
