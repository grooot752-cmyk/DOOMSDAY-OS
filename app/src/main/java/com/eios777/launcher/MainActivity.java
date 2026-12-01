package com.eios777.launcher;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int SPEECH_REQUEST = 702;
    private final int WHITE = 0xFFF3F8FF;
    private final int MUTED = 0xFF9DB4D1;
    private final int CYAN = 0xFF62D9FF;
    private LinearLayout page;
    private EditText prompt;
    private boolean torchOn;
    private float gestureStartY;
    private float gestureStartX;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF07111F);
        getWindow().setNavigationBarColor(0xFF050A14);
        routeIntent(getIntent());
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        routeIntent(intent);
    }


    private void routeIntent(Intent intent) {
        String pageName = intent == null ? null : intent.getStringExtra("dooomsday_page");
        if ("panel".equals(pageName) || "control".equals(pageName)) {
            startActivity(new Intent(this, PanelActivity.class));
        } else if ("assistant".equals(pageName)) {
            assistant();
        } else {
            home();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        android.content.SharedPreferences p = getSharedPreferences("dooomsday_settings", MODE_PRIVATE);
        if (p.getBoolean("edge_enabled", false)
                && android.os.Build.VERSION.SDK_INT >= 23
                && Settings.canDrawOverlays(this)) {
            startEdgeService();
        }
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            gestureStartY = event.getY();
            gestureStartX = event.getX();
        } else if (event.getAction() == MotionEvent.ACTION_UP) {
            float dy = event.getY() - gestureStartY;
            float dx = Math.abs(event.getX() - gestureStartX);
            if (gestureStartY <= dp(42) && dy >= dp(70)
                    && dx < getResources().getDisplayMetrics().widthPixels * 0.8f) {
                startActivity(new Intent(this, PanelActivity.class));
                return true;
            }
        }
        return super.dispatchTouchEvent(event);
    }

    private void startEdgeService() {
        Intent service = new Intent(this, EdgeGestureService.class);
        if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(service);
        else startService(service);
    }

    private void enableTopGesture() {
        getSharedPreferences("dooomsday_settings", MODE_PRIVATE).edit()
                .putBoolean("edge_enabled", true).apply();
        if (android.os.Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            Intent permission = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:" + getPackageName()));
            startActivity(permission);
            Toast.makeText(this, "Allow DOOOMSDAY OS to display over other apps, then return here.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        startEdgeService();
        Toast.makeText(this, "Top swipe panel enabled. A small gesture strip will appear below the status bar.",
                Toast.LENGTH_LONG).show();
    }

    private void disableTopGesture() {
        getSharedPreferences("dooomsday_settings", MODE_PRIVATE).edit()
                .putBoolean("edge_enabled", false).apply();
        stopService(new Intent(this, EdgeGestureService.class));
        Toast.makeText(this, "Top swipe panel disabled.", Toast.LENGTH_SHORT).show();
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private TextView centered(String value, int size, int color, boolean bold) {
        TextView t = text(value, size, color, bold);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private GradientDrawable gradient(int first, int second, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{first, second});
        d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private TextView button(String label, Runnable action) {
        TextView b = centered(label, 13, WHITE, true);
        b.setPadding(dp(10), dp(8), dp(10), dp(8));
        b.setBackground(gradient(0xFF245A87, 0xFF102D4D, 0x995CCFFF, 17));
        b.setOnClickListener(v -> {
            if (getSharedPreferences("dooomsday_settings", MODE_PRIVATE)
                    .getBoolean("haptics", true)) {
                v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
            }
            if (getSharedPreferences("dooomsday_settings", MODE_PRIVATE)
                    .getBoolean("animations", true)) {
                b.animate().scaleX(1.04f).scaleY(1.04f).setDuration(100)
                        .withEndAction(() -> b.animate().scaleX(1f).scaleY(1f)
                                .setDuration(140).start()).start();
            }
            action.run();
        });
        return b;
    }

    private void initPage(String title) {
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(18), dp(18), dp(20));
        page.setBackground(gradient(0xFF102943, 0xFF050B17, 0, 0));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(page);
        setContentView(scroll);
        page.addView(text(title, 26, WHITE, true),
                new LinearLayout.LayoutParams(-1, dp(46)));
    }

    private void gap(int height) {
        View v = new View(this);
        page.addView(v, new LinearLayout.LayoutParams(1, dp(height)));
    }

    private void addButton(String label, Runnable action) {
        TextView b = button(label, action);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(48));
        p.bottomMargin = dp(9);
        page.addView(b, p);
    }

    private LinearLayout panel() {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(dp(14), dp(12), dp(14), dp(12));
        p.setBackground(gradient(0xDD1E4467, 0xDD10223A, 0x775ACBFF, 19));
        return p;
    }

    private void animatePage() {
        if (!getSharedPreferences("dooomsday_settings", MODE_PRIVATE)
                .getBoolean("animations", true)) {
            page.setAlpha(1f);
            page.setTranslationY(0f);
            return;
        }
        page.setAlpha(0f);
        page.setTranslationY(dp(18));
        page.animate().alpha(1f).translationY(0f).setDuration(380).start();
    }

    private void home() {
        initPage("DOOOMSDAY OS");
        TextView flow = centered("●  LIVING FLOW  ●", 10, CYAN, true);
        flow.setBackground(gradient(0x4426A9E6, 0x2226A9E6, 0x6658CFFF, 20));
        page.addView(flow, new LinearLayout.LayoutParams(-1, dp(30)));
        gap(18);

        TextView island = centered("●   DOOOMSDAY OS   ●", 11, CYAN, true);
        island.setBackground(gradient(0xFF02060D, 0xFF07111E, 0x8865CEFF, 24));
        island.setOnClickListener(v -> assistant());
        LinearLayout.LayoutParams islandParams = new LinearLayout.LayoutParams(dp(178), dp(36));
        islandParams.gravity = Gravity.CENTER_HORIZONTAL;
        page.addView(island, islandParams);
        if (getSharedPreferences("dooomsday_settings", MODE_PRIVATE)
                .getBoolean("animations", true)) {
            island.animate().scaleX(1.04f).scaleY(1.04f).setDuration(700)
                    .withEndAction(() -> island.animate().scaleX(1f).scaleY(1f)
                            .setDuration(700).start()).start();
        }
        gap(18);
        String time = new SimpleDateFormat("h:mm", Locale.getDefault()).format(new Date());
        page.addView(centered(time, 54, WHITE, false),
                new LinearLayout.LayoutParams(-1, dp(68)));
        page.addView(centered(new SimpleDateFormat("EEEE, d MMMM",
                Locale.getDefault()).format(new Date()), 14, MUTED, false),
                new LinearLayout.LayoutParams(-1, dp(28)));
        gap(18);

        LinearLayout shortcuts = new LinearLayout(this);
        shortcuts.setOrientation(LinearLayout.HORIZONTAL);
        addShortcut(shortcuts, "CONTROL + ALERTS", () -> openUnifiedPanel());
        addShortcut(shortcuts, "NOTIFICATIONS", () -> openUnifiedPanel());
        addShortcut(shortcuts, "DOOOMSDAY AI", () -> assistant());
        page.addView(shortcuts, new LinearLayout.LayoutParams(-1, dp(66)));

        gap(16);
        LinearLayout smart = panel();
        smart.addView(text("SMART SPACE", 11, CYAN, true));
        smart.addView(text("Your day, apps and alerts in one place.", 16, WHITE, true));
        smart.addView(text("Glass panels  •  Adaptive motion  •  Voice + text",
                11, MUTED, false));
        Intent batteryIntent = registerReceiver(null, new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int batteryLevel = 0;
        if (batteryIntent != null) {
            int level = batteryIntent.getIntExtra("level", -1);
            int scale = batteryIntent.getIntExtra("scale", -1);
            if (level >= 0 && scale > 0) batteryLevel = Math.round(level * 100f / scale);
        }
        smart.addView(text("Battery  " + batteryLevel + "%  •  Light visuals for 2 GB RAM",
                10, CYAN, false));
        page.addView(smart, new LinearLayout.LayoutParams(-1, dp(112)));

        gap(17);
        page.addView(text("YOUR APPS", 16, WHITE, true),
                new LinearLayout.LayoutParams(-1, dp(28)));
        page.addView(text("Tap an icon to open an installed app", 11, MUTED, false),
                new LinearLayout.LayoutParams(-1, dp(23)));

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> apps = new ArrayList<>();
        for (ApplicationInfo ai : pm.getInstalledApplications(0)) {
            if (pm.getLaunchIntentForPackage(ai.packageName) != null
                    && !ai.packageName.equals(getPackageName())) apps.add(ai);
        }
        Collections.sort(apps, (a, b) -> pm.getApplicationLabel(a).toString()
                .compareToIgnoreCase(pm.getApplicationLabel(b).toString()));
        for (int i = 0; i < Math.min(24, apps.size()); i++) {
            ApplicationInfo ai = apps.get(i);
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(3), dp(5), dp(3), dp(4));
            item.setBackground(gradient(0x44224A70, 0x33204466, 0x3359BFFF, 14));
            ImageView icon = new ImageView(this);
            try { icon.setImageDrawable(pm.getApplicationIcon(ai)); }
            catch (Exception ignored) { }
            item.addView(icon, new LinearLayout.LayoutParams(dp(34), dp(34)));
            TextView name = centered(pm.getApplicationLabel(ai).toString(), 9, WHITE, false);
            name.setMaxLines(1);
            item.addView(name, new LinearLayout.LayoutParams(-1, dp(22)));
            item.setOnClickListener(v -> {
                Intent launch = pm.getLaunchIntentForPackage(ai.packageName);
                if (launch != null) startActivity(launch);
            });
            GridLayout.LayoutParams cell = new GridLayout.LayoutParams();
            cell.width = 0;
            cell.height = dp(68);
            cell.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            cell.setMargins(dp(3), dp(3), dp(3), dp(3));
            grid.addView(item, cell);
        }
        page.addView(grid, new LinearLayout.LayoutParams(-1, -2));
        gap(13);
        addButton("APP LIBRARY  •  SEARCH ALL APPS", () ->
                startActivity(new Intent(this, AppDrawerActivity.class)));
        addButton("⚙  DOOOMSDAY SETTINGS", () -> settings());
        animatePage();
    }

    private void addShortcut(LinearLayout row, String label, Runnable action) {
        TextView b = centered(label, 10, WHITE, true);
        b.setBackground(gradient(0xFF235783, 0xFF102C49, 0x9956BFFF, 15));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(64), 1f);
        p.setMargins(dp(3), 0, dp(3), 0);
        row.addView(b, p);
        b.setOnClickListener(v -> action.run());
    }

    private void control() {
        initPage("Control Centre");
        gap(7);
        page.addView(text("Quick controls", 12, CYAN, true));
        gap(10);
        addButton("Wi-Fi  •  Toggle", () -> toggleWifi());
        addButton("Bluetooth  •  Toggle", () -> toggleBluetooth());
        addButton("Flashlight  •  Toggle", () -> toggleTorch());
        addButton("Airplane mode  •  Android settings",
                () -> open(Settings.ACTION_AIRPLANE_MODE_SETTINGS));
        addButton("Mobile network settings",
                () -> open(Settings.ACTION_DATA_ROAMING_SETTINGS));
        addButton("Do Not Disturb settings",
                () -> open(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));

        gap(14);
        page.addView(text("PANEL BRIGHTNESS", 12, CYAN, true));
        SeekBar brightness = new SeekBar(this);
        brightness.setMax(255);
        brightness.setProgress(180);
        page.addView(brightness);
        brightness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean user) {
                android.view.WindowManager.LayoutParams p = getWindow().getAttributes();
                p.screenBrightness = Math.max(15, value) / 255f;
                getWindow().setAttributes(p);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });

        gap(12);
        page.addView(text("MEDIA VOLUME", 12, CYAN, true));
        AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        SeekBar volume = new SeekBar(this);
        volume.setMax(audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        volume.setProgress(audio.getStreamVolume(AudioManager.STREAM_MUSIC));
        page.addView(volume);
        volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean user) {
                if (user) audio.setStreamVolume(AudioManager.STREAM_MUSIC, value, 0);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });
        gap(12);
        addButton("Open Android Settings", () -> open(Settings.ACTION_SETTINGS));
        addButton("← Home", () -> home());
        animatePage();
    }

    private void toggleWifi() {
        try {
            WifiManager wifi = (WifiManager) getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            if (!wifi.setWifiEnabled(!wifi.isWifiEnabled())) open(Settings.ACTION_WIFI_SETTINGS);
        } catch (Exception e) {
            open(Settings.ACTION_WIFI_SETTINGS);
        }
    }

    private void toggleBluetooth() {
        try {
            BluetoothAdapter bluetooth = BluetoothAdapter.getDefaultAdapter();
            if (bluetooth == null) {
                toast("Bluetooth unavailable");
                return;
            }
            boolean ok = bluetooth.isEnabled() ? bluetooth.disable() : bluetooth.enable();
            if (!ok) open(Settings.ACTION_BLUETOOTH_SETTINGS);
        } catch (Exception e) {
            open(Settings.ACTION_BLUETOOTH_SETTINGS);
        }
    }

    private void toggleTorch() {
        if (android.os.Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, 73);
            return;
        }
        try {
            CameraManager camera = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            String[] ids = camera.getCameraIdList();
            if (ids.length == 0) throw new Exception("No camera");
            camera.setTorchMode(ids[0], !torchOn);
            torchOn = !torchOn;
        } catch (Exception e) {
            toast("Torch not available");
        }
    }

    private void notifications() {
        initPage("Notifications");
        gap(4);
        addButton("Enable notification access",
                () -> open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        page.addView(text("Recent notification history stored locally on this phone",
                11, MUTED, false));
        android.content.SharedPreferences prefs =
                getSharedPreferences("eios_notifications", MODE_PRIVATE);
        boolean found = false;
        for (int i = 0; i < 20; i++) {
            String raw = prefs.getString("n" + i, null);
            if (raw == null) continue;
            try {
                JSONObject item = new JSONObject(raw);
                LinearLayout card = panel();
                card.addView(text(item.optString("title", "Notification"),
                        14, WHITE, true));
                card.addView(text(item.optString("body", ""), 12, MUTED, false));
                card.addView(text(item.optString("package", ""), 9, CYAN, false));
                LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
                cp.bottomMargin = dp(8);
                page.addView(card, cp);
                found = true;
            } catch (Exception ignored) { }
        }
        if (!found) {
            gap(16);
            page.addView(text("No notifications captured yet. Grant Notification Access above, then return here.",
                    13, MUTED, false));
        }
        gap(10);
        addButton("← Home", () -> home());
        animatePage();
    }

    private void assistant() {
        initPage("DOOOMSDAY AI");
        gap(4);
        TextView orb = centered("✦", 52, CYAN, true);
        orb.setBackground(gradient(0xFF245B91, 0xFF0B1A32, 0xAA64D8FF, 100));
        page.addView(orb, new LinearLayout.LayoutParams(-1, dp(110)));
        if (getSharedPreferences("dooomsday_settings", MODE_PRIVATE)
                .getBoolean("animations", true)) {
            orb.animate().scaleX(1.035f).scaleY(1.035f).setDuration(600)
                    .withEndAction(() -> orb.animate().scaleX(1f).scaleY(1f)
                            .setDuration(600).start()).start();
        }
        gap(16);
        page.addView(text("Ask, write or dictate", 16, WHITE, true));
        prompt = new EditText(this);
        prompt.setTextColor(WHITE);
        prompt.setHintTextColor(MUTED);
        prompt.setHint("Type your question…");
        prompt.setMinLines(4);
        prompt.setGravity(Gravity.TOP);
        prompt.setPadding(dp(12), dp(12), dp(12), dp(12));
        prompt.setBackground(gradient(0xDD132844, 0xDD0B1A2E, 0x8858BFFF, 16));
        page.addView(prompt, new LinearLayout.LayoutParams(-1, dp(135)));
        gap(10);
        addButton("🎙  Speak", () -> speak());
        addButton("Send to Gemini / another AI app", () -> shareAI());
        page.addView(text("DOOOMSDAY OS provides voice input and the interface. An installed AI service, internet connection and sign-in may be required for actual AI answers.",
                11, MUTED, false));
        gap(8);
        addButton("← Home", () -> home());
        animatePage();
    }

    private void speak() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        try {
            startActivityForResult(intent, SPEECH_REQUEST);
        } catch (ActivityNotFoundException e) {
            toast("No speech recognition app installed");
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == SPEECH_REQUEST && result == RESULT_OK && data != null && prompt != null) {
            ArrayList<String> results =
                    data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) prompt.setText(results.get(0));
        }
    }

    private void shareAI() {
        String value = prompt == null ? "" : prompt.getText().toString().trim();
        if (value.isEmpty()) {
            toast("Enter or speak a question first");
            return;
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, value);
        startActivity(Intent.createChooser(send, "Continue with Gemini or another AI app"));
    }

    private void settings() {
        initPage("DOOOMSDAY Settings");
        gap(5);
        addSettingSwitch("Fluid animations", "animations", true);
        addSettingSwitch("Touch feedback", "haptics", true);
        addSettingSwitch("Luminous glass panels", "glass", true);
        gap(12);
        page.addView(text("GLASS INTENSITY", 12, CYAN, true));
        SeekBar intensity = new SeekBar(this);
        intensity.setMax(100);
        intensity.setProgress(getSharedPreferences("dooomsday_settings", MODE_PRIVATE)
                .getInt("glass_level", 68));
        page.addView(intensity);
        intensity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean user) {
                getSharedPreferences("dooomsday_settings", MODE_PRIVATE).edit()
                        .putInt("glass_level", value).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });
        gap(12);
        addButton("Enable top swipe panel across apps", () -> enableTopGesture());
        addButton("Disable top swipe panel", () -> disableTopGesture());
        addButton("Notification access",
                () -> open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        addButton("Display settings", () -> open(Settings.ACTION_DISPLAY_SETTINGS));
        page.addView(text("The thin gesture strip opens DOOOMSDAY Control + Notifications over other apps. Vivo's protected status-bar shade and secure lock screen remain available; a normal APK cannot disable them.",
                11, MUTED, false));
        gap(10);
        addButton("← Home", () -> home());
        animatePage();
    }

    private void addSettingSwitch(String label, String key, boolean defaultValue) {
        Switch sw = new Switch(this);
        sw.setText(label);
        sw.setTextColor(WHITE);
        sw.setChecked(getSharedPreferences("dooomsday_settings", MODE_PRIVATE)
                .getBoolean(key, defaultValue));
        sw.setOnCheckedChangeListener((button, checked) ->
                getSharedPreferences("dooomsday_settings", MODE_PRIVATE).edit()
                        .putBoolean(key, checked).apply());
        page.addView(sw, new LinearLayout.LayoutParams(-1, dp(54)));
    }

    private void openUnifiedPanel() {
        startActivity(new Intent(this, PanelActivity.class));
    }

    private void open(String action) {
        try {
            startActivity(new Intent(action));
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override public void onBackPressed() {
        home();
    }
}
