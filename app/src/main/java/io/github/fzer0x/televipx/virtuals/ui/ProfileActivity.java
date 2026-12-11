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
        return ReflectHelper.getLongField(profileActivity, Obfuscate.getFieldName("ProfileActivity", "chatId"));
    }

    public long getUserId(){
        return ReflectHelper.getLongField(profileActivity, Obfuscate.getFieldName("ProfileActivity", "userId"));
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
