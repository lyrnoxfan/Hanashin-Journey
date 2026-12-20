package im.hoho.alipaybeautify;

import android.os.Environment;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

public final class ConfigStore {
    public static final String ALIPAY_PKG = "com.eg.android.AlipayGphone";

    public static class Config {
        public String theme = "anime_sakura";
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
        Config c = new Config();
        File f = configFile();
        if (!f.exists()) return c;
        try {
            String s = new String(readAll(f), "UTF-8");
            for (String line : s.split("\\r?\\n")) {
                int i = line.indexOf('=');
                if (i <= 0) continue;
                String k = line.substring(0, i).trim();
                String v = line.substring(i + 1).trim();
                if ("theme".equals(k)) c.theme = v;
                else if ("hide_pullup".equals(k)) c.hidePull = "1".equals(v);
                else if ("hide_wealth".equals(k)) c.hideWealth = "1".equals(v);
                else if ("hide_message".equals(k)) c.hideMessage = "1".equals(v);
            }
        } catch (Exception ignored) {
        }
        return c;
    }

    public static void write(Config c) throws IOException {
        File root = root();
        if (!root.exists() && !root.mkdirs()) throw new IOException("mkdirs failed: " + root);
        String s = "theme=" + c.theme + "\n"
                + "hide_pullup=" + (c.hidePull ? "1" : "0") + "\n"
                + "hide_wealth=" + (c.hideWealth ? "1" : "0") + "\n"
                + "hide_message=" + (c.hideMessage ? "1" : "0") + "\n";
        File tmp = new File(root, "config.tmp");
        FileOutputStream out = new FileOutputStream(tmp);
        try {
            out.write(s.getBytes("UTF-8"));
        } finally {
            out.close();
        }
        File dst = configFile();
        if (dst.exists()) dst.delete();
        if (!tmp.renameTo(dst)) {
            FileOutputStream o2 = new FileOutputStream(dst);
            try {
                o2.write(s.getBytes("UTF-8"));
            } finally {
                o2.close();
            }
            tmp.delete();
        }
    }

    public static void touchApply() throws IOException {
        File root = root();
        if (!root.exists() && !root.mkdirs()) throw new IOException("mkdirs failed: " + root);
        File f = applyFlag();
        if (!f.exists()) new FileOutputStream(f).close();
    }

    public static byte[] readAll(File f) throws IOException {
        FileInputStream in = new FileInputStream(f);
        try {
            byte[] buf = new byte[(int) f.length()];
            int off = 0;
            while (off < buf.length) {
                int n = in.read(buf, off, buf.length - off);
                if (n < 0) break;
                off += n;
            }
            if (off == buf.length) return buf;
            byte[] out = new byte[off];
            System.arraycopy(buf, 0, out, 0, off);
            return out;
        } finally {
            in.close();
        }
    }
}
