package org.telegram.messenger;

import android.app.Activity;
import android.content.SharedPreferences;
import android.util.Base64;

import java.security.SecureRandom;
import java.util.HashSet;
import java.util.Set;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Local, per-account list of hidden chats. Nothing is sent to or removed from the server. */
public class MemoHidden {

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("memo_hidden", Activity.MODE_PRIVATE);
    }

    private static String key(int account) {
        return "ids_" + UserConfig.getInstance(account).getClientUserId();
    }

    public static Set<String> ids(int account) {
        return new HashSet<>(prefs().getStringSet(key(account), new HashSet<>()));
    }

    public static boolean isHidden(int account, long dialogId) {
        return prefs().getStringSet(key(account), new HashSet<>()).contains(Long.toString(dialogId));
    }

    public static void setHidden(int account, long dialogId, boolean hidden) {
        Set<String> set = ids(account);
        if (hidden) {
            set.add(Long.toString(dialogId));
        } else {
            set.remove(Long.toString(dialogId));
        }
        prefs().edit().putStringSet(key(account), set).apply();
    }

    /** True for a user, chat or secret chat object that belongs to a hidden dialog. */
    public static boolean isHiddenObject(int account, Object object) {
        if (object instanceof org.telegram.tgnet.TLRPC.User) {
            return isHidden(account, ((org.telegram.tgnet.TLRPC.User) object).id);
        } else if (object instanceof org.telegram.tgnet.TLRPC.Chat) {
            return isHidden(account, -((org.telegram.tgnet.TLRPC.Chat) object).id);
        } else if (object instanceof org.telegram.tgnet.TLRPC.EncryptedChat) {
            return isHidden(account, DialogObject.makeEncryptedDialogId(((org.telegram.tgnet.TLRPC.EncryptedChat) object).id));
        }
        return false;
    }

    public static boolean hasPin() {
        return prefs().contains("pin_hash");
    }

    public static void setPin(String pin) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        prefs().edit()
                .putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString("pin_hash", hash(pin, salt))
                .apply();
    }

    /** Milliseconds left before another attempt is allowed. */
    public static long lockedFor() {
        return Math.max(0, prefs().getLong("locked_until", 0) - System.currentTimeMillis());
    }

    public static boolean checkPin(String pin) {
        if (!hasPin() || lockedFor() > 0) {
            return false;
        }
        byte[] salt = Base64.decode(prefs().getString("pin_salt", ""), Base64.NO_WRAP);
        if (hash(pin, salt).equals(prefs().getString("pin_hash", null))) {
            prefs().edit().remove("fails").remove("locked_until").apply();
            return true;
        }
        int fails = prefs().getInt("fails", 0) + 1;
        SharedPreferences.Editor editor = prefs().edit().putInt("fails", fails);
        if (fails % 5 == 0) {
            editor.putLong("locked_until", System.currentTimeMillis() + 30_000);
        }
        editor.apply();
        return false;
    }

    private static String hash(String pin, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, 20_000, 256);
            byte[] out = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
            return Base64.encodeToString(out, Base64.NO_WRAP);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
