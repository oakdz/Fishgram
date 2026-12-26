package org.telegram.fishgram;

/** Fork settings that are meant to be edited by hand. */
public final class FishgramConfig {

    /**
     * REAL donation links, as {"Title", "https://..."}. They are listed at the bottom of
     * Settings > Local donations. Nothing is shown while this is empty.
     */
    public static final String[][] SUPPORT_LINKS = {
        // {"Ko-fi", "https://ko-fi.com/yourname"},
    };

    private FishgramConfig() {}
}
