package io.github.fzer0x.televipx.Clients;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.language.Translator;
import io.github.fzer0x.televipx.settings.controller.SettingsController;
import io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class Turrit {

    public static class ParameterResolver
    {
        static Map<String,Class<?>[]> objectList = new HashMap<>();

        public static void register(String name,  Class<?>[] classes){
            objectList.put(name, classes);
        }

        public static Class<?>[] resolve(String name) {
            return objectList.get(name);
        }

        public static boolean has(String name)
        {
            boolean has = false;
            Class<?>[] classes = objectList.get(name);
            if (classes != null){
                has = true;
            }
            return has;
        }
    }

    public static void loadParameter() {
        ParameterResolver.register("fillMessageMenu", new Class[]{ClassLoad.getClass(ClassNames.MESSAGE_OBJECT), ArrayList.class, ArrayList.class, ArrayList.class, CharSequence.class});
    }

    public static void showGhostModeDialog(SettingsController settingsController){
        AlertDialog ghostMode = new AlertDialog(settingsController.getContext());
        ghostMode.setTitle(Translator.get(Keys.GhostMode));
        ghostMode.setMessage(Translator.get(Keys.OpenGhostMode));
        ghostMode.setPositiveButton(Translator.get(Keys.Open), AlertDialog.click(settingsController::openView));
        ghostMode.setNegativeButton(Translator.get(Keys.Cancel), null);
        ghostMode.show();
    }

}
