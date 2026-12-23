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
        MIDNIGHT("Memo_midnight", R.mipmap.memo_midnight, R.color.memogram_clear, R.string.MemoIcon_midnight),
        SULPHUR("Memo_sulphur", R.mipmap.memo_sulphur, R.color.memogram_clear, R.string.MemoIcon_sulphur),
        SPACE("Memo_space", R.mipmap.memo_space, R.color.memogram_clear, R.string.MemoIcon_space),
        MOON("Memo_moon", R.mipmap.memo_moon, R.color.memogram_clear, R.string.MemoIcon_moon),
        BAHOR("Memo_bahor", R.mipmap.memo_bahor, R.color.memogram_clear, R.string.MemoIcon_bahor),
        YOZ("Memo_yoz", R.mipmap.memo_yoz, R.color.memogram_clear, R.string.MemoIcon_yoz),
        KUZ("Memo_kuz", R.mipmap.memo_kuz, R.color.memogram_clear, R.string.MemoIcon_kuz),
        QISH("Memo_qish", R.mipmap.memo_qish, R.color.memogram_clear, R.string.MemoIcon_qish),
        OKEAN("Memo_okean", R.mipmap.memo_okean, R.color.memogram_clear, R.string.MemoIcon_okean),
        VIOLET("Memo_violet", R.mipmap.memo_violet, R.color.memogram_clear, R.string.MemoIcon_violet),
        HOLOGRAM("Memo_hologram", R.mipmap.memo_hologram, R.color.memogram_clear, R.string.MemoIcon_hologram),
        WINDOWS("Memo_windows", R.mipmap.memo_windows, R.color.memogram_clear, R.string.MemoIcon_windows),
        OKEAN2("Memo_okean2", R.mipmap.memo_okean2, R.color.memogram_clear, R.string.MemoIcon_okean2),
        VIOLET2("Memo_violet2", R.mipmap.memo_violet2, R.color.memogram_clear, R.string.MemoIcon_violet2),
        HOLOGRAM2("Memo_hologram2", R.mipmap.memo_hologram2, R.color.memogram_clear, R.string.MemoIcon_hologram2),
        WINDOWS2("Memo_windows2", R.mipmap.memo_windows2, R.color.memogram_clear, R.string.MemoIcon_windows2),
        TURBO("Memo_turbo", R.mipmap.memo_turbo, R.color.memogram_clear, R.string.MemoIcon_turbo),
        TITANIUM("Memo_titanium", R.mipmap.memo_titanium, R.color.memogram_clear, R.string.MemoIcon_titanium),
        TECHNOLOGY("Memo_technology", R.mipmap.memo_technology, R.color.memogram_clear, R.string.MemoIcon_technology),
        CODE("Memo_code", R.mipmap.memo_code, R.color.memogram_clear, R.string.MemoIcon_code);

        public final String key;
        public final int background;
        public final int foreground;
        public final int title;
        public final boolean premium;

        private ComponentName componentName;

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
