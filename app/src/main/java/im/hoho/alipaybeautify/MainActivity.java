package im.hoho.alipaybeautify;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Toast;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import im.hoho.alipaybeautify.JourneyDesk.Status;

public class MainActivity extends Activity {
    // A recreated Activity must read after any in-flight save, not race it.
    private static final ExecutorService STORAGE = Executors.newSingleThreadExecutor();
    private static final int REQUEST_STORAGE = 10;
    private JourneyDesk desk;
    private ConfigStore.Config config;
    private int revision;
    private boolean saving;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        desk = new JourneyDesk(this, state);
        setContentView(desk);
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        desk.savePreview(state);
    }

    @Override protected void onResume() {
        super.onResume();
        if (!saving) loadSettings();
    }

    @Override protected void onDestroy() {
        revision++;
        desk.release();
        super.onDestroy();
    }

    private boolean hasStorage() {
        if (Build.VERSION.SDK_INT >= 30) return Environment.isExternalStorageManager();
        return checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void loadSettings() {
        int request = ++revision;
        config = null;
        if (!hasStorage()) {
            desk.showStatus(null, Status.PREVIEW);
            return;
        }
        desk.showStatus(null, Status.LOADING);
        STORAGE.execute(() -> {
            try {
                ConfigStore.Config loaded = ConfigStore.read(ConfigStore.configFile());
                runOnUiThread(() -> {
                    if (request == revision) showConfig(loaded);
                });
            } catch (IOException | SecurityException e) {
                runOnUiThread(() -> {
                    if (request == revision) desk.showStatus(null, Status.FAILED);
                });
            }
        });
    }

    private void showConfig(ConfigStore.Config current) {
        config = current;
        desk.showStatus(Station.find(current.theme), Status.READY);
    }

    private boolean ready() {
        if (saving) return false;
        if (!hasStorage()) {
            new AlertDialog.Builder(this)
                    .setTitle("开启文件权限")
                    .setMessage("浏览画册无需权限。保存时，花信需要在共享存储写入主题选择和界面设置。授权后请再次点击保存或应用。")
                    .setPositiveButton("去授权", (d, w) -> requestStorage())
                    .setNegativeButton("继续预览", null).show();
            return false;
        }
        if (config == null) loadSettings();
        return config != null;
    }

    private void requestStorage() {
        if (Build.VERSION.SDK_INT < 30) {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQUEST_STORAGE);
            return;
        }
        Uri app = Uri.parse("package:" + getPackageName());
        if (!openSettings(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, app))
                && !openSettings(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))) {
            toast("请在系统设置中为花信开启所有文件访问权限");
        }
    }

    private boolean openSettings(Intent intent) {
        try {
            startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(code, permissions, grants);
        if (code != REQUEST_STORAGE) return;
        if (hasStorage()) {
            loadSettings();
        } else if (!shouldShowRequestPermissionRationale(Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
            new AlertDialog.Builder(this).setMessage("请在应用信息的权限管理中开启存储权限。")
                    .setPositiveButton("应用信息", (d, w) -> openSettings(new Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))))
                    .setNegativeButton("取消", null).show();
        }
    }

    void settings() {
        if (!ready()) return;
        boolean[] choices = {config.hidePull, config.hideWealth, config.hideMessage};
        new AlertDialog.Builder(this).setTitle("界面设置")
                .setMultiChoiceItems(new String[]{"隐藏首页 AI 面板", "隐藏理财入口", "隐藏消息入口"},
                        choices, (dialog, i, value) -> choices[i] = value)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", (dialog, which) -> {
                    if (ready()) save(null, choices);
                }).show();
    }

    void apply(Station station) {
        if (ready()) save(station, null);
    }

    private void save(Station station, boolean[] choices) {
        saving = true;
        int request = ++revision;
        desk.showStatus(Station.find(config.theme), Status.SAVING);
        STORAGE.execute(() -> {
            try {
                // Merge only the requested change into the latest persisted settings.
                ConfigStore.Config next = ConfigStore.read(ConfigStore.configFile());
                if (station != null) {
                    next.theme = station.id;
                } else {
                    next.hidePull = choices[0];
                    next.hideWealth = choices[1];
                    next.hideMessage = choices[2];
                }
                ConfigStore.write(ConfigStore.configFile(), next);
                String message = "界面设置已保存";
                if (station != null) {
                    try {
                        ConfigStore.touchApply();
                        message = "已保存「" + station.title + "」，请重新进入支付宝";
                    } catch (IOException | SecurityException e) {
                        message = "选择已保存，但刷新标记写入失败，请重新应用";
                    }
                }
                finishSave(request, next, message);
            } catch (IOException | SecurityException e) {
                finishSave(request, null, "保存失败，请检查文件权限和剩余空间");
            }
        });
    }

    private void finishSave(int request, ConfigStore.Config next, String message) {
        runOnUiThread(() -> {
            if (request != revision) return;
            saving = false;
            if (next != null && hasStorage()) showConfig(next);
            else loadSettings();
            toast(message);
        });
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
