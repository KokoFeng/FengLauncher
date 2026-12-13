package com.feng.launcher;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.hardware.camera2.*;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    static class App { String label, key; ComponentName cn; Drawable icon; }

    private final List<App> apps = new ArrayList<>();
    private SharedPreferences prefs;
    private HorizontalScrollView pager;
    private float downX, downY;
    private boolean torch, swiped;
    private int width;

    private final BroadcastReceiver packages = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) { reload(); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("home", MODE_PRIVATE);
        getWindow().setBackgroundDrawable(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF0B1A4A, 0xFF5B3FA8, 0xFFE0709A, 0xFFF5B267}));
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED);
        f.addDataScheme("package");
        registerReceiver(packages, f);
        reload();
    }

    @Override protected void onDestroy() { unregisterReceiver(packages); super.onDestroy(); }
    @Override public void onBackPressed() { if (pager != null) pager.smoothScrollTo(0, 0); }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); onBackPressed(); }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private GradientDrawable glass(int color, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        g.setStroke(dp(1), 0x55FFFFFF);
        return g;
    }

    private void reload() {
        PackageManager pm = getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        apps.clear();
        for (ResolveInfo r : pm.queryIntentActivities(q, 0)) {
            if (r.activityInfo.packageName.equals(getPackageName())) continue;
            App a = new App();
            a.cn = new ComponentName(r.activityInfo.packageName, r.activityInfo.name);
            a.key = a.cn.flattenToString();
            a.label = r.loadLabel(pm).toString();
            a.icon = new BitmapDrawable(getResources(), IconFactory.make(dp(60), a.cn.getPackageName(), a.label));
            apps.add(a);
        }
        Collections.sort(apps, (x, y) -> x.label.compareToIgnoreCase(y.label));
        build();
    }

    private Set<String> set(String k) { return new HashSet<>(prefs.getStringSet(k, new HashSet<>())); }

    private void toggle(String k, String v) {
        Set<String> s = set(k);
        if (!s.remove(v)) s.add(v);
        prefs.edit().putStringSet(k, s).apply();
        build();
    }

    private View icon(final App a, boolean label) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView img = new ImageView(this);
        img.setImageDrawable(a.icon);
        box.addView(img, dp(60), dp(60));
        if (label) {
            TextView t = text(a.label, 12);
            t.setSingleLine();
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER);
            box.addView(t, -1, -2);
        }
        box.setOnClickListener(v -> open(a));
        box.setOnLongClickListener(v -> { menu(a, v); return true; });
        return box;
    }

    private TextView text(String s, float size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setShadowLayer(4, 0, 1, 0x66000000);
        return t;
    }

    private void start(Intent i) {
        try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        catch (Exception e) { Toast.makeText(this, "Tidak bisa dibuka", Toast.LENGTH_SHORT).show(); }
    }

    private void open(App a) {
        start(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(a.cn));
    }

    private void menu(final App a, View v) {
        v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        PopupMenu m = new PopupMenu(this, v);
        String[] items = {"Buka", set("dock").contains(a.key) ? "Lepas dari Dock" : "Taruh di Dock",
                "Sembunyikan", "Tampilkan semua", "Info aplikasi", "Hapus aplikasi"};
        for (int i = 0; i < items.length; i++) m.getMenu().add(0, i, i, items[i]);
        m.setOnMenuItemClickListener(it -> {
            Uri u = Uri.parse("package:" + a.cn.getPackageName());
            switch (it.getItemId()) {
                case 0: open(a); break;
                case 1:
                    if (!set("dock").contains(a.key) && set("dock").size() >= 4)
                        Toast.makeText(this, "Dock penuh (maks 4)", Toast.LENGTH_SHORT).show();
                    else toggle("dock", a.key);
                    break;
                case 2: toggle("hidden", a.key); break;
                case 3: prefs.edit().remove("hidden").apply(); build(); break;
                case 4: start(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, u)); break;
                case 5: start(new Intent(Intent.ACTION_DELETE, u)); break;
            }
            return true;
        });
        m.show();
    }

    private void build() {
        width = getResources().getDisplayMetrics().widthPixels;
        int height = getResources().getDisplayMetrics().heightPixels;
        Set<String> dockKeys = set("dock"), hidden = set("hidden");
        List<App> home = new ArrayList<>(), dock = new ArrayList<>();
        for (App a : apps) {
            if (dockKeys.contains(a.key)) dock.add(a);
            else if (!hidden.contains(a.key)) home.add(a);
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);

        TextClock clock = new TextClock(this);
        clock.setFormat24Hour("HH:mm");
        clock.setFormat12Hour("h:mm");
        clock.setTextSize(56);
        clock.setTextColor(Color.WHITE);
        clock.setGravity(Gravity.CENTER);
        root.addView(clock, -1, -2);

        final LinearLayout pages = new LinearLayout(this);
        int rows = Math.max(2, (height - dp(330)) / dp(96));
        int per = rows * 4;
        for (int start = 0; start < home.size(); start += per) {
            GridLayout grid = new GridLayout(this);
            grid.setColumnCount(4);
            grid.setPadding(dp(8), dp(8), dp(8), 0);
            for (int i = start; i < Math.min(start + per, home.size()); i++) {
                GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
                lp.width = (width - dp(16)) / 4;
                lp.height = dp(96);
                grid.addView(icon(home.get(i), true), lp);
            }
            pages.addView(grid, width, -1);
        }
        pager = new HorizontalScrollView(this);
        pager.setHorizontalScrollBarEnabled(false);
        pager.addView(pages);
        pager.setOnTouchListener((v, e) -> {
            if (e.getAction() != MotionEvent.ACTION_UP) return false;
            int page = Math.round(pager.getScrollX() / (float) width);
            float dx = e.getRawX() - downX;
            int from = Math.round((pager.getScrollX() + dx) / width);
            if (Math.abs(dx) > dp(50)) page = from + (dx < 0 ? 1 : -1);
            final int target = page * width;
            pager.post(() -> pager.smoothScrollTo(target, 0));
            return false;
        });
        root.addView(pager, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView search = text("Cari", 14);
        search.setPadding(dp(22), dp(6), dp(22), dp(6));
        search.setBackground(glass(0x33FFFFFF, 20));
        search.setOnClickListener(v -> search());
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2);
        sp.gravity = Gravity.CENTER_HORIZONTAL;
        sp.bottomMargin = dp(10);
        root.addView(search, sp);

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER);
        bar.setBackground(glass(0x40FFFFFF, 32));
        for (App a : dock) bar.addView(icon(a, false), new LinearLayout.LayoutParams(0, -2, 1));
        if (dock.isEmpty()) bar.addView(text("Tahan ikon → Taruh di Dock", 13));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(88));
        bp.setMargins(dp(12), 0, dp(12), dp(12));
        root.addView(bar, bp);
        setContentView(root);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            downX = e.getRawX(); downY = e.getRawY(); swiped = false;
        } else if (e.getAction() == MotionEvent.ACTION_MOVE && !swiped) {
            float dy = e.getRawY() - downY;
            if (dy > dp(90) && dy > 2 * Math.abs(e.getRawX() - downX)) {
                swiped = true;
                MotionEvent cancel = MotionEvent.obtain(e);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);
                cancel.recycle();
                if (downX > width / 2f) controlCenter(); else search();
            }
        }
        return swiped || super.dispatchTouchEvent(e);
    }

    private Dialog sheet(View content, int gravity) {
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setContentView(content);
        Window w = d.getWindow();
        w.setBackgroundDrawable(glass(0xE6202438, 30));
        w.setGravity(gravity);
        d.show();
        w.setLayout(width - dp(24), -2);
        content.setAlpha(0);
        content.setTranslationY(-dp(30));
        content.animate().alpha(1).translationY(0).setDuration(220).setInterpolator(new DecelerateInterpolator());
        return d;
    }

    private void search() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(12), dp(16), dp(12));
        final EditText in = new EditText(this);
        in.setHint("Cari aplikasi");
        in.setSingleLine();
        in.setTextColor(Color.WHITE);
        in.setHintTextColor(0x99FFFFFF);
        final List<App> found = new ArrayList<>(apps);
        final ArrayAdapter<String> ad = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        for (App a : found) ad.add(a.label);
        ListView list = new ListView(this);
        list.setAdapter(ad);
        box.addView(in, -1, -2);
        box.addView(list, -1, dp(320));
        final Dialog d = sheet(box, Gravity.TOP);
        list.setOnItemClickListener((p, v, i, id) -> { d.dismiss(); open(found.get(i)); });
        in.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                String q = s.toString().toLowerCase();
                found.clear();
                ad.clear();
                for (App x : apps) if (x.label.toLowerCase().contains(q)) { found.add(x); ad.add(x.label); }
            }
        });
    }

    private void controlCenter() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(14), dp(14), dp(14));
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(2);
        tile(grid, "Wi-Fi", v -> start(new Intent(Settings.ACTION_WIFI_SETTINGS)));
        tile(grid, "Bluetooth", v -> start(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
        tile(grid, "Senter", v -> flashlight());
        tile(grid, "Kecerahan", v -> start(new Intent(Settings.ACTION_DISPLAY_SETTINGS)));
        box.addView(grid);
        box.addView(text("Volume", 13));
        final AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        SeekBar vol = new SeekBar(this);
        vol.setMax(am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        vol.setProgress(am.getStreamVolume(AudioManager.STREAM_MUSIC));
        vol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
            public void onProgressChanged(SeekBar s, int p, boolean user) {
                if (user) am.setStreamVolume(AudioManager.STREAM_MUSIC, p, 0);
            }
        });
        box.addView(vol, -1, dp(48));
        sheet(box, Gravity.TOP);
    }

    private void tile(GridLayout g, String name, View.OnClickListener l) {
        TextView t = text(name, 15);
        t.setGravity(Gravity.CENTER);
        t.setBackground(glass(0x33FFFFFF, 22));
        t.setOnClickListener(l);
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = (width - dp(84)) / 2;
        lp.height = dp(72);
        lp.setMargins(dp(5), dp(5), dp(5), dp(5));
        g.addView(t, lp);
    }

    private void flashlight() {
        if (Build.VERSION.SDK_INT < 23) return;
        try {
            CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
            for (String id : cm.getCameraIdList()) {
                if (Boolean.TRUE.equals(cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                    torch = !torch;
                    cm.setTorchMode(id, torch);
                    return;
                }
            }
        } catch (Exception e) {
            Toast.makeText(this, "Senter tidak tersedia", Toast.LENGTH_SHORT).show();
        }
    }
}
