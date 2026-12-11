package io.github.fzer0x.televipx.utils;

import io.github.fzer0x.televipx.logging.Logger;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class JsonAssetReader {

    private static final Map<String, String> rawCache = new ConcurrentHashMap<>();
    private static final Map<String, List<String>> listCache = new ConcurrentHashMap<>();
    private static final Object zipLock = new Object();

    private static ZipFile cachedZipFile;
    private static String cachedZipPath;

    private static ZipFile getOrOpenZipLocked() throws IOException {
        String path = Utils.modulePath;
        if (path == null || path.isEmpty()) {
            throw new IOException("Utils.modulePath is null or empty");
        }
        if (cachedZipFile != null && path.equals(cachedZipPath)) {
            return cachedZipFile;
        }
        closeZipLocked();
        cachedZipFile = new ZipFile(path);
        cachedZipPath = path;
        return cachedZipFile;
    }

    private static void closeZipLocked() {
        if (cachedZipFile != null) {
            try {
                cachedZipFile.close();
            } catch (Throwable ignored) {}
            cachedZipFile = null;
            cachedZipPath = null;
        }
    }

    /**
     * Releases all cached strings, directory listings, and the open ZipFile descriptor.
     * Invoked during libxposed API 102 Hot Reload.
     */
    public static void clearCache() {
        rawCache.clear();
        listCache.clear();
        synchronized (zipLock) {
            closeZipLocked();
        }
    }

    public static JSONObject readObject(String assetPath) {
        String raw = readRaw(assetPath, true);
        if (raw == null) return null;
        try {
            return new JSONObject(raw);
        } catch (Throwable e) {
            Logger.e(e);
            return null;
        }
    }

    public static String readRaw(String assetPath, boolean errorLog) {
        String normalized = normalize(assetPath);

        String cached = rawCache.get(normalized);
        if (cached != null) return cached;

        synchronized (zipLock) {
            cached = rawCache.get(normalized);
            if (cached != null) return cached;

            try {
                ZipFile zipFile = getOrOpenZipLocked();
                ZipEntry entry = zipFile.getEntry(normalized);
                if (entry == null) {
                    if (errorLog) Logger.w("JsonAssetReader: entry not found -> " + normalized);
                    return null;
                }

                try (InputStream is = zipFile.getInputStream(entry)) {
                    String content = readFully(is);
                    rawCache.put(normalized, content);
                    return content;
                }
            } catch (Throwable e) {
                closeZipLocked();
                Logger.e(e);
                return null;
            }
        }
    }

    public static List<String> listFiles(String dirPath, String extension) {
        String normalizedDir = normalize(dirPath);
        if (!normalizedDir.endsWith("/")) normalizedDir += "/";
        String cacheKey = normalizedDir + "|" + extension;

        List<String> cached = listCache.get(cacheKey);
        if (cached != null) return new ArrayList<>(cached);

        synchronized (zipLock) {
            cached = listCache.get(cacheKey);
            if (cached != null) return new ArrayList<>(cached);

            List<String> result = new ArrayList<>();
            try {
                ZipFile zipFile = getOrOpenZipLocked();
                Enumeration<? extends ZipEntry> entries = zipFile.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    String name = entry.getName();

                    if (name.startsWith(normalizedDir) && name.endsWith(extension)) {
                        String fileName = name.substring(name.lastIndexOf('/') + 1);
                        result.add(fileName);
                    }
                }
                listCache.put(cacheKey, Collections.unmodifiableList(new ArrayList<>(result)));
            } catch (Throwable e) {
                closeZipLocked();
                Logger.e(e);
            }
            return result;
        }
    }

    public static byte[] readBytes(String assetPath) {
        String normalized = normalize(assetPath);
        synchronized (zipLock) {
            try {
                ZipFile zipFile = getOrOpenZipLocked();
                ZipEntry entry = zipFile.getEntry(normalized);
                if (entry == null) {
                    Logger.w("JsonAssetReader: binary entry not found -> " + normalized);
                    return null;
                }
                try (InputStream is = zipFile.getInputStream(entry)) {
                    return readAllBytes(is);
                }
            } catch (Throwable e) {
                closeZipLocked();
                Logger.e(e);
                return null;
            }
        }
    }

    private static String normalize(String path) {
        return path.startsWith("/") ? path.substring(1) : path;
    }

    private static byte[] readAllBytes(InputStream is) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int bytesRead;
        while ((bytesRead = is.read(buffer)) != -1) {
            baos.write(buffer, 0, bytesRead);
        }
        return baos.toByteArray();
    }

    private static String readFully(InputStream is) throws Exception {
        return new String(readAllBytes(is), StandardCharsets.UTF_8);
    }
}