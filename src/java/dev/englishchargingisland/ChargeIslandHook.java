package dev.englishchargingisland;

import android.app.AndroidAppHelper;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.util.Log;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

import org.json.JSONException;
import org.json.JSONObject;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

public final class ChargeIslandHook implements IXposedHookLoadPackage {
    private static final String TAG = "EnglishChargingIsland";
    private static final String BATTERY = EnglishChargeCard.PACKAGE_NAME;
    private static final String SEEDLING = "com.oplus.pantanal.seedling.";
    private static final String CHARGE_ACTION = "pantanal.intent.business.app.system.CHARGE";
    private static final Set<Method> HOOKED_METHODS = new HashSet<>();
    private static final Set<String> REPORTED_CHANGES = Collections.synchronizedSet(new HashSet<>());
    private static final Set<String> REPORTED_ERRORS = Collections.synchronizedSet(new HashSet<>());

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam pkg) {
        if (pkg.classLoader == null) {
            return;
        }
        if ("com.android.systemui".equals(pkg.packageName) && pkg.packageName.equals(pkg.processName)) {
            hookLogoRenderer(pkg.classLoader, "ChargeLevelAndLogoView", "updateAllIconAndBg");
            hookLogoRenderer(pkg.classLoader, "FrameChargeLevelAndLogoView", "updateTextLogo");
            return;
        }
        if (!BATTERY.equals(pkg.packageName)) {
            return;
        }
        boolean seedling = hookSeedling(pkg.classLoader);
        boolean builder = hookKnownBuilders(pkg.classLoader);
        if (!seedling && !builder) {
            Log.w(TAG, "No matching charging card hooks in " + pkg.processName);
        }
    }

    private static void hookLogoRenderer(ClassLoader loader, String view, String renderer) {
        try {
            Class<?> owner = Class.forName("com.oplus.charge.view." + view, false, loader);
            Method render = owner.getDeclaredMethod(renderer);
            Field locale = owner.getDeclaredField("currentLocale");
            if (render.getReturnType() != void.class || Modifier.isStatic(render.getModifiers())
                    || locale.getType() != String.class || Modifier.isStatic(locale.getModifiers())
                    || Modifier.isFinal(locale.getModifiers())) {
                return;
            }
            locale.setAccessible(true);
            hookOnce(render, new XC_MethodHook() {
                private static final String ORIGINAL = "dev.englishchargingisland.originalLogoLocale";

                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws IllegalAccessException {
                    String original = (String) locale.get(param.thisObject);
                    if (original != null && (original.equals("zh-CN") || original.startsWith("zh-Hans"))) {
                        // Only the logo renderer reads this view-local field. Tips use system resources.
                        param.setObjectExtra(ORIGINAL, original);
                        locale.set(param.thisObject, "en-US");
                    }
                }

                @Override
                protected void afterHookedMethod(MethodHookParam param) throws IllegalAccessException {
                    // Restore per invocation, including when the original renderer threw.
                    Object original = param.getObjectExtra(ORIGINAL);
                    if (original != null) {
                        locale.set(param.thisObject, original);
                    }
                }
            });
        } catch (ClassNotFoundException | NoSuchMethodException | NoSuchFieldException ignored) {
            // Firmware may ship only one renderer, or an incompatible layout.
        } catch (LinkageError | RuntimeException error) {
            reportError(view + "." + renderer, error);
        }
    }

    private static boolean hookSeedling(ClassLoader loader) {
        Method[] methods;
        try {
            methods = Class.forName(SEEDLING + "util.SeedlingTool", false, loader).getDeclaredMethods();
        } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
            return false;
        }
        boolean installed = false;
        for (Method method : methods) {
            String name = method.getName();
            try {
                if ("sendSeedling".equals(name)) {
                    installed |= hookSend(method);
                } else if ("updateData".equals(name) || "updateAllCardData".equals(name)) {
                    installed |= hookUpdate(method);
                }
            } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
                reportError(name, error);
            }
        }
        return installed;
    }

    private static boolean hookSend(Method method) throws ReflectiveOperationException {
        Class<?>[] types = method.getParameterTypes();
        int contextIndex = uniqueParameter(types, Context.class::isAssignableFrom);
        int intentIndex = uniqueParameter(types, type -> (SEEDLING + "bean.SeedlingIntent").equals(type.getName()));
        if (contextIndex < 0 || intentIndex < 0) {
            return false;
        }
        Class<?> intentType = types[intentIndex];
        Method getAction = intentType.getMethod("getAction");
        // Battery 1.2.8 and 1.3.7 put initData in options, with data set to null.
        Method getOptions = findJsonGetter(intentType, "getOptions");
        Method getData = findJsonGetter(intentType, "getData");
        if (getAction.getReturnType() != String.class || (getOptions == null && getData == null)) {
            return false;
        }
        Method[] payloadGetters = {getOptions, getData};
        return hookOnce(method, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                Object intent = param.args[intentIndex];
                try {
                    if (intent == null || !CHARGE_ACTION.equals(getAction.invoke(intent))) {
                        return;
                    }
                } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
                    reportError("sendSeedling", error);
                    return;
                }
                for (Method getter : payloadGetters) {
                    if (getter == null) {
                        continue;
                    }
                    try {
                        applyCard((JSONObject) getter.invoke(intent), (Context) param.args[contextIndex], "sendSeedling");
                    } catch (ReflectiveOperationException | PackageManager.NameNotFoundException
                            | JSONException | LinkageError | RuntimeException error) {
                        reportError("sendSeedling." + getter.getName(), error);
                    }
                }
            }
        });
    }

    private static Method findJsonGetter(Class<?> owner, String name) {
        try {
            Method method = owner.getMethod(name);
            return JSONObject.class.isAssignableFrom(method.getReturnType()) ? method : null;
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }

    private static boolean hookUpdate(Method method) {
        Class<?>[] types = method.getParameterTypes();
        int targetIndex = uniqueParameter(types, type -> (SEEDLING + "bean.SeedlingCard").equals(type.getName()));
        int cardIndex = uniqueParameter(types, JSONObject.class::isAssignableFrom);
        if (targetIndex < 0 || cardIndex < 0) {
            return false;
        }
        int contextIndex = uniqueParameter(types, Context.class::isAssignableFrom);
        String name = method.getName();
        return hookOnce(method, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (param.args[targetIndex] == null) {
                    return;
                }
                try {
                    Context context = contextIndex < 0 ? null : (Context) param.args[contextIndex];
                    applyCard((JSONObject) param.args[cardIndex], context, name);
                } catch (PackageManager.NameNotFoundException | JSONException | LinkageError | RuntimeException error) {
                    reportError(name, error);
                }
            }
        });
    }

    private static boolean hookKnownBuilders(ClassLoader loader) {
        boolean installed = false;
        for (String name : new String[]{"w8.a", "h8.a"}) {
            try {
                Class<?> owner = Class.forName(name, false, loader);
                Method buildCard = owner.getDeclaredMethod("h");
                Field contextField = owner.getDeclaredField("p");
                if (Modifier.isStatic(buildCard.getModifiers()) || Modifier.isStatic(contextField.getModifiers())
                        || buildCard.getReturnType() != JSONObject.class
                        || !Context.class.isAssignableFrom(contextField.getType())) {
                    continue;
                }
                contextField.setAccessible(true);
                installed |= hookOnce(buildCard, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        if (param.getResult() instanceof JSONObject) {
                            try {
                                applyCard((JSONObject) param.getResult(), (Context) contextField.get(param.thisObject), name);
                            } catch (IllegalAccessException | PackageManager.NameNotFoundException
                                    | JSONException | LinkageError | RuntimeException error) {
                                reportError(name, error);
                            }
                        }
                    }
                });
            } catch (ClassNotFoundException ignored) {
                // Other firmware builds can use different obfuscated class names.
            } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
                reportError(name, error);
            }
        }
        return installed;
    }

    private static void applyCard(JSONObject data, Context context, String source)
            throws PackageManager.NameNotFoundException, JSONException {
        if (data == null) {
            return;
        }
        // The initial Seedling intent wraps the card in initData. Updates pass the card directly.
        JSONObject card = EnglishChargeCard.isTextCard(data) ? data : data.optJSONObject("initData");
        if (!EnglishChargeCard.isTextCard(card)) {
            return;
        }
        Context app = context == null ? AndroidAppHelper.currentApplication() : context;
        if (app == null) {
            return;
        }
        Resources resources = BATTERY.equals(app.getPackageName()) ? app.getResources()
                : app.getPackageManager().getResourcesForApplication(BATTERY);
        if (EnglishChargeCard.apply(card, resources) && REPORTED_CHANGES.add(source)) {
            Log.i(TAG, "Applied stock English charging card style via " + source);
        }
    }

    private static int uniqueParameter(Class<?>[] types, Predicate<Class<?>> matches) {
        int index = -1;
        for (int i = 0; i < types.length; i++) {
            if (!matches.test(types[i])) {
                continue;
            }
            if (index >= 0) {
                return -1;
            }
            index = i;
        }
        return index;
    }

    private static synchronized boolean hookOnce(Method method, XC_MethodHook callback) {
        if (HOOKED_METHODS.contains(method)) {
            return true;
        }
        if (XposedBridge.hookMethod(method, callback) == null) {
            return false;
        }
        HOOKED_METHODS.add(method);
        Log.i(TAG, "Hooked " + method.getDeclaringClass().getName() + "." + method.getName());
        return true;
    }

    private static void reportError(String source, Throwable error) {
        if (REPORTED_ERRORS.add(source)) {
            Log.w(TAG, "Charging card hook failed at " + source, error);
        }
    }
}
