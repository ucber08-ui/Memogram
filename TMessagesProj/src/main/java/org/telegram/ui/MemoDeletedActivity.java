package org.telegram.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MemoAntiDelete;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.io.File;
import java.util.ArrayList;

public class MemoDeletedActivity extends BaseFragment {

    private static final int LIMIT = 200;

    private LinearLayout list;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("O'chirilgan xabarlar");
        actionBar.createMenu().addItem(1, R.drawable.msg_delete);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == 1) {
                    AlertDialog.Builder builder = new AlertDialog.Builder(context);
                    builder.setTitle("Tarix tozalansinmi?");
                    builder.setPositiveButton("Tozalash", (dialog, which) -> {
                        MemoAntiDelete.clear(currentAccount);
                        fill(context);
                    });
                    builder.setNegativeButton("Bekor qilish", null);
                    showDialog(builder.create());
                }
            }
        });
        list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        scroll.addView(list);
        fill(context);
        return fragmentView = scroll;
    }

    private void fill(Context context) {
        list.removeAllViews();
        ArrayList<JSONObject> items = MemoAntiDelete.list(currentAccount);
        if (items.isEmpty()) {
            addText(context, "Hozircha yo'q.").setGravity(Gravity.CENTER);
        }
        for (int i = 0; i < Math.min(items.size(), LIMIT); i++) {
            JSONObject item = items.get(i);
            String file = item.optString("file");
            StringBuilder text = new StringBuilder();
            text.append(item.optString("chat"));
            String sender = item.optString("sender");
            if (!sender.isEmpty() && !sender.equals(item.optString("chat"))) {
                text.append(" · ").append(sender);
            }
            text.append('\n').append("Yuborilgan: ").append(LocaleController.formatDateAudio(item.optLong("date"), false));
            text.append('\n').append("O'chirilgan: ").append(LocaleController.formatDateAudio(item.optLong("deleted"), false));
            if (!item.optString("text").isEmpty()) {
                text.append("\n\n").append(item.optString("text"));
            }
            if (!file.isEmpty()) {
                text.append("\n\n📎 Faylni ochish");
            } else if (item.optBoolean("missing")) {
                text.append("\n\n(media yuklab olinmagan edi)");
            }
            TextView view = addText(context, text.toString());
            if (!file.isEmpty()) {
                view.setOnClickListener(v -> open(file));
            }
        }
    }

    private TextView addText(Context context, String text) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(15);
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        view.setPadding(AndroidUtilities.dp(21), AndroidUtilities.dp(12), AndroidUtilities.dp(21), AndroidUtilities.dp(12));
        list.addView(view, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return view;
    }

    private void open(String name) {
        try {
            File target = new File(FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE), name);
            MemoAntiDelete.copy(MemoAntiDelete.file(currentAccount, name), target);
            if (!AndroidUtilities.openForView(target, name, null, getParentActivity(), getResourceProvider(), false)) {
                Toast.makeText(getParentActivity(), "Faylni ochadigan ilova topilmadi", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(getParentActivity(), "Faylni ochib bo'lmadi", Toast.LENGTH_SHORT).show();
        }
    }
}
