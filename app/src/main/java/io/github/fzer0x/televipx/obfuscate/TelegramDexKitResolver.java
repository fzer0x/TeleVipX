package io.github.fzer0x.televipx.obfuscate;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;

import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.struct.ClientObfuscationData;
import io.github.fzer0x.televipx.utils.JsonAssetReader;
import io.github.fzer0x.televipx.utils.Utils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindClass;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.ClassMatcher;
import org.luckypray.dexkit.query.matchers.FieldsMatcher;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.ClassData;
import org.luckypray.dexkit.result.FieldData;
import org.luckypray.dexkit.result.MethodData;
import org.luckypray.dexkit.result.UsingFieldData;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

/**
 * Automatically resolves R8-obfuscated Telegram classes, fields, and methods using
 * structural anchors + DexKit bytecode analysis, caching results per target versionCode.
 */
public class TelegramDexKitResolver {

    private static final int SCHEMA_VERSION = 11;
    private static final String CACHE_FILE_NAME = "televip_dexkit_mapping.json";

    public static ClientObfuscationData resolve(ClassLoader classLoader, String fallbackAssetName) {
        String apkPath = getHostApkPath();
        String apkStamp = getHostApkStamp(apkPath);
        String fallbackJson = JsonAssetReader.readRaw("assets/clients/" + fallbackAssetName + ".json", false);
        String fallbackAlias = JsonAssetReader.readRaw("assets/clients/Alias/" + fallbackAssetName + ".json", false);
        if (fallbackAlias == null) fallbackAlias = "{\"methodAlias\":{}}";

        // 1. Try APK-fingerprint-keyed disk cache first (< 2ms)
        String cachedJson = readValidCache(apkStamp);
        if (cachedJson != null) {
            Logger.l("DexKit cache hit for apkStamp=" + apkStamp);
            return ClientObfuscationData.parse(cachedJson, fallbackAlias);
        }

        // 2. Run DexKit + structural resolution
        if (apkPath == null || apkPath.isEmpty()) {
            Logger.w("DexKit skipped: hostApkPath unavailable, using static fallback.");
            return fallbackJson != null ? ClientObfuscationData.parse(fallbackJson, fallbackAlias) : null;
        }

        long startMs = System.currentTimeMillis();
        Map<String, String> classes = new HashMap<>();
        Map<String, String> fields = new HashMap<>();
        Map<String, String> methods = new HashMap<>();

        // Seed with static fallback first so any unresolved edge-case still has a fallback
        seedFromFallback(fallbackJson, classes, fields, methods);

        int resolvedClasses = 0;
        int resolvedFields = 0;
        int resolvedMethods = 0;

        try {
            Map<String, String> dynClasses = new HashMap<>();
            Map<String, String> dynFields = new HashMap<>();
            Map<String, String> dynMethods = new HashMap<>();

            // Phase A: Fast structural reflection anchors (zero DEX I/O)
            resolveReflectionAnchors(classLoader, dynClasses, dynFields, dynMethods);

            // Phase B: DexKit bytecode & string/number queries
            System.loadLibrary("dexkit");
            try (DexKitBridge bridge = DexKitBridge.create(apkPath)) {
                resolveWithDexKit(bridge, dynClasses, dynFields, dynMethods);
            }

            classes.putAll(dynClasses);
            fields.putAll(dynFields);
            methods.putAll(dynMethods);

            resolvedClasses = dynClasses.size();
            resolvedFields = dynFields.size();
            resolvedMethods = dynMethods.size();

            String generatedJson = buildJson(apkStamp, classes, fields, methods);
            writeCache(generatedJson);

            long elapsed = System.currentTimeMillis() - startMs;
            Logger.l("DexKit resolved " + resolvedClasses + " classes, "
                    + resolvedFields + " fields, " + resolvedMethods
                    + " methods in " + elapsed + "ms (cached for " + apkStamp + ")");

            return ClientObfuscationData.parse(generatedJson, fallbackAlias);
        } catch (Throwable t) {
            Logger.e(t);
            return fallbackJson != null ? ClientObfuscationData.parse(fallbackJson, fallbackAlias) : null;
        }
    }

    // -------------------------------------------------------------------------
    // Phase A: Reflection anchors on unobfuscated Telegram classes
    // -------------------------------------------------------------------------

    private static void resolveReflectionAnchors(
            ClassLoader cl,
            Map<String, String> classes,
            Map<String, String> fields,
            Map<String, String> methods
    ) {
        // ApplicationLoader <- ApplicationLoaderImpl.super
        Class<?> appLoaderImpl = ReflectHelper.findClassIfExists("org.telegram.messenger.ApplicationLoaderImpl", cl);
        if (appLoaderImpl != null && appLoaderImpl.getSuperclass() != null) {
            Class<?> appLoader = appLoaderImpl.getSuperclass();
            classes.put("org.telegram.messenger.ApplicationLoader", appLoader.getName());
            for (Field f : appLoader.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) && f.getType() == Context.class) {
                    fields.put("ApplicationLoader#applicationContext", f.getName());
                    break;
                }
            }
        }

        // BaseFragment <- ProfileActivity.super
        Class<?> profileActivity = ReflectHelper.findClassIfExists("org.telegram.ui.ProfileActivity", cl);
        if (profileActivity != null && profileActivity.getSuperclass() != null) {
            Class<?> baseFragment = profileActivity.getSuperclass();
            classes.put("org.telegram.ui.ActionBar.BaseFragment", baseFragment.getName());

            putReturnType(baseFragment, "getActionBar", "org.telegram.ui.ActionBar.ActionBar", classes);
            putReturnType(baseFragment, "getFileLoader", "org.telegram.messenger.FileLoader", classes);
            putReturnType(baseFragment, "getMessagesController", "org.telegram.messenger.MessagesController", classes);
            putReturnType(baseFragment, "getMessagesStorage", "org.telegram.messenger.MessagesStorage", classes);
            putReturnType(baseFragment, "getNotificationCenter", "org.telegram.messenger.NotificationCenter", classes);
            putReturnType(baseFragment, "getNotificationsController", "org.telegram.messenger.NotificationsController", classes);
            putReturnType(baseFragment, "getSecretChatHelper", "org.telegram.messenger.SecretChatHelper", classes);
            putReturnType(baseFragment, "getUserConfig", "org.telegram.messenger.UserConfig", classes);
            putReturnType(baseFragment, "getListViewForSimpleGlass", "org.telegram.ui.Components.RecyclerListView", classes);
        }

        // BaseController <- MessagesController.super
        String mcName = classes.get("org.telegram.messenger.MessagesController");
        if (mcName != null) {
            Class<?> mc = ReflectHelper.findClassIfExists(mcName, cl);
            if (mc != null && mc.getSuperclass() != null) {
                classes.put("org.telegram.messenger.BaseController", mc.getSuperclass().getName());
            }
        }

        // ActionBar$ActionBarMenuOnItemClick <- ActionBar.setActionBarMenuOnItemClick(param0)
        String abName = classes.get("org.telegram.ui.ActionBar.ActionBar");
        if (abName != null) {
            Class<?> ab = ReflectHelper.findClassIfExists(abName, cl);
            if (ab != null) {
                for (Method m : ab.getDeclaredMethods()) {
                    if (m.getName().equals("setActionBarMenuOnItemClick") && m.getParameterTypes().length == 1) {
                        Class<?> clickCls = m.getParameterTypes()[0];
                        classes.put("org.telegram.ui.ActionBar.ActionBar$ActionBarMenuOnItemClick", clickCls.getName());
                        methods.put("ActionBar#setActionBarMenuOnItemClick", "setActionBarMenuOnItemClick");
                        for (Method cm : clickCls.getDeclaredMethods()) {
                            if (cm.getParameterTypes().length == 1 && cm.getParameterTypes()[0] == int.class && cm.getReturnType() == void.class) {
                                methods.put("ActionBar$ActionBarMenuOnItemClick#onItemClick", cm.getName());
                                break;
                            }
                        }
                        break;
                    }
                }
            }
        }

        // AlertDialog$Builder & AlertDialog$OnButtonClickListener
        Class<?> alertBuilder = ReflectHelper.findClassIfExists("org.telegram.ui.ActionBar.AlertDialog$Builder", cl);
        if (alertBuilder != null) {
            classes.put("org.telegram.ui.ActionBar.AlertDialog$Builder", alertBuilder.getName());
            classes.put("org.telegram.ui.ActionBar.AlertDialog.Builder", alertBuilder.getName());
            for (Field f : alertBuilder.getDeclaredFields()) {
                if (!f.getType().isArray() && !f.getType().isPrimitive()) {
                    fields.put("AlertDialog$Builder#alertDialog", f.getName());
                    break;
                }
            }
            for (Method m : alertBuilder.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (p.length == 1 && p[0] == android.view.View.class && m.getReturnType() == void.class) {
                    methods.put("AlertDialog$Builder#setView", m.getName());
                } else if (p.length == 0 && m.getReturnType() != void.class && !m.getReturnType().isPrimitive()) {
                    methods.put("AlertDialog$Builder#show", m.getName());
                } else if (p.length == 2 && p[0] == CharSequence.class && !p[1].getName().startsWith("android.") && !p[1].getName().startsWith("java.")) {
                    methods.put("AlertDialog$Builder#setPositiveButton", m.getName());
                    Class<?> listener = p[1];
                    classes.put("org.telegram.ui.ActionBar.AlertDialog$OnButtonClickListener", listener.getName());
                    for (Method lm : listener.getDeclaredMethods()) {
                        if (lm.getParameterTypes().length == 2 && lm.getParameterTypes()[1] == int.class) {
                            methods.put("AlertDialog$OnButtonClickListener#onClick", lm.getName());
                            break;
                        }
                    }
                }
            }
        }

        // LongSparseArray <- NotificationsController(LongSparseArray, boolean)
        String ncName = classes.get("org.telegram.messenger.NotificationsController");
        if (ncName != null) {
            Class<?> nc = ReflectHelper.findClassIfExists(ncName, cl);
            if (nc != null) {
                for (Method m : nc.getDeclaredMethods()) {
                    Class<?>[] p = m.getParameterTypes();
                    if (p.length == 2 && p[1] == boolean.class && !p[0].isPrimitive() && !p[0].getName().startsWith("java.") && !p[0].getName().startsWith("android.")) {
                        Class<?> lsa = p[0];
                        classes.put("androidx.collection.LongSparseArray", lsa.getName());
                        methods.put("NotificationsController#removeDeletedMessagesFromNotifications", m.getName());
                        for (Method lm : lsa.getDeclaredMethods()) {
                            Class<?>[] lp = lm.getParameterTypes();
                            if (lp.length == 1 && lp[0] == long.class && lm.getReturnType() == Object.class) {
                                methods.put("LongSparseArray#get", lm.getName());
                                break;
                            }
                        }
                        break;
                    }
                }
            }
        }

        // PhotoViewer -> MessageObject, ChatActivity, PhotoViewerProvider, PlaceProviderObject
        Class<?> photoViewer = ReflectHelper.findClassIfExists("org.telegram.ui.PhotoViewer", cl);
        if (photoViewer != null) {
            for (Method m : photoViewer.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (Modifier.isStatic(m.getModifiers()) && p.length == 0 && m.getReturnType() == photoViewer) {
                    methods.put("PhotoViewer#getInstance", m.getName());
                } else if (p.length == 3 && p[0] == android.app.Activity.class) {
                    methods.put("PhotoViewer#setParentActivity", m.getName());
                } else if (p.length == 6 && !p[0].getName().startsWith("java.") && !p[1].isPrimitive() && p[2] == long.class && p[3] == long.class && p[4] == long.class && m.getReturnType() == boolean.class) {
                    methods.put("PhotoViewer#openPhoto", m.getName());
                    classes.put("org.telegram.messenger.MessageObject", p[0].getName());
                    classes.put("org.telegram.ui.ChatActivity", p[1].getName());
                    Class<?> provider = p[5];
                    classes.put("org.telegram.ui.PhotoViewer$PhotoViewerProvider", provider.getName());
                    for (Method pm : provider.getDeclaredMethods()) {
                        Class<?>[] pp = pm.getParameterTypes();
                        if (pp.length == 5 && pp[0] == p[0] && pp[2] == int.class && pp[3] == boolean.class && pp[4] == boolean.class) {
                            methods.put("PhotoViewer$PhotoViewerProvider#getPlaceForPhoto", pm.getName());
                            Class<?> placeObj = pm.getReturnType();
                            classes.put("org.telegram.ui.PhotoViewer$PlaceProviderObject", placeObj.getName());
                            for (Field pf : placeObj.getDeclaredFields()) {
                                if (pf.getType().getName().equals("org.telegram.messenger.ImageReceiver")) {
                                    fields.put("PhotoViewer$PlaceProviderObject#imageReceiver", pf.getName());
                                    break;
                                }
                            }
                            break;
                        }
                    }
                }
            }
        }

        // SecretMediaViewer -> closePhoto(boolean, boolean):boolean
        Class<?> smv = ReflectHelper.findClassIfExists("org.telegram.ui.SecretMediaViewer", cl);
        if (smv != null) {
            String msgObjName = classes.get("org.telegram.messenger.MessageObject");
            for (Method m : smv.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (p.length == 2 && p[0] == boolean.class && p[1] == boolean.class && m.getReturnType() == boolean.class) {
                    methods.put("SecretMediaViewer#closePhoto", m.getName());
                } else if (msgObjName != null && p.length == 4 && p[0].getName().equals(msgObjName)) {
                    methods.put("SecretMediaViewer#openMedia", m.getName());
                }
            }
        }

        // TLRPC$Peer <- TLRPC$Message#from_id
        Class<?> tlMessage = ReflectHelper.findClassIfExists("org.telegram.tgnet.TLRPC$Message", cl);
        if (tlMessage != null) {
            try {
                Field fromId = tlMessage.getField("from_id");
                classes.put("org.telegram.tgnet.TLRPC$Peer", fromId.getType().getName());
            } catch (Throwable ignored) {}
        }

        // SimpleTextView <- ActionBar#getTitleTextView() & ActionBarMenuItem <- ActionBar#getActionMode()
        if (abName != null) {
            Class<?> ab = ReflectHelper.findClassIfExists(abName, cl);
            if (ab != null) {
                try {
                    Method getTitle = ab.getDeclaredMethod("getTitleTextView");
                    Class<?> stv = getTitle.getReturnType();
                    if (stv != void.class && !stv.isPrimitive()) {
                        classes.put("org.telegram.ui.ActionBar.SimpleTextView", stv.getName());
                        for (Method sm : stv.getDeclaredMethods()) {
                            Class<?>[] sp = sm.getParameterTypes();
                            if (sm.getReturnType() == boolean.class) {
                                if (sp.length == 1 && sp[0] == CharSequence.class) {
                                    methods.put("SimpleTextView#setText", sm.getName());
                                } else if (sp.length == 2 && sp[0] == CharSequence.class && sp[1] == boolean.class) {
                                    methods.put("SimpleTextView#setText2", sm.getName());
                                }
                            }
                        }
                    }
                } catch (Throwable ignored) {}

                try {
                    Method getActionMode = ab.getDeclaredMethod("getActionMode");
                    Class<?> abMenu = getActionMode.getReturnType();
                    if (abMenu != void.class && !abMenu.isPrimitive()) {
                        Class<?> abMenuItem = null;
                        for (Method mm : abMenu.getDeclaredMethods()) {
                            Class<?>[] mp = mm.getParameterTypes();
                            if (mp.length == 2 && mp[0] == int.class && mp[1] == int.class
                                    && mm.getReturnType() != void.class && !mm.getReturnType().isPrimitive()
                                    && !mm.getReturnType().getName().startsWith("android.")) {
                                abMenuItem = mm.getReturnType();
                                break;
                            }
                        }
                        if (abMenuItem != null) {
                            classes.put("org.telegram.ui.ActionBar.ActionBarMenuItem", abMenuItem.getName());
                            for (Method im : abMenuItem.getDeclaredMethods()) {
                                Class<?>[] ip = im.getParameterTypes();
                                if (ip.length == 3 && ip[0] == int.class && ip[1] == int.class
                                        && (ip[2] == CharSequence.class || ip[2] == String.class)
                                        && im.getReturnType() != void.class && !im.getReturnType().isPrimitive()) {
                                    if (android.view.View.class.isAssignableFrom(im.getReturnType())) {
                                        methods.put("ActionBarMenuItem#addSubItem", im.getName());
                                    } else {
                                        methods.put("ActionBarMenuItem#lazilyAddSubItem", im.getName());
                                    }
                                }
                            }
                        }
                    }
                } catch (Throwable ignored) {}
            }
        }

        // LaunchActivity#frameLayout
        Class<?> launchAct = ReflectHelper.findClassIfExists("org.telegram.ui.LaunchActivity", cl);
        if (launchAct != null) {
            for (Field f : launchAct.getDeclaredFields()) {
                if (f.getType() == android.widget.FrameLayout.class) {
                    fields.put("LaunchActivity#frameLayout", f.getName());
                    break;
                }
            }
        }

        // MessagesStorage#database
        String msName = classes.get("org.telegram.messenger.MessagesStorage");
        if (msName != null) {
            Class<?> ms = ReflectHelper.findClassIfExists(msName, cl);
            if (ms != null) {
                for (Field f : ms.getDeclaredFields()) {
                    if (f.getType().getName().equals("org.telegram.SQLite.SQLiteDatabase")) {
                        if (!fields.containsKey("MessagesStorage#database") || f.getName().length() <= 1) {
                            fields.put("MessagesStorage#database", f.getName());
                        }
                    }
                }
            }
        }

        // MessageObject#messageOwner
        String msgObjName2 = classes.get("org.telegram.messenger.MessageObject");
        if (msgObjName2 != null) {
            Class<?> mo = ReflectHelper.findClassIfExists(msgObjName2, cl);
            if (mo != null) {
                for (Field f : mo.getDeclaredFields()) {
                    if (f.getType().getName().equals("org.telegram.tgnet.TLRPC$Message")) {
                        fields.put("MessageObject#messageOwner", f.getName());
                        break;
                    }
                }
            }
        }
    }

    private static void putReturnType(Class<?> owner, String methodName, String logicalName, Map<String, String> classes) {
        try {
            Method m = owner.getDeclaredMethod(methodName);
            Class<?> ret = m.getReturnType();
            if (ret != void.class && !ret.isPrimitive()) {
                classes.put(logicalName, ret.getName());
            }
        } catch (Throwable ignored) {}
    }

    // -------------------------------------------------------------------------
    // Phase B: DexKit bytecode, string-literal, and number-literal queries
    // -------------------------------------------------------------------------

    private static void resolveWithDexKit(
            DexKitBridge bridge,
            Map<String, String> classes,
            Map<String, String> fields,
            Map<String, String> methods
    ) {
        String mcCls = classes.get("org.telegram.messenger.MessagesController");
        String msCls = classes.get("org.telegram.messenger.MessagesStorage");
        String ucCls = classes.get("org.telegram.messenger.UserConfig");
        String flCls = classes.get("org.telegram.messenger.FileLoader");
        String ncCls = classes.get("org.telegram.messenger.NotificationCenter");
        String chatCls = classes.get("org.telegram.ui.ChatActivity");
        String msgObjCls = classes.get("org.telegram.messenger.MessageObject");
        String baseFragCls = classes.get("org.telegram.ui.ActionBar.BaseFragment");

        // 0. Resolve R8-obfuscated tgnet TL classes (Telegram 13.5.0+)
        resolveObfuscatedTlClasses(bridge, classes);

        String tlUserCls = classes.getOrDefault("org.telegram.tgnet.TLRPC$User", "org.telegram.tgnet.TLRPC$User");
        String tlUserFullCls = classes.getOrDefault("org.telegram.tgnet.TLRPC$UserFull", "org.telegram.tgnet.TLRPC$UserFull");
        String tlChatCls = classes.getOrDefault("org.telegram.tgnet.TLRPC$Chat", "org.telegram.tgnet.TLRPC$Chat");
        String tlInputChannelCls = classes.getOrDefault("org.telegram.tgnet.TLRPC$InputChannel", "org.telegram.tgnet.TLRPC$InputChannel");
        String tlMessagesMessagesCls = classes.getOrDefault("org.telegram.tgnet.TLRPC$messages_Messages", "org.telegram.tgnet.TLRPC$messages_Messages");

        // 1. DispatchQueue & Utilities.stageQueue ("stageQueue")
        MethodData utilClinit = first(bridge.findMethod(FindMethod.create().matcher(
                MethodMatcher.create().declaredClass("org.telegram.messenger.Utilities").usingStrings("stageQueue")
        )));
        if (utilClinit != null) {
            for (UsingFieldData uf : utilClinit.getUsingFields()) {
                FieldData fd = uf.getField();
                String tName = fd.getTypeName();
                if (fd.getClassName().equals("org.telegram.messenger.Utilities")
                        && !tName.startsWith("java.")
                        && !tName.startsWith("android.")
                        && !tName.startsWith("[")) {
                    MethodData postRunCandidate = first(bridge.findMethod(FindMethod.create().matcher(
                            MethodMatcher.create().declaredClass(tName)
                                    .paramTypes("java.lang.Runnable").returnType("void")
                                    .usingNumbers(0L)
                    )));
                    if (postRunCandidate != null) {
                        classes.put("org.telegram.messenger.DispatchQueue", tName);
                        fields.put("Utilities#stageQueue", fd.getName());
                        methods.put("DispatchQueue#postRunnable", postRunCandidate.getName());
                        break;
                    }
                }
            }
        }
        String dqCls = classes.get("org.telegram.messenger.DispatchQueue");
        if (dqCls != null && !methods.containsKey("DispatchQueue#postRunnable")) {
            MethodData postRun = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(dqCls).paramTypes("java.lang.Runnable").returnType("void")
                            .usingNumbers(0L)
            )));
            if (postRun != null) {
                methods.put("DispatchQueue#postRunnable", postRun.getName());
            }
        }

        // 2. UserConfig (selectedAccount, getInstance, getClientUserId, getCurrentUser, isPremium)
        if (ucCls != null) {
            MethodData loadCfg = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(ucCls).usingStrings("selectedAccount")
            )));
            if (loadCfg != null) {
                for (UsingFieldData uf : loadCfg.getUsingFields()) {
                    if (uf.getField().getClassName().equals(ucCls) && uf.getField().getTypeName().equals("int")) {
                        fields.put("UserConfig#selectedAccount", uf.getField().getName());
                        break;
                    }
                }
            }
            MethodData getInst = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(ucCls).paramTypes("int").returnType(ucCls)
            )));
            if (getInst != null) methods.put("UserConfig#getInstance", getInst.getName());

            MethodData getClientId = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(ucCls).paramCount(0).returnType("long")
            )));
            if (getClientId != null) methods.put("UserConfig#getClientUserId", getClientId.getName());

            MethodData getCurUser = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(ucCls).paramCount(0).returnType(tlUserCls)
            )));
            if (getCurUser != null) methods.put("UserConfig#getCurrentUser", getCurUser.getName());

            MethodData setCurUser = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(ucCls).paramTypes(tlUserCls).returnType("void")
            )));
            if (setCurUser != null) methods.put("UserConfig#setCurrentUser", setCurUser.getName());

            MethodData isPrem = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(ucCls).paramCount(0).returnType("boolean")
            )));
            for (MethodData m : bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(ucCls).paramCount(0).returnType("boolean")
            ))) {
                for (UsingFieldData uf : m.getUsingFields()) {
                    if (uf.getField().getClassName().equals(tlUserCls) && uf.getField().getName().equals("premium")) {
                        methods.put("UserConfig#isPremium", m.getName());
                        break;
                    }
                }
            }
            if (!methods.containsKey("UserConfig#isPremium") && isPrem != null) {
                methods.put("UserConfig#isPremium", isPrem.getName());
            }
        }

        // 3. SharedConfig ("appUpdateCheckTime", "appUpdate") & isAppUpdateAvailable
        ClassData sharedCfg = first(bridge.findClass(FindClass.create().matcher(
                ClassMatcher.create().usingStrings("appUpdateCheckTime", "appUpdate")
        )));
        if (sharedCfg != null) {
            classes.put("org.telegram.messenger.SharedConfig", sharedCfg.getName());
            for (MethodData m : bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(sharedCfg.getName()).paramCount(0).returnType("boolean")
            ))) {
                for (UsingFieldData uf : m.getUsingFields()) {
                    if (uf.getField().getTypeName().equals("org.telegram.tgnet.TLRPC$TL_help_appUpdate")) {
                        methods.put("SharedConfig#isAppUpdateAvailable", m.getName());
                        break;
                    }
                }
            }
        }

        // 4. FileLoadOperation (updateParams: uses 131072 and 2097152000L)
        MethodData updateParams = first(bridge.findMethod(FindMethod.create().matcher(
                MethodMatcher.create().paramCount(0).returnType("void").usingNumbers(131072, 2097152000L)
        )));
        if (updateParams != null) {
            String floCls = updateParams.getClassName();
            classes.put("org.telegram.messenger.FileLoadOperation", floCls);
            methods.put("FileLoadOperation#updateParams", updateParams.getName());
        }

        // 5. FileLoader (getInstance, getPathToMessage)
        if (flCls != null) {
            MethodData flInst = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(flCls).paramTypes("int").returnType(flCls)
            )));
            if (flInst != null) methods.put("FileLoader#getInstance", flInst.getName());

            MethodData pathToMsg = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(flCls).paramTypes("org.telegram.tgnet.TLRPC$Message").returnType("java.io.File")
            )));
            if (pathToMsg != null) methods.put("FileLoader#getPathToMessage", pathToMsg.getName());
        }

        // 6. LocaleController (class has FastDateFormat fields; formatShortNumber uses "K","M" with (int[], int) or (int, int[]))
        MethodData fmtShort = first(bridge.findMethod(FindMethod.create().matcher(
                MethodMatcher.create()
                        .declaredClass(ClassMatcher.create().fields(FieldsMatcher.create().addForType("org.telegram.messenger.time.FastDateFormat")))
                        .returnType("java.lang.String")
                        .paramTypes("int[]", "int")
                        .usingStrings("K", "M")
        )));
        if (fmtShort == null) {
            fmtShort = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create()
                            .declaredClass(ClassMatcher.create().fields(FieldsMatcher.create().addForType("org.telegram.messenger.time.FastDateFormat")))
                            .returnType("java.lang.String")
                            .paramTypes("int", "int[]")
                            .usingStrings("K", "M")
            )));
        }
        if (fmtShort != null) {
            String lcCls = fmtShort.getClassName();
            classes.put("org.telegram.messenger.LocaleController", lcCls);
            methods.put("LocaleController#formatShortNumber", fmtShort.getName());

            MethodData lcInst = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(lcCls).paramCount(0).returnType(lcCls)
            )));
            if (lcInst != null) methods.put("LocaleController#getInstance", lcInst.getName());
        }

        // 7. SettingsActivity$SettingCell$Factory, SettingCell, UItem, UniversalAdapter, SettingsActivity
        MethodData factoryOf = first(bridge.findMethod(FindMethod.create().matcher(
                MethodMatcher.create().paramTypes(
                        "int", "int", "int", "int",
                        "java.lang.CharSequence", "java.lang.CharSequence", "java.lang.CharSequence"
                )
        )));
        if (factoryOf != null) {
            String factoryCls = factoryOf.getClassName();
            String uItemCls = factoryOf.getReturnTypeName();
            classes.put("org.telegram.ui.SettingsActivity$SettingCell$Factory", factoryCls);
            classes.put("org.telegram.ui.Components.UItem", uItemCls);
            methods.put("SettingsActivity$SettingCell$Factory#of", factoryOf.getName());

            // bindView(View, UItem, boolean, UniversalAdapter, ...)
            MethodData bindView = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(factoryCls).paramCount(5).returnType("void")
            )));
            if (bindView != null) {
                methods.put("SettingsActivity$SettingCell$Factory#bindView", bindView.getName());
                List<String> pts = bindView.getParamTypeNames();
                if (pts.size() >= 4) {
                    classes.put("org.telegram.ui.Components.UniversalAdapter", pts.get(3));
                }
                // SettingCell is created by factory's createView (returns View, instantiates SettingCell)
                for (UsingFieldData uf : bindView.getUsingFields()) {
                    if (uf.getField().getTypeName().equals("android.widget.ImageView")) {
                        classes.put("org.telegram.ui.SettingsActivity$SettingCell", uf.getField().getClassName());
                        fields.put("SettingsActivity$SettingCell#iconView", uf.getField().getName());
                        break;
                    }
                }
            }

            // SettingsActivity: subclass of BaseFragment that has fillItems(ArrayList) and onClick(UItem)
            if (baseFragCls != null) {
                for (ClassData cd : bridge.findClass(FindClass.create().matcher(
                        ClassMatcher.create().superClass(baseFragCls)
                ))) {
                    MethodData fill = first(cd.findMethod(FindMethod.create().matcher(
                            MethodMatcher.create().paramTypes("java.util.ArrayList").returnType("void")
                    )));
                    MethodData click = first(cd.findMethod(FindMethod.create().matcher(
                            MethodMatcher.create().paramTypes(uItemCls).returnType("void")
                    )));
                    if (fill != null && click != null) {
                        boolean callsFactory = false;
                        for (MethodData inv : fill.getInvokes()) {
                            if (inv.getClassName().equals(factoryCls)) {
                                callsFactory = true;
                                break;
                            }
                        }
                        if (callsFactory) {
                            classes.put("org.telegram.ui.SettingsActivity", cd.getName());
                            methods.put("SettingsActivity#fillItems", fill.getName());
                            methods.put("SettingsActivity#onClick", click.getName());
                            break;
                        }
                    }
                }
            }
        }

        // 8. MessagesController (getInstance, processUpdateArray, deleteMessages, isChatNoForwards, isUserNoForwards, processNewDifferenceParams, checkPromoInfoInternal)
        if (mcCls != null) {
            MethodData mcInst = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(mcCls).paramTypes("int").returnType(mcCls)
            )));
            if (mcInst != null) methods.put("MessagesController#getInstance", mcInst.getName());

            MethodData procUpdate = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(mcCls)
                            .paramTypes("java.util.ArrayList", "java.util.ArrayList", "java.util.ArrayList", "boolean", "int")
                            .returnType("boolean")
            )));
            if (procUpdate != null) methods.put("MessagesController#processUpdateArray", procUpdate.getName());

            MethodData delMsg = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(mcCls).paramTypes(
                            "java.util.ArrayList", "java.util.ArrayList", "org.telegram.tgnet.TLRPC$EncryptedChat",
                            "long", "boolean", "int", "boolean", "long", "org.telegram.tgnet.TLMethod", "int", "boolean", "int"
                    ).returnType("void")
            )));
            if (delMsg == null) {
                delMsg = first(bridge.findMethod(FindMethod.create().matcher(
                        MethodMatcher.create().declaredClass(mcCls).paramTypes(
                                "java.util.ArrayList", "java.util.ArrayList", "org.telegram.tgnet.TLRPC$EncryptedChat",
                                "long", "boolean", "int", "boolean", "long", "org.telegram.tgnet.TLObject", "int", "boolean", "int"
                        ).returnType("void")
                )));
            }
            if (delMsg != null) methods.put("MessagesController#deleteMessages", delMsg.getName());

            MethodData noFwdChat = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(mcCls).paramTypes(tlChatCls).returnType("boolean")
            )));
            if (noFwdChat != null) methods.put("MessagesController#isChatNoForwards", noFwdChat.getName());

            MethodData noFwdUser = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(mcCls).paramTypes(tlUserFullCls).returnType("boolean")
            )));
            if (noFwdUser != null) methods.put("MessagesController#isUserNoForwards", noFwdUser.getName());

            MethodData diffParams = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(mcCls).usingStrings("processNewDifferenceParams seq = -1 pts = ")
            )));
            if (diffParams != null) methods.put("MessagesController#processNewDifferenceParams", diffParams.getName());

            MethodData checkPromo = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(mcCls).paramTypes("boolean").returnType("void")
                            .usingStrings("proxyDialogAddress", "nextPromoInfoCheckTime")
            )));
            if (checkPromo != null) methods.put("MessagesController#checkPromoInfoInternal", checkPromo.getName());

            MethodData inputChan = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(mcCls).paramTypes("long").returnType(tlInputChannelCls)
            )));
            if (inputChan != null) methods.put("MessagesController#getInputChannel", inputChan.getName());
        }

        // 9. MessagesStorage (getInstance, markMessagesAsDeleted, putMessages, database, storageQueue)
        if (msCls != null) {
            MethodData msInst = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(msCls).paramTypes("int").returnType(msCls)
            )));
            if (msInst != null) methods.put("MessagesStorage#getInstance", msInst.getName());

            MethodData markDel = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(msCls)
                            .paramTypes("long", "java.util.ArrayList", "boolean", "boolean", "int", "int")
            )));
            if (markDel != null) methods.put("MessagesStorage#markMessagesAsDeleted", markDel.getName());

            // putMessages calls storageQueue.postRunnable(...) with messages_Messages
            for (MethodData m : bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(msCls).paramTypes(
                            "int", "int", "int", "long", "long", tlMessagesMessagesCls, "boolean"
                    ).returnType("void")
            ))) {
                if (dqCls != null) {
                    boolean postsToQueue = false;
                    for (MethodData inv : m.getInvokes()) {
                        if (inv.getClassName().equals(dqCls)) {
                            postsToQueue = true;
                            break;
                        }
                    }
                    if (postsToQueue) {
                        methods.put("MessagesStorage#putMessages", m.getName());
                        break;
                    }
                }
            }

            if (dqCls != null) {
                ClassData msData = first(bridge.findClass(FindClass.create().matcher(ClassMatcher.create().className(msCls))));
                if (msData != null) {
                    for (FieldData fd : msData.getFields()) {
                        if (fd.getTypeName().equals(dqCls)) {
                            fields.put("MessagesStorage#storageQueue", fd.getName());
                            break;
                        }
                    }
                }
            }
        }

        // 10. ChatActivity (fillMessageMenu, scrollToMessageId)
        if (chatCls != null && msgObjCls != null) {
            MethodData fillMenu = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(chatCls)
                            .paramTypes(msgObjCls, "java.util.ArrayList", "java.util.ArrayList", "java.util.ArrayList")
                            .returnType("void")
            )));
            if (fillMenu != null) methods.put("ChatActivity#fillMessageMenu", fillMenu.getName());

            MethodData scrollTo = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(chatCls)
                            .paramTypes("int", "int", "boolean", "int", "boolean", "int")
                            .returnType("void")
            )));
            if (scrollTo != null) methods.put("ChatActivity#scrollToMessageId", scrollTo.getName());
        }

        // 11. ChatMessageCell (measureTime uses 2592000, 1209600, 604800, 86400) & Theme.chat_timePaint
        if (msgObjCls != null) {
            MethodData measureTime = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().paramTypes(msgObjCls).returnType("void")
                            .usingNumbers(2592000, 1209600, 604800, 86400)
            )));
            if (measureTime != null) {
                classes.put("org.telegram.ui.Cells.ChatMessageCell", measureTime.getClassName());
                methods.put("ChatMessageCell#measureTime", measureTime.getName());
                for (UsingFieldData uf : measureTime.getUsingFields()) {
                    if (uf.getField().getTypeName().equals("android.text.TextPaint")) {
                        classes.put("org.telegram.ui.ActionBar.Theme", uf.getField().getClassName());
                        fields.put("Theme#chat_timePaint", uf.getField().getName());
                        break;
                    }
                }
            }
        }

        // 12. PeerStoriesView$StoryItemHolder (allowScreenshots: class has TL_stories$StoryItem, method reads noforwards)
        for (ClassData cd : bridge.findClass(FindClass.create().matcher(
                ClassMatcher.create().fields(FieldsMatcher.create().addForType("org.telegram.tgnet.tl.TL_stories$StoryItem"))
        ))) {
            for (MethodData m : cd.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().paramCount(0).returnType("boolean")
            ))) {
                boolean readsNoFwd = false;
                for (UsingFieldData uf : m.getUsingFields()) {
                    if (uf.getField().getClassName().equals("org.telegram.tgnet.tl.TL_stories$StoryItem")
                            && uf.getField().getName().equals("noforwards")) {
                        readsNoFwd = true;
                        break;
                    }
                }
                if (readsNoFwd) {
                    classes.put("org.telegram.ui.Stories.PeerStoriesView$StoryItemHolder", cd.getName());
                    methods.put("PeerStoriesView$StoryItemHolder#allowScreenshots", m.getName());
                    break;
                }
            }
        }

        // 13. NotificationCenter.tlSchemeParseException (field read in LaunchActivity.didReceivedNotification)
        if (ncCls != null) {
            MethodData didRec = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass("org.telegram.ui.LaunchActivity").name("didReceivedNotification")
            )));
            // Also find postNotificationName(int, Object...)
            for (MethodData m : bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(ncCls).paramTypes("int", "java.lang.Object[]").returnType("void")
            ))) {
                if (m.getInvokes().size() > 3) {
                    methods.put("NotificationCenter#postNotificationName", m.getName());
                    break;
                }
            }
            if (didRec != null) {
                for (UsingFieldData uf : didRec.getUsingFields()) {
                    if (uf.getField().getClassName().equals(ncCls) && uf.getField().getTypeName().equals("int")) {
                        // tlSchemeParseException is checked near TLParseException; keep static fallback unless uniquely identified
                    }
                }
            }
        }

        // 14. TextCheckCell (FrameLayout with Switch + 5-arg setTextAndValueAndCheck + 3-arg setTextAndCheck)
        ClassData tcc = first(bridge.findClass(FindClass.create().matcher(
                ClassMatcher.create().superClass("android.widget.FrameLayout")
                        .usingStrings("android.widget.Switch")
                        .fields(FieldsMatcher.create().addForType("org.telegram.ui.Components.Switch"))
                        .addMethod(MethodMatcher.create().paramTypes("java.lang.CharSequence", "boolean", "boolean").returnType("void"))
                        .addMethod(MethodMatcher.create().paramTypes("java.lang.String", "java.lang.String", "boolean", "boolean", "boolean").returnType("void"))
        )));
        if (tcc != null) {
            classes.put("org.telegram.ui.Cells.TextCheckCell", tcc.getName());
            MethodData setTextAndCheck = first(tcc.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().paramTypes("java.lang.CharSequence", "boolean", "boolean").returnType("void")
            )));
            if (setTextAndCheck != null) methods.put("TextCheckCell#setTextAndCheck", setTextAndCheck.getName());

            MethodData setTextValCheck = first(tcc.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().paramTypes("java.lang.String", "java.lang.String", "boolean", "boolean", "boolean").returnType("void")
            )));
            if (setTextValCheck != null) methods.put("TextCheckCell#setTextAndValueAndCheck", setTextValCheck.getName());
        }

        // 15. TextSettingsCell (FrameLayout with setText(CharSequence, boolean) and setTextAndValue(CharSequence, CharSequence, boolean, boolean))
        ClassData tsc = first(bridge.findClass(FindClass.create().matcher(
                ClassMatcher.create().superClass("android.widget.FrameLayout")
                        .addMethod(MethodMatcher.create().paramTypes("java.lang.CharSequence", "java.lang.CharSequence", "boolean", "boolean").returnType("void"))
                        .addMethod(MethodMatcher.create().name("getTextView").returnType("android.widget.TextView"))
        )));
        if (tsc != null) {
            classes.put("org.telegram.ui.Cells.TextSettingsCell", tsc.getName());
            MethodData setText = first(tsc.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().paramTypes("java.lang.CharSequence", "boolean").returnType("void")
            )));
            if (setText != null) methods.put("TextSettingsCell#setText", setText.getName());

            MethodData setTextVal = first(tsc.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().paramTypes("java.lang.CharSequence", "java.lang.CharSequence", "boolean", "boolean").returnType("void")
            )));
            if (setTextVal != null) methods.put("TextSettingsCell#setTextAndValue", setTextVal.getName());
        }

        // 16. HeaderCell (FrameLayout with setText(CharSequence), setText2(CharSequence), getTextView())
        ClassData hc = first(bridge.findClass(FindClass.create().matcher(
                ClassMatcher.create().superClass("android.widget.FrameLayout")
                        .addMethod(MethodMatcher.create().name("setText").paramTypes("java.lang.CharSequence").returnType("void"))
                        .addMethod(MethodMatcher.create().name("setText2").paramTypes("java.lang.CharSequence").returnType("void"))
                        .addMethod(MethodMatcher.create().name("getTextView").returnType("android.widget.TextView"))
        )));
        if (hc != null) {
            classes.put("org.telegram.ui.Cells.HeaderCell", hc.getName());
        }

        // 17. SecretChatHelper & sendScreenshotMessage(TLRPC$EncryptedChat, ArrayList, TLRPC$Message)
        String schCls = classes.get("org.telegram.messenger.SecretChatHelper");
        MethodMatcher sendShotMatcher = MethodMatcher.create()
                .paramTypes("org.telegram.tgnet.TLRPC$EncryptedChat", "java.util.ArrayList", "org.telegram.tgnet.TLRPC$Message")
                .returnType("void");
        if (schCls != null) {
            sendShotMatcher.declaredClass(schCls);
        }
        MethodData sendShot = first(bridge.findMethod(FindMethod.create().matcher(sendShotMatcher)));
        if (sendShot == null && schCls != null) {
            // Fallback: any void method on SecretChatHelper taking EncryptedChat + ArrayList
            for (MethodData m : bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(schCls).returnType("void")
            ))) {
                List<String> pts = m.getParamTypeNames();
                if (pts.contains("org.telegram.tgnet.TLRPC$EncryptedChat")
                        && pts.contains("java.util.ArrayList")) {
                    sendShot = m;
                    break;
                }
            }
        }
        if (sendShot != null) {
            classes.put("org.telegram.messenger.SecretChatHelper", sendShot.getClassName());
            methods.put("SecretChatHelper#sendScreenshotMessage", sendShot.getName());
        }

        // 18. AndroidUtilities & isTabletInternal()
        ClassData androidUtils = first(bridge.findClass(FindClass.create().matcher(
                ClassMatcher.create().fields(FieldsMatcher.create()
                        .addForType("android.graphics.Point")
                        .addForType("android.util.DisplayMetrics")
                        .addForType("java.lang.Boolean"))
        )));
        if (androidUtils != null) {
            classes.put("org.telegram.messenger.AndroidUtilities", androidUtils.getName());
            for (MethodData m : androidUtils.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().paramCount(0).returnType("boolean")
            ))) {
                boolean callsGetBool = false;
                for (MethodData inv : m.getInvokes()) {
                    if (inv.getClassName().equals("android.content.res.Resources")
                            && inv.getName().equals("getBoolean")) {
                        callsGetBool = true;
                        break;
                    }
                }
                if (callsGetBool) {
                    methods.put("AndroidUtilities#isTabletInternal", m.getName());
                    break;
                }
            }
        }

        // 19. FileLoadOperation ("writeFileQueue") & updateParams(131072, 524288) & chunk/request fields
        ClassData flo = first(bridge.findClass(FindClass.create().matcher(
                ClassMatcher.create().usingStrings("writeFileQueue")
        )));
        if (flo != null) {
            classes.put("org.telegram.messenger.FileLoadOperation", flo.getName());
            MethodData floUpdateParams = first(flo.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().paramCount(0).returnType("void")
                            .usingNumbers(131072, 524288)
            )));
            if (floUpdateParams != null) {
                methods.put("FileLoadOperation#updateParams", floUpdateParams.getName());
                java.util.List<String> reqFields = new java.util.ArrayList<>();
                for (UsingFieldData uf : floUpdateParams.getUsingFields()) {
                    if (!"Write".equals(String.valueOf(uf.getUsingType()))) continue;
                    FieldData fd = uf.getField();
                    if (!fd.getClassName().equals(flo.getName())) continue;
                    if (fd.getTypeName().equals("int") && !fields.containsKey("FileLoadOperation#downloadChunkSizeBig")) {
                        fields.put("FileLoadOperation#downloadChunkSizeBig", fd.getName());
                    } else if ((fd.getTypeName().equals("byte") || fd.getTypeName().equals("int"))
                            && !fd.getName().equals(fields.get("FileLoadOperation#downloadChunkSizeBig"))
                            && !reqFields.contains(fd.getName())) {
                        reqFields.add(fd.getName());
                    }
                }
                if (!reqFields.isEmpty()) {
                    fields.put("FileLoadOperation#maxDownloadRequests", reqFields.get(0));
                }
                if (reqFields.size() >= 2) {
                    fields.put("FileLoadOperation#maxDownloadRequestsBig", reqFields.get(1));
                }
            }
        }

        // 20. ChatActivity$ChatMessageCellDelegate & didPressImage(ChatMessageCell, float, float, boolean)
        String cmcCls = classes.get("org.telegram.ui.Cells.ChatMessageCell");
        if (chatCls != null && cmcCls != null) {
            for (ClassData cd : bridge.findClass(FindClass.create().matcher(
                    ClassMatcher.create().fields(FieldsMatcher.create().addForType(chatCls))
            ))) {
                MethodData didPressImg = first(cd.findMethod(FindMethod.create().matcher(
                        MethodMatcher.create()
                                .paramTypes(cmcCls, "float", "float", "boolean")
                                .returnType("void")
                )));
                if (didPressImg != null) {
                    classes.put("org.telegram.ui.ChatActivity$ChatMessageCellDelegate", cd.getName());
                    methods.put("ChatActivity$ChatMessageCellDelegate#didPressImage", didPressImg.getName());
                    break;
                }
            }
        }

        // 21. ChatActivity#processSelectedOption(int) & hasSelectedNoforwardsMessage()
        if (chatCls != null) {
            MethodData procOpt = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(chatCls)
                            .paramTypes("int").returnType("void")
                            .usingStrings("android.intent.extra.STREAM")
            )));
            if (procOpt != null) {
                methods.put("ChatActivity#processSelectedOption", procOpt.getName());
            }

            String noFwdChatMethod = methods.get("MessagesController#isChatNoForwards");
            if (mcCls != null && noFwdChatMethod != null) {
                for (MethodData m : bridge.findMethod(FindMethod.create().matcher(
                        MethodMatcher.create().declaredClass(chatCls).paramCount(0).returnType("boolean")
                ))) {
                    for (MethodData inv : m.getInvokes()) {
                        if (inv.getClassName().equals(mcCls) && inv.getName().equals(noFwdChatMethod)) {
                            methods.put("ChatActivity#hasSelectedNoforwardsMessage", m.getName());
                            break;
                        }
                    }
                    if (methods.containsKey("ChatActivity#hasSelectedNoforwardsMessage")) break;
                }
            }
        }

        // 22. ProfileActivity#updateProfileData(boolean) & createActionBarMenu(boolean)
        MethodData updateProf = first(bridge.findMethod(FindMethod.create().matcher(
                MethodMatcher.create().declaredClass("org.telegram.ui.ProfileActivity")
                        .paramTypes("boolean").returnType("void")
                        .usingStrings("OnlineCount", "Members")
        )));
        if (updateProf != null) {
            methods.put("ProfileActivity#updateProfileData", updateProf.getName());
        }

        String abMenuItemCls = classes.get("org.telegram.ui.ActionBar.ActionBarMenuItem");
        String addSubItemMethod = methods.get("ActionBarMenuItem#addSubItem");
        MethodData createMenu = first(bridge.findMethod(FindMethod.create().matcher(
                MethodMatcher.create().declaredClass("org.telegram.ui.ProfileActivity")
                        .paramTypes("boolean").returnType("void")
                        .usingStrings("DeleteTopics")
        )));
        if (createMenu == null && abMenuItemCls != null && addSubItemMethod != null) {
            for (MethodData m : bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass("org.telegram.ui.ProfileActivity")
                            .paramTypes("boolean").returnType("void")
            ))) {
                for (MethodData inv : m.getInvokes()) {
                    if (inv.getClassName().equals(abMenuItemCls) && inv.getName().equals(addSubItemMethod)) {
                        createMenu = m;
                        break;
                    }
                }
                if (createMenu != null) break;
            }
        }
        if (createMenu != null) {
            methods.put("ProfileActivity#createActionBarMenu", createMenu.getName());
        }

        // 23. PhotoViewer#setIsAboutToSwitchToIndex(boolean, boolean, boolean, int)
        MethodData switchIdx = first(bridge.findMethod(FindMethod.create().matcher(
                MethodMatcher.create().declaredClass("org.telegram.ui.PhotoViewer")
                        .paramTypes("boolean", "boolean", "boolean", "int").returnType("void")
                        .usingStrings("AutoDownloadPreloadVideoInfo")
        )));
        if (switchIdx == null) {
            for (MethodData m : bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass("org.telegram.ui.PhotoViewer")
                            .paramTypes("boolean", "boolean", "boolean", "int").returnType("void")
            ))) {
                for (UsingFieldData uf : m.getUsingFields()) {
                    if (uf.getField().getClassName().equals("org.telegram.ui.PhotoViewer")
                            && uf.getField().getTypeName().equals("android.widget.ImageView")) {
                        switchIdx = m;
                        break;
                    }
                }
                if (switchIdx != null) break;
            }
        }
        if (switchIdx != null) {
            methods.put("PhotoViewer#setIsAboutToSwitchToIndex", switchIdx.getName());
        }

        // 24. ChatMessageCell#currentTimeString from measureTime
        if (cmcCls != null && methods.containsKey("ChatMessageCell#measureTime")) {
            MethodData mt = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(cmcCls)
                            .name(methods.get("ChatMessageCell#measureTime"))
                            .paramCount(1).returnType("void")
            )));
            if (mt != null) {
                for (UsingFieldData uf : mt.getUsingFields()) {
                    FieldData fd = uf.getField();
                    if (fd.getClassName().equals(cmcCls) && fd.getTypeName().equals("java.lang.CharSequence")) {
                        fields.put("ChatMessageCell#currentTimeString", fd.getName());
                        break;
                    }
                }
            }
        }

        // 25. MessageObject#isSecret, isSecretMedia, canForwardMessage, getDialogIdMsg, getDialogId
        if (msgObjCls != null) {
            for (MethodData m : bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(msgObjCls).paramCount(0).returnType("boolean")
            ))) {
                boolean readsTtl = false;
                boolean readsTtlSec = false;
                boolean readsMedia = false;
                boolean readsNoFwd = false;
                for (UsingFieldData uf : m.getUsingFields()) {
                    String fn = uf.getField().getName();
                    if ("ttl".equals(fn)) readsTtl = true;
                    else if ("ttl_seconds".equals(fn)) readsTtlSec = true;
                    else if ("media".equals(fn)) readsMedia = true;
                    else if ("noforwards".equals(fn)) readsNoFwd = true;
                }
                if (readsTtl && readsTtlSec && !methods.containsKey("MessageObject#isSecret")) {
                    methods.put("MessageObject#isSecret", m.getName());
                } else if (readsMedia && readsTtlSec && !readsTtl && !methods.containsKey("MessageObject#isSecretMedia")) {
                    methods.put("MessageObject#isSecretMedia", m.getName());
                } else if (readsNoFwd && !methods.containsKey("MessageObject#canForwardMessage")) {
                    methods.put("MessageObject#canForwardMessage", m.getName());
                }
            }

            // MessageObject#getDialogId(TLRPC$Message):long (mapped as getDialogIdMsg)
            String getDialogIdMsgName = null;
            for (MethodData m : bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(msgObjCls)
                            .modifiers(Modifier.STATIC)
                            .paramTypes("org.telegram.tgnet.TLRPC$Message")
                            .returnType("long")
            ))) {
                boolean readsDialogId = false;
                boolean readsPeerId = false;
                for (UsingFieldData uf : m.getUsingFields()) {
                    String fn = uf.getField().getName();
                    if ("dialog_id".equals(fn)) readsDialogId = true;
                    else if ("peer_id".equals(fn)) readsPeerId = true;
                }
                if (readsDialogId && readsPeerId) {
                    getDialogIdMsgName = m.getName();
                    methods.put("MessageObject#getDialogIdMsg", getDialogIdMsgName);
                    break;
                }
            }

            // MessageObject#getDialogId():long (0-arg instance method delegating to getDialogIdMsg)
            if (getDialogIdMsgName != null) {
                for (MethodData m : bridge.findMethod(FindMethod.create().matcher(
                        MethodMatcher.create().declaredClass(msgObjCls)
                                .paramCount(0)
                                .returnType("long")
                ))) {
                    if (Modifier.isStatic(m.getModifiers())) continue;
                    for (MethodData inv : m.getInvokes()) {
                        if (inv.getClassName().equals(msgObjCls) && inv.getName().equals(getDialogIdMsgName)) {
                            methods.put("MessageObject#getDialogId", m.getName());
                            break;
                        }
                    }
                    if (methods.containsKey("MessageObject#getDialogId")) break;
                }
            }
        }

        // 25b. ChatActivity#headerItem (most-referenced ActionBarMenuItem field on ChatActivity)
        String abMenuItemClsForChat = classes.get("org.telegram.ui.ActionBar.ActionBarMenuItem");
        if (chatCls != null && abMenuItemClsForChat != null) {
            Map<String, Integer> fieldMethodCounts = new HashMap<>();
            for (MethodData m : bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(chatCls)
            ))) {
                java.util.Set<String> seenInMethod = new java.util.HashSet<>();
                for (UsingFieldData uf : m.getUsingFields()) {
                    FieldData fd = uf.getField();
                    if (fd.getClassName().equals(chatCls) && fd.getTypeName().equals(abMenuItemClsForChat)) {
                        if (seenInMethod.add(fd.getName())) {
                            Integer prev = fieldMethodCounts.get(fd.getName());
                            fieldMethodCounts.put(fd.getName(), prev != null ? prev + 1 : 1);
                        }
                    }
                }
            }
            String bestHeaderField = null;
            int bestCount = 0;
            for (Map.Entry<String, Integer> entry : fieldMethodCounts.entrySet()) {
                if (entry.getValue() > bestCount) {
                    bestCount = entry.getValue();
                    bestHeaderField = entry.getKey();
                }
            }
            if (bestHeaderField != null) {
                fields.put("ChatActivity#headerItem", bestHeaderField);
            }
        }

        // 26. Browser & openUrl(Context, String)
        MethodData browserOpen = first(bridge.findMethod(FindMethod.create().matcher(
                MethodMatcher.create().usingStrings("android.support.customtabs.extra.SESSION")
        )));
        if (browserOpen != null) {
            String browserCls = browserOpen.getClassName();
            classes.put("org.telegram.messenger.browser.Browser", browserCls);
            MethodData openUrl = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(browserCls)
                            .paramTypes("android.content.Context", "java.lang.String")
                            .returnType("void")
            )));
            if (openUrl != null) {
                methods.put("Browser#openUrl", openUrl.getName());
            }
        }

        // 27. StoriesController, hasStories(), hasStoriesPeer(long)
        if (mcCls != null) {
            ClassData mcData = first(bridge.findClass(FindClass.create().matcher(ClassMatcher.create().className(mcCls))));
            if (mcData != null) {
                for (MethodData m : mcData.findMethod(FindMethod.create().matcher(
                        MethodMatcher.create().paramCount(0)
                ))) {
                    String ret = m.getReturnTypeName();
                    if (ret.startsWith("java.") || ret.startsWith("android.") || ret.equals("void") || ret.contains("[")) continue;
                    ClassData cand = first(bridge.findClass(FindClass.create().matcher(
                            ClassMatcher.create().className(ret)
                                    .usingStrings("stories_hidden")
                    )));
                    if (cand != null) {
                        classes.put("org.telegram.ui.Stories.StoriesController", ret);
                        break;
                    }
                }
            }
        }

        // 28. VoIPHelper (static void method taking TLRPC$User + Activity + UserFull)
        if (tlUserCls != null && tlUserFullCls != null) {
            for (MethodData m : bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().returnType("void")
                            .paramTypes(tlUserCls, "boolean", "boolean", "android.app.Activity", tlUserFullCls, null)
            ))) {
                classes.put("org.telegram.ui.Components.voip.VoIPHelper", m.getClassName());
                break;
            }
        }

        // 29. Theme#isCurrentThemeDark() (invokes ThemeInfo#isDark() directly without negation)
        String themeCls = classes.get("org.telegram.ui.ActionBar.Theme");
        if (themeCls != null) {
            MethodData themeInfoIsDark = first(bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().paramCount(0).returnType("boolean")
                            .usingStrings("Dark Blue", "Night", "Arctic Blue")
            )));
            if (themeInfoIsDark != null) {
                String tiCls = themeInfoIsDark.getClassName();
                String tiMethod = themeInfoIsDark.getName();
                String bestDarkMethod = null;
                int bestOpCount = Integer.MAX_VALUE;
                for (MethodData m : bridge.findMethod(FindMethod.create().matcher(
                        MethodMatcher.create().declaredClass(themeCls).paramCount(0).returnType("boolean")
                ))) {
                    boolean callsIsDark = false;
                    for (MethodData inv : m.getInvokes()) {
                        if (inv.getClassName().equals(tiCls) && inv.getName().equals(tiMethod)) {
                            callsIsDark = true;
                            break;
                        }
                    }
                    if (callsIsDark) {
                        int opCount = m.getOpCodes().size();
                        if (opCount < bestOpCount) {
                            bestOpCount = opCount;
                            bestDarkMethod = m.getName();
                        }
                    }
                }
                if (bestDarkMethod != null) {
                    methods.put("Theme#isCurrentThemeDark", bestDarkMethod);
                }
            }
        }

        // 30. MessagesController#dialogMessage (LongSparseArray) & dialogMessagesByIds (SparseArray)
        String lsaCls = classes.get("androidx.collection.LongSparseArray");
        if (mcCls != null && msgObjCls != null && lsaCls != null) {
            Map<String, Integer> lsaCounts = new HashMap<>();
            Map<String, Integer> saCounts = new HashMap<>();
            for (MethodData m : bridge.findMethod(FindMethod.create().matcher(
                    MethodMatcher.create().declaredClass(mcCls)
            ))) {
                boolean touchesMsgObj = false;
                for (MethodData inv : m.getInvokes()) {
                    if (inv.getClassName().equals(msgObjCls)) {
                        touchesMsgObj = true;
                        break;
                    }
                }
                if (!touchesMsgObj) continue;
                java.util.HashSet<String> seenLsa = new java.util.HashSet<>();
                java.util.HashSet<String> seenSa = new java.util.HashSet<>();
                for (UsingFieldData uf : m.getUsingFields()) {
                    FieldData fd = uf.getField();
                    if (!fd.getClassName().equals(mcCls)) continue;
                    String ft = fd.getTypeName();
                    if (ft.equals(lsaCls) && seenLsa.add(fd.getName())) {
                        lsaCounts.put(fd.getName(), lsaCounts.getOrDefault(fd.getName(), 0) + 1);
                    } else if (ft.equals("android.util.SparseArray") && seenSa.add(fd.getName())) {
                        saCounts.put(fd.getName(), saCounts.getOrDefault(fd.getName(), 0) + 1);
                    }
                }
            }
            String bestLsa = null;
            int bestLsaCnt = 0;
            for (Map.Entry<String, Integer> e : lsaCounts.entrySet()) {
                if (e.getValue() > bestLsaCnt) {
                    bestLsaCnt = e.getValue();
                    bestLsa = e.getKey();
                }
            }
            if (bestLsa != null) {
                fields.put("MessagesController#dialogMessage", bestLsa);
            }
            String bestSa = null;
            int bestSaCnt = 0;
            for (Map.Entry<String, Integer> e : saCounts.entrySet()) {
                if (e.getValue() > bestSaCnt) {
                    bestSaCnt = e.getValue();
                    bestSa = e.getKey();
                }
            }
            if (bestSa != null) {
                fields.put("MessagesController#dialogMessagesByIds", bestSa);
            }
        }
    }

    /**
     * Resolves R8-obfuscated tgnet TL classes (Telegram 13.5.0+) using unobfuscated TL field names
     * and unique 32-bit MTProto constructor IDs embedded in serializeToStream().
     */
    private static void resolveObfuscatedTlClasses(DexKitBridge bridge, Map<String, String> classes) {
        // Fast check: if TLRPC$User is unobfuscated, tgnet is not obfuscated
        if (first(bridge.findClass(FindClass.create().matcher(
                ClassMatcher.create().className("org.telegram.tgnet.TLRPC$User")
        ))) != null) {
            return;
        }

        // 1. Structural TLObject subclasses by unobfuscated TL field names
        for (ClassData cd : bridge.findClass(FindClass.create().matcher(
                ClassMatcher.create().superClass("org.telegram.tgnet.TLObject")
        ))) {
            java.util.HashSet<String> fnames = new java.util.HashSet<>();
            for (FieldData fd : cd.getFields()) {
                fnames.add(fd.getName());
            }
            if (fnames.contains("phone") && fnames.contains("first_name")
                    && fnames.contains("username") && fnames.contains("bot") && fnames.contains("access_hash")) {
                classes.put("org.telegram.tgnet.TLRPC$User", cd.getName());
            } else if (fnames.contains("about") && fnames.contains("blocked") && fnames.contains("common_chats_count")) {
                classes.put("org.telegram.tgnet.TLRPC$UserFull", cd.getName());
            } else if (fnames.contains("title") && fnames.contains("noforwards")
                    && fnames.contains("broadcast") && fnames.contains("megagroup")) {
                classes.put("org.telegram.tgnet.TLRPC$Chat", cd.getName());
            } else if (fnames.contains("messages") && fnames.contains("chats")
                    && fnames.contains("users") && fnames.contains("count")
                    && fnames.contains("pts") && fnames.contains("next_rate")) {
                classes.put("org.telegram.tgnet.TLRPC$messages_Messages", cd.getName());
            } else if (fnames.contains("user_id") && fnames.contains("chat_id")
                    && fnames.contains("channel_id") && fnames.contains("access_hash") && fnames.size() <= 8) {
                classes.put("org.telegram.tgnet.TLRPC$InputPeer", cd.getName());
            } else if (fnames.contains("channel_id") && fnames.contains("access_hash") && fnames.size() <= 4) {
                classes.put("org.telegram.tgnet.TLRPC$InputChannel", cd.getName());
            }
        }

        // 2. Exact MTProto TL classes via unique 32-bit constructor ID in serializeToStream()
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.tl.TL_account$updateStatus", 0x6628562c);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.TLRPC$TL_messages_readHistory", 0x0e306d3a);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.TLRPC$TL_channels_readHistory", 0xcc104937);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.TLRPC$TL_messages_readMessageContents", 0x36a73f77);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.TLRPC$TL_channels_readMessageContents", 0xeab5dc38);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.TLRPC$TL_messages_readEncryptedHistory", 0x7f4b690a);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.TLRPC$TL_messages_readDiscussion", 0xf731a9f4);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.TLRPC$TL_messages_setTyping", 0x58943ee2);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.TLRPC$TL_messages_setEncryptedTyping", 0x791451ed);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.tl.TL_stories$TL_stories_readStories", 0xa556dac8);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.tl.TL_stories$TL_stories_incrementStoryViews", 0xb2028afb);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.tl.TL_update$TL_updateDeleteMessages", 0xa20db0e5);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.tl.TL_update$TL_updateDeleteChannelMessages", 0xc32d5b12);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.TLRPC$TL_inputPeerChannel", 0x27bcbbfc);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.TLRPC$TL_messages_affectedMessages", 0x84d19185);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.TLRPC$TL_messages_sendMultiMedia", 0x1bf89d74);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.TLRPC$TL_messages_sendReaction", 0xd30d78d4);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.TLRPC$TL_messages_sendPaidReaction", 0x58bbcb50);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.TLRPC$TL_messages_getSponsoredMessages", 0x3d6ce850);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.TLRPC$TL_messages_viewSponsoredMessage", 0x269e3643);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.TLRPC$TL_contacts_getSponsoredPeers", 0xb6c8c393);
        resolveTlByConstructor(bridge, classes, "org.telegram.tgnet.TLRPC$TL_messages_sendScreenshotNotification", 0xa1405817);
    }

    private static void resolveTlByConstructor(
            DexKitBridge bridge,
            Map<String, String> classes,
            String logicalName,
            int constructorId
    ) {
        MethodData m = first(bridge.findMethod(FindMethod.create().matcher(
                MethodMatcher.create().name("serializeToStream").usingNumbers(constructorId)
        )));
        if (m != null) {
            classes.put(logicalName, m.getClassName());
        }
    }

    private static <T> T first(List<T> list) {
        return (list != null && !list.isEmpty()) ? list.get(0) : null;
    }

    // -------------------------------------------------------------------------
    // JSON serialization & version-keyed disk cache
    // -------------------------------------------------------------------------

    private static void seedFromFallback(
            String fallbackJson,
            Map<String, String> classes,
            Map<String, String> fields,
            Map<String, String> methods
    ) {
        if (fallbackJson == null) return;
        try {
            JSONObject root = new JSONObject(fallbackJson);
            JSONArray cArr = root.optJSONArray("classes");
            if (cArr != null) {
                for (int i = 0; i < cArr.length(); i++) {
                    JSONObject o = cArr.optJSONObject(i);
                    if (o != null) classes.put(o.optString("o"), o.optString("r"));
                }
            }
            JSONArray fArr = root.optJSONArray("fields");
            if (fArr != null) {
                for (int i = 0; i < fArr.length(); i++) {
                    JSONObject o = fArr.optJSONObject(i);
                    if (o != null) fields.put(o.optString("c") + "#" + o.optString("o"), o.optString("r"));
                }
            }
            JSONArray mArr = root.optJSONArray("methods");
            if (mArr != null) {
                for (int i = 0; i < mArr.length(); i++) {
                    JSONObject o = mArr.optJSONObject(i);
                    if (o != null) methods.put(o.optString("c") + "#" + o.optString("o"), o.optString("r"));
                }
            }
        } catch (Throwable ignored) {}
    }

    private static String buildJson(
            String apkStamp,
            Map<String, String> classes,
            Map<String, String> fields,
            Map<String, String> methods
    ) throws Exception {
        JSONObject root = new JSONObject();
        root.put("schemaVersion", SCHEMA_VERSION);
        root.put("apkStamp", apkStamp);
        root.put("cachedAt", System.currentTimeMillis());

        JSONArray cArr = new JSONArray();
        for (Map.Entry<String, String> e : classes.entrySet()) {
            JSONObject o = new JSONObject();
            o.put("o", e.getKey());
            o.put("r", e.getValue());
            cArr.put(o);
        }
        root.put("classes", cArr);

        JSONArray fArr = new JSONArray();
        for (Map.Entry<String, String> e : fields.entrySet()) {
            int sep = e.getKey().indexOf('#');
            if (sep <= 0) continue;
            JSONObject o = new JSONObject();
            o.put("c", e.getKey().substring(0, sep));
            o.put("o", e.getKey().substring(sep + 1));
            o.put("r", e.getValue());
            fArr.put(o);
        }
        root.put("fields", fArr);

        JSONArray mArr = new JSONArray();
        for (Map.Entry<String, String> e : methods.entrySet()) {
            int sep = e.getKey().indexOf('#');
            if (sep <= 0) continue;
            JSONObject o = new JSONObject();
            o.put("c", e.getKey().substring(0, sep));
            o.put("o", e.getKey().substring(sep + 1));
            o.put("r", e.getValue());
            mArr.put(o);
        }
        root.put("methods", mArr);

        return root.toString();
    }

    private static File getCacheFile() {
        if (Utils.hostDataDir != null && !Utils.hostDataDir.isEmpty()) {
            File dir = new File(Utils.hostDataDir, "files");
            if (!dir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                dir.mkdirs();
            }
            return new File(dir, CACHE_FILE_NAME);
        }
        Context ctx = Utils.getCurrentActivity();
        if (ctx == null) return null;
        return new File(ctx.getFilesDir(), CACHE_FILE_NAME);
    }

    private static String readValidCache(String expectedStamp) {
        if (expectedStamp == null || expectedStamp.isEmpty()) return null;
        File file = getCacheFile();
        if (file == null || !file.exists()) return null;
        try (FileInputStream fis = new FileInputStream(file);
             ByteArrayOutputStream baos = new ByteArrayOutputStream((int) Math.min(file.length(), 65536))) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = fis.read(buf)) != -1) {
                baos.write(buf, 0, n);
            }
            if (baos.size() == 0) return null;
            String text = baos.toString(StandardCharsets.UTF_8.name());
            JSONObject root = new JSONObject(text);
            long cachedAt = root.optLong("cachedAt", 0L);
            long remoteResetAt = io.github.fzer0x.televipx.Configs.ConfigPreferences.getRemoteDexKitResetTimestamp();
            if (remoteResetAt > cachedAt) {
                Logger.l("DexKit cache invalidated by Companion App reset request");
                return null;
            }
            if (root.optInt("schemaVersion", -1) == SCHEMA_VERSION
                    && expectedStamp.equals(root.optString("apkStamp", ""))) {
                return text;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static void writeCache(String json) {
        File file = getCacheFile();
        if (file == null || json == null) return;
        File tmp = new File(file.getParentFile(), CACHE_FILE_NAME + ".tmp");
        try (BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(tmp))) {
            bos.write(json.getBytes(StandardCharsets.UTF_8));
            bos.flush();
        } catch (Throwable ignored) {
            return;
        }
        //noinspection ResultOfMethodCallIgnored
        tmp.renameTo(file);
    }

    private static String getHostApkStamp(String apkPath) {
        if (apkPath == null || apkPath.isEmpty()) return null;
        try {
            File f = new File(apkPath);
            if (!f.exists()) return null;
            StringBuilder sb = new StringBuilder();
            sb.append(f.length()).append('_').append(f.lastModified());

            // Include Split APKs (Play Store App Bundles) so split updates invalidate the cache
            String[] splits = Utils.hostSplitApkPaths;
            if (splits != null && splits.length > 0) {
                String[] sorted = Arrays.copyOf(splits, splits.length);
                Arrays.sort(sorted);
                for (String split : sorted) {
                    if (split == null) continue;
                    File sf = new File(split);
                    if (sf.exists()) {
                        sb.append('|').append(sf.getName()).append(':').append(sf.length()).append('_').append(sf.lastModified());
                    }
                }
            }
            return sb.toString();
        } catch (Throwable ignored) {}
        return null;
    }

    private static String getHostApkPath() {
        if (Utils.hostApkPath != null) return Utils.hostApkPath;
        try {
            Context ctx = Utils.getCurrentActivity();
            if (ctx != null && ctx.getApplicationInfo() != null) {
                return ctx.getApplicationInfo().sourceDir;
            }
        } catch (Throwable ignored) {}
        return null;
    }
}
