package im.hoho.alipaybeautify;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

/** The station being previewed is independent of the station saved on disk. */
@SuppressLint("ViewConstructor") // Only constructed by MainActivity; never inflated from XML.
final class JourneyDesk extends LinearLayout {
    enum Status {
        PREVIEW("仅预览 · 保存前需开启文件权限", "开启文件权限"),
        LOADING("正在读取设置…", "读取中…"),
        FAILED("设置读取失败", "重新读取设置"),
        SAVING("正在保存…", "保存中…"),
        READY(null, null);

        final String description, action;

        Status(String description, String action) {
            this.description = description;
            this.action = action;
        }
    }

    private static final int INK = 0xff262236, PAPER = 0xfffff9f0;
    private static final String[] SCENES = {"主视觉", "首页", "我的", "付款卡头"};
    private final MainActivity host;
    private final PreviewLoader images;
    private final ScrollView scroll;
    private final ImageView picture;
    private final TextView title, caption, placeholder, settings;
    private final Button apply;
    private final TextView[] tabs = new TextView[SCENES.length];
    private final Station[] stations = Station.values();
    private final LinearLayout[] cards = new LinearLayout[stations.length];
    private Station selected = Station.SAKURA, saved;
    private boolean hasPreview;
    private int scene;
    private Status status = Status.LOADING;

    JourneyDesk(MainActivity host, Bundle state) {
        super(host);
        this.host = host;
        images = new PreviewLoader(getResources().getAssets());
        if (state != null) {
            Station restored = Station.find(state.getString("preview"));
            if (restored != null) {
                selected = restored;
                hasPreview = true;
            }
            int index = state.getInt("scene");
            if (index >= 0 && index < tabs.length) scene = index;
        }
        setOrientation(VERTICAL);
        setBackgroundColor(PAPER);
        host.getWindow().setStatusBarColor(INK);
        host.getWindow().setNavigationBarColor(INK);

        LinearLayout bar = row();
        bar.setPadding(dp(18), dp(4), dp(18), dp(4));
        bar.setBackgroundColor(INK);
        addView(bar);
        TextView brand = label("花信  /  少女巡游", 19, PAPER);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        bar.addView(brand, weighted());
        settings = label("界面设置", 14, 0xfff3c8cb);
        settings.setMinHeight(dp(48));
        settings.setOnClickListener(v -> host.settings());
        bar.addView(settings);

        scroll = new ScrollView(host);
        scroll.setFillViewport(true);
        addView(scroll, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout sheet = new LinearLayout(host);
        sheet.setOrientation(VERTICAL);
        scroll.addView(sheet);
        FrameLayout art = new FrameLayout(host);
        sheet.addView(art, LayoutParams.MATCH_PARENT, dp(228));
        picture = new ImageView(host);
        picture.setScaleType(ImageView.ScaleType.FIT_CENTER);
        art.addView(picture);
        placeholder = label("", 14, INK);
        placeholder.setGravity(Gravity.CENTER);
        art.addView(placeholder);

        LinearLayout content = new LinearLayout(host);
        content.setOrientation(VERTICAL);
        content.setPadding(dp(16), dp(14), dp(16), dp(18));
        sheet.addView(content);
        title = label("", 26, INK);
        title.setTypeface(Typeface.create("serif", Typeface.BOLD));
        content.addView(title);
        caption = label("", 14, 0xff61586a);
        caption.setPadding(0, dp(5), 0, dp(12));
        caption.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        content.addView(caption);
        LinearLayout scenes = row();
        content.addView(scenes);
        for (int i = 0; i < tabs.length; i++) {
            final int index = i;
            TextView tab = tabs[i] = label(SCENES[i], 14, INK);
            tab.setGravity(Gravity.CENTER);
            tab.setMinHeight(dp(48));
            tab.setOnClickListener(v -> {
                if (index == scene) return;
                scene = index;
                renderScene();
                scroll.smoothScrollTo(0, 0);
            });
            scenes.addView(tab, weighted());
        }

        TextView map = label("站点图鉴   /   选择同行角色", 16, INK);
        map.setTypeface(Typeface.DEFAULT_BOLD);
        map.setPadding(0, dp(18), 0, dp(8));
        content.addView(map);
        LinearLayout line = null;
        int columns = getResources().getConfiguration().screenWidthDp < 350 ? 2 : 3;
        for (Station station : stations) {
            if (station.ordinal() % columns == 0) {
                line = row();
                content.addView(line);
            }
            line.addView(makeCard(station), weighted());
        }
        apply = new Button(host);
        apply.setTextSize(16);
        apply.setTextColor(Color.WHITE);
        apply.setTypeface(Typeface.DEFAULT_BOLD);
        apply.setMinHeight(dp(56));
        apply.setOnClickListener(v -> host.apply(selected));
        addView(apply, LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        renderStation();
    }

    private LinearLayout makeCard(Station station) {
        LinearLayout card = cards[station.ordinal()] = new LinearLayout(host);
        card.setOrientation(VERTICAL);
        card.setPadding(dp(4), dp(4), dp(4), dp(4));
        card.setContentDescription(station.title);
        card.setOnClickListener(v -> {
            hasPreview = true;
            if (selected != station) {
                selected = station;
                renderStation();
            }
            scroll.smoothScrollTo(0, 0);
        });
        ImageView portrait = new ImageView(host);
        portrait.setScaleType(ImageView.ScaleType.CENTER_CROP);
        portrait.setBackground(round(station.tint));
        portrait.setClipToOutline(true);
        card.addView(portrait, LayoutParams.MATCH_PARENT, dp(58));
        TextView name = label(station.title, 12, INK);
        name.setGravity(Gravity.CENTER);
        name.setMinHeight(dp(28));
        card.addView(name, LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        images.ticket(portrait, station.id);
        return card;
    }

    void savePreview(Bundle state) {
        if (hasPreview) state.putString("preview", selected.id);
        state.putInt("scene", scene);
    }

    void showStatus(Station current, Status status) {
        this.status = status;
        saved = current;
        boolean busy = status == Status.SAVING || status == Status.LOADING;
        settings.setEnabled(!busy);
        apply.setEnabled(!busy);
        apply.setAlpha(busy ? .65f : 1f);
        if (current != null && !hasPreview) {
            hasPreview = true;
            if (selected != current) {
                selected = current;
                renderStation();
                return;
            }
        }
        renderStatus();
    }

    private void renderStation() {
        title.setText(String.format(Locale.ROOT, "%02d   %s", selected.ordinal() + 1, selected.title));
        for (Station station : stations) {
            LinearLayout card = cards[station.ordinal()];
            boolean picked = station == selected;
            card.setSelected(picked);
            GradientDrawable background = round(picked ? station.tint : PAPER);
            if (picked) background.setStroke(dp(2), station.accent);
            card.setBackground(background);
        }
        apply.setBackgroundColor(selected.accent);
        renderScene();
        renderStatus();
    }

    private void renderStatus() {
        String info = status.description;
        String action = status.action;
        if (status == Status.READY) {
            info = selected == saved ? "已选站点" : "预览中";
            action = host.getString(selected == saved ? R.string.reapply_station : R.string.apply_station,
                    selected.title);
        }
        caption.setText(host.getString(R.string.station_caption, selected.place, info));
        apply.setText(action);
    }

    private void renderScene() {
        for (int i = 0; i < tabs.length; i++) {
            tabs[i].setSelected(i == scene);
            tabs[i].setBackground(round(i == scene ? selected.accent : 0xfff1eae3));
            tabs[i].setTextColor(i == scene ? Color.WHITE : INK);
        }
        picture.setBackgroundColor(scene == 3 ? 0xfff3e9de : PAPER);
        picture.setContentDescription(selected.title + SCENES[scene] + "素材预览");
        images.preview(picture, placeholder, selected.preview(scene));
    }

    void release() { images.close(); }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    private GradientDrawable round(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(10));
        return shape;
    }

    private TextView label(String text, int size, int color) {
        TextView label = new TextView(host);
        label.setText(text);
        label.setTextSize(size);
        label.setTextColor(color);
        label.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        return label;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(host);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    private LayoutParams weighted() {
        LayoutParams params = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1);
        params.setMargins(dp(2), dp(3), dp(2), dp(3));
        return params;
    }
}
