package org.telegram.ui;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;

public class LauncherIconController {
    public static void tryFixLauncherIconIfNeeded() {
        for (LauncherIcon icon : LauncherIcon.values()) {
            if (isEnabled(icon)) {
                return;
            }
        }

        setIcon(LauncherIcon.DEFAULT);
    }

    /** Hologram: the app icon follows the season. */
    public static boolean isSeasonal() {
        return ApplicationLoader.applicationContext.getSharedPreferences("memo_features", Context.MODE_PRIVATE).getBoolean("season_icon", false);
    }

    public static void setSeasonal(boolean value) {
        ApplicationLoader.applicationContext.getSharedPreferences("memo_features", Context.MODE_PRIVATE).edit().putBoolean("season_icon", value).apply();
        applySeasonal();
    }

    public static void applySeasonal() {
        if (!isSeasonal()) {
            return;
        }
        LauncherIcon[] icons = {LauncherIcon.QISH, LauncherIcon.BAHOR, LauncherIcon.YOZ, LauncherIcon.KUZ};
        LauncherIcon icon = icons[org.telegram.messenger.MemoSeason.index()];
        if (!isEnabled(icon)) {
            setIcon(icon);
        }
    }

    public static boolean isEnabled(LauncherIcon icon) {
        Context ctx = ApplicationLoader.applicationContext;
        int i = ctx.getPackageManager().getComponentEnabledSetting(icon.getComponentName(ctx));
        return i == PackageManager.COMPONENT_ENABLED_STATE_ENABLED || i == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && icon == LauncherIcon.DEFAULT;
    }

    public static void setIcon(LauncherIcon icon) {
        Context ctx = ApplicationLoader.applicationContext;
        PackageManager pm = ctx.getPackageManager();
        for (LauncherIcon i : LauncherIcon.values()) {
            pm.setComponentEnabledSetting(i.getComponentName(ctx), i == icon ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED :
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        }
    }

    public enum LauncherIcon {
        DEFAULT("DefaultIcon", R.color.memogram_icon_background, R.mipmap.memogram_foreground, R.string.AppIconDefault),
        MIDNIGHT("Memo_midnight", R.drawable.memo_prev_midnight, R.color.memogram_clear, R.string.MemoIcon_midnight),
        SULPHUR("Memo_sulphur", R.drawable.memo_prev_sulphur, R.color.memogram_clear, R.string.MemoIcon_sulphur),
        SPACE("Memo_space", R.drawable.memo_prev_space, R.color.memogram_clear, R.string.MemoIcon_space),
        MOON("Memo_moon", R.drawable.memo_prev_moon, R.color.memogram_clear, R.string.MemoIcon_moon),
        BAHOR("Memo_bahor", R.drawable.memo_prev_bahor, R.color.memogram_clear, R.string.MemoIcon_bahor),
        YOZ("Memo_yoz", R.drawable.memo_prev_yoz, R.color.memogram_clear, R.string.MemoIcon_yoz),
        KUZ("Memo_kuz", R.drawable.memo_prev_kuz, R.color.memogram_clear, R.string.MemoIcon_kuz),
        QISH("Memo_qish", R.drawable.memo_prev_qish, R.color.memogram_clear, R.string.MemoIcon_qish),
        OKEAN("Memo_okean", R.drawable.memo_prev_okean, R.color.memogram_clear, R.string.MemoIcon_okean),
        VIOLET("Memo_violet", R.drawable.memo_prev_violet, R.color.memogram_clear, R.string.MemoIcon_violet),
        PREMIUM("Memo_premium", R.drawable.memo_prev_premium, R.color.memogram_clear, R.string.MemoIcon_premium),
        HOLOGRAM("Memo_hologram", R.drawable.memo_prev_hologram, R.color.memogram_clear, R.string.MemoIcon_hologram),
        WINDOWS("Memo_windows", R.drawable.memo_prev_windows, R.color.memogram_clear, R.string.MemoIcon_windows),
        HOLOGRAM2("Memo_hologram2", R.drawable.memo_prev_hologram2, R.color.memogram_clear, R.string.MemoIcon_hologram2),
        WINDOWS2("Memo_windows2", R.drawable.memo_prev_windows2, R.color.memogram_clear, R.string.MemoIcon_windows2),
        TURBO("Memo_turbo", R.drawable.memo_prev_turbo, R.color.memogram_clear, R.string.MemoIcon_turbo),
        TITANIUM("Memo_titanium", R.drawable.memo_prev_titanium, R.color.memogram_clear, R.string.MemoIcon_titanium),
        TECHNOLOGY("Memo_technology", R.drawable.memo_prev_technology, R.color.memogram_clear, R.string.MemoIcon_technology),
        CODE("Memo_code", R.drawable.memo_prev_code, R.color.memogram_clear, R.string.MemoIcon_code);

        public final String key;
        public final int background;
        public final int foreground;
        public final int title;
        public final boolean premium;

        private ComponentName componentName;

        /** Names added by Hologram are not in the language packs, so they come from Android resources. */
        public String getTitle() {
            return this == DEFAULT ? org.telegram.messenger.LocaleController.getString(title)
                    : ApplicationLoader.applicationContext.getString(title);
        }

        public ComponentName getComponentName(Context ctx) {
            if (componentName == null) {
                componentName = new ComponentName(ctx.getPackageName(), "org.telegram.messenger." + key);
            }
            return componentName;
        }

        LauncherIcon(String key, int background, int foreground, int title) {
            this(key, background, foreground, title, false);
        }

        LauncherIcon(String key, int background, int foreground, int title, boolean premium) {
            this.key = key;
            this.background = background;
            this.foreground = foreground;
            this.title = title;
            this.premium = premium;
        }
    }
}
