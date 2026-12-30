package io.github.fzer0x.televipx.virtuals.ui;

import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.ActionBar.ActionBarMenuItem;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class ProfileActivity {

    Object profileActivity;

    public ProfileActivity(Object obj){
        profileActivity = obj;
    }

    public long getChatId(){
        try {
            long cid = ReflectHelper.getLongField(profileActivity, Obfuscate.getFieldName("ProfileActivity", "chatId"));
            if (cid != 0L) return cid;
        } catch (Throwable ignored) {}
        android.os.Bundle args = getBaseFragment().getArguments();
        return args != null ? args.getLong("chat_id", 0L) : 0L;
    }

    public long getUserId(){
        try {
            long uid = ReflectHelper.getLongField(profileActivity, Obfuscate.getFieldName("ProfileActivity", "userId"));
            if (uid != 0L) return uid;
        } catch (Throwable ignored) {}
        android.os.Bundle args = getBaseFragment().getArguments();
        return args != null ? args.getLong("user_id", 0L) : 0L;
    }

    public Object[] getNameTextView(){
        Object val = ReflectHelper.getObjectField(profileActivity, Obfuscate.getFieldName("ProfileActivity", "nameTextView"));
        if (val instanceof Object[]) return (Object[]) val;
        return val != null ? new Object[]{ val } : null;
    }

    public Object[] getOnlineTextView(){
        Object val = ReflectHelper.getObjectField(profileActivity, Obfuscate.getFieldName("ProfileActivity", "onlineTextView"));
        if (val instanceof Object[]) return (Object[]) val;
        return val != null ? new Object[]{ val } : null;
    }

    public ActionBarMenuItem getOtherItem(){
        return new ActionBarMenuItem(ReflectHelper.getObjectField(profileActivity, Obfuscate.getFieldName("ProfileActivity", "otherItem")));
    }


    public BaseFragment getBaseFragment(){
        return new BaseFragment(profileActivity);
    }
}
