package dev.englishchargingisland;

import android.content.res.Resources;

import org.json.JSONException;
import org.json.JSONObject;

final class EnglishChargeCard {
    static final String PACKAGE_NAME = "com.oplus.battery";
    private static final String STRING_PREFIX = "charge_seedling_normal_";
    private static final String IMAGE_PREFIX = "assets/images/battery_charge_";

    private enum Mode {
        CHARGING("charge", "Charging", null),
        QUICK("quick_charge", "Fast charging", null),
        WIRELESS("wireless_charge", "Wireless", null),
        VOOC("vooc_charge", "Charging", "vooc.svg"),
        SUPERVOOC("supervooc_charge", "Charging", "supervooc.svg"),
        AIRVOOC("wireless_vooc_charge", "Charging", "airvooc.svg");

        final String resourceSuffix;
        final String englishLabel;
        final String logoFile;

        Mode(String resourceSuffix, String englishLabel, String logoFile) {
            this.resourceSuffix = resourceSuffix;
            this.englishLabel = englishLabel;
            this.logoFile = logoFile;
        }
    }

    static boolean isTextCard(JSONObject card) {
        if (card == null || !Boolean.TRUE.equals(card.opt("textShow"))
                || !Boolean.FALSE.equals(card.opt("imageShow"))) {
            return false;
        }

        String imageBase = card.optString("chargeImage");
        return !card.optString("chargeStatus").isEmpty() && (IMAGE_PREFIX.equals(imageBase)
                || (IMAGE_PREFIX + "ps_").equals(imageBase)
                || (IMAGE_PREFIX + "bms_").equals(imageBase));
    }

    static boolean apply(JSONObject card, Resources resources) throws JSONException {
        if (!isTextCard(card)) {
            return false;
        }

        String imageBase = card.optString("chargeImage");
        String status = card.optString("chargeStatus");
        // In the stock builder, text-only output contains the image prefix and the localized label.
        Mode selected = null;
        for (Mode mode : Mode.values()) {
            int id = resources.getIdentifier(STRING_PREFIX + mode.resourceSuffix, "string", PACKAGE_NAME);
            if (id != 0 && status.equals(resources.getString(id))) {
                if (selected != null) {
                    return false;
                }
                selected = mode;
            }
        }
        if (selected == null || (selected.logoFile == null && selected.englishLabel.equals(status))) {
            return false;
        }

        card.put("chargeStatus", selected.englishLabel);
        if (selected.logoFile != null) {
            card.put("chargeImage", imageBase + selected.logoFile);
            card.put("textShow", false);
            card.put("imageShow", true);
        }
        return true;
    }
}
