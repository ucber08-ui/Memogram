package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MemoHidden;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;

/** Full screen passcode entry. Creates the code on first use. */
public class MemoPinActivity extends BaseFragment {

    private final Runnable onSuccess;
    private String firstPin;
    private TextView label;
    private EditTextBoldCursor input;
    private boolean done;

    public MemoPinActivity(Runnable onSuccess) {
        this.onSuccess = onSuccess;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Yashirin chat sozlamalari");
        actionBar.createMenu().addItem(1, R.drawable.ic_ab_done);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == 1) {
                    submit();
                }
            }
        });

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Theme.createRoundRectDrawable(dp(16), Theme.getColor(Theme.key_windowBackgroundWhite)));
        card.setPadding(dp(24), dp(24), dp(24), dp(24));

        label = new TextView(context);
        label.setGravity(Gravity.CENTER);
        label.setTextSize(16);
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        label.setText(MemoHidden.hasPin() ? "Joriy kirish kodini kiriting" : "Yangi kirish kodini kiriting (kamida 4 raqam)");
        card.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        input = new EditTextBoldCursor(context);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setTransformationMethod(PasswordTransformationMethod.getInstance());
        input.setGravity(Gravity.CENTER);
        input.setTextSize(22);
        input.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setOnEditorActionListener((v, actionId, event) -> {
            submit();
            return true;
        });
        card.addView(input, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 16, 0, 0));

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        root.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, 12, 12, 12, 0));
        return fragmentView = root;
    }

    @Override
    public void onTransitionAnimationEnd(boolean isOpen, boolean backward) {
        super.onTransitionAnimationEnd(isOpen, backward);
        if (isOpen && input != null) {
            input.requestFocus();
            AndroidUtilities.showKeyboard(input);
        }
    }

    private void submit() {
        if (done) {
            return;
        }
        String pin = input.getText().toString();
        input.setText("");
        if (MemoHidden.hasPin()) {
            if (MemoHidden.checkPin(pin)) {
                success();
            } else {
                label.setText(MemoHidden.lockedFor() > 0 ? "30 soniyadan keyin urinib ko'ring" : "Kod noto'g'ri, qayta kiriting");
            }
        } else if (firstPin == null) {
            if (pin.length() < 4) {
                label.setText("Kod kamida 4 raqam bo'lsin");
            } else {
                firstPin = pin;
                label.setText("Kodni takrorlang");
            }
        } else if (firstPin.equals(pin)) {
            MemoHidden.setPin(pin);
            success();
        } else {
            firstPin = null;
            label.setText("Kodlar mos kelmadi, yangisini kiriting");
        }
    }

    private void success() {
        done = true;
        AndroidUtilities.hideKeyboard(input);
        finishFragment();
        AndroidUtilities.runOnUIThread(onSuccess, 350);
    }
}
