package io.github.fzer0x.televipx.Database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import io.github.fzer0x.televipx.Configs.ConfigPreferences;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.messages.MessageStorage;

import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class MessageDatabase extends SQLiteOpenHelper {

    public static final class EditEntry {
        public final int count;
        public final String message;
        public final long date;

        public EditEntry(int count, String message, long date) {
            this.count = count;
            this.message = message;
            this.date = date;
        }
    }

    private static final int DB_VERSION = 3;
    public static final int RETENTION_90_DAYS = 0; // default
    public static final int RETENTION_30_DAYS = 1;
    public static final int RETENTION_365_DAYS = 2;
    private static final long DAY_MS = 24L * 60L * 60L * 1000L;
    private static final int MAX_ROWS = 10_000;
    private static final int PRUNE_INTERVAL_WRITES = 50;
    private static final String[] DB_SIDECAR_SUFFIXES = new String[]{"", "-wal", "-shm", "-journal"};

    private static final String TABLE_MESSAGES = "messages";
    private static final String COLUMN_ACCOUNT_ID = "account_id";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_MSG_ID = "msg_id";
    private static final String COLUMN_MESSAGE = "message";
    private static final String COLUMN_MESSAGE_DATE = "message_date";
    private static final String COLUMN_MSG_COUNT = "msg_count";

    private static final class AccountDialogKey {
        final long accountId;
        final long dialogId;

        AccountDialogKey(long accountId, long dialogId) {
            this.accountId = accountId;
            this.dialogId = dialogId;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof AccountDialogKey)) return false;
            AccountDialogKey that = (AccountDialogKey) o;
            return accountId == that.accountId && dialogId == that.dialogId;
        }

        @Override
        public int hashCode() {
            return 31 * Long.hashCode(accountId) + Long.hashCode(dialogId);
        }
    }

    private final ConcurrentHashMap<AccountDialogKey, Set<Integer>> editedIndex = new ConcurrentHashMap<>();
    private final AtomicInteger writesSincePrune = new AtomicInteger(0);
    private volatile boolean indexLoaded = false;

    public MessageDatabase(Context context) {
        super(context, getDataBasePath(), null, DB_VERSION);
        hardenDatabaseFile();
        warmIndexAsync();
    }

    public static String getDataBasePath() {
        return new File(MessageStorage.getStorageFile(), "saveMessages.db").getAbsolutePath();
    }

    public static int getRetentionDays(int mode) {
        if (mode == RETENTION_30_DAYS) return 30;
        if (mode == RETENTION_365_DAYS) return 365;
        return 90;
    }

    public static long getRetentionMs(int mode) {
        return getRetentionDays(mode) * DAY_MS;
    }

    public static long getDatabaseSizeBytes() {
        long total = 0L;
        try {
            String basePath = getDataBasePath();
            for (String suffix : DB_SIDECAR_SUFFIXES) {
                File f = new File(basePath + suffix);
                if (f.exists() && f.isFile()) {
                    total += f.length();
                }
            }
        } catch (Throwable ignored) {}
        return total;
    }

    public static String formatSize(long bytes) {
        if (bytes < 1024L) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb);
        double mb = kb / 1024.0;
        return String.format(Locale.US, "%.2f MB", mb);
    }

    public static void hardenDatabaseFiles(String basePath) {
        if (basePath == null || basePath.isEmpty()) return;
        for (String suffix : DB_SIDECAR_SUFFIXES) {
            hardenSingleFile(new File(basePath + suffix));
        }
    }

    private static void hardenSingleFile(File file) {
        try {
            if (file != null && file.exists()) {
                //noinspection ResultOfMethodCallIgnored
                file.setReadable(false, false);
                //noinspection ResultOfMethodCallIgnored
                file.setWritable(false, false);
                //noinspection ResultOfMethodCallIgnored
                file.setReadable(true, true);
                //noinspection ResultOfMethodCallIgnored
                file.setWritable(true, true);
            }
        } catch (Throwable ignored) {}
    }

    private static void hardenDatabaseFile() {
        hardenDatabaseFiles(getDataBasePath());
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        try {
            db.enableWriteAheadLogging();
            hardenDatabaseFile();
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String tableCreate = "CREATE TABLE IF NOT EXISTS " + TABLE_MESSAGES + " (" +
                COLUMN_ACCOUNT_ID + " INTEGER NOT NULL DEFAULT 0, " +
                COLUMN_ID + " INTEGER, " +
                COLUMN_MSG_ID + " INTEGER, " +
                COLUMN_MSG_COUNT + " INTEGER, " +
                COLUMN_MESSAGE + " TEXT, " +
                COLUMN_MESSAGE_DATE + " INTEGER" +
                ");";
        db.execSQL(tableCreate);
        createIndexes(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Non-destructive migrations: preserve existing edit history
        if (oldVersion < 2) {
            createIndexes(db);
        }
        if (oldVersion < 3) {
            try {
                db.execSQL("ALTER TABLE " + TABLE_MESSAGES + " ADD COLUMN "
                        + COLUMN_ACCOUNT_ID + " INTEGER NOT NULL DEFAULT 0;");
            } catch (Throwable ignored) {}
            createIndexes(db);
        }
    }

    private void createIndexes(SQLiteDatabase db) {
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_messages_account_dialog_msg ON "
                + TABLE_MESSAGES + " (" + COLUMN_ACCOUNT_ID + ", " + COLUMN_ID + ", " + COLUMN_MSG_ID + ", " + COLUMN_MSG_COUNT + ");");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_messages_date ON "
                + TABLE_MESSAGES + " (" + COLUMN_MESSAGE_DATE + ");");
    }

    private void warmIndexAsync() {
        MessageStorage.getStorage().post(() -> {
            try {
                SQLiteDatabase db = getReadableDatabase();
                hardenDatabaseFile();
                String query = "SELECT DISTINCT " + COLUMN_ACCOUNT_ID + ", " + COLUMN_ID + ", " + COLUMN_MSG_ID + " FROM " + TABLE_MESSAGES;
                try (Cursor cursor = db.rawQuery(query, null)) {
                    while (cursor.moveToNext()) {
                        long accountId = cursor.getLong(0);
                        long dialogId = cursor.getLong(1);
                        int msgId = cursor.getInt(2);
                        addToIndex(accountId, dialogId, msgId);
                    }
                }
                indexLoaded = true;
            } catch (Throwable t) {
                Logger.e(t);
            }
        });
    }

    private void addToIndex(long accountId, long dialogId, int msgId) {
        editedIndex.computeIfAbsent(new AccountDialogKey(accountId, dialogId), k -> ConcurrentHashMap.newKeySet()).add(msgId);
    }

    /**
     * Non-blocking O(1) check safe to call on the UI thread (e.g. ChatActivity#fillMessageMenu).
     * Isolates accounts while remaining backwards-compatible with pre-v3 (accountId=0) rows.
     */
    public boolean hasEditHistoryFast(long accountId, long id, int msgId) {
        Set<Integer> ids = editedIndex.get(new AccountDialogKey(accountId, id));
        if (ids != null && ids.contains(msgId)) return true;
        if (accountId != 0L) {
            Set<Integer> legacyIds = editedIndex.get(new AccountDialogKey(0L, id));
            return legacyIds != null && legacyIds.contains(msgId);
        }
        return false;
    }

    public boolean hasEditHistoryFast(long id, int msgId) {
        return hasEditHistoryFast(0L, id, msgId);
    }

    /**
     * Fetches the complete edit history for a message in a single indexed SQLite query.
     * Call from a background thread (e.g. {@link MessageStorage#getStorage()}).
     */
    public List<EditEntry> getEditHistory(long accountId, long id, int msgId) {
        List<EditEntry> entries = new ArrayList<>();
        try {
            SQLiteDatabase database = getReadableDatabase();
            String query = "SELECT " + COLUMN_MSG_COUNT + ", " + COLUMN_MESSAGE + ", " + COLUMN_MESSAGE_DATE
                    + " FROM " + TABLE_MESSAGES
                    + " WHERE (" + COLUMN_ACCOUNT_ID + " = ? OR " + COLUMN_ACCOUNT_ID + " = 0)"
                    + " AND " + COLUMN_ID + " = ? AND " + COLUMN_MSG_ID + " = ?"
                    + " ORDER BY " + COLUMN_MSG_COUNT + " ASC";
            try (Cursor cursor = database.rawQuery(query, new String[]{
                    String.valueOf(accountId),
                    String.valueOf(id),
                    String.valueOf(msgId)
            })) {
                while (cursor.moveToNext()) {
                    int count = cursor.getInt(0);
                    String msg = cursor.getString(1);
                    long date = cursor.getLong(2);
                    if (msg != null) {
                        entries.add(new EditEntry(count, msg, date));
                    }
                }
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
        return entries;
    }

    public List<EditEntry> getEditHistory(long id, int msgId) {
        return getEditHistory(0L, id, msgId);
    }

    public void addMessage(long id, int msgID, String message) {
        addMessage(0L, id, msgID, message);
    }

    public void addMessage(long accountId, long id, int msgID, String message) {
        if (message == null) return;
        addToIndex(accountId, id, msgID);
        try {
            MessageStorage.getStorage().post(() -> {
                try {
                    SQLiteDatabase database = getWritableDatabase();
                    if (!searchMessage(accountId, id, msgID, message)) {
                        ContentValues values = new ContentValues();
                        values.put(COLUMN_ACCOUNT_ID, accountId);
                        values.put(COLUMN_ID, id);
                        values.put(COLUMN_MSG_ID, msgID);
                        values.put(COLUMN_MESSAGE, message);

                        int maxMsgCount = getMaxMessageCount(accountId, id, msgID);
                        values.put(COLUMN_MSG_COUNT, maxMsgCount + 1);

                        values.put(COLUMN_MESSAGE_DATE, Calendar.getInstance().getTimeInMillis());

                        database.insert(TABLE_MESSAGES, null, values);

                        if (writesSincePrune.incrementAndGet() >= PRUNE_INTERVAL_WRITES) {
                            writesSincePrune.set(0);
                            pruneOldEntries(database);
                        }
                    }
                } catch (Throwable t) {
                    Logger.e(t);
                }
            });
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

    public void pruneNow() {
        MessageStorage.getStorage().post(() -> {
            try {
                SQLiteDatabase db = getWritableDatabase();
                pruneOldEntries(db);
                hardenDatabaseFile();
            } catch (Throwable t) {
                Logger.e(t);
            }
        });
    }

    private void pruneOldEntries(SQLiteDatabase db) {
        try {
            int mode = ConfigPreferences.getInt(Keys.EditsHistoryRetention);
            long cutoff = System.currentTimeMillis() - getRetentionMs(mode);
            db.delete(TABLE_MESSAGES, COLUMN_MESSAGE_DATE + " < ?", new String[]{String.valueOf(cutoff)});

            try (Cursor countCursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_MESSAGES, null)) {
                if (countCursor.moveToFirst()) {
                    int total = countCursor.getInt(0);
                    if (total > MAX_ROWS) {
                        int excess = total - MAX_ROWS;
                        db.execSQL("DELETE FROM " + TABLE_MESSAGES + " WHERE rowid IN ("
                                + "SELECT rowid FROM " + TABLE_MESSAGES
                                + " ORDER BY " + COLUMN_MESSAGE_DATE + " ASC LIMIT " + excess + ")");
                    }
                }
            }
            hardenDatabaseFile();
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

    public void clearHistory() {
        clearHistory(null);
    }

    public void clearHistory(Runnable onComplete) {
        editedIndex.clear();
        MessageStorage.getStorage().post(() -> {
            try {
                SQLiteDatabase db = getWritableDatabase();
                db.delete(TABLE_MESSAGES, null, null);
                try {
                    db.execSQL("PRAGMA wal_checkpoint(TRUNCATE);");
                    db.execSQL("VACUUM;");
                } catch (Throwable ignored) {}
                hardenDatabaseFile();
            } catch (Throwable t) {
                Logger.e(t);
            } finally {
                if (onComplete != null) {
                    onComplete.run();
                }
            }
        });
    }

    public boolean searchMessage(long id, int msgId, String message) {
        return searchMessage(0L, id, msgId, message);
    }

    public boolean searchMessage(long accountId, long id, int msgId, String message) {
        if (message == null) return false;

        try {
            SQLiteDatabase database = getReadableDatabase();
            String query = "SELECT 1 FROM " + TABLE_MESSAGES +
                    " WHERE " + COLUMN_ACCOUNT_ID + " = ? AND " +
                    COLUMN_ID + " = ? AND " +
                    COLUMN_MSG_ID + " = ? AND " +
                    COLUMN_MESSAGE + " = ? LIMIT 1";
            try (Cursor cursor = database.rawQuery(query, new String[]{
                    String.valueOf(accountId),
                    String.valueOf(id),
                    String.valueOf(msgId),
                    message
            })) {
                return cursor.moveToFirst();
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
        return false;
    }

    public boolean searchMessage(long id, int msgId) {
        try {
            SQLiteDatabase database = getReadableDatabase();
            String query = "SELECT 1 FROM " + TABLE_MESSAGES +
                    " WHERE " + COLUMN_ID + " = ? AND " +
                    COLUMN_MSG_ID + " = ? LIMIT 1";
            try (Cursor cursor = database.rawQuery(query, new String[]{
                    String.valueOf(id),
                    String.valueOf(msgId)
            })) {
                return cursor.moveToFirst();
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
        return false;
    }

    public String getMessage(long id, int msgId) {
        try {
            SQLiteDatabase database = getReadableDatabase();
            String query = "SELECT " + COLUMN_MESSAGE + " FROM " + TABLE_MESSAGES +
                    " WHERE " + COLUMN_ID + " = ? AND " + COLUMN_MSG_ID + " = ? LIMIT 1";
            try (Cursor cursor = database.rawQuery(query, new String[]{String.valueOf(id), String.valueOf(msgId)})) {
                if (cursor.moveToFirst()) {
                    return cursor.getString(0);
                }
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
        return null;
    }

    public String getMessage(long id, int msgID, int msgCount) {
        try {
            SQLiteDatabase database = getReadableDatabase();
            String query = "SELECT " + COLUMN_MESSAGE + " FROM " + TABLE_MESSAGES +
                    " WHERE " + COLUMN_ID + " = ? AND " + COLUMN_MSG_ID + " = ? AND " + COLUMN_MSG_COUNT + " = ? LIMIT 1";
            try (Cursor cursor = database.rawQuery(query, new String[]{String.valueOf(id), String.valueOf(msgID), String.valueOf(msgCount)})) {
                if (cursor.moveToFirst()) {
                    return cursor.getString(0);
                }
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
        return null;
    }

    public long getMessageDate(long id, int msgID, int msgCount) {
        try {
            SQLiteDatabase database = getReadableDatabase();
            String query = "SELECT " + COLUMN_MESSAGE_DATE + " FROM " + TABLE_MESSAGES +
                    " WHERE " + COLUMN_ID + " = ? AND " + COLUMN_MSG_ID + " = ? AND " + COLUMN_MSG_COUNT + " = ? LIMIT 1";
            try (Cursor cursor = database.rawQuery(query, new String[]{String.valueOf(id), String.valueOf(msgID), String.valueOf(msgCount)})) {
                if (cursor.moveToFirst()) {
                    return cursor.getLong(0);
                }
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
        return 0;
    }

    public int getMaxMessageCount(long id, int msgID) {
        return getMaxMessageCount(0L, id, msgID);
    }

    public int getMaxMessageCount(long accountId, long id, int msgID) {
        int maxCount = 0;
        try {
            SQLiteDatabase database = getReadableDatabase();
            String query = "SELECT MAX(" + COLUMN_MSG_COUNT + ") FROM " + TABLE_MESSAGES +
                    " WHERE " + COLUMN_ACCOUNT_ID + " = ? AND " + COLUMN_ID + " = ? AND " + COLUMN_MSG_ID + " = ?";
            try (Cursor cursor = database.rawQuery(query, new String[]{
                    String.valueOf(accountId),
                    String.valueOf(id),
                    String.valueOf(msgID)
            })) {
                if (cursor.moveToFirst()) {
                    maxCount = cursor.getInt(0);
                }
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
        return maxCount;
    }
}