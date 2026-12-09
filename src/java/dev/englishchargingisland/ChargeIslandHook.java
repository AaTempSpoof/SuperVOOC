package dev.englishchargingisland;

import android.app.Application;
import android.content.Context;
import android.util.Log;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

import org.json.JSONException;
import org.json.JSONObject;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ChargeIslandHook implements IXposedHookLoadPackage {
    private static final String TAG = "EnglishChargingIsland";
    private static final String HOST_PROCESS = "com.oplus.athena";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam pkg) {
        if (!EnglishChargeCard.PACKAGE_NAME.equals(pkg.packageName)
                || !HOST_PROCESS.equals(Application.getProcessName())) {
            return;
        }

        try {
            Class<?> controller = Class.forName("w8.a", false, pkg.classLoader);
            Method buildCard = controller.getDeclaredMethod("h");
            Field contextField = controller.getDeclaredField("p");
            if (buildCard.getReturnType() != JSONObject.class
                    || !Context.class.isAssignableFrom(contextField.getType())) {
                Log.w(TAG, "Unexpected charging card signature");
                return;
            }
            contextField.setAccessible(true);
            AtomicBoolean reportedChange = new AtomicBoolean();
            AtomicBoolean reportedError = new AtomicBoolean();

            XC_MethodHook.Unhook hook = XposedBridge.hookMethod(buildCard, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (!(param.getResult() instanceof JSONObject)) {
                        return;
                    }

                    try {
                        Context context = (Context) contextField.get(param.thisObject);
                        if (context != null && EnglishChargeCard.apply(
                                (JSONObject) param.getResult(), context.getResources())
                                && reportedChange.compareAndSet(false, true)) {
                            Log.i(TAG, "Applied stock English charging card style");
                        }
                    } catch (IllegalAccessException | JSONException | RuntimeException error) {
                        if (reportedError.compareAndSet(false, true)) {
                            Log.w(TAG, "Could not update charging card style", error);
                        }
                    }
                }
            });
            if (hook == null) {
                Log.w(TAG, "LSPosed did not register the charging card hook");
                return;
            }
            Log.i(TAG, "Hooked com.oplus.battery w8.a.h() in " + HOST_PROCESS);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
            Log.w(TAG, "Could not register charging card hook", error);
        }
    }
}
