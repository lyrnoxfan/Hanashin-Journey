package im.hoho.alipaybeautify;

import android.text.TextUtils;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

public final class ThemeInjector {
    private static final String TAG = "[beautify] ";
    public static final String LTP_NAME = "beautify_ltp";
    private static final String STAMP = ":pages41";

    static boolean packReady(String id) {
        if (id == null || !id.matches("anime_(sakura|ocean|violet|silver|sunset|mint)")) return false;
        ClassLoader cl = ThemeInjector.class.getClassLoader();
        for (String rel : new String[]{"files.txt","meta.json","ltp/meta.json"}) {
            try (InputStream in = cl.getResourceAsStream("assets/themes/" + id + "/" + rel)) {
                if (in == null) return false;
            } catch (IOException e) { return false; }
        }
        return true;
    }
    public static String ltpDir() {
        return "/data/data/" + ConfigStore.ALIPAY_PKG + "/files/onsitepay_skin_dir/HOHO/" + LTP_NAME;
    }

    /** 付款码皮肤：写入支付宝私有目录，并同步旧模块的 skins 目录。 */
    public static void applyPaymentSkin(String themeId) {
        try {
            if (!packReady(themeId)) return;
            File target = new File(ltpDir());
            File marker = new File(target, ".beautify_theme");
            String stamp = themeId + STAMP;
            if (marker.exists()) {
                try {
                    if (stamp.equals(new String(ConfigStore.readAll(marker), "UTF-8").trim())) return;
                } catch (Exception ignored) {
                }
            }
            File hoho = target.getParentFile();
            if (hoho != null && !hoho.exists() && !hoho.mkdirs()) {
                XposedBridge.log(TAG + "payment skin root mkdirs failed: " + hoho);
                return;
            }
            deleteRecursive(target);
            if (!copyLtpFromAssets(themeId, target)) {
                XposedBridge.log(TAG + "payment skin asset missing: " + themeId);
                return;
            }
            FileOutputStream mo = new FileOutputStream(marker);
            try {
                mo.write(stamp.getBytes("UTF-8"));
            } finally {
                mo.close();
            }
            syncLegacyModuleSkin(themeId);
            XposedBridge.log(TAG + "payment skin applied: " + themeId);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "payment skin apply failed: " + t);
        }
    }

    private static void syncLegacyModuleSkin(String themeId) {
        try {
            File root = new File(android.os.Environment.getExternalStorageDirectory(),
                    "Android/media/" + ConfigStore.ALIPAY_PKG + "/000_HOHO_ALIPAY_SKIN");
            File skinDir = new File(root, "skins/" + LTP_NAME);
            deleteRecursive(skinDir);
            if (!skinDir.exists() && !skinDir.mkdirs()) return;
            copyLtpFromAssets(themeId, skinDir);
            FileOutputStream so = new FileOutputStream(new File(root, "selected_skins.json"));
            try {
                so.write(("{\"version\":1,\"skins\":[\"" + LTP_NAME + "\"]}").getBytes("UTF-8"));
            } finally {
                so.close();
            }
            new FileOutputStream(new File(root, "update")).close();
        } catch (Throwable ignored) {
        }
    }

    private static boolean copyLtpFromAssets(String themeId, File dst) {
        ClassLoader loader = ThemeInjector.class.getClassLoader();
        InputStream listIn = loader.getResourceAsStream("assets/themes/" + themeId + "/files.txt");
        if (listIn == null) return false;
        try {
            String list = readStream(listIn);
            if (!dst.exists() && !dst.mkdirs()) return false;
            for (String rel : list.split("\\r?\\n")) {
                rel = rel.trim();
                if (!rel.startsWith("ltp/") || rel.contains("..")) continue;
                String name = rel.substring(4);
                if (name.length() == 0) continue;
                InputStream in = loader.getResourceAsStream("assets/themes/" + themeId + "/" + rel);
                if (in == null) continue;
                byte[] data = readBytes(in);
                File out = new File(dst, name);
                File parent = out.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                FileOutputStream fo = new FileOutputStream(out);
                try {
                    fo.write(data);
                } finally {
                    fo.close();
                }
            }
            return new File(dst, "meta.json").exists();
        } catch (Throwable t) {
            XposedBridge.log(TAG + "copy ltp assets failed: " + t);
            return false;
        }
    }


    private ThemeInjector() {}

    public static void applyIfNeeded(ClassLoader cl, ConfigStore.Config cfg) {
        if (cfg == null || !packReady(cfg.theme)) return;
        try {
            String userId = getCurrentUserId(cl);
            if (TextUtils.isEmpty(userId)) return;

            File themeRoot = new File(new File("/data/data/" + ConfigStore.ALIPAY_PKG
                    + "/files/skin_center_dir", userId), "theme");

            JSONObject cache = readSkinCache(cl, userId);
            JSONObject themeInfo = cache == null ? null : cache.optJSONObject("theme");
            String targetName = themeInfo == null ? null : themeInfo.optString("userSkinId", null);
            boolean needCacheUpdate = false;

            if (TextUtils.isEmpty(targetName) || "DEFAULT".equals(targetName)) {
                File[] dirs = themeRoot.listFiles(f -> f != null && f.isDirectory());
                if (dirs != null && dirs.length > 0) targetName = dirs[0].getName();
            }
            if (TextUtils.isEmpty(targetName) || "DEFAULT".equals(targetName)) {
                targetName = cfg.theme;
                needCacheUpdate = true;
            }

            File target = new File(themeRoot, targetName);
            if (!themeRoot.getCanonicalFile().equals(target.getCanonicalFile().getParentFile())) return;
            File marker = new File(target, ".beautify_theme");
            final String themeStamp = cfg.theme + STAMP;
            boolean force = ConfigStore.applyFlag().exists();
            if (!force && marker.exists()) {
                try {
                    String cur = new String(ConfigStore.readAll(marker), "UTF-8").trim();
                    if (themeStamp.equals(cur)) return;
                } catch (Exception ignored) {
                }
            }

            if (!themeRoot.exists() && !themeRoot.mkdirs()) {
                XposedBridge.log(TAG + "theme root mkdirs failed: " + themeRoot);
                return;
            }
            if (target.exists()) deleteRecursive(target);
            if (!copyThemeFromAssets(cfg.theme, target)) {
                XposedBridge.log(TAG + "theme asset missing: " + cfg.theme);
                return;
            }
            FileOutputStream mo = new FileOutputStream(marker);
            try {
                mo.write(themeStamp.getBytes("UTF-8"));
            } finally {
                mo.close();
            }

            if (needCacheUpdate) {
                writeFallbackCache(cl, userId, cfg.theme, targetName, target, cache);
            }

            refreshSkinCenter(cl);
            try {
                if (ConfigStore.applyFlag().exists()) ConfigStore.applyFlag().delete();
            } catch (Exception ignored) {
            }
            XposedBridge.log(TAG + "theme applied: " + cfg.theme + " -> " + target.getAbsolutePath());
        } catch (Throwable t) {
            XposedBridge.log(TAG + "theme apply failed: " + t);
        }
    }

    private static String getCurrentUserId(ClassLoader cl) {
        try {
            Class<?> util = XposedHelpers.findClass(
                    "com.alipay.mobile.skincenter.util.SCCommonUtil", cl);
            Object r = XposedHelpers.callStaticMethod(util, "getCurrentUserId");
            return r instanceof String ? (String) r : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static JSONObject readSkinCache(ClassLoader cl, String userId) {
        try {
            Class<?> util = XposedHelpers.findClass(
                    "com.alipay.mobile.skincenter.util.SCCommonUtil", cl);
            Object v = XposedHelpers.callStaticMethod(util, "getString",
                    "cached_skin_info_v2", userId);
            if (v instanceof String && ((String) v).length() > 0) {
                return new JSONObject((String) v);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static void putSkinPref(ClassLoader cl, String key, String userId, String value) {
        try {
            Class<?> util = XposedHelpers.findClass(
                    "com.alipay.mobile.skincenter.util.SCCommonUtil", cl);
            XposedHelpers.callStaticMethod(util, "putString", key, userId, value);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "put pref failed: " + key + " -> " + t);
        }
    }

    private static void writeFallbackCache(ClassLoader cl, String userId, String themeId,
                                           String targetName, File target, JSONObject cache) {
        try {
            JSONObject meta = new JSONObject(new String(
                    ConfigStore.readAll(new File(target, "meta.json")), "UTF-8"));
            String skinId = meta.optString("skinId", "SKIN_" + themeId);
            String name = meta.optString("description", themeId);
            if (cache == null) cache = new JSONObject();
            JSONObject entry = new JSONObject();
            entry.put("usageScene", "theme");
            entry.put("skinId", skinId);
            entry.put("userSkinId", targetName);
            entry.put("userId", userId);
            entry.put("md5", String.valueOf(System.currentTimeMillis()));
            entry.put("appSquareMd5", "");
            entry.put("cacheTime", System.currentTimeMillis() / 1000L);
            entry.put("expireDate", "UNLIMITED");
            entry.put("versionLimit", "10.2.23.0000");
            entry.put("isDiySkin", false);
            entry.put("name", name);
            entry.put("skinType", "INST_UNLIMITED");
            entry.put("diyExpiredTime", 0);
            cache.put("theme", entry);
            putSkinPref(cl, "cached_skin_info_v2", userId, cache.toString());
            putSkinPref(cl, "cached_skin_theme", userId, skinId);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "fallback cache failed: " + t);
        }
    }

    private static void refreshSkinCenter(ClassLoader cl) {
        try {
            Class<?> managerClass = XposedHelpers.findClass(
                    "com.alipay.mobile.skincenter.manage.SCInnerManager", cl);
            Object manager = XposedHelpers.callStaticMethod(managerClass, "k");
            if (manager == null) return;
            try {
                Object loaded = XposedHelpers.getObjectField(manager, "a");
                if (loaded instanceof AtomicBoolean) ((AtomicBoolean) loaded).set(false);
            } catch (Throwable ignored) {}
            clearMapField(manager, "b");
            clearMapField(manager, "e");
            clearMapField(manager, "f");
            try { XposedHelpers.setObjectField(manager, "h", null); } catch (Throwable ignored) {}
            try { XposedHelpers.callMethod(manager, "G"); } catch (Throwable ignored) {}
            try {
                Class<?> imageCacheClass = XposedHelpers.findClass(
                        "com.alipay.mobile.skincenter.manage.SkinImageCacheManager", cl);
                Object imageCache = XposedHelpers.callStaticMethod(imageCacheClass, "a");
                if (imageCache != null) {
                    Object cache = XposedHelpers.getObjectField(imageCache, "b");
                    if (cache != null) XposedHelpers.callMethod(cache, "clear");
                }
            } catch (Throwable ignored) {}
            try { XposedHelpers.callMethod(manager, "D"); } catch (Throwable ignored) {}
            try {
                Class<?> renderClass = XposedHelpers.findClass(
                        "com.alipay.mobile.skincenter.manage.AntSkinRenderManager", cl);
                XposedHelpers.callStaticMethod(renderClass, "notifySkinChanged");
            } catch (Throwable ignored) {}
        } catch (Throwable t) {
            XposedBridge.log(TAG + "refresh skin center failed: " + t);
        }
    }

    private static void clearMapField(Object obj, String field) {
        try {
            Object map = XposedHelpers.getObjectField(obj, field);
            if (map instanceof Map) ((Map) map).clear();
        } catch (Throwable ignored) {}
    }

    private static boolean copyThemeFromAssets(String themeId, File dst) {
        ClassLoader loader = ThemeInjector.class.getClassLoader();
        InputStream listIn = loader.getResourceAsStream("assets/themes/" + themeId + "/files.txt");
        if (listIn == null) return false;
        try {
            String list = readStream(listIn);
            if (!dst.exists() && !dst.mkdirs()) return false;
            for (String rel : list.split("\\r?\\n")) {
                rel = rel.trim();
                if (rel.length() == 0) continue;
                if (rel.contains("..")) continue;
                InputStream in = loader.getResourceAsStream("assets/themes/" + themeId + "/" + rel);
                if (in == null) continue;
                byte[] data = readBytes(in);
                File out = new File(dst, rel);
                File parent = out.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                FileOutputStream fo = new FileOutputStream(out);
                try {
                    fo.write(data);
                } finally {
                    fo.close();
                }
            }
            return new File(dst, "meta.json").exists();
        } catch (Throwable t) {
            XposedBridge.log(TAG + "copy theme assets failed: " + t);
            return false;
        }
    }

    private static String readStream(InputStream in) throws IOException {
        return new String(readBytes(in), "UTF-8");
    }

    private static byte[] readBytes(InputStream in) throws IOException {
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toByteArray();
        } finally {
            try { in.close(); } catch (IOException ignored) {}
        }
    }

    private static void deleteRecursive(File f) {
        if (f == null) return;
        if (f.isDirectory()) {
            File[] cs = f.listFiles();
            if (cs != null) for (File c : cs) deleteRecursive(c);
        }
        if (f.exists()) f.delete();
    }
}
