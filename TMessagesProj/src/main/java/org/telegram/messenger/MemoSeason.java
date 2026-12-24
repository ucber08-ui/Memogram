package org.telegram.messenger;

import java.util.Calendar;

/** Header wordmark that follows the season (northern hemisphere). */
public class MemoSeason {

    public static int logo() {
        switch (Calendar.getInstance().get(Calendar.MONTH)) {
            case Calendar.DECEMBER:
            case Calendar.JANUARY:
            case Calendar.FEBRUARY:
                return R.drawable.hologram_winter;
            case Calendar.MARCH:
            case Calendar.APRIL:
            case Calendar.MAY:
                return R.drawable.hologram_spring;
            case Calendar.JUNE:
            case Calendar.JULY:
            case Calendar.AUGUST:
                return R.drawable.hologram_summer;
            default:
                return R.drawable.hologram_autumn;
        }
    }
}
