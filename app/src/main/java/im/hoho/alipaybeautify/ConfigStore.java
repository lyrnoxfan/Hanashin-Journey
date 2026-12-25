package im.hoho.alipaybeautify;

import android.os.Environment;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class ConfigStore {
    public static final String ALIPAY_PKG = "com.eg.android.AlipayGphone";

    public static class Config {
        public String theme = Station.SAKURA.id;
        public boolean hidePull = true;
        public boolean hideWealth = true;
        public boolean hideMessage = true;
    }

    private ConfigStore() {}

    public static File root() {
        return new File(Environment.getExternalStorageDirectory(),
                "Android/media/" + ALIPAY_PKG + "/000_HOHO_BEAUTIFY");
    }

    public static File configFile() {
        return new File(root(), "config.txt");
    }

    public static File applyFlag() {
        return new File(root(), "apply_theme");
    }

    public static File debugFlag() {
        return new File(root(), "debug_tree");
    }

    public static Config read() {
        try {
            return read(configFile());
        } catch (IOException | SecurityException ignored) {
            return new Config();
        }
    }

    static Config read(File file) throws IOException {
        Config c = new Config();
        if (!file.exists()) return c;
        String text = new String(readAll(file, 4096), StandardCharsets.UTF_8);
        for (String line : text.split("\n")) {
            int i = line.indexOf('=');
            if (i <= 0) continue;
            String key = line.substring(0, i).trim();
            String value = line.substring(i + 1).trim();
            if ("theme".equals(key)) {
                if (Station.find(value) != null) c.theme = value;
            } else if ("1".equals(value) || "0".equals(value)) {
                boolean hide = "1".equals(value);
                if ("hide_pullup".equals(key)) c.hidePull = hide;
                else if ("hide_wealth".equals(key)) c.hideWealth = hide;
                else if ("hide_message".equals(key)) c.hideMessage = hide;
            }
        }
        return c;
    }

    static void write(File dst, Config c) throws IOException {
        if (Station.find(c.theme) == null) throw new IOException("Unknown theme");
        File root = dst.getParentFile();
        if (root == null || (!root.isDirectory() && !root.mkdirs() && !root.isDirectory())) {
            throw new IOException("Missing configuration directory");
        }
        String s = "theme=" + c.theme + "\n"
                + "hide_pullup=" + (c.hidePull ? "1" : "0") + "\n"
                + "hide_wealth=" + (c.hideWealth ? "1" : "0") + "\n"
                + "hide_message=" + (c.hideMessage ? "1" : "0") + "\n";
        // Same-directory rename on Android replaces the old file without a missing-file window.
        File tmp = File.createTempFile("config-", ".tmp", root);
        try {
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(s.getBytes(StandardCharsets.UTF_8));
                out.getFD().sync();
            }
            if (!tmp.renameTo(dst)) throw new IOException("Could not replace configuration");
        } finally {
            tmp.delete();
        }
    }

    public static void touchApply() throws IOException {
        File f = applyFlag();
        if (!f.createNewFile() && !f.isFile()) throw new IOException("Invalid apply marker");
    }

    public static byte[] readAll(File f) throws IOException {
        return readAll(f, 1024 * 1024);
    }

    private static byte[] readAll(File f, int limit) throws IOException {
        try (FileInputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int count;
            while ((count = in.read(buffer)) != -1) {
                if (count > limit - out.size()) throw new IOException("File too large");
                out.write(buffer, 0, count);
            }
            return out.toByteArray();
        }
    }
}
