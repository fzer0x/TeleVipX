package io.github.fzer0x.televipx.settings.hook;


import android.view.View;
import android.widget.ImageView;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Clients.ClientManager;
import io.github.fzer0x.televipx.Drawable.GhostDrawable;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.language.Translator;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.settings.controller.SettingsController;
import io.github.fzer0x.televipx.utils.Utils;
import io.github.fzer0x.televipx.virtuals.Adapters.DrawerLayoutAdapter;
import io.github.fzer0x.televipx.virtuals.SettingsIconResolver;
import io.github.fzer0x.televipx.virtuals.ui.Components.UItem;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class SettingsHook {

    private Constructor<?> itemConstructor;

    public void newSettings(Class<?> SettingsActivityClass, Class<?> SettingsActivity$SettingCell$FactoryClass, SettingsController settingsController){
        try {

            GhostDrawable ghostDrawable = new GhostDrawable();
            boolean officialObf = io.github.fzer0x.televipx.obfuscate.ObfuscationManager.isOfficialObfuscated();

            if (officialObf) {
                // In Telegram 13.4+, SettingCell.set(...) is inlined into SettingCell$Factory.bindView(View, UItem, boolean, UniversalAdapter, ...)
                String bindMethod = Obfuscate.getMethodName("SettingsActivity$SettingCell$Factory", "bindView");
                for (Method m : SettingsActivity$SettingCell$FactoryClass.getDeclaredMethods()) {
                    if (m.getName().equals(bindMethod) && m.getParameterTypes().length >= 2) {
                        HMethod.hookMethod(m, new BaseMethodHook("settings:SettingCellFactory#bindView") {
                            @Override
                            protected void afterMethod(MethodHookParam param) {
                                UItem uItem = new UItem(param.args[1]);
                                if (uItem.getUItem() != null && uItem.getID() == 8353847) {
                                    ImageView iconView = (ImageView) ReflectHelper.getObjectField(param.args[0], Obfuscate.getFieldName("SettingsActivity$SettingCell", "iconView"));
                                    if (iconView != null) {
                                        iconView.setImageDrawable(ghostDrawable);
                                    }
                                }
                            }
                        });
                        break;
                    }
                }
            } else {
                HMethod.hookMethod(ClassLoad.getClass(ClassNames.SETTINGS_ACTIVITY_SETTING_CELL), Obfuscate.getMethodName("SettingsActivity$SettingCell", "set"), ArgsResolver.merge("set", new Class[]{int.class, int.class, int.class, CharSequence.class, CharSequence.class, CharSequence.class}, new BaseMethodHook("settings:SettingCell#set") {
                    @Override
                    protected void afterMethod(MethodHookParam param) {
                        int id = (int) param.args[2];
                        if (id == 8353847) {
                            ImageView iconView = (ImageView) ReflectHelper.getObjectField(param.thisObject, Obfuscate.getFieldName("SettingsActivity$SettingCell", "iconView"));
                            iconView.setImageDrawable(ghostDrawable);
                        }
                    }
                }));
            }

            BaseMethodHook fillItemsHook = new BaseMethodHook("settings:SettingsActivity#fillItems") {
                @Override
                protected void afterMethod(final MethodHookParam param) {
                    ArrayList<Object> arrayList = (ArrayList<Object>) param.args[0];
                    if (arrayList != null) {
                        int color1 = 0xFFF46F6F;
                        int color2 = 0xFFDF5555;
                        String ofMethod = Obfuscate.getMethodName("SettingsActivity$SettingCell$Factory", "of");
                        Object uItem;
                        if (officialObf) {
                            uItem = ReflectHelper.callStaticMethod(SettingsActivity$SettingCell$FactoryClass, ofMethod,
                                    8353847,
                                    color1,
                                    color2,
                                    8353847,
                                    Translator.get(Keys.GhostMode),
                                    Translator.get(Keys.ByMustafa),
                                    (CharSequence) null);
                        } else {
                            uItem = ReflectHelper.callStaticMethod(SettingsActivity$SettingCell$FactoryClass, ofMethod,
                                    8353847,
                                    color1,
                                    color2,
                                    8353847,
                                    Translator.get(Keys.GhostMode),
                                    Translator.get(Keys.ByMustafa));
                        }
                        for (int i = 0; i < arrayList.size(); i++) {
                            UItem item = new UItem(arrayList.get(i));
                            if (item.getText() != null && item.getSubtext() != null) {
                                arrayList.add(i, uItem);
                                break;
                            }
                        }
                    }
                }
            };

            if (officialObf) {
                HMethod.hookMethod(SettingsActivityClass, Obfuscate.getMethodName("SettingsActivity", "fillItems"),
                        java.util.ArrayList.class, fillItemsHook);
            } else {
                HMethod.hookMethod(SettingsActivityClass, Obfuscate.getMethodName("SettingsActivity", "fillItems"),
                        ArgsResolver.merge("fillItems", new Class[]{java.util.ArrayList.class, ClassLoad.getClass(ClassNames.UNIVERSAL_ADAPTER)}, fillItemsHook));
            }

            Class<?> UItemClass = ClassLoad.getClass(ClassNames.UITEM);

            BaseMethodHook onClickHook = new BaseMethodHook("settings:SettingsActivity#onClick") {
                @Override
                protected void afterMethod(final MethodHookParam param) {
                    UItem uItem = new UItem(param.args[0]);
                    if (uItem.getUItem() != null) {
                        if (uItem.getID() == 8353847) {
                            settingsController.openView();
                        }
                    }
                }
            };

            if (officialObf) {
                HMethod.hookMethod(SettingsActivityClass, Obfuscate.getMethodName("SettingsActivity", "onClick"),
                        UItemClass, onClickHook);
            } else {
                HMethod.hookMethod(
                        SettingsActivityClass,
                        Obfuscate.getMethodName("SettingsActivity", "onClick"),
                        ArgsResolver.merge("onClick", new Class[]{UItemClass, View.class, int.class, float.class, float.class}, onClickHook));
            }
        } catch (Throwable t){
            Logger.e(t);
        }
    }

    public void oldSettings(SettingsController settingsController){
        final Class<?> itemClass = ReflectHelper.findClassIfExists(Obfuscate.getClassName("org.telegram.ui.Adapters.DrawerLayoutAdapter$Item"), Utils.classLoader);

        if (itemClass != null) {
            HMethod.hookMethod(
                    ClassLoad.getClass(ClassNames.DRAWER_LAYOUT_ADAPTER),
                    Obfuscate.getMethodName("DrawerLayoutAdapter", "resetItems"),
                    new BaseMethodHook("settings:DrawerLayoutAdapter#resetItems") {
                        @Override
                        protected void afterMethod(MethodHookParam param) throws Throwable {

                            DrawerLayoutAdapter drawerLayoutAdapter = new DrawerLayoutAdapter(param.thisObject);

                            ArrayList<?> items = drawerLayoutAdapter.getItems();

                            if (itemConstructor == null) {
                                itemConstructor = itemClass.getDeclaredConstructor(ArgsResolver.resolveObject("item", new Class[]{int.class, CharSequence.class, int.class}));
                                itemConstructor.setAccessible(true);
                            }

                            Object newItem = itemConstructor.newInstance(8353847, Translator.get(Keys.GhostMode), SettingsIconResolver.getIconSettings());

                            if (items instanceof ArrayList<?>) {
                                ArrayList<Object> typedItems = (ArrayList<Object>) items;
                                typedItems.add(newItem);
                            }
                        }
                    }
            );

            BaseMethodHook onCreateHook = new BaseMethodHook("settings:LaunchActivity#drawerClick") {
                @Override
                protected void afterMethod(final MethodHookParam param) {

                    Object Launch = param.thisObject;

                    Object drawerLayoutAdapter = ReflectHelper.getObjectField(Launch, Obfuscate.getFieldName("LaunchActivity", "drawerLayoutAdapter"));
                    if (drawerLayoutAdapter != null) {
                        Object args = param.args[1];

                        int id = (int) ReflectHelper.callMethod(drawerLayoutAdapter, Obfuscate.getMethodName("DrawerLayoutAdapter", "getId"), args);
                        if (id == 8353847) {

                            Object drawerLayoutContainer = ReflectHelper.getObjectField(Launch, Obfuscate.getFieldName("LaunchActivity", "drawerLayoutContainer"));
                            if (drawerLayoutContainer != null) {
                                if (!ClientManager.is(ClientManager.Client.ForkgramClassic)) {
                                    ReflectHelper.callMethod(drawerLayoutContainer, Obfuscate.getMethodName("DrawerLayoutContainer", "closeDrawer"));
                                } else {
                                    ReflectHelper.callMethod(drawerLayoutContainer, Obfuscate.getMethodName("DrawerLayoutContainer", "closeDrawer"), true);
                                }
                            }

                            settingsController.openView();
                        }

                    }
                }
            };

            if (ClassLoad.getClass(ClassNames.LAUNCH_ACTIVITY) != null) {

                Method onCreateMethod = null;
                for (Method method : ClassLoad.getClass(ClassNames.LAUNCH_ACTIVITY).getDeclaredMethods()) {
                    if (Arrays.equals(method.getParameterTypes(), ArgsResolver.resolveObject("onCreateMethod", new Class[]{android.view.View.class, int.class, float.class, float.class}))) {
                        onCreateMethod = method;
                        break;
                    }
                }

                if (onCreateMethod == null) {
                    Logger.w("Failed to hook onCreateMethod! Reason: No method found, " + Utils.issue);
                    return;
                }

                HMethod.hookMethod(onCreateMethod, onCreateHook);
            }
        }

    }
}

