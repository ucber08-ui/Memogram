package org.telegram.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MemoPremium;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class MemoPremiumActivity extends BaseFragment {

    private static final int[] THEMES = {R.drawable.memo_theme_1, R.drawable.memo_theme_2, R.drawable.memo_theme_3, R.drawable.memo_theme_4};

    private TextView status;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Hologram Premium");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, 0, 0, AndroidUtilities.dp(120));
        scroll.addView(list);

        ImageView badge = new ImageView(context);
        badge.setImageResource(R.drawable.memo_premium_logo);
        list.addView(badge, LayoutHelper.createLinear(140, 120, Gravity.CENTER_HORIZONTAL, 0, 20, 0, 8));
        add(context, list, "Unlock More. Experience Everything.", 18, Theme.key_windowBackgroundWhiteBlackText, true);
        status = add(context, list, "", 15, Theme.key_windowBackgroundWhiteBlueHeader, true);

        add(context, list, "6 ta imkoniyat", 15, Theme.key_windowBackgroundWhiteBlueHeader, false);
        add(context, list, "1. Reklamasiz\n2. Ovozni matnga aylantirish (tez orada)\n3. Eksklyuziv ikonkalar\n4. 10 tagacha akkaunt\n5. Premium nishoni\n6. Eksklyuziv chat fonlari", 16, Theme.key_windowBackgroundWhiteBlackText, false);
        add(context, list, "Narxlar", 15, Theme.key_windowBackgroundWhiteBlueHeader, false);
        add(context, list, "1 oy \u2014 $2\n3 oy \u2014 $6\n1 yil \u2014 $24", 16, Theme.key_windowBackgroundWhiteBlackText, false);

        add(context, list, "Eksklyuziv fonlar", 15, Theme.key_windowBackgroundWhiteBlueHeader, false);
        LinearLayout themes = new LinearLayout(context);
        for (int i = 0; i < THEMES.length; i++) {
            final int index = i;
            ImageView image = new ImageView(context);
            image.setImageResource(THEMES[i]);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setOnClickListener(v -> openTheme(index));
            themes.addView(image, LayoutHelper.createLinear(0, 150, 1f, 4, 0, 4, 0));
        }
        list.addView(themes, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 16, 4, 16, 12));

        add(context, list, "Faollashtirish", 15, Theme.key_windowBackgroundWhiteBlueHeader, false);
        final long userId = getUserConfig().getClientUserId();
        TextView id = add(context, list, "Sizning ID: " + userId + "  (nusxalash uchun bosing)\nKod olish uchun shu ID ni ilova egasiga yuboring.", 15, Theme.key_windowBackgroundWhiteBlackText, false);
        id.setOnClickListener(v -> {
            AndroidUtilities.addToClipboard(String.valueOf(userId));
            Toast.makeText(context, "ID nusxalandi", Toast.LENGTH_SHORT).show();
        });
        EditText input = new EditText(context);
        input.setHint("Faollashtirish kodi");
        input.setTextSize(15);
        input.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        input.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        list.addView(input, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 16, 4, 16, 8));
        TextView button = new TextView(context);
        button.setText("Faollashtirish");
        button.setTextSize(16);
        button.setTypeface(AndroidUtilities.bold());
        button.setGravity(Gravity.CENTER);
        button.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        button.setBackground(Theme.createSimpleSelectorRoundRectDrawable(AndroidUtilities.dp(24), Theme.getColor(Theme.key_featuredStickers_addButton), Theme.getColor(Theme.key_featuredStickers_addButtonPressed)));
        button.setOnClickListener(v -> {
            boolean ok = MemoPremium.activate(input.getText().toString());
            Toast.makeText(context, ok ? "Hologram Premium faollashdi" : "Kod noto'g'ri yoki muddati tugagan", Toast.LENGTH_LONG).show();
            if (ok) {
                input.setText("");
                AndroidUtilities.hideKeyboard(input);
                updateStatus();
            }
        });
        list.addView(button, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 16, 4, 16, 0));

        updateStatus();
        fragmentView = scroll;
        return fragmentView;
    }

    private TextView add(Context context, LinearLayout list, String text, int size, int color, boolean center) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(Theme.getColor(color));
        view.setLineSpacing(AndroidUtilities.dp(4), 1f);
        view.setGravity(center ? Gravity.CENTER : Gravity.LEFT);
        list.addView(view, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 20, 8, 20, 4));
        return view;
    }

    private void updateStatus() {
        long day = MemoPremium.expiryDay();
        status.setText(day == 0 ? "Faol emas" : "Faol: " + new java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.US).format(new java.util.Date(day * 86400000L)) + " gacha");
    }

    private void openTheme(int index) {
        Context context = getParentActivity();
        if (context == null) {
            return;
        }
        if (!MemoPremium.isActive()) {
            Toast.makeText(context, "\uD83D\uDD12 Bu fon Hologram Premium bilan ochiladi", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            File file = new File(context.getFilesDir(), "memo_theme_" + index + ".jpg");
            try (InputStream in = context.getResources().openRawResource(THEMES[index]); FileOutputStream out = new FileOutputStream(file)) {
                byte[] buffer = new byte[16384];
                int read;
                while ((read = in.read(buffer)) > 0) {
                    out.write(buffer, 0, read);
                }
            }
            WallpapersListActivity.FileWallpaper wallpaper = new WallpapersListActivity.FileWallpaper("", file, file);
            presentFragment(new ThemePreviewActivity(wallpaper, null));
        } catch (Exception e) {
            FileLog.e(e);
        }
    }
}
