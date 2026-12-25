package org.telegram.messenger;

import android.app.Activity;
import android.content.SharedPreferences;

import org.telegram.tgnet.ConnectionsManager;

import java.util.HashSet;
import java.util.Set;

/** Local Hologram settings: ghost mode, anti-delete, chat lock, hidden messages. */
public class MemoFeatures {

    public static final String ANTI_DELETE = "anti_delete";
    public static final String GHOST_READ = "ghost_read";
    public static final String GHOST_TYPING = "ghost_typing";
    public static final String GHOST_ONLINE = "ghost_online";

    /** Bumped when the app goes to background, so that locked chats ask for the PIN again. */
    public static volatile int lockGeneration;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("memo_features", Activity.MODE_PRIVATE);
    }

    public static boolean get(String key) {
        return prefs().getBoolean(key, ANTI_DELETE.equals(key));
    }

    public static void set(String key, boolean value) {
        boolean changed = get(key) != value;
        prefs().edit().putBoolean(key, value).apply();
        if (changed && GHOST_ONLINE.equals(key)) {
            prefs().edit().putInt("ghost_since", value ? now() : 0).apply();
            for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                if (UserConfig.getInstance(a).isClientActivated()) {
                    MessagesController.getInstance(a).memoApplyOnlineMode(value);
                }
            }
        }
    }

    /** Server time at which the online status was hidden; shown as our own "last seen". */
    public static int ghostSince() {
        int since = prefs().getInt("ghost_since", 0);
        if (since == 0) {
            since = now();
            prefs().edit().putInt("ghost_since", since).apply();
        }
        return since;
    }

    private static int now() {
        return ConnectionsManager.getInstance(UserConfig.selectedAccount).getCurrentTime();
    }

    public static boolean isGhost() {
        return get(GHOST_READ) && get(GHOST_TYPING) && get(GHOST_ONLINE);
    }

    public static void setGhost(boolean value) {
        set(GHOST_READ, value);
        set(GHOST_TYPING, value);
        set(GHOST_ONLINE, value);
    }

    private static String owned(String name, int account) {
        return name + "_" + UserConfig.getInstance(account).getClientUserId();
    }

    private static boolean contains(String key, String value) {
        return prefs().getStringSet(key, new HashSet<>()).contains(value);
    }

    private static void put(String key, String value, boolean add) {
        Set<String> set = new HashSet<>(prefs().getStringSet(key, new HashSet<>()));
        if (add) {
            set.add(value);
        } else {
            set.remove(value);
        }
        prefs().edit().putStringSet(key, set).apply();
    }

    public static boolean isLocked(int account, long dialogId) {
        return contains(owned("locked", account), Long.toString(dialogId));
    }

    public static void setLocked(int account, long dialogId, boolean locked) {
        put(owned("locked", account), Long.toString(dialogId), locked);
    }

    public static boolean isMessageHidden(int account, long dialogId, int messageId) {
        return contains(owned("hidden_msg", account), dialogId + ":" + messageId);
    }

    public static void setMessageHidden(int account, long dialogId, int messageId, boolean hidden) {
        put(owned("hidden_msg", account), dialogId + ":" + messageId, hidden);
    }
}
