package org.telegram.messenger;

import android.text.TextUtils;

import org.json.JSONObject;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.SQLite.SQLitePreparedStatement;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Keeps a private local copy of messages that others delete, as far as they were already on this device.
 * Self-destructing, view-once, auto-delete and protected messages are never kept.
 */
public class MemoAntiDelete {

    private static final long MAX_FILE = 100L * 1024 * 1024;

    private static File dir(int account) {
        File dir = new File(ApplicationLoader.applicationContext.getFilesDir(), "memo_deleted/" + UserConfig.getInstance(account).getClientUserId());
        dir.mkdirs();
        return dir;
    }

    public static final String DELETED_MARK = "--- O'chirilgan ---------------";
    public static final String EDITED_MARK = "------tahrirlangan------";

    private static boolean excluded(TLRPC.Message message) {
        return message.ttl > 0 || message.ttl_period != 0 || message.noforwards || message.rich_message != null
                || message.media != null && message.media.ttl_seconds != 0;
    }

    private static ArrayList<TLRPC.Message> read(int account, MessagesStorage storage, String where) throws Exception {
        ArrayList<TLRPC.Message> result = new ArrayList<>();
        SQLiteCursor cursor = storage.getDatabase().queryFinalized("SELECT uid, data FROM messages_v2 WHERE " + where);
        try {
            while (cursor.next()) {
                NativeByteBuffer data = cursor.byteBufferValue(1);
                if (data == null) {
                    continue;
                }
                TLRPC.Message message = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
                if (message != null) {
                    message.readAttachPath(data, UserConfig.getInstance(account).getClientUserId());
                    message.dialog_id = cursor.longValue(0);
                    result.add(message);
                }
                data.reuse();
            }
        } finally {
            cursor.dispose();
        }
        return result;
    }

    private static void write(MessagesStorage storage, TLRPC.Message message) throws Exception {
        for (String table : new String[]{"messages_v2", "messages_topics"}) {
            SQLitePreparedStatement state = storage.getDatabase().executeFast("UPDATE " + table + " SET data = ? WHERE mid = ? AND uid = ?");
            NativeByteBuffer data = new NativeByteBuffer(message.getObjectSize());
            message.serializeToStream(data);
            state.requery();
            state.bindByteBuffer(1, data);
            state.bindInteger(2, message.id);
            state.bindLong(3, message.dialog_id);
            state.step();
            state.dispose();
            data.reuse();
        }
    }

    /** Runs the task on the storage queue and waits for it. */
    private static void onStorage(MessagesStorage storage, Runnable task) {
        CountDownLatch latch = new CountDownLatch(1);
        storage.getStorageQueue().postRunnable(() -> {
            try {
                task.run();
            } finally {
                latch.countDown();
            }
        });
        try {
            latch.await(3, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            FileLog.e(e);
        }
    }

    /**
     * Called for messages deleted by the server. The ones that can be kept are marked as deleted,
     * taken out of ids (so they stay in the chat) and returned.
     */
    public static ArrayList<TLRPC.Message> keep(int account, long key, ArrayList<Integer> ids) {
        ArrayList<TLRPC.Message> kept = new ArrayList<>();
        if (!MemoFeatures.get(MemoFeatures.ANTI_DELETE) || ids == null || ids.isEmpty()) {
            return kept;
        }
        String where = "mid IN(" + TextUtils.join(",", ids) + ") AND " + (key == 0 ? "is_channel = 0" : "uid = " + key);
        MessagesStorage storage = MessagesStorage.getInstance(account);
        ArrayList<TLRPC.Message> found = new ArrayList<>();
        onStorage(storage, () -> {
            try {
                for (TLRPC.Message message : read(account, storage, where)) {
                    if (excluded(message)) {
                        continue;
                    }
                    String text = message.message == null ? "" : message.message;
                    if (!text.contains(DELETED_MARK)) {
                        save(account, storage, message.dialog_id, message);
                        message.message = text.isEmpty() ? DELETED_MARK : text + "\n\n" + DELETED_MARK;
                        write(storage, message);
                    }
                    found.add(message);
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
        for (TLRPC.Message message : found) {
            ids.remove(Integer.valueOf(message.id));
            kept.add(message);
        }
        return kept;
    }

    /** Puts the previous text above the new one before an edited message is stored. */
    public static void onEdit(int account, TLRPC.Message message) {
        if (!MemoFeatures.get(MemoFeatures.ANTI_DELETE) || message.out || excluded(message)) {
            return;
        }
        MessagesStorage storage = MessagesStorage.getInstance(account);
        TLRPC.Message[] old = new TLRPC.Message[1];
        onStorage(storage, () -> {
            try {
                ArrayList<TLRPC.Message> list = read(account, storage, "mid = " + message.id + " AND uid = " + MessageObject.getDialogId(message));
                if (!list.isEmpty()) {
                    old[0] = list.get(0);
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
        if (old[0] == null || TextUtils.isEmpty(old[0].message)) {
            return;
        }
        String before = old[0].message;
        String after = message.message == null ? "" : message.message;
        String separator = "\n" + EDITED_MARK + "\n";
        int at = before.lastIndexOf(separator);
        String latest = at < 0 ? before : before.substring(at + separator.length());
        if (latest.equals(after)) {
            // reactions, buttons and the like also arrive as edits: keep the history as it is
            message.message = before;
            message.entities = old[0].entities;
        } else {
            String prefix = before + separator;
            ArrayList<TLRPC.MessageEntity> entities = new ArrayList<>(old[0].entities);
            for (TLRPC.MessageEntity entity : message.entities) {
                entity.offset += prefix.length();
                entities.add(entity);
            }
            message.message = prefix + after;
            message.entities = entities;
        }
        if (!message.entities.isEmpty()) {
            message.flags |= 128;
        }
    }

    private static String name(MessagesStorage storage, long id) {
        if (id > 0) {
            TLRPC.User user = storage.getUser(id);
            return user == null ? Long.toString(id) : UserObject.getUserName(user);
        }
        TLRPC.Chat chat = storage.getChat(-id);
        return chat == null ? Long.toString(id) : chat.title;
    }

    private static void save(int account, MessagesStorage storage, long dialogId, TLRPC.Message message) throws Exception {
        JSONObject json = new JSONObject();
        json.put("dialog", dialogId);
        json.put("chat", name(storage, dialogId));
        long sender = MessageObject.getFromChatId(message);
        json.put("sender", sender == 0 ? "" : name(storage, sender));
        json.put("text", message.message == null ? "" : message.message);
        json.put("date", message.date);
        json.put("deleted", System.currentTimeMillis() / 1000);
        if (message.media != null) {
            File source = TextUtils.isEmpty(message.attachPath) ? null : new File(message.attachPath);
            if (source == null || !source.exists()) {
                source = FileLoader.getInstance(account).getPathToMessage(message);
            }
            if (source != null && source.isFile() && source.length() <= MAX_FILE) {
                File target = new File(dir(account), dialogId + "_" + message.id + "_" + source.getName());
                copy(source, target);
                json.put("file", target.getName());
            } else {
                json.put("missing", true);
            }
        }
        try (OutputStream out = new FileOutputStream(new File(dir(account), "log.jsonl"), true)) {
            out.write((json.toString() + "\n").getBytes(StandardCharsets.UTF_8));
        }
    }

    public static void copy(File source, File target) throws IOException {
        try (InputStream in = new FileInputStream(source); OutputStream out = new FileOutputStream(target)) {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
        }
    }

    public static File file(int account, String name) {
        return new File(dir(account), name);
    }

    /** Newest first. */
    public static ArrayList<JSONObject> list(int account) {
        ArrayList<JSONObject> result = new ArrayList<>();
        File log = new File(dir(account), "log.jsonl");
        if (!log.exists()) {
            return result;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(log), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                result.add(new JSONObject(line));
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        Collections.reverse(result);
        return result;
    }

    public static void clear(int account) {
        File[] files = dir(account).listFiles();
        if (files != null) {
            for (File file : files) {
                file.delete();
            }
        }
    }
}
