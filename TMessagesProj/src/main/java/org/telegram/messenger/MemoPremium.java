package org.telegram.messenger;

import android.content.SharedPreferences;
import android.util.Base64;

import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;

/**
 * Hologram Premium: an activation code is "HG1.expiryDay.signature", signed offline by the owner for
 * one Telegram user id. Only the public key is here, so codes cannot be produced from the app sources.
 */
public class MemoPremium {

    private static final String PUBLIC_KEY = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAE5K4ZjFuC2O77+uBuUOPeK2zFn+1Y119tR9l8ccdRWbKETWy90vujHj6o8CjglorIxqinXwXkLRB3SRcTBQJ+zg==";

    private static String cachedKey;
    private static long cachedDay;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("memo_premium", 0);
    }

    private static long today() {
        return System.currentTimeMillis() / 86400000L;
    }

    /** Expiry day of the code if it is valid for one of the signed-in accounts, otherwise 0. */
    private static long verify(String code) {
        try {
            String[] parts = code.split("\\.");
            if (parts.length != 3 || !"HG1".equals(parts[0])) {
                return 0;
            }
            long day = Long.parseLong(parts[1]);
            byte[] raw = Base64.decode(parts[2], Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            if (raw.length != 64 || day < today()) {
                return 0;
            }
            PublicKey key = KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(Base64.decode(PUBLIC_KEY, Base64.DEFAULT)));
            byte[] der = toDer(raw);
            for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                if (!UserConfig.getInstance(a).isClientActivated()) {
                    continue;
                }
                Signature signature = Signature.getInstance("SHA256withECDSA");
                signature.initVerify(key);
                signature.update(("HG1:" + UserConfig.getInstance(a).getClientUserId() + ":" + day).getBytes("UTF-8"));
                if (signature.verify(der)) {
                    return day;
                }
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        return 0;
    }

    private static byte[] toDer(byte[] raw) {
        byte[] r = new java.math.BigInteger(1, java.util.Arrays.copyOfRange(raw, 0, 32)).toByteArray();
        byte[] s = new java.math.BigInteger(1, java.util.Arrays.copyOfRange(raw, 32, 64)).toByteArray();
        byte[] der = new byte[6 + r.length + s.length];
        der[0] = 0x30;
        der[1] = (byte) (4 + r.length + s.length);
        der[2] = 0x02;
        der[3] = (byte) r.length;
        System.arraycopy(r, 0, der, 4, r.length);
        der[4 + r.length] = 0x02;
        der[5 + r.length] = (byte) s.length;
        System.arraycopy(s, 0, der, 6 + r.length, s.length);
        return der;
    }

    /** Stores the code if it is valid. */
    public static synchronized boolean activate(String code) {
        code = code.replaceAll("\\s", "");
        if (verify(code) == 0) {
            return false;
        }
        prefs().edit().putString("code", code).apply();
        cachedKey = null;
        return true;
    }

    public static synchronized long expiryDay() {
        String code = prefs().getString("code", null);
        if (code == null) {
            return 0;
        }
        StringBuilder key = new StringBuilder(code).append(today());
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            key.append(':').append(UserConfig.getInstance(a).getClientUserId());
        }
        if (!key.toString().equals(cachedKey)) {
            cachedDay = verify(code);
            cachedKey = key.toString();
        }
        return cachedDay;
    }

    public static boolean isActive() {
        return expiryDay() != 0;
    }
}
