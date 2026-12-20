package im.hoho.alipaybeautify;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private final List<ThemeItem> themes = new ArrayList<>();
    private String selectedTheme = "heijin";
    private ConfigStore.Config config = new ConfigStore.Config();
    private LinearLayout themeContainer;
    private Switch swPull, swWealth, swMessage;
    private boolean binding = false;

    static class ThemeItem {
        String id, name, desc, bg, accent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        config = ConfigStore.read();
        selectedTheme = config.theme;
        loadThemes();
        setContentView(new JourneyDesk(this));
    }

    private void loadThemes() {
        try {
            InputStream in = getAssets().open("themes.json");
            byte[] buf = new byte[(int) in.available()];
            int n = in.read(buf);
            in.close();
            JSONArray arr = new JSONArray(new String(buf, 0, n, "UTF-8"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                ThemeItem t = new ThemeItem();
                t.id = o.getString("id");
                t.name = o.getString("name");
                t.desc = o.getString("desc");
                t.bg = o.getString("bg");
                t.accent = o.getString("accent");
                themes.add(t);
            }
        } catch (Exception ignored) {
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.parseColor("#FBF7F1"));
        getWindow().setStatusBarColor(Color.parseColor("#382D40"));
        getWindow().setNavigationBarColor(Color.parseColor("#382D40"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(22), dp(18), dp(28));
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("花信画册");
        title.setTextSize(34);
        title.setTypeface(Typeface.create("serif", Typeface.BOLD));
        title.setLetterSpacing(0.08f);
        title.setTextColor(Color.parseColor("#382D40"));
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("少女群像特刊   /   VOL. 03");
        sub.setTextSize(13);
        sub.setTextColor(Color.parseColor("#667085"));
        sub.setPadding(0, dp(4), 0, dp(18));
        root.addView(sub);

        root.addView(sectionTitle("本期画册"));
        themeContainer = new LinearLayout(this);
        themeContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(themeContainer);

        Button settings = new Button(this);
        settings.setText("显示界面设置");
        root.addView(settings, lpMatchWrap());
        LinearLayout cleanCard = new LinearLayout(this);
        cleanCard.setOrientation(LinearLayout.VERTICAL);
        cleanCard.setPadding(dp(14), dp(6), dp(10), dp(6));
        cleanCard.setBackground(roundRect(Color.WHITE, dp(16), 0));
        root.addView(cleanCard, lpMatchWrap());

        swPull = makeSwitch("删除首页上拉面板");
        swWealth = makeSwitch("删除「理财」页面");
        swMessage = makeSwitch("删除「消息」页面");
        cleanCard.addView(swPull);
        cleanCard.addView(swWealth);
        cleanCard.addView(swMessage);

        TextView note = new TextView(this);
        note.setText("点「应用主题」后切回支付宝即可生效，无需重启。\n首次使用需在 Vector / LSPosed 中启用本模块并勾选支付宝。");
        note.setTextSize(12);
        note.setTextColor(Color.parseColor("#98A2B3"));
        note.setPadding(dp(4), dp(14), dp(4), 0);
        note.setLineSpacing(dp(3), 1f);
        root.addView(note);

        Button perm = new Button(this);
        perm.setText("授予所有文件访问权限");
        perm.setAllCaps(false);
        perm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 30) {
                try {
                    Intent i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                } catch (Exception e) {
                    Toast.makeText(this, "请在系统设置中授予文件权限", Toast.LENGTH_SHORT).show();
                }
            }
        });
        root.addView(perm, lpMatchWrap());
        for (View part : new View[]{cleanCard, note, perm}) part.setVisibility(View.GONE);
        settings.setOnClickListener(v -> {
            boolean show = cleanCard.getVisibility() != View.VISIBLE;
            for (View part : new View[]{cleanCard, note, perm}) part.setVisibility(show ? View.VISIBLE : View.GONE);
            settings.setText(show ? "收起界面设置" : "显示界面设置");
        });

        return scroll;
    }

    private View sectionTitle(String s) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(15);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(Color.parseColor("#344054"));
        tv.setPadding(dp(2), dp(14), 0, dp(8));
        return tv;
    }

    private Switch makeSwitch(String text) {
        Switch sw = new Switch(this);
        sw.setText(text);
        sw.setTextSize(15);
        sw.setTextColor(Color.parseColor("#1D2939"));
        sw.setPadding(0, dp(6), 0, dp(6));
        sw.setLayoutParams(lpMatchWrap());
        return sw;
    }

    private LinearLayout.LayoutParams lpMatchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private GradientDrawable roundRect(int color, int radius, int strokeWidth) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        if (strokeWidth > 0) g.setStroke(strokeWidth, Color.parseColor("#1677FF"));
        return g;
    }

    private void bindSwitches() {
        binding = true;
        swPull.setChecked(config.hidePull);
        swWealth.setChecked(config.hideWealth);
        swMessage.setChecked(config.hideMessage);
        binding = false;
        swPull.setOnCheckedChangeListener((b, c) -> { if (!binding) { config.hidePull = c; saveConfig(false); } });
        swWealth.setOnCheckedChangeListener((b, c) -> { if (!binding) { config.hideWealth = c; saveConfig(false); } });
        swMessage.setOnCheckedChangeListener((b, c) -> { if (!binding) { config.hideMessage = c; saveConfig(false); } });
    }

    private void saveConfig(boolean applyTheme) {
        config.theme = selectedTheme;
        try {
            ConfigStore.write(config);
            if (applyTheme) ConfigStore.touchApply();
            Toast.makeText(this, applyTheme ? "已应用，切回支付宝即可生效" : "设置已保存，切回支付宝生效",
                    Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "写入失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void renderThemes() {
        themeContainer.removeAllViews();
        for (ThemeItem t : themes) {
            boolean sel = t.id.equals(selectedTheme);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(12), dp(12), dp(12), dp(12));
            card.setBackground(roundRect(Color.WHITE, dp(18), sel ? dp(2) : 0));
            LinearLayout.LayoutParams clp = lpMatchWrap();
            clp.bottomMargin = dp(10);
            card.setLayoutParams(clp);

            ImageView preview = new ImageView(this);
            preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
            preview.setBackground(roundRect(Color.parseColor(t.bg), dp(12), 0));
            try {
                InputStream in = getAssets().open("covers/" + t.id + ".png");
                Bitmap bm = BitmapFactory.decodeStream(in);
                in.close();
                preview.setImageBitmap(bm);
            } catch (Exception ignored) {
            }
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, dp(166));
            preview.setClipToOutline(true);
            card.addView(preview, plp);

            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams tlp = lpMatchWrap();
            tlp.topMargin = dp(12);
            card.addView(textCol, tlp);

            TextView name = new TextView(this);
            name.setText(t.name + (sel ? "  · 当前" : ""));
            name.setTextSize(16);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            name.setTextColor(Color.parseColor("#101828"));
            textCol.addView(name);

            TextView desc = new TextView(this);
            desc.setText(t.desc);
            desc.setTextSize(12);
            desc.setTextColor(Color.parseColor("#667085"));
            textCol.addView(desc);

            Button btn = new Button(this);
            btn.setText(sel ? "重新应用" : "使用这套主题");
            btn.setAllCaps(false);
            btn.setTextSize(13);
            btn.setBackground(roundRect(sel ? Color.parseColor("#EAF2FF") : Color.parseColor(t.bg),
                    dp(12), 0));
            btn.setTextColor(sel ? Color.parseColor("#1677FF") : Color.WHITE);
            btn.setPadding(dp(12), 0, dp(12), 0);
            btn.setOnClickListener(v -> {
                selectedTheme = t.id;
                config.theme = t.id;
                syncPaymentCodeSkin(t.id);
                saveConfig(true);
                renderThemes();
            });
            card.addView(btn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)));

            themeContainer.addView(card);
        }
    }

    private void syncPaymentCodeSkin(String themeId) {
        try {
            File root = new File(Environment.getExternalStorageDirectory(),
                    "Android/media/com.eg.android.AlipayGphone/000_HOHO_ALIPAY_SKIN");
            File skinDir = new File(root, "skins/beautify_ltp");
            deleteRecursive(skinDir);
            if (!skinDir.mkdirs()) return;

            InputStream listIn = getAssets().open("themes/" + themeId + "/files.txt");
            byte[] lb = new byte[(int) listIn.available()];
            int n = listIn.read(lb);
            listIn.close();
            String[] files = new String(lb, 0, n, "UTF-8").split("\\r?\\n");
            for (String rel : files) {
                rel = rel.trim();
                if (!rel.startsWith("ltp/") || rel.contains("..")) continue;
                String name = rel.substring(4);
                if (name.length() == 0) continue;
                InputStream in = getAssets().open("themes/" + themeId + "/" + rel);
                File out = new File(skinDir, name);
                File parent = out.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                java.io.FileOutputStream fo = new java.io.FileOutputStream(out);
                try {
                    byte[] buf = new byte[8192];
                    int r;
                    while ((r = in.read(buf)) > 0) fo.write(buf, 0, r);
                } finally {
                    fo.close();
                    in.close();
                }
            }

            File selected = new File(root, "selected_skins.json");
            java.io.FileOutputStream so = new java.io.FileOutputStream(selected);
            try {
                so.write("{\"version\":1,\"skins\":[\"beautify_ltp\"]}".getBytes("UTF-8"));
            } finally {
                so.close();
            }
            new java.io.FileOutputStream(new File(root, "update")).close();
        } catch (Throwable ignored) {
        }
    }

    private void deleteRecursive(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] cs = f.listFiles();
            if (cs != null) for (File c : cs) deleteRecursive(c);
        }
        f.delete();
    }

    private void maybeRequestStoragePermission() {
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                if (!Environment.isExternalStorageManager()) {
                    Toast.makeText(this, "尚未授予所有文件访问权限，可能无法写入配置", Toast.LENGTH_LONG).show();
                }
            } catch (Throwable ignored) {
            }
        }
    }
}
