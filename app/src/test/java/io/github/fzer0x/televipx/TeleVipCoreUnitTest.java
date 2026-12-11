package io.github.fzer0x.televipx;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import io.github.fzer0x.televipx.Configs.ConfigBackupManager;
import io.github.fzer0x.televipx.Database.MessageDatabase;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.base.MethodReplacement;
import io.github.fzer0x.televipx.features.FeatureModule;
import io.github.fzer0x.televipx.features.ghostMode.GhostModeExceptions;
import io.github.fzer0x.televipx.features.ghostMode.HideSeen;
import io.github.fzer0x.televipx.features.media.SecretMediaSave;
import io.github.fzer0x.televipx.features.messages.ShowDeletedMessages;
import io.github.fzer0x.televipx.features.other.RemovesContentSaving;
import io.github.fzer0x.televipx.features.privacy.PerChatPrivacyManager;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.utils.IdDateEstimator;
import io.github.fzer0x.televipx.utils.JsonAssetReader;
import io.github.fzer0x.televipx.utils.TextDiffUtils;
import io.github.fzer0x.televipx.utils.Utils;
import io.github.fzer0x.televipx.xposed.ReflectHelper;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class TeleVipCoreUnitTest {

    static class SampleBase {
        private int secret = 42;

        protected String greet(String name) {
            return "Hello " + name;
        }
    }

    static class SampleChild extends SampleBase {
        private boolean flag = false;

        private long add(long a, int b) {
            return a + b;
        }
    }

    @Before
    public void setUp() {
        ReflectHelper.clearCaches();
        XposedRuntime.clearLocalStateForReload();
    }

    @Test
    public void reflectHelper_readsAndWritesInheritedPrivateFields() {
        SampleChild child = new SampleChild();
        assertEquals(42, ReflectHelper.getIntField(child, "secret"));
        ReflectHelper.setIntField(child, "secret", 99);
        assertEquals(99, ReflectHelper.getIntField(child, "secret"));

        ReflectHelper.setBooleanField(child, "flag", true);
        assertTrue(ReflectHelper.getBooleanField(child, "flag"));
    }

    @Test
    public void reflectHelper_invokesExactAndBestMatchMethods() {
        SampleChild child = new SampleChild();
        assertEquals("Hello World", ReflectHelper.callMethod(child, "greet", "World"));
        assertEquals(15L, ReflectHelper.callMethod(child, "add", 10L, 5));
        assertNotNull(ReflectHelper.findMethodExact(SampleChild.class, "greet", String.class));
    }

    @Test
    public void xposedRuntime_extractsDeterministicOwnerNameForAnonymousClass() {
        Runnable anon = new Runnable() {
            @Override
            public void run() {}
        };
        assertEquals("TeleVipCoreUnitTest", XposedRuntime.extractOwnerName(anon));
        assertEquals("Unknown", XposedRuntime.extractOwnerName(null));
    }

    @Test
    public void xposedRuntime_tracksHookFailuresAndClearsOnReload() {
        XposedRuntime.recordHookFailure("GhostMode", "NoSuchMethodError");
        XposedRuntime.recordHookFailure("GhostMode", "ClassNotFound");
        XposedRuntime.FeatureHookStats stats = XposedRuntime.getFeatureHookStats("GhostMode");
        assertNotNull(stats);
        assertEquals(0, stats.getSucceeded());
        assertEquals(2, stats.getFailed());
        assertEquals("ClassNotFound", stats.getLastError());
        assertEquals(2, XposedRuntime.getFailedHookCount());

        XposedRuntime.clearLocalStateForReload();
        assertNull(XposedRuntime.getFeatureHookStats("GhostMode"));
        assertEquals(0, XposedRuntime.getFailedHookCount());
    }

    @Test
    public void idDateEstimator_handlesBoundsAndInterpolation() {
        IdDateEstimator.AgeResult low = IdDateEstimator.getDate(100L);
        assertEquals(-1, low.status);

        IdDateEstimator.AgeResult high = IdDateEstimator.getDate(99_000_000_000L);
        assertEquals(1, high.status);

        IdDateEstimator.AgeResult mid = IdDateEstimator.getDate(500_000_000L);
        assertEquals(0, mid.status);
        assertTrue(mid.timestampMs > 1501459000000L && mid.timestampMs < 1563208000000L);
    }

    @Test
    public void utils_getFieldAsStringHandlesTypes() {
        assertNull(Utils.getFieldAsString(null));
        assertEquals("abc", Utils.getFieldAsString(new StringBuilder("abc")));
        assertEquals("123", Utils.getFieldAsString(123));
    }

    @Test
    public void textDiffUtils_computesWordLevelDiffCorrectly() {
        List<TextDiffUtils.DiffSegment> same = TextDiffUtils.computeWordDiff("hello world", "hello world");
        assertEquals(1, same.size());
        assertEquals(TextDiffUtils.Op.EQUAL, same.get(0).op);
        assertEquals("hello world", same.get(0).text);

        List<TextDiffUtils.DiffSegment> diff = TextDiffUtils.computeWordDiff("hello old world", "hello new world");
        boolean sawRemoved = false;
        boolean sawAdded = false;
        for (TextDiffUtils.DiffSegment seg : diff) {
            if (seg.op == TextDiffUtils.Op.REMOVED && seg.text.contains("old")) sawRemoved = true;
            if (seg.op == TextDiffUtils.Op.ADDED && seg.text.contains("new")) sawAdded = true;
        }
        assertTrue(sawRemoved);
        assertTrue(sawAdded);
    }

    @Test
    public void baseMethodHook_andMethodReplacement_preserveExplicitHookId() {
        BaseMethodHook hook = new BaseMethodHook("test:Sample#method") {};
        assertEquals("test:Sample#method", hook.getHookId());

        MethodReplacement replacement = new MethodReplacement("test:Sample#replace") {
            @Override
            protected Object replaceHookedMethod(MethodHookParam param) {
                return null;
            }
        };
        assertEquals("test:Sample#replace", replacement.getHookId());
    }

    @Test
    public void featureModule_syncStateDispatchesEnableAndDisable() {
        final boolean[] state = new boolean[]{false};
        FeatureModule module = new FeatureModule() {
            @Override
            public String getOwnerKey() {
                return "TestFeature";
            }

            @Override
            public boolean isEnabled() {
                return state[0];
            }

            @Override
            public void enable() {
                state[0] = true;
            }

            @Override
            public void disable() {
                state[0] = false;
            }
        };

        assertFalse(module.isEnabled());
        module.syncState(true);
        assertTrue(module.isEnabled());
        module.syncState(false);
        assertFalse(module.isEnabled());
    }

    @Test
    public void showDeletedMessages_scopesSelfDeletesByChannel() {
        ShowDeletedMessages.clearSelfDeletedIds();
        ShowDeletedMessages.recordSelfDeletedIds(1001L, Collections.singletonList(42));

        assertTrue(ShowDeletedMessages.isSelfDeletedBatch(1001L, Collections.singletonList(42)));
        assertTrue(ShowDeletedMessages.isSelfDeletedBatch(-1001L, Collections.singletonList(42)));
        assertFalse(ShowDeletedMessages.isSelfDeletedBatch(2002L, Collections.singletonList(42)));
        assertFalse(ShowDeletedMessages.isSelfDeletedBatch(0L, Collections.singletonList(42)));
        ShowDeletedMessages.clearSelfDeletedIds();
    }

    @Test
    public void hideSeen_internalReadRequestConsumedOnceByIdentity() {
        Object req1 = new Object();
        Object req2 = new Object();
        HideSeen.registerInternalReadRequest(req1);

        assertFalse(HideSeen.consumeInternalReadRequest(req2));
        assertTrue(HideSeen.consumeInternalReadRequest(req1));
        assertFalse(HideSeen.consumeInternalReadRequest(req1));
    }

    @Test
    public void ghostModeExceptions_preservesSignToAvoidUserChannelCollision() {
        Set<Long> ids = GhostModeExceptions.parseIds("55555, -98765, -100123456");

        assertTrue(ids.contains(55555L));
        assertFalse(ids.contains(-55555L));

        assertTrue(ids.contains(-98765L));
        assertFalse(ids.contains(98765L));

        assertTrue(ids.contains(-123456L));
        assertTrue(ids.contains(-100123456L));
        assertFalse(ids.contains(123456L));
    }

    @Test
    public void secretMediaSave_cachesMultipleMediaPathsWithLruEviction() {
        SecretMediaSave.clearCachedMediaPaths();
        File f1 = new File("/tmp/m1.jpg");
        File f2 = new File("/tmp/m2.jpg");
        SecretMediaSave.putCachedMediaPath(10L, f1);
        SecretMediaSave.putCachedMediaPath(20L, f2);

        assertEquals(f1, SecretMediaSave.getCachedMediaPath(10L));
        assertEquals(f2, SecretMediaSave.getCachedMediaPath(20L));

        for (long i = 100L; i < 140L; i++) {
            SecretMediaSave.putCachedMediaPath(i, new File("/tmp/m" + i + ".jpg"));
        }
        assertNull(SecretMediaSave.getCachedMediaPath(10L));
        assertNotNull(SecretMediaSave.getCachedMediaPath(139L));
        SecretMediaSave.clearCachedMediaPaths();
    }

    @Test
    public void jsonAssetReader_cachesZipReadsAndReleasesOnClear() throws Exception {
        File tmpZip = File.createTempFile("televip_test_assets", ".zip");
        try {
            try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(tmpZip))) {
                zos.putNextEntry(new ZipEntry("assets/lang/en.json"));
                zos.write("{\"hello\":\"world\"}".getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();
            }

            Utils.modulePath = tmpZip.getAbsolutePath();
            JsonAssetReader.clearCache();

            assertEquals("{\"hello\":\"world\"}", JsonAssetReader.readRaw("assets/lang/en.json", false));
            List<String> files = JsonAssetReader.listFiles("assets/lang", ".json");
            assertEquals(1, files.size());
            assertEquals("en.json", files.get(0));

            JsonAssetReader.clearCache();
            MessageDatabase.EditEntry entry = new MessageDatabase.EditEntry(1, "edited", 123456L);
            assertEquals(1, entry.count);
            assertEquals("edited", entry.message);
            assertEquals(123456L, entry.date);
        } finally {
            JsonAssetReader.clearCache();
            Utils.modulePath = null;
            //noinspection ResultOfMethodCallIgnored
            tmpZip.delete();
        }
    }

    @Test
    public void removesContentSaving_detectsSensitiveAuthAndWalletScreens() {
        assertTrue(RemovesContentSaving.isSensitiveClassName("org.telegram.ui.Components.PasscodeView"));
        assertTrue(RemovesContentSaving.isSensitiveClassName("org.telegram.ui.TwoStepVerificationActivity"));
        assertTrue(RemovesContentSaving.isSensitiveClassName("org.telegram.ui.LoginActivity"));
        assertTrue(RemovesContentSaving.isSensitiveClassName("org.telegram.ui.web.BotWebViewSheet"));
        assertTrue(RemovesContentSaving.isSensitiveClassName("com.ton.WalletActivity"));

        assertFalse(RemovesContentSaving.isSensitiveClassName("org.telegram.ui.ChatActivity"));
        assertFalse(RemovesContentSaving.isSensitiveClassName("org.telegram.ui.PhotoViewer"));
        assertFalse(RemovesContentSaving.isSensitiveClassName("org.telegram.ui.SecretMediaViewer"));
    }

    @Test
    public void logger_sanitizePiiRedactsSensitivePatterns() {
        String dummyTokenPart = "DUMMY_TEST_TOKEN_FOR_UNIT_TEST_REDACTION_12345";
        String raw = "Error for +491701234567 user_id=987654321 path=/data/user/0/org.telegram.messenger/files/saveMessages.db token=123456789:" + dummyTokenPart;
        String sanitized = Logger.sanitizePii(raw);

        assertFalse(sanitized.contains("+491701234567"));
        assertFalse(sanitized.contains("987654321"));
        assertFalse(sanitized.contains("saveMessages.db"));
        assertFalse(sanitized.contains(dummyTokenPart));
        assertTrue(sanitized.contains("+[REDACTED]"));
        assertTrue(sanitized.contains("user_id=[REDACTED]"));
        assertTrue(sanitized.contains("[PATH_REDACTED]"));
        assertTrue(sanitized.contains("[TOKEN_REDACTED]"));
    }

    @Test
    public void perChatPrivacyManager_serializesAndParsesProfilesCleanly() {
        Map<String, PerChatPrivacyManager.ChatPrivacyProfile> map = new HashMap<>();
        String key1 = PerChatPrivacyManager.buildKey(111L, -222L);
        String key2 = PerChatPrivacyManager.buildKey(111L, 333L);
        map.put(key1, new PerChatPrivacyManager.ChatPrivacyProfile(
                PerChatPrivacyManager.Policy.FORCE_ON,
                PerChatPrivacyManager.Policy.FORCE_OFF,
                true
        ));
        map.put(key2, PerChatPrivacyManager.ChatPrivacyProfile.DEFAULT);

        String json = PerChatPrivacyManager.serializeProfiles(map);
        Map<String, PerChatPrivacyManager.ChatPrivacyProfile> parsed = PerChatPrivacyManager.parseProfiles(json);

        assertEquals(1, parsed.size());
        PerChatPrivacyManager.ChatPrivacyProfile p1 = parsed.get(key1);
        assertNotNull(p1);
        assertEquals(PerChatPrivacyManager.Policy.FORCE_ON, p1.ghostPolicy);
        assertEquals(PerChatPrivacyManager.Policy.FORCE_OFF, p1.antiDeletePolicy);
        assertTrue(p1.autoSaveSecretMedia);
        assertNull(parsed.get(key2));
    }

    @Test
    public void configBackupManager_roundTripsTypedPreferencesAndSkipsInternalKeys() throws Exception {
        Map<String, Object> src = new HashMap<>();
        src.put("hideSeenPrivateChat", true);
        src.put("downloadSpeedMode", 2);
        src.put("remote_updated_at", 1700000000000L);
        src.put("ghostExceptions", "12345, -100999");
        src.put("__local_ts_hideSeenPrivateChat", 999999L);

        String json = ConfigBackupManager.exportToJson(src);
        Map<String, Object> restored = ConfigBackupManager.parseBackupJson(json);

        assertEquals(Boolean.TRUE, restored.get("hideSeenPrivateChat"));
        assertEquals(Integer.valueOf(2), restored.get("downloadSpeedMode"));
        assertEquals(Long.valueOf(1700000000000L), restored.get("remote_updated_at"));
        assertEquals("12345, -100999", restored.get("ghostExceptions"));
        assertNull(restored.get("__local_ts_hideSeenPrivateChat"));
    }
}
