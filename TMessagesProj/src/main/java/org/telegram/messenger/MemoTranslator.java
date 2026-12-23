package org.telegram.messenger;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

/** Free translation through the public MyMemory service. The text leaves the device. */
public class MemoTranslator {

    public static final String[] CODES = {"uz", "ru", "en", "tr", "kk", "ar"};
    public static final CharSequence[] NAMES = {"O'zbekcha", "Русский", "English", "Türkçe", "Қазақша", "العربية"};

    public interface Callback {
        void done(String result, String error);
    }

    public static void translate(String text, String language, Callback callback) {
        Utilities.globalQueue.postRunnable(() -> {
            String result = null;
            String error = null;
            try {
                StringBuilder builder = new StringBuilder();
                for (String part : split(text)) {
                    builder.append(request(part, language));
                }
                result = builder.toString();
            } catch (Exception e) {
                FileLog.e(e);
                error = "Tarjima qilib bo'lmadi: internet yoki xizmat limiti. " + (e.getMessage() == null ? "" : e.getMessage());
            }
            String finalResult = result;
            String finalError = error;
            AndroidUtilities.runOnUIThread(() -> callback.done(finalResult, finalError));
        });
    }

    /** The service accepts about 500 bytes per request. */
    private static ArrayList<String> split(String text) {
        ArrayList<String> parts = new ArrayList<>();
        int start = 0;
        while (start < text.length()) {
            int end = Math.min(text.length(), start + 150);
            if (end < text.length()) {
                int space = text.lastIndexOf(' ', end);
                if (space > start) {
                    end = space + 1;
                } else if (Character.isHighSurrogate(text.charAt(end - 1))) {
                    end--;
                }
            }
            parts.add(text.substring(start, end));
            start = end;
        }
        return parts;
    }

    private static String request(String text, String language) throws Exception {
        URL url = new URL("https://api.mymemory.translated.net/get?langpair=Autodetect%7C" + language + "&q=" + URLEncoder.encode(text, "UTF-8"));
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(10000);
        try (InputStream in = connection.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
            JSONObject json = new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
            if (json.optInt("responseStatus") != 200) {
                throw new Exception(json.optString("responseDetails"));
            }
            return json.getJSONObject("responseData").getString("translatedText");
        } finally {
            connection.disconnect();
        }
    }
}
