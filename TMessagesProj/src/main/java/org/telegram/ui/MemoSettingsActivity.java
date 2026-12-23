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
        actionBar.setTitle("MemoGram sozlamalari");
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

        addHeader(context, list, "1. Tarjimon");
        addInfo(context, list, "Xabarni tarjima qilish", "Xabarni bosing va \"MemoGram tarjima\"ni tanlang. Matn MyMemory xizmatiga yuboriladi.");
        addRow(context, list, "Telegram tarjima sozlamalari", () -> presentFragment(new LanguageSelectActivity()));

        addHeader(context, list, "2. Ghost Mode");
        addSwitch(context, list, MemoFeatures.GHOST_READ, "\"O'qildi\" belgisini yubormaslik");
        addSwitch(context, list, MemoFeatures.GHOST_TYPING, "\"Yozmoqda\"ni yubormaslik");
        addSwitch(context, list, MemoFeatures.GHOST_ONLINE, "\"Onlayn\" holatini yubormaslik");

        addHeader(context, list, "3-5. Xabarlar");
        addInfo(context, list, "3. Xabarni yashirish", "Xabarni bosing va \"Xabarni yashirish\"ni tanlang. Ko'rish: chat menyusi, \"Yashirilgan xabarlar\".");
        addInfo(context, list, "4. Rejalashtirilgan xabar", "Matn yozib, yuborish tugmasini bosib turing.");
        addSwitch(context, list, MemoFeatures.ANTI_DELETE, "5. Anti-Delete va tahrir tarixi");
        addRow(context, list, "O'chirilgan xabarlar", () -> {
            if (org.telegram.messenger.MemoHidden.hasPin()) {
                MemoHiddenActivity.withPin(this, () -> presentFragment(new MemoDeletedActivity()));
            } else {
                presentFragment(new MemoDeletedActivity());
            }
        });

        addHeader(context, list, "6-8. Guruh, kanal, rasm");
        addRow(context, list, "6. Yangi guruh", () -> presentFragment(new GroupCreateActivity(new android.os.Bundle())));
        addRow(context, list, "7. Yangi kanal", () -> {
            android.os.Bundle args = new android.os.Bundle();
            args.putInt("step", 0);
            presentFragment(new ChannelCreateActivity(args));
        });
        addInfo(context, list, "8. Bir martalik rasm", "Shaxsiy chatda rasm tanlang va \"1\" belgisini bosing.");

        addHeader(context, list, "9-10. Maxfiylik");
        addInfo(context, list, "9. Chat qulfi", "Chatni oching, menyudan \"Chat qulfi\"ni tanlang.");
        addRow(context, list, "10. Yashirin joy", () -> MemoHiddenActivity.withPin(this, () -> presentFragment(new MemoHiddenActivity())));

        addHeader(context, list, "11-12. Ko'rinish");
        addRow(context, list, "11. Chat mavzulari", () -> presentFragment(new ThemeActivity(ThemeActivity.THEME_TYPE_BASIC)));
        addRow(context, list, "12. Fon rasmlari", () -> presentFragment(new WallpapersListActivity(WallpapersListActivity.TYPE_ALL)));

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
