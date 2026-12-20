package im.hoho.alipaybeautify;

import android.app.Activity;
import android.view.MotionEvent;
import android.view.View;

import com.alibaba.fastjson.JSON;

import java.io.File;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class BeautifyHook implements IXposedHookLoadPackage {
    private static final String TAG = "[beautify] ";

    @Override
    public void handleLoadPackage(final XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        if (!ConfigStore.ALIPAY_PKG.equals(lpparam.packageName)) return;
        XposedBridge.log(TAG + "module loaded in " + lpparam.packageName);
        try {
            XposedHelpers.findAndHookMethod("android.app.Activity", lpparam.classLoader,
                    "onResume", new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            try {
                                Activity activity = (Activity) param.thisObject;
                                ConfigStore.Config cfg = ConfigStore.read();
                                ThemeInjector.applyIfNeeded(lpparam.classLoader, cfg);
                                ThemeInjector.applyPaymentSkin(cfg.theme);
                                UiCleaner.onResume(activity, cfg);
                            } catch (Throwable t) {
                                XposedBridge.log(TAG + "onResume error: " + t);
                            }
                        }
                    });
        } catch (Throwable t) {
            XposedBridge.log(TAG + "hook failed: " + t);
        }
        hookJinniDrawer(lpparam.classLoader);
        hookPaymentSkin(lpparam.classLoader);
    }

    private static void hookPaymentSkin(final ClassLoader cl) {
        try {
            final Class<?> osp = cl.loadClass("com.alipay.mobile.onsitepaystatic.skin.OspSkinModel");
            XposedHelpers.findAndHookMethod("com.alipay.mobile.onsitepaystatic.ConfigUtilBiz", cl,
                    "getFacePaySkinModel", new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            try {
                                if (!ThemeInjector.packReady(ConfigStore.read().theme)) return;
                                if (!new File(ThemeInjector.ltpDir(), "meta.json").exists()) return;
                                String json = "{\"md5\":\"HOHO_MD5\",\"minWalletVersion\":\"10.2.23.0000\""
                                        + ",\"outDirName\":\"HOHO/" + ThemeInjector.LTP_NAME + "\""
                                        + ",\"skinId\":\"HOHO_CUSTOMIZED\",\"skinStyleId\":\"HOHO_SKIN\""
                                        + ",\"userId\":\"HOHO\"}";
                                param.setResult(JSON.parseObject(json, osp));
                            } catch (Throwable t) {
                                XposedBridge.log(TAG + "payment skin hook error: " + t);
                            }
                        }
                    });
            XposedBridge.log(TAG + "payment skin hook installed");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "payment skin hook failed: " + t);
        }
    }

    private static boolean isJinni(Object obj) {
        return obj != null && obj.getClass().getName().contains("jinni.view.JinniDrawerLayout");
    }

    private static void hookJinniDrawer(ClassLoader cl) {
        try {
            Class<?> drawer = XposedHelpers.findClass(
                    "android.support.v4.widget.DrawerLayout", cl);
            XC_MethodHook blockVoid = new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (isJinni(param.thisObject)) {
                        param.setResult(null);
                        XposedBridge.log(TAG + "blocked Jinni drawer open");
                    }
                }
            };
            XC_MethodHook blockTouch = new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (isJinni(param.thisObject)) {
                        param.setResult(false);
                    }
                }
            };
            hookMethod(drawer, "openDrawer", blockVoid, View.class);
            hookMethod(drawer, "openDrawer", blockVoid, View.class, boolean.class);
            hookMethod(drawer, "openDrawer", blockVoid, int.class);
            hookMethod(drawer, "openDrawer", blockVoid, int.class, boolean.class);
            hookMethod(drawer, "onInterceptTouchEvent", blockTouch, MotionEvent.class);
            hookMethod(drawer, "onTouchEvent", blockTouch, MotionEvent.class);
            XposedBridge.log(TAG + "Jinni drawer hooks installed");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "Jinni drawer hook failed: " + t);
        }
    }

    private static void hookMethod(Class<?> clazz, String name, XC_MethodHook hook, Object... params) {
        try {
            Object[] args = new Object[params.length + 1];
            System.arraycopy(params, 0, args, 0, params.length);
            args[params.length] = hook;
            XposedHelpers.findAndHookMethod(clazz, name, args);
        } catch (Throwable t) {
            // method may not exist in this version
        }
    }
}
