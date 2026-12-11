package io.github.fzer0x.televipx.virtuals.SQLite;

import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.tgnet.NativeByteBuffer;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class SQLitePreparedStatement {

    Object sQLitePreparedStatement;

    public SQLitePreparedStatement(Object sQLitePreparedStatement){
        this.sQLitePreparedStatement = sQLitePreparedStatement;
    }

    public void requery() {
        ReflectHelper.callMethod(sQLitePreparedStatement, Obfuscate.getMethodName("SQLitePreparedStatement","requery"));
    }

    public void step() {
        ReflectHelper.callMethod(sQLitePreparedStatement, Obfuscate.getMethodName("SQLitePreparedStatement","step"));
    }

    public void dispose() {
        ReflectHelper.callMethod(sQLitePreparedStatement, Obfuscate.getMethodName("SQLitePreparedStatement","dispose"));
    }

    public void bindByteBuffer(int index, NativeByteBuffer value) {
        ReflectHelper.callMethod(sQLitePreparedStatement, Obfuscate.getMethodName("SQLitePreparedStatement","bindByteBuffer"), index, value.nativeByteBuffer);
    }

    public void bindLong(int index, long value) {
        ReflectHelper.callMethod(sQLitePreparedStatement, Obfuscate.getMethodName("SQLitePreparedStatement","bindLong"), index, value);
    }

    public void bindInteger(int index, int value) {
        ReflectHelper.callMethod(sQLitePreparedStatement, Obfuscate.getMethodName("SQLitePreparedStatement","bindInteger"), index, value);
    }

}
