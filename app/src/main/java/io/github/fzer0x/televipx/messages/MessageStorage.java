package io.github.fzer0x.televipx.messages;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Process;
import android.text.TextUtils;

import io.github.fzer0x.televipx.application.ApplicationLoaderHook;
import io.github.fzer0x.televipx.features.messages.ShowDeletedMessages;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.virtuals.SQLite.SQLiteCursor;
import io.github.fzer0x.televipx.virtuals.SQLite.SQLiteDatabase;
import io.github.fzer0x.televipx.virtuals.SQLite.SQLitePreparedStatement;
import io.github.fzer0x.televipx.virtuals.messenger.MessagesStorage;
import io.github.fzer0x.televipx.virtuals.tgnet.NativeByteBuffer;

import java.io.File;
import java.util.ArrayList;

public class MessageStorage {

    private static final Handler storage = new Handler(makeLooper("Storage"));

    public static File getStorageFile() {
        File dir = new File(
                ApplicationLoaderHook.getApplicationContext()
                        .getFilesDir().getParentFile(),
                "TeleVip"
        );
        if (!dir.exists() && !dir.mkdir()) {
            Logger.w("Cannot create " + dir.getAbsolutePath());
        }
        // Harden directory permissions to owner-only (0700)
        try {
            //noinspection ResultOfMethodCallIgnored
            dir.setReadable(false, false);
            //noinspection ResultOfMethodCallIgnored
            dir.setWritable(false, false);
            //noinspection ResultOfMethodCallIgnored
            dir.setExecutable(false, false);
            //noinspection ResultOfMethodCallIgnored
            dir.setReadable(true, true);
            //noinspection ResultOfMethodCallIgnored
            dir.setWritable(true, true);
            //noinspection ResultOfMethodCallIgnored
            dir.setExecutable(true, true);
        } catch (Throwable ignored) {}
        return dir;
    }

    public static Looper makeLooper(String str) {
        HandlerThread handlerThread = new HandlerThread("TeleVip - " + str, Process.THREAD_PRIORITY_BACKGROUND);
        handlerThread.start();
        return handlerThread.getLooper();
    }

    public static void markMessagesDeleted(MessagesStorage messagesStorage, final long dialogId, ArrayList<Integer> delMsg) {
        if (messagesStorage == null || delMsg == null || delMsg.isEmpty()) return;
        final ArrayList<Integer> idsCopy = new ArrayList<>(delMsg);
        Runnable task = () -> {
            try {
                SQLiteDatabase db = messagesStorage.getDatabase();
                String joinedIds = TextUtils.join(",", idsCopy);
                for (int i = 0; i < 2; ++i) {
                    final String table = i == 0 ? "messages_v2" : "messages_topics";

                    String query = "SELECT data,mid,uid " +
                            "FROM " + table + " " +
                            "WHERE " + (dialogId == 0 ? "is_channel" : "uid") + " = " + dialogId + " AND mid IN (" + joinedIds + ");";

                    String update = "UPDATE " + table + " SET data = ? WHERE uid = ? AND mid = ?";
                    SQLiteCursor cursor = null;
                    SQLitePreparedStatement state = null;
                    try {
                        cursor = db.queryFinalized(query, new Object[]{});
                        state = db.executeFast(update);

                        while (cursor.next()) {
                            NativeByteBuffer data = cursor.byteBufferValue(0);
                            if (data == null || data.nativeByteBuffer == null) continue;
                            try {
                                int mid = cursor.intValue(1);
                                long lastDialogId = cursor.longValue(2);

                                data.position(4);
                                int flags = (int) data.readInt32(true);
                                flags |= ShowDeletedMessages.FLAG_DELETED;
                                data.position(4);
                                data.writeInt32(flags);
                                data.position(0);

                                state.requery();
                                state.bindByteBuffer(1, data);
                                state.bindLong(2, lastDialogId);
                                state.bindInteger(3, mid);
                                state.step();
                            } finally {
                                data.reuse();
                            }
                        }
                    } finally {
                        if (cursor != null) {
                            try {
                                cursor.dispose();
                            } catch (Throwable ignored) {}
                        }
                        if (state != null) {
                            try {
                                state.dispose();
                            } catch (Throwable ignored) {}
                        }
                    }
                }
            } catch (Throwable e) {
                Logger.e(e);
            }
        };

        try {
            messagesStorage.getStorageQueue().postRunnable(task);
        } catch (Throwable e) {
            Logger.e(e);
            storage.post(task);
        }
    }

    public static Handler getStorage(){
        return storage;
    }

}