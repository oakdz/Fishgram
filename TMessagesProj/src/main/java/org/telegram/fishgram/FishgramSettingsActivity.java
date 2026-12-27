package org.telegram.fishgram;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.View;

import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/** Settings > Fishgram settings. */
public class FishgramSettingsActivity extends UniversalFragment {

    private static final int ID_DONATIONS = 1;
    private static final int ID_SECONDS = 2;
    private static final int ID_STORIES = 3;
    private static final int ID_PHONE = 4;
    private static final int ID_SOURCE = 5;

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
        return getString(R.string.FishSettings);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asButton(ID_DONATIONS, getString(R.string.FishLocalDonations), LocalDonations.balanceText(currentAccount)));
        items.add(UItem.asShadow(getString(R.string.FishDonationsInfo)));

        items.add(UItem.asHeader(getString(R.string.FishAppearance)));
        items.add(UItem.asCheck(ID_SECONDS, getString(R.string.FishShowSeconds)).setChecked(FishgramSettings.showSeconds()));
        items.add(UItem.asCheck(ID_STORIES, getString(R.string.FishHideStories)).setChecked(FishgramSettings.hideStoriesBar()));
        items.add(UItem.asCheck(ID_PHONE, getString(R.string.FishHidePhone)).setChecked(FishgramSettings.hideOwnPhone()));
        items.add(UItem.asShadow(getString(R.string.FishHidePhoneInfo)));

        items.add(UItem.asButton(ID_SOURCE, getString(R.string.FishSource)));
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_DONATIONS:
                presentFragment(new LocalDonationsActivity());
                return;
            case ID_SECONDS:
                FishgramSettings.setShowSeconds(!FishgramSettings.showSeconds());
                break;
            case ID_STORIES:
                FishgramSettings.setHideStoriesBar(!FishgramSettings.hideStoriesBar());
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.storiesUpdated);
                break;
            case ID_PHONE:
                FishgramSettings.setHideOwnPhone(!FishgramSettings.hideOwnPhone());
                break;
            case ID_SOURCE:
                Browser.openUrl(getContext(), FishgramConfig.SOURCE_URL);
                return;
            default:
                return;
        }
        update();
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}
