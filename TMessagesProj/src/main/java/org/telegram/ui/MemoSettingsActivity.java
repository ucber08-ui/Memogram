package org.telegram.ui;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MemoFeatures;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Components.LayoutHelper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class MemoSettingsActivity extends BaseFragment {

    private static final int[] THEMES = {R.drawable.memo_theme_1, R.drawable.memo_theme_2, R.drawable.memo_theme_3, R.drawable.memo_theme_4};

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Hologram sozlamalari");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);

        addHeader(context, list, "Ilova ikonkasi");
        org.telegram.ui.Cells.AppIconsSelectorCell icons = new org.telegram.ui.Cells.AppIconsSelectorCell(context, this, currentAccount);
        list.addView(icons, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextCheckCell seasonal = new TextCheckCell(context);
        seasonal.setTextAndCheck("Fasllar tartibidagi ikonlar", LauncherIconController.isSeasonal(), false);
        seasonal.setBackground(Theme.getSelectorDrawable(false));
        seasonal.setOnClickListener(v -> {
            boolean value = !LauncherIconController.isSeasonal();
            LauncherIconController.setSeasonal(value);
            seasonal.setChecked(value);
            icons.updateIconsVisibility();
        });
        icons.onManualPick = () -> seasonal.setChecked(false);
        list.addView(seasonal, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        addHeader(context, list, "Tarjimon");
        addInfo(context, list, "Xabarni tarjima qilish", "Xabarni bosing va \"Hologram tarjima\"ni tanlang. Matn MyMemory xizmatiga yuboriladi.");
        addRow(context, list, "Telegram tarjima sozlamalari", () -> presentFragment(new LanguageSelectActivity()));

        addHeader(context, list, "Ghost Mode");
        addSwitch(context, list, MemoFeatures.GHOST_READ, "\"O'qildi\" belgisini yubormaslik");
        addSwitch(context, list, MemoFeatures.GHOST_TYPING, "\"Yozmoqda\"ni yubormaslik");
        addSwitch(context, list, MemoFeatures.GHOST_ONLINE, "\"Onlayn\" holatini yubormaslik");

        addHeader(context, list, "Xabarlar");
        addInfo(context, list, "Xabarni yashirish", "Xabarni bosing va \"Xabarni yashirish\"ni tanlang. Ko'rish: chat menyusi, \"Yashirilgan xabarlar\".");
        addInfo(context, list, "Rejalashtirilgan xabar", "Matn yozib, yuborish tugmasini bosib turing.");
        addSwitch(context, list, MemoFeatures.ANTI_DELETE, "Anti-Delete va tahrir tarixi");
        addRow(context, list, "O'chirilgan xabarlar", () -> {
            if (org.telegram.messenger.MemoHidden.hasPin()) {
                MemoHiddenActivity.withPin(this, () -> presentFragment(new MemoDeletedActivity()));
            } else {
                presentFragment(new MemoDeletedActivity());
            }
        });

        addHeader(context, list, "Maxfiylik");
        addInfo(context, list, "Chat qulfi", "Chatni oching, menyudan \"Chat qulfi\"ni tanlang.");
        addRow(context, list, "Yashirin joy", () -> MemoHiddenActivity.withPin(this, () -> presentFragment(new MemoHiddenActivity())));

        addHeader(context, list, "Ko'rinish");
        addRow(context, list, "Chat mavzulari", () -> presentFragment(new ThemeActivity(ThemeActivity.THEME_TYPE_BASIC)));
        addHeader(context, list, "Hologram fonlari");
        LinearLayout themes = new LinearLayout(context);
        for (int i = 0; i < THEMES.length; i++) {
            final int index = i;
            android.widget.ImageView image = new android.widget.ImageView(context);
            image.setImageResource(THEMES[i]);
            image.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            image.setOnClickListener(v -> openTheme(index));
            themes.addView(image, LayoutHelper.createLinear(0, 150, 1f, 4, 0, 4, 0));
        }
        list.addView(themes, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 16, 4, 16, 12));
        addRow(context, list, "Fon rasmlari", () -> presentFragment(new WallpapersListActivity(WallpapersListActivity.TYPE_ALL)));

        TextView info = new TextView(context);
        info.setText("Ghost Mode Telegram API qoidalariga zid, akkaunt cheklanishi mumkin. Anti-Delete faqat shu telefonga yetib kelgan xabarlarni saqlaydi. Yo'qoladigan va himoyalangan xabarlar saqlanmaydi.");
        info.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        info.setTextSize(13);
        info.setPadding(AndroidUtilities.dp(21), AndroidUtilities.dp(12), AndroidUtilities.dp(21), AndroidUtilities.dp(24));
        list.addView(info, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        scroll.addView(list);
        return fragmentView = scroll;
    }

    private void addHeader(Context context, LinearLayout list, String text) {
        org.telegram.ui.Cells.HeaderCell cell = new org.telegram.ui.Cells.HeaderCell(context);
        cell.setText(text);
        list.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    private void addRow(Context context, LinearLayout list, String text, Runnable action) {
        TextCell cell = new TextCell(context);
        cell.setText(text, true);
        cell.setBackground(Theme.getSelectorDrawable(false));
        cell.setOnClickListener(v -> action.run());
        list.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    private void addInfo(Context context, LinearLayout list, String title, String message) {
        addRow(context, list, title, () -> {
            org.telegram.ui.ActionBar.AlertDialog.Builder builder = new org.telegram.ui.ActionBar.AlertDialog.Builder(context);
            builder.setTitle(title);
            builder.setMessage(message);
            builder.setPositiveButton("OK", null);
            showDialog(builder.create());
        });
    }

    private void addSwitch(Context context, LinearLayout list, String key, String title) {
        TextCheckCell cell = new TextCheckCell(context);
        cell.setTextAndCheck(title, MemoFeatures.get(key), true);
        cell.setBackground(Theme.getSelectorDrawable(false));
        cell.setOnClickListener(v -> {
            boolean value = !MemoFeatures.get(key);
            MemoFeatures.set(key, value);
            cell.setChecked(value);
        });
        list.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    private void openTheme(int index) {
        Context context = getParentActivity();
        if (context == null) {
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
