package org.telegram.messenger;

import android.text.TextUtils;

import org.json.JSONObject;
import org.telegram.SQLite.SQLiteCursor;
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

    /** Must run on the storage queue, before the messages are removed from the database. */
    public static void record(int account, long key, ArrayList<Integer> ids) {
        if (!MemoFeatures.get(MemoFeatures.ANTI_DELETE) || ids == null || ids.isEmpty()) {
            return;
        }
        SQLiteCursor cursor = null;
        try {
            MessagesStorage storage = MessagesStorage.getInstance(account);
            String where = key == 0 ? "is_channel = 0" : "uid = " + key;
            cursor = storage.getDatabase().queryFinalized("SELECT uid, data FROM messages_v2 WHERE mid IN(" + TextUtils.join(",", ids) + ") AND " + where);
            while (cursor.next()) {
                long dialogId = cursor.longValue(0);
                NativeByteBuffer data = cursor.byteBufferValue(1);
                if (data == null) {
                    continue;
                }
                TLRPC.Message message = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
                if (message != null) {
                    message.readAttachPath(data, UserConfig.getInstance(account).getClientUserId());
                }
                data.reuse();
                if (message == null || message.ttl > 0 || message.ttl_period != 0 || message.noforwards
                        || message.media != null && message.media.ttl_seconds != 0) {
                    continue;
                }
                save(account, storage, dialogId, message);
            }
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            if (cursor != null) {
                cursor.dispose();
            }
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
