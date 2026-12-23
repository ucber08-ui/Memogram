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

        addSwitch(context, list, MemoFeatures.ANTI_DELETE, "Anti-Delete");
        TextCell deleted = new TextCell(context);
        deleted.setText("O'chirilgan xabarlar", false);
        deleted.setBackground(Theme.getSelectorDrawable(false));
        deleted.setOnClickListener(v -> {
            if (org.telegram.messenger.MemoHidden.hasPin()) {
                MemoHiddenActivity.withPin(this, () -> presentFragment(new MemoDeletedActivity()));
            } else {
                presentFragment(new MemoDeletedActivity());
            }
        });
        list.addView(deleted, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        addSwitch(context, list, MemoFeatures.GHOST_READ, "Ghost: \"o'qildi\" belgisini yubormaslik");
        addSwitch(context, list, MemoFeatures.GHOST_TYPING, "Ghost: \"yozmoqda\"ni yubormaslik");
        addSwitch(context, list, MemoFeatures.GHOST_ONLINE, "Ghost: \"onlayn\" holatini yubormaslik");

        TextView info = new TextView(context);
        info.setText("Ghost Mode Telegram API qoidalariga zid, akkaunt cheklanishi mumkin. Xabar yuborsangiz, server sizni baribir onlayn ko'rsatishi mumkin.\n\nAnti-Delete faqat shu telefonga yetib kelgan xabarlarni saqlaydi. Yo'qoladigan va himoyalangan xabarlar saqlanmaydi.");
        info.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        info.setTextSize(13);
        info.setPadding(AndroidUtilities.dp(21), AndroidUtilities.dp(12), AndroidUtilities.dp(21), AndroidUtilities.dp(24));
        list.addView(info, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        scroll.addView(list);
        return fragmentView = scroll;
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
