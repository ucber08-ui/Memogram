package org.telegram.messenger;

import java.util.Calendar;

/** Header wordmark that follows the season (northern hemisphere). */
public class MemoSeason {

    /** 0 winter, 1 spring, 2 summer, 3 autumn. */
    public static int index() {
        return (Calendar.getInstance().get(Calendar.MONTH) + 1) % 12 / 3;
    }

    public static int logo() {
        switch (index()) {
            case 0:
                return R.drawable.hologram_winter;
            case 1:
                return R.drawable.hologram_spring;
            case 2:
                return R.drawable.hologram_summer;
            default:
                return R.drawable.hologram_autumn;
        }
    }
}
