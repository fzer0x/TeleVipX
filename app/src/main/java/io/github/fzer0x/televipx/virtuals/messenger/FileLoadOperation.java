package io.github.fzer0x.televipx.virtuals.messenger;

import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import java.lang.reflect.Field;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class FileLoadOperation {

    private final Object fileOperation;

    public FileLoadOperation(Object fileOperation){ this.fileOperation = fileOperation; }

    private void setIntOrByteField(String fieldName, int v) {
        Field f = ReflectHelper.findField(fileOperation.getClass(), fieldName);
        if (f.getType() == byte.class) {
            ReflectHelper.setByteField(fileOperation, fieldName, (byte) v);
        } else {
            ReflectHelper.setIntField(fileOperation, fieldName, v);
        }
    }

    public void setDownloadChunkSizeBig(int v){
        setIntOrByteField(Obfuscate.getFieldName("FileLoadOperation", "downloadChunkSizeBig"), v);
    }

    public void setMaxDownloadRequests(int v){
        setIntOrByteField(Obfuscate.getFieldName("FileLoadOperation", "maxDownloadRequests"), v);
    }

    public void setMaxDownloadRequestsBig(int v){
        setIntOrByteField(Obfuscate.getFieldName("FileLoadOperation", "maxDownloadRequestsBig"), v);
    }

    public void setMaxCdnParts(int v){
        setIntOrByteField(Obfuscate.getFieldName("FileLoadOperation", "maxCdnParts"), v);
    }

}
