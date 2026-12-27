package org.telegram.fishgram;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

/** Picker for a pretend gift. See {@link LocalDonations}: nothing is sent anywhere. */
public class LocalGiftSheet extends BottomSheet {

    private static final int COLUMNS = 4;

    private final long peerId;
    private final TextView[] cells = new TextView[LocalDonations.GIFTS.length];
    private final TextView balanceView;
    private final TextView button;
    private final EditText amountField;
    private int selected;

    public static void show(BaseFragment fragment, long peerId, Runnable onSent) {
        final Activity activity = fragment.getParentActivity();
        if (activity != null) {
            fragment.showDialog(new LocalGiftSheet(activity, fragment.getCurrentAccount(), peerId, fragment.getResourceProvider(), onSent));
        }
    }

    private LocalGiftSheet(Context context, int account, long peerId, Theme.ResourcesProvider resourcesProvider, Runnable onSent) {
        super(context, true, resourcesProvider);
        this.currentAccount = account;
        this.peerId = peerId;
        fixNavigationBar(getThemedColor(Theme.key_dialogBackground));

        final LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);

        final TextView title = text(context, 20, Theme.key_dialogTextBlack);
        title.setTypeface(AndroidUtilities.bold());
        title.setText(formatString(R.string.FishGiftFor, LocalDonations.peerName(account, peerId)));
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        root.addView(title, LayoutHelper.createLinear(-1, -2, 20f, 16f, 20f, 0f));

        final TextView hint = text(context, 14, Theme.key_dialogTextGray2);
        hint.setText(getString(R.string.FishLocalHint));
        root.addView(hint, LayoutHelper.createLinear(-1, -2, 20f, 6f, 20f, 10f));

        amountField = field(context, getString(R.string.FishAmountHint), 7);

        LinearLayout row = null;
        for (int i = 0; i < cells.length; i++) {
            if (i % COLUMNS == 0) {
                row = new LinearLayout(context);
                row.setOrientation(LinearLayout.HORIZONTAL);
                root.addView(row, LayoutHelper.createLinear(-1, -2, 14f, 0f, 14f, 0f));
            }
            final int index = i;
            final LocalDonations.Gift gift = LocalDonations.GIFTS[i];
            final TextView cell = cells[i] = text(context, 14, Theme.key_dialogTextBlack);
            cell.setGravity(Gravity.CENTER);
            cell.setLineSpacing(dp(4), 1f);
            cell.setText(gift.emoji + "\n" + gift.title + "\n" + gift.price);
            cell.setOnClickListener(v -> {
                selected = index;
                // Picking a gift replaces a typed amount.
                amountField.setText("");
                refresh();
            });
            row.addView(cell, LayoutHelper.createLinear(0, 84, 1f, 2, 2, 2, 2));
        }

        amountField.setInputType(InputType.TYPE_CLASS_NUMBER);
        amountField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                refresh();
            }
        });
        root.addView(amountField, LayoutHelper.createLinear(-1, 48, 16f, 10f, 16f, 0f));

        final EditText note = field(context, getString(R.string.FishNoteHint), 100);
        root.addView(note, LayoutHelper.createLinear(-1, 48, 16f, 10f, 16f, 0f));

        balanceView = text(context, 14, Theme.key_dialogTextBlack);
        root.addView(balanceView, LayoutHelper.createLinear(-1, -2, 20f, 12f, 20f, 0f));

        button = text(context, 15, Theme.key_featuredStickers_buttonText);
        button.setGravity(Gravity.CENTER);
        button.setTypeface(AndroidUtilities.bold());
        button.setBackground(Theme.createSimpleSelectorRoundRectDrawable(
            dp(8), getThemedColor(Theme.key_featuredStickers_addButton), getThemedColor(Theme.key_featuredStickers_addButtonPressed)
        ));
        button.setOnClickListener(v -> {
            final LocalDonations.Gift gift = currentGift();
            if (LocalDonations.canAfford(currentAccount, gift.price)) {
                final String noteText = note.getText().toString();
                final int messageId = LocalChat.post(currentAccount, this.peerId, gift, noteText);
                LocalDonations.send(currentAccount, this.peerId, gift, noteText, messageId);
                AndroidUtilities.hideKeyboard(note);
                dismiss();
                DonationAnimation.play(AndroidUtilities.findActivity(context), gift.emoji);
                if (onSent != null) {
                    onSent.run();
                }
            } else {
                LocalDonations.topUp(currentAccount, gift.price);
                refresh();
            }
        });
        root.addView(button, LayoutHelper.createLinear(-1, 48, 16f, 12f, 16f, 16f));

        final ScrollView scroll = new ScrollView(context);
        scroll.addView(root);
        setCustomView(scroll);
        refresh();
    }

    /** The typed amount as a tip, or the selected gift when nothing valid is typed. */
    private LocalDonations.Gift currentGift() {
        final String typed = amountField.getText().toString();
        if (!typed.isEmpty() && TextUtils.isDigitsOnly(typed)) {
            final int amount = Math.min(LocalDonations.MAX_TIP, Integer.parseInt(typed));
            if (amount > 0) {
                return new LocalDonations.Gift(LocalDonations.TIP_EMOJI, "Tip", amount);
            }
        }
        return LocalDonations.GIFTS[selected];
    }

    private EditText field(Context context, String hint, int maxLength) {
        final EditText field = new EditText(context);
        field.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        field.setTextColor(getThemedColor(Theme.key_dialogTextBlack));
        field.setHintTextColor(getThemedColor(Theme.key_dialogTextHint));
        field.setHint(hint);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
        field.setSingleLine(true);
        field.setBackground(Theme.createRoundRectDrawable(dp(8), getThemedColor(Theme.key_dialogBackgroundGray)));
        field.setPadding(dp(12), 0, dp(12), 0);
        return field;
    }

    private void refresh() {
        final LocalDonations.Gift gift = currentGift();
        for (int i = 0; i < cells.length; i++) {
            final boolean active = gift == LocalDonations.GIFTS[i];
            cells[i].setSelected(active);
            cells[i].setBackground(active
                ? Theme.createRoundRectDrawable(dp(10), getThemedColor(Theme.key_dialogBackgroundGray))
                : null);
        }
        balanceView.setText(formatString(R.string.FishBalanceIs, LocalDonations.balanceText(currentAccount)));
        button.setText(LocalDonations.canAfford(currentAccount, gift.price)
            ? formatString(R.string.FishSendFor, gift.emoji, Integer.toString(gift.price))
            : formatString(R.string.FishAddCoins, Long.toString(LocalDonations.topUpAmount(currentAccount, gift.price))));
    }

    private TextView text(Context context, int size, int colorKey) {
        final TextView view = new TextView(context);
        view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
        view.setTextColor(getThemedColor(colorKey));
        return view;
    }
}
