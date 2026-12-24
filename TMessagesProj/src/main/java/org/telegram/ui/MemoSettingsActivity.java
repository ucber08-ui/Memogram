package org.telegram.ui;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MemoFeatures;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Components.LayoutHelper;

public class MemoSettingsActivity extends BaseFragment {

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
        list.addView(new org.telegram.ui.Cells.AppIconsSelectorCell(context, this, currentAccount),
                LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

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
        addRow(context, list, "Fon rasmlari", () -> presentFragment(new WallpapersListActivity(WallpapersListActivity.TYPE_ALL)));

        addHeader(context, list, "Bildirishnomalar");
        addRow(context, list, "Batareya cheklovini o'chirish", () -> {
            try {
                getParentActivity().startActivity(new android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            } catch (Exception e) {
                org.telegram.messenger.FileLog.e(e);
            }
        });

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
}
