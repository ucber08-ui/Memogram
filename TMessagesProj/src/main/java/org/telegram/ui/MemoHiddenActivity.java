package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MemoHidden;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.UserCell;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;

public class MemoHiddenActivity extends BaseFragment {

    private final ArrayList<Long> dialogIds = new ArrayList<>();
    private Adapter adapter;
    private TextView emptyView;

    /** Asks for the PIN (creating it on first use) and runs onSuccess. */
    public static void withPin(BaseFragment fragment, Runnable onSuccess) {
        if (MemoHidden.hasPin()) {
            ask(fragment, "PIN kodni kiriting", pin -> {
                if (MemoHidden.checkPin(pin)) {
                    onSuccess.run();
                } else {
                    toast(fragment, MemoHidden.lockedFor() > 0 ? "30 soniyadan keyin urinib ko'ring" : "PIN noto'g'ri");
                }
            });
        } else {
            ask(fragment, "Yangi PIN (kamida 4 raqam)", first -> {
                if (first.length() < 4) {
                    toast(fragment, "PIN juda qisqa");
                    return;
                }
                ask(fragment, "PINni takrorlang", second -> {
                    if (first.equals(second)) {
                        MemoHidden.setPin(first);
                        onSuccess.run();
                    } else {
                        toast(fragment, "PINlar mos kelmadi");
                    }
                });
            });
        }
    }

    private interface PinCallback {
        void run(String pin);
    }

    private static void toast(BaseFragment fragment, String text) {
        if (fragment.getParentActivity() != null) {
            Toast.makeText(fragment.getParentActivity(), text, Toast.LENGTH_SHORT).show();
        }
    }

    private static void ask(BaseFragment fragment, String title, PinCallback callback) {
        Context context = fragment.getParentActivity();
        if (context == null) {
            return;
        }
        EditTextBoldCursor input = new EditTextBoldCursor(context);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setTransformationMethod(PasswordTransformationMethod.getInstance());
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setGravity(Gravity.CENTER);
        input.setTextSize(20);
        FrameLayout container = new FrameLayout(context);
        container.addView(input, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, 24, 0, 24, 0));
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(title);
        builder.setView(container);
        builder.setPositiveButton("OK", (dialog, which) -> callback.run(input.getText().toString()));
        builder.setNegativeButton("Bekor qilish", null);
        fragment.showDialog(builder.create());
        input.requestFocus();
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Yashirin joy");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));

        RecyclerListView listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context));
        listView.setAdapter(adapter = new Adapter(context));
        listView.setOnItemClickListener((view, position) -> openChat(dialogIds.get(position)));
        listView.setOnItemLongClickListener((view, position) -> {
            long did = dialogIds.get(position);
            AlertDialog.Builder builder = new AlertDialog.Builder(context);
            builder.setTitle("Oddiy ro'yxatga qaytarilsinmi?");
            builder.setPositiveButton("Qaytarish", (dialog, which) -> {
                MemoHidden.setHidden(currentAccount, did, false);
                getNotificationCenter().postNotificationName(NotificationCenter.dialogsNeedReload);
                reload();
            });
            builder.setNegativeButton("Bekor qilish", null);
            showDialog(builder.create());
            return true;
        });
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        emptyView = new TextView(context);
        emptyView.setText("Yashirilgan chatlar yo'q.\nChatni bosib turing va \"Yashirish\"ni tanlang.");
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        emptyView.setPadding(dp(32), 0, dp(32), 0);
        root.addView(emptyView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        reload();
        return fragmentView = root;
    }

    private void reload() {
        dialogIds.clear();
        for (String id : MemoHidden.ids(currentAccount)) {
            dialogIds.add(Long.parseLong(id));
        }
        adapter.notifyDataSetChanged();
        emptyView.setVisibility(dialogIds.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void openChat(long did) {
        Bundle args = new Bundle();
        if (DialogObject.isEncryptedDialog(did)) {
            args.putInt("enc_id", DialogObject.getEncryptedChatId(did));
        } else if (DialogObject.isUserDialog(did)) {
            args.putLong("user_id", did);
        } else {
            args.putLong("chat_id", -did);
        }
        presentFragment(new ChatActivity(args));
    }

    private String nameOf(long did) {
        if (DialogObject.isEncryptedDialog(did)) {
            TLRPC.EncryptedChat chat = getMessagesController().getEncryptedChat(DialogObject.getEncryptedChatId(did));
            return chat == null ? "Maxfiy chat" : UserObject.getUserName(getMessagesController().getUser(chat.user_id));
        }
        if (DialogObject.isUserDialog(did)) {
            return UserObject.getUserName(getMessagesController().getUser(did));
        }
        TLRPC.Chat chat = getMessagesController().getChat(-did);
        return chat == null ? "Chat" : chat.title;
    }

    private class Adapter extends RecyclerListView.SelectionAdapter {

        private final Context context;

        Adapter(Context context) {
            this.context = context;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return true;
        }

        @Override
        public int getItemCount() {
            return dialogIds.size();
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            UserCell cell = new UserCell(context, 6, 0, false);
            cell.setLayoutParams(new RecyclerView.LayoutParams(RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT));
            return new RecyclerListView.Holder(cell);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            long did = dialogIds.get(position);
            Object object = DialogObject.isUserDialog(did) ? getMessagesController().getUser(did)
                    : DialogObject.isChatDialog(did) ? getMessagesController().getChat(-did) : null;
            ((UserCell) holder.itemView).setData(object, nameOf(did), "", 0);
        }
    }
}
