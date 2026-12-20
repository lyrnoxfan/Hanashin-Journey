package im.hoho.alipaybeautify;

import android.app.Activity;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;

import de.robv.android.xposed.XposedBridge;

public final class UiCleaner {
    private static final String TAG = "[beautify] ";
    private static final WeakHashMap<View, Boolean> ATTACHED = new WeakHashMap<>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private UiCleaner() {}

    public static void onResume(final Activity activity, final ConfigStore.Config cfg) {
        if (activity == null || cfg == null) return;
        HomeFooter.select(cfg.theme);
        final View decor;
        try {
            decor = activity.getWindow().getDecorView();
        } catch (Throwable t) {
            return;
        }
        if (decor == null) return;

        boolean attach = false;
        synchronized (ATTACHED) {
            if (!ATTACHED.containsKey(decor)) {
                ATTACHED.put(decor, Boolean.TRUE);
                attach = true;
            }
        }
        if (attach) {
            try {
                decor.getViewTreeObserver().addOnGlobalLayoutListener(
                        new ViewTreeObserver.OnGlobalLayoutListener() {
                            @Override
                            public void onGlobalLayout() {
                                try {
                                    scan(decor, cfg);
                                } catch (Throwable ignored) {
                                }
                            }
                        });
            } catch (Throwable ignored) {
            }
        }
        scan(decor, cfg);
        for (int delay : new int[]{150, 500, 1200, 2500, 4500}) {
            MAIN.postDelayed(new Runnable() {
                @Override
                public void run() {
                    try {
                        scan(decor, cfg);
                    } catch (Throwable ignored) {
                    }
                }
            }, delay);
        }
    }

    private static void scan(View decor, ConfigStore.Config cfg) {
        int[] size = new int[2];
        int screenW = decor.getWidth();
        int screenH = decor.getHeight();
        if (screenW <= 0 || screenH <= 0) {
            screenW = decor.getResources().getDisplayMetrics().widthPixels;
            screenH = decor.getResources().getDisplayMetrics().heightPixels;
        }
        List<View> toHide = new ArrayList<>();
        boolean[] needHome = new boolean[]{false};
        collect(decor, cfg, screenW, screenH, toHide, needHome);

        for (View v : toHide) {
            try {
                if (v.getVisibility() != View.GONE) {
                    v.setVisibility(View.GONE);
                    XposedBridge.log(TAG + "hidden view: " + describe(v));
                }
            } catch (Throwable ignored) {
            }
        }
        if (needHome[0]) {
            final View home = findTabItemByText(decor, "首页", screenH);
            if (home != null) {
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            View click = findClickable(home);
                            if (click != null) click.performClick();
                            else home.performClick();
                            XposedBridge.log(TAG + "switched back to 首页");
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
        }
    }

    private static void collect(View v, ConfigStore.Config cfg, int screenW, int screenH,
                                List<View> toHide, boolean[] needHome) {
        if (v == null || v.getVisibility() == View.GONE) return;
        try {
            String cn = v.getClass().getName();
            if (cn.equals("com.alipay.android.phone.home.homecontainer.HomeRootRecyclerView") && v instanceof ViewGroup)
                HomeFooter.bind((ViewGroup)v);
            if (cn.contains("jinni.view.JinniDrawerLayout")) {
                addIfAbsent(toHide, v);
            }
        } catch (Throwable ignored) {
        }
        if (v instanceof TextView) {
            TextView tv = (TextView) v;
            String text;
            try {
                text = tv.getText() == null ? "" : tv.getText().toString().trim();
            } catch (Throwable t) {
                text = "";
            }
            if (text.length() > 0) {
                int[] loc = new int[2];
                tv.getLocationOnScreen(loc);
                boolean nearBottom = loc[1] > screenH * 0.80;
                if (cfg.hideWealth && nearBottom && "理财".equals(text)) {
                    View item = findTabItem(tv, screenW, screenH);
                    if (item != null) {
                        if (isSelected(item)) needHome[0] = true;
                        addIfAbsent(toHide, item);
                    }
                } else if (cfg.hideMessage && nearBottom && "消息".equals(text)) {
                    View item = findTabItem(tv, screenW, screenH);
                    if (item != null) {
                        if (isSelected(item)) needHome[0] = true;
                        addIfAbsent(toHide, item);
                    }
                }
                if (cfg.hidePull && (text.contains("试试语音唤醒") || text.equals("返回首页"))) {
                    View panel = findPullPanel(tv, screenW, screenH);
                    if (panel != null) addIfAbsent(toHide, panel);
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collect(g.getChildAt(i), cfg, screenW, screenH, toHide, needHome);
            }
        }
    }

    private static void addIfAbsent(List<View> list, View v) {
        for (View x : list) if (x == v) return;
        list.add(v);
    }

    private static View findTabItem(TextView tv, int screenW, int screenH) {
        View node = tv;
        int guard = 0;
        while (node != null && guard++ < 12) {
            ViewParent p = node.getParent();
            if (!(p instanceof ViewGroup)) break;
            ViewGroup parent = (ViewGroup) p;
            int n = parent.getChildCount();
            if (n >= 3 && n <= 6) {
                int[] pl = new int[2];
                parent.getLocationOnScreen(pl);
                boolean nearBottom = pl[1] + parent.getHeight() > screenH * 0.82;
                boolean wide = parent.getWidth() >= screenW * 0.65;
                boolean itemSized = node.getWidth() <= screenW * 0.55;
                if (nearBottom && wide && itemSized) return node;
            }
            if (!(parent instanceof View)) break;
            node = parent;
        }
        return null;
    }

    private static View findTabItemByText(View root, String text, int screenH) {
        List<TextView> all = new ArrayList<>();
        findTextViews(root, all);
        for (TextView tv : all) {
            if (tv.getText() == null || !text.equals(tv.getText().toString().trim())) continue;
            int[] loc = new int[2];
            tv.getLocationOnScreen(loc);
            if (loc[1] <= screenH * 0.80) continue;
            int w = root.getWidth() > 0 ? root.getWidth()
                    : root.getResources().getDisplayMetrics().widthPixels;
            View item = findTabItem(tv, w, screenH);
            if (item != null) return item;
        }
        return null;
    }

    private static void findTextViews(View v, List<TextView> out) {
        if (v == null) return;
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) findTextViews(g.getChildAt(i), out);
        }
    }

    private static View findPullPanel(TextView tv, int screenW, int screenH) {
        View node = tv;
        View best = null;
        int guard = 0;
        while (node != null && guard++ < 20) {
            int w = node.getWidth();
            int h = node.getHeight();
            if (w >= screenW * 0.85 && h >= screenH * 0.25 && h <= screenH * 0.92) {
                best = node; // keep outermost valid panel
            }
            ViewParent p = node.getParent();
            if (!(p instanceof View)) break;
            node = (View) p;
        }
        if (best == null) {
            // fallback: climb a few levels
            node = tv;
            for (int i = 0; i < 5 && node != null; i++) {
                ViewParent p = node.getParent();
                if (!(p instanceof View)) break;
                node = (View) p;
                best = node;
            }
        }
        return best;
    }

    private static boolean isSelected(View v) {
        View node = v;
        int guard = 0;
        while (node != null && guard++ < 8) {
            try {
                if (node.isSelected()) return true;
            } catch (Throwable ignored) {
            }
            ViewParent p = node.getParent();
            if (!(p instanceof View)) break;
            node = (View) p;
        }
        return false;
    }

    private static View findClickable(View v) {
        View node = v;
        int guard = 0;
        while (node != null && guard++ < 6) {
            try {
                if (node.isClickable()) return node;
            } catch (Throwable ignored) {
            }
            ViewParent p = node.getParent();
            if (!(p instanceof View)) break;
            node = (View) p;
        }
        return null;
    }

    private static String describe(View v) {
        StringBuilder sb = new StringBuilder();
        sb.append(v.getClass().getName());
        if (v instanceof TextView) {
            sb.append(" text=").append(((TextView) v).getText());
        }
        Rect r = new Rect();
        try {
            v.getGlobalVisibleRect(r);
            sb.append(" rect=").append(r.toShortString());
        } catch (Throwable ignored) {
        }
        return sb.toString();
    }

    private static void dumpTreeToFile(View decor) {
        try {
            StringBuilder sb = new StringBuilder();
            dumpTree(decor, sb, 0);
            File root = ConfigStore.root();
            if (!root.exists()) root.mkdirs();
            File out = new File(root, "view_tree.txt");
            FileOutputStream fo = new FileOutputStream(out);
            try {
                fo.write(sb.toString().getBytes("UTF-8"));
            } finally {
                fo.close();
            }
            XposedBridge.log(TAG + "view tree dumped: " + out.getAbsolutePath());
        } catch (Throwable t) {
            XposedBridge.log(TAG + "dump tree failed: " + t);
        }
    }

    private static void dumpTree(View v, StringBuilder sb, int depth) {
        if (v == null || depth > 40) return;
        for (int i = 0; i < depth; i++) sb.append(' ');
        sb.append(v.getClass().getName());
        if (v instanceof TextView) {
            sb.append(" text=\"").append(((TextView) v).getText()).append('"');
        }
        if (v.getContentDescription() != null) {
            sb.append(" desc=\"").append(v.getContentDescription()).append('"');
        }
        int[] loc = new int[2];
        v.getLocationOnScreen(loc);
        sb.append(" [").append(loc[0]).append(',').append(loc[1]).append(',')
                .append(v.getWidth()).append('x').append(v.getHeight()).append(']');
        if (v.isClickable()) sb.append(" click");
        if (v.isSelected()) sb.append(" selected");
        if (v.getVisibility() != View.VISIBLE) sb.append(" vis=").append(v.getVisibility());
        sb.append('\n');
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) dumpTree(g.getChildAt(i), sb, depth + 1);
        }
    }
}
