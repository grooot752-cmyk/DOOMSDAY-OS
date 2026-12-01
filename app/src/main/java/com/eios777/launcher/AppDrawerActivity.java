package com.eios777.launcher;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AppDrawerActivity extends Activity {
    private final int WHITE=0xFFF3F8FF, MUTED=0xFF9DB4D1, CYAN=0xFF62D9FF;
    private PackageManager pm;
    private List<ApplicationInfo> apps;
    private GridLayout grid;
    private EditText search;

    private int dp(float n) {
        return (int)(n*getResources().getDisplayMetrics().density+0.5f);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF071323);
        getWindow().setNavigationBarColor(0xFF050A14);

        pm=getPackageManager();
        apps=new ArrayList<>();
        for(ApplicationInfo app:pm.getInstalledApplications(0)) {
            if(pm.getLaunchIntentForPackage(app.packageName)!=null
                    && !app.packageName.equals(getPackageName())) apps.add(app);
        }
        Collections.sort(apps,(a,b)->pm.getApplicationLabel(a).toString()
                .compareToIgnoreCase(pm.getApplicationLabel(b).toString()));

        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18),dp(16),dp(18),dp(16));
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF112B47,0xFF050B17});
        root.setBackground(bg);

        TextView title=new TextView(this);
        title.setText("APP LIBRARY");
        title.setTextSize(22);
        title.setTextColor(WHITE);
        title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        root.addView(title,new LinearLayout.LayoutParams(-1,dp(42)));

        search=new EditText(this);
        search.setSingleLine(true);
        search.setTextColor(WHITE);
        search.setHintTextColor(MUTED);
        search.setHint("Search apps…");
        search.setTextSize(14);
        search.setPadding(dp(14),0,dp(14),0);
        GradientDrawable input=new GradientDrawable();
        input.setColor(0xDD183451);
        input.setCornerRadius(dp(16));
        input.setStroke(dp(1),0x9957BFFF);
        search.setBackground(input);
        root.addView(search,new LinearLayout.LayoutParams(-1,dp(48)));

        ScrollView scroller=new ScrollView(this);
        grid=new GridLayout(this);
        grid.setColumnCount(4);
        scroller.addView(grid);
        LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(-1,0,1);
        slp.topMargin=dp(12);
        root.addView(scroller,slp);
        setContentView(root);

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            @Override public void onTextChanged(CharSequence s,int start,int before,int count) {
                populate(s.toString());
            }
            @Override public void afterTextChanged(Editable e) {}
        });
        populate("");
    }

    private void populate(String query) {
        grid.removeAllViews();
        String q=query==null?"":query.trim().toLowerCase(java.util.Locale.getDefault());
        for(ApplicationInfo app:apps) {
            String name=pm.getApplicationLabel(app).toString();
            if(!name.toLowerCase(java.util.Locale.getDefault()).contains(q)) continue;

            LinearLayout cell=new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(dp(3),dp(6),dp(3),dp(5));
            GradientDrawable tile=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{0x44234F75,0x22204768});
            tile.setCornerRadius(dp(14));
            tile.setStroke(dp(1),0x3359BFFF);
            cell.setBackground(tile);

            ImageView icon=new ImageView(this);
            try { icon.setImageDrawable(pm.getApplicationIcon(app)); } catch(Exception ignored) {}
            cell.addView(icon,new LinearLayout.LayoutParams(dp(36),dp(36)));

            TextView label=new TextView(this);
            label.setText(name);
            label.setTextColor(WHITE);
            label.setTextSize(9);
            label.setGravity(Gravity.CENTER);
            label.setMaxLines(2);
            cell.addView(label,new LinearLayout.LayoutParams(-1,dp(28)));

            cell.setOnClickListener(v->{
                Intent launch=pm.getLaunchIntentForPackage(app.packageName);
                if(launch!=null) startActivity(launch);
            });
            GridLayout.LayoutParams lp=new GridLayout.LayoutParams();
            lp.width=0;
            lp.height=dp(78);
            lp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);
            lp.setMargins(dp(3),dp(3),dp(3),dp(3));
            grid.addView(cell,lp);
        }
    }
}
