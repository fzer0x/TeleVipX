package io.github.fzer0x.televipx.virtuals.androidx;

import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import java.util.ArrayList;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class LongSparseArray {

    Object longSparseArray;

    public LongSparseArray(Object longSparseArray) {
        this.longSparseArray = longSparseArray;
    }

    public ArrayList<Object> get(long id){
        return (ArrayList<Object>) ReflectHelper.callMethod(longSparseArray, Obfuscate.getMethodName("LongSparseArray", "get"), id);
    }
}
