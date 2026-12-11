package io.github.fzer0x.televipx.virtuals.SQLite;

import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.tgnet.NativeByteBuffer;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class SQLiteCursor {

    Object sqLiteCursor;

    public SQLiteCursor(Object obj){
        sqLiteCursor = obj;
    }

    public boolean next(){
        return (boolean) ReflectHelper.callMethod(sqLiteCursor, Obfuscate.getMethodName("SQLiteCursor", "next"));
    }

    public int intValue(int columnIndex) {
        return (int) ReflectHelper.callMethod(sqLiteCursor, Obfuscate.getMethodName("SQLiteCursor", "intValue"), columnIndex);
    }

    public long longValue(int columnIndex) {
        return (long) ReflectHelper.callMethod(sqLiteCursor, Obfuscate.getMethodName("SQLiteCursor", "longValue"), columnIndex);
    }

    public void dispose() {
        ReflectHelper.callMethod(sqLiteCursor, Obfuscate.getMethodName("SQLiteCursor", "dispose"));
    }

    public NativeByteBuffer byteBufferValue(int columnIndex){
        return new NativeByteBuffer(ReflectHelper.callMethod(sqLiteCursor, Obfuscate.getMethodName("SQLiteCursor", "byteBufferValue"), columnIndex));
    }

}
