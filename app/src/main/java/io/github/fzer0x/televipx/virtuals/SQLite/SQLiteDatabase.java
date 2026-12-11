package io.github.fzer0x.televipx.virtuals.SQLite;

import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class SQLiteDatabase {

    Object sqLiteDatabase;

    public SQLiteDatabase(Object obj){ sqLiteDatabase = obj; }

    public SQLiteCursor queryFinalized(String s, Object[] objects){
        return new SQLiteCursor(ReflectHelper.callMethod(sqLiteDatabase, Obfuscate.getMethodName("SQLiteDatabase", "queryFinalized"), s, objects));
    }

    public SQLitePreparedStatement executeFast(String s){
        return new SQLitePreparedStatement(ReflectHelper.callMethod(sqLiteDatabase, Obfuscate.getMethodName("SQLiteDatabase", "executeFast"), s));
    }

}
