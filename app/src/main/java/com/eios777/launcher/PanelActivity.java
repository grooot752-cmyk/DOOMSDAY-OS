package com.eios777.launcher;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import org.json.JSONObject;

public class PanelActivity extends Activity {
    private final int WHITE = 0xFFF3F8FF;
    private final int MUTED = 0xFF9DB4D1;
    private final int CYAN = 0xFF62D9FF;
    private LinearLayout content;
    private boolean torchOn;
    private SeekBar brightnessBar;

    private int dp(float n) {
        return (int)(n * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable glass(int a, int b, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{a,b});
        d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER_VERTICAL);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return v;
    }

    private TextView centered(String text, int size, int color, boolean bold) {
        TextView v = label(text,size,color,bold);
        v.setGravity(Gravity.CENTER);
        return v;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF071323);
        getWindow().setNavigationBarColor(0xFF050A14);
        getWindow().getDecorView().setSystemUiVisibility(0);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(glass(0xFF102D49,0xFF050B17,0,0));
        root.setPadding(dp(16),dp(12),dp(16),dp(18));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = label("DOOOMSDAY OS",20,WHITE,true);
        top.addView(title,new LinearLayout.LayoutParams(0,dp(38),1));
        TextView close = centered("✕",18,WHITE,true);
        close.setBackground(glass(0x442C6793,0x222C6793,0x665CCBFF,30));
        top.addView(close,new LinearLayout.LayoutParams(dp(40),dp(40)));
        close.setOnClickListener(v -> finish());
        root.addView(top);

        TextView sub = label("UNIFIED CONTROL  •  NOTIFICATIONS",10,CYAN,true);
        root.addView(sub,new LinearLayout.LayoutParams(-1,dp(24)));

        ScrollView scroller = new ScrollView(this);
        scroller.setFillViewport(false);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroller.addView(content);
        root.addView(scroller,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);

        buildPanel();
        content.setAlpha(0f);
        content.setTranslationY(dp(16));
        content.animate().alpha(1f).translationY(0).setDuration(280).start();
    }

    private void buildPanel() {
        content.removeAllViews();
        LinearLayout status = card();
        status.addView(label("QUICK ACCESS",10,CYAN,true));
        TextView time = label(new java.text.SimpleDateFormat("EEE, d MMM  •  h:mm a",
                java.util.Locale.getDefault()).format(new java.util.Date()),16,WHITE,true);
        status.addView(time,new LinearLayout.LayoutParams(-1,dp(34)));
        status.addView(label("One panel for your controls and recent alerts",11,MUTED,false));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1,dp(92));
        sp.bottomMargin=dp(12);
        content.addView(status,sp);

        addSection("CONNECTIVITY");
        addTileRows();

        addSection("DISPLAY & SOUND");
        TextView brightTitle=label("Brightness",13,WHITE,true);
        content.addView(brightTitle,new LinearLayout.LayoutParams(-1,dp(28)));
        TextView brightnessPermission = smallAction("Allow system brightness control");
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1,dp(36));
        bp.bottomMargin = dp(4);
        content.addView(brightnessPermission,bp);
        brightnessPermission.setOnClickListener(v -> {
            try {
                Intent permission = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        android.net.Uri.parse("package:" + getPackageName()));
                startActivity(permission);
            } catch(Exception ignored) { open(Settings.ACTION_DISPLAY_SETTINGS); }
        });

        brightnessBar = new SeekBar(this);
        brightnessBar.setMax(255);
        brightnessBar.setProgress(readSystemBrightness());
        content.addView(brightnessBar,new LinearLayout.LayoutParams(-1,dp(38)));
        brightnessBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar,int value,boolean user) {
                if (!user) return;
                if (android.provider.Settings.System.canWrite(PanelActivity.this)) {
                    try {
                        android.provider.Settings.System.putInt(getContentResolver(),
                                android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE,
                                android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                        android.provider.Settings.System.putInt(getContentResolver(),
                                android.provider.Settings.System.SCREEN_BRIGHTNESS, value);
                    } catch(Exception e) { toast("System brightness permission is required"); }
                } else {
                    android.view.WindowManager.LayoutParams p=getWindow().getAttributes();
                    p.screenBrightness=Math.max(15,value)/255f;
                    getWindow().setAttributes(p);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });

        TextView volumeTitle=label("Media volume",13,WHITE,true);
        content.addView(volumeTitle,new LinearLayout.LayoutParams(-1,dp(28)));
        AudioManager audio=(AudioManager)getSystemService(AUDIO_SERVICE);
        SeekBar volume=new SeekBar(this);
        volume.setMax(audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        volume.setProgress(audio.getStreamVolume(AudioManager.STREAM_MUSIC));
        content.addView(volume,new LinearLayout.LayoutParams(-1,dp(38)));
        volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar,int value,boolean user) {
                if(user) audio.setStreamVolume(AudioManager.STREAM_MUSIC,value,0);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });

        addSection("RECENT NOTIFICATIONS");
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        TextView access = smallAction("Notification access");
        TextView clear = smallAction("Clear history");
        actions.addView(access,new LinearLayout.LayoutParams(0,dp(38),1));
        View gap=new View(this);
        actions.addView(gap,new LinearLayout.LayoutParams(dp(8),1));
        actions.addView(clear,new LinearLayout.LayoutParams(0,dp(38),1));
        LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,dp(38));
        ap.bottomMargin=dp(9);
        content.addView(actions,ap);
        access.setOnClickListener(v -> open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        clear.setOnClickListener(v -> {
            getSharedPreferences("eios_notifications",MODE_PRIVATE).edit().clear().apply();
            buildPanel();
        });

        android.content.SharedPreferences prefs=getSharedPreferences("eios_notifications",MODE_PRIVATE);
        boolean found=false;
        for(int i=0;i<20;i++) {
            String raw=prefs.getString("n"+i,null);
            if(raw==null) continue;
            try {
                JSONObject item=new JSONObject(raw);
                String title=item.optString("title","Notification");
                String body=item.optString("body","");
                String pkg=item.optString("package","");
                LinearLayout alert=card();
                TextView app=label(pkg,9,CYAN,false);
                alert.addView(app,new LinearLayout.LayoutParams(-1,dp(18)));
                alert.addView(label(title,14,WHITE,true),new LinearLayout.LayoutParams(-1,dp(26)));
                TextView bodyView=label(body,12,MUTED,false);
                bodyView.setMaxLines(3);
                alert.addView(bodyView,new LinearLayout.LayoutParams(-1,-2));
                alert.setOnClickListener(v -> launchPackage(pkg));
                LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);
                cp.bottomMargin=dp(8);
                content.addView(alert,cp);
                found=true;
            } catch(Exception ignored) {}
        }
        if(!found) {
            LinearLayout empty=card();
            TextView msg=label("No recent notifications captured. Enable Notification Access to show alerts here.",
                    12,MUTED,false);
            empty.addView(msg,new LinearLayout.LayoutParams(-1,dp(48)));
            LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,dp(72));
            ep.bottomMargin=dp(10);
            content.addView(empty,ep);
        }

        addSection("MORE");
        addWideAction("DOOOMSDAY AI  •  Voice + text", () -> {
            Intent i=new Intent(this,MainActivity.class);
            i.putExtra("dooomsday_page","assistant");
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
        });
        addWideAction("Android Settings", () -> open(Settings.ACTION_SETTINGS));
        TextView disclaimer=label("The Vivo system shade is still available. Android does not allow a normal launcher to disable protected SystemUI.",
                10,0xFF8BA5C5,false);
        content.addView(disclaimer,new LinearLayout.LayoutParams(-1,dp(40)));
    }


    private int readSystemBrightness() {
        try {
            return android.provider.Settings.System.canWrite(this)
                    ? android.provider.Settings.System.getInt(getContentResolver(),
                        android.provider.Settings.System.SCREEN_BRIGHTNESS,185)
                    : 185;
        } catch(Exception e) { return 185; }
    }

    @Override protected void onResume() {
        super.onResume();
        if (brightnessBar != null
                && android.provider.Settings.System.canWrite(this)) {
            brightnessBar.setProgress(readSystemBrightness());
        }
    }

    private LinearLayout card() {
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(13),dp(9),dp(13),dp(9));
        l.setBackground(glass(0xD91A3C5C,0xD90D1E34,0x5553BFFF,18));
        return l;
    }

    private void addSection(String title) {
        TextView t=label(title,10,CYAN,true);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(26));
        p.topMargin=dp(4);
        content.addView(t,p);
    }

    private void addTileRows() {
        String[][] names={{"Wi-Fi","Bluetooth"},{"Flashlight","Airplane mode"},{"Mobile data","Do Not Disturb"}};
        Runnable[][] actions={{()->toggleWifi(),()->toggleBluetooth()},
                {()->toggleTorch(),()->open(Settings.ACTION_AIRPLANE_MODE_SETTINGS)},
                {()->open(Settings.ACTION_DATA_ROAMING_SETTINGS),()->open(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)}};
        for(int r=0;r<names.length;r++) {
            LinearLayout row=new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for(int c=0;c<2;c++) {
                final Runnable act=actions[r][c];
                TextView tile=centered(names[r][c],13,WHITE,true);
                tile.setBackground(glass(0xFF24557E,0xFF112B48,0x9959C6FF,16));
                tile.setOnClickListener(v->{
                    tile.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80)
                            .withEndAction(()->tile.animate().scaleX(1f).scaleY(1f).setDuration(100).start()).start();
                    act.run();
                });
                LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,dp(58),1);
                tp.setMargins(dp(2),dp(2),dp(2),dp(2));
                row.addView(tile,tp);
            }
            LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(62));
            rp.bottomMargin=dp(3);
            content.addView(row,rp);
        }
    }

    private TextView smallAction(String text) {
        TextView v=centered(text,11,WHITE,true);
        v.setBackground(glass(0x332B668E,0x22102A42,0x6659BFFF,14));
        return v;
    }

    private void addWideAction(String text,Runnable action) {
        TextView v=smallAction(text);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(44));
        p.bottomMargin=dp(7);
        content.addView(v,p);
        v.setOnClickListener(w->action.run());
    }

    private void toggleWifi() {
        try {
            WifiManager wifi=(WifiManager)getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if(!wifi.setWifiEnabled(!wifi.isWifiEnabled())) open(Settings.ACTION_WIFI_SETTINGS);
        } catch(Exception e) { open(Settings.ACTION_WIFI_SETTINGS); }
    }

    private void toggleBluetooth() {
        try {
            BluetoothAdapter b=BluetoothAdapter.getDefaultAdapter();
            if(b==null) { toast("Bluetooth unavailable"); return; }
            boolean ok=b.isEnabled()?b.disable():b.enable();
            if(!ok) open(Settings.ACTION_BLUETOOTH_SETTINGS);
        } catch(Exception e) { open(Settings.ACTION_BLUETOOTH_SETTINGS); }
    }

    private void toggleTorch() {
        if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA},77);
            return;
        }
        try {
            CameraManager cm=(CameraManager)getSystemService(Context.CAMERA_SERVICE);
            String[] ids=cm.getCameraIdList();
            if(ids.length==0) throw new Exception();
            cm.setTorchMode(ids[0],!torchOn);
            torchOn=!torchOn;
        } catch(Exception e) { toast("Flashlight unavailable"); }
    }

    private void launchPackage(String packageName) {
        if(packageName==null||packageName.isEmpty()) return;
        try {
            Intent i=getPackageManager().getLaunchIntentForPackage(packageName);
            if(i!=null) startActivity(i);
        } catch(Exception ignored) {}
    }

    private void open(String action) {
        try { startActivity(new Intent(action)); }
        catch(Exception e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
    }

    private void toast(String m) {
        Toast.makeText(this,m,Toast.LENGTH_SHORT).show();
    }

    @Override public void onBackPressed() { finish(); }
}
