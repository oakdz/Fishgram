package org.telegram.fishgram;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.TextUtils;
import android.util.SparseArray;
import android.view.View;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Settings > Local donations. With a peerId it shows the history of that one profile instead. */
public class LocalDonationsActivity extends UniversalFragment {

    private static final int ID_BALANCE = 1;
    private static final int ID_TOP_UP = 2;
    private static final int ID_UNLIMITED = 3;
    private static final int ID_SHOW = 4;
    private static final int ID_RESET = 5;
    private static final int ID_SEND = 6;
    private static final int ID_LIST = 1000;

    private final long peerId;
    private final SparseArray<Runnable> listActions = new SparseArray<>();

    public LocalDonationsActivity() {
        this(0);
    }

    public LocalDonationsActivity(long peerId) {
        super();
        this.peerId = peerId;
    }

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        fragmentView = super.createView(context);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        return fragmentView;
    }

    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return listView;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    public void onResume() {
        super.onResume();
        update();
    }

    private void update() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    @Override
    protected CharSequence getTitle() {
        return peerId != 0 ? LocalDonations.peerName(currentAccount, peerId) : getString(R.string.FishLocalDonations);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        listActions.clear();
        if (peerId != 0) {
            fillPeer(items);
        } else {
            fillMain(items);
        }
    }

    private void fillMain(ArrayList<UItem> items) {
        items.add(UItem.asHeader(getString(R.string.FishWallet)));
        items.add(UItem.asButton(ID_BALANCE, getString(R.string.FishBalance), LocalDonations.balanceText(currentAccount)));
        items.add(UItem.asButton(ID_TOP_UP, formatString(R.string.FishAddCoins, Long.toString(LocalDonations.TOP_UP))));
        items.add(UItem.asCheck(ID_UNLIMITED, getString(R.string.FishUnlimited)).setChecked(LocalDonations.isUnlimited()));
        items.add(UItem.asCheck(ID_SHOW, getString(R.string.FishShowInProfiles)).setChecked(LocalDonations.isEnabled()));
        items.add(UItem.asShadow(getString(R.string.FishLocalHint)));

        final List<LocalDonations.Supported> top = LocalDonations.top(currentAccount);
        if (!top.isEmpty()) {
            items.add(UItem.asHeader(getString(R.string.FishTop)));
            for (LocalDonations.Supported supported : top) {
                final int id = ID_LIST + listActions.size();
                listActions.put(id, () -> presentFragment(new LocalDonationsActivity(supported.peerId)));
                items.add(UItem.asButton(id, (LocalDonations.tier(supported.total) + " " + supported.name).trim(), Long.toString(supported.total)));
            }
            items.add(UItem.asShadow(null));
            items.add(UItem.asButton(ID_RESET, getString(R.string.FishReset)));
            items.add(UItem.asShadow(null));
        }

        if (FishgramConfig.SUPPORT_LINKS.length > 0) {
            items.add(UItem.asHeader(getString(R.string.FishSupport)));
            for (String[] link : FishgramConfig.SUPPORT_LINKS) {
                final int id = ID_LIST + listActions.size();
                listActions.put(id, () -> Browser.openUrl(getContext(), link[1]));
                items.add(UItem.asButton(id, link[0]));
            }
            items.add(UItem.asShadow(null));
        }
    }

    private void fillPeer(ArrayList<UItem> items) {
        items.add(UItem.asButton(ID_SEND, R.drawable.menu_gift, getString(R.string.FishSendGift)));
        items.add(UItem.asShadow(getString(R.string.FishLocalHint)));

        final List<LocalDonations.Donation> list = LocalDonations.forPeer(currentAccount, peerId);
        if (list.isEmpty()) {
            return;
        }
        items.add(UItem.asHeader(getString(R.string.FishHistory)));
        for (LocalDonations.Donation donation : list) {
            final String label = donation.emoji + " " + donation.title + (TextUtils.isEmpty(donation.note) ? "" : ": " + donation.note);
            // The donation id keeps rows stable while the list animates.
            final int id = ID_LIST + (int) donation.id;
            listActions.put(id, () -> confirm(
                getString(R.string.FishRemove),
                label + "\n" + LocaleController.formatDateTime(donation.date / 1000, true),
                () -> {
                    LocalDonations.remove(currentAccount, donation.id);
                    removeNotes(peerId, donation);
                }
            ));
            items.add(UItem.asButton(id, label, Integer.toString(donation.amount)));
        }
        items.add(UItem.asShadow(null));
    }

    /** Removes the chat notes of those donations that belong to one chat. */
    private void removeNotes(long chatId, LocalDonations.Donation... donations) {
        final ArrayList<Integer> ids = new ArrayList<>();
        for (LocalDonations.Donation donation : donations) {
            if (donation.peerId == chatId && donation.messageId != 0) {
                ids.add(donation.messageId);
            }
        }
        LocalChat.delete(currentAccount, chatId, ids);
    }

    private void confirm(String title, String message, Runnable action) {
        if (getParentActivity() == null) {
            return;
        }
        showDialog(new AlertDialog.Builder(getParentActivity(), getResourceProvider())
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(getString(R.string.OK), (dialog, which) -> {
                action.run();
                update();
            })
            .setNegativeButton(getString(R.string.Cancel), null)
            .create());
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_TOP_UP:
                LocalDonations.topUp(currentAccount);
                break;
            case ID_UNLIMITED:
                LocalDonations.setUnlimited(!LocalDonations.isUnlimited());
                break;
            case ID_SHOW:
                LocalDonations.setEnabled(!LocalDonations.isEnabled());
                break;
            case ID_RESET:
                confirm(getString(R.string.FishReset), getString(R.string.FishResetText), () -> {
                    final LocalDonations.Donation[] all = LocalDonations.all(currentAccount).toArray(new LocalDonations.Donation[0]);
                    LocalDonations.reset(currentAccount);
                    final HashSet<Long> peers = new HashSet<>();
                    for (LocalDonations.Donation donation : all) {
                        if (peers.add(donation.peerId)) {
                            removeNotes(donation.peerId, all);
                        }
                    }
                });
                return;
            case ID_SEND:
                LocalGiftSheet.show(this, peerId, this::update);
                return;
            default: {
                final Runnable action = listActions.get(item.id);
                if (action != null) {
                    action.run();
                }
                return;
            }
        }
        update();
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}
