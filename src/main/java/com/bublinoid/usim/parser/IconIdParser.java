package com.bublinoid.usim.parser;

public final class IconIdParser {
    private IconIdParser() {}

    /**
     * Returns a short human-readable description of the Icon Identifier TLV value.
     *
     * @param v
     * @return description string
     */
    public static String describe(byte[] v) {
        if (v == null || v.length < 2)
            return "too short";
        int qualifier = v[0] & 0xFF;
        int iconId = v[1] & 0xFF;
        String q;
        switch (qualifier & 0x03) {
            case 0 -> q = "no icon";
            case 1 -> q = "icon not self-explanatory";
            case 2 -> q = "icon self-explanatory";
            default -> q = "reserved";
        }
        return String.format("qualifier=%d (%s), iconId=%d (0x%02X)", qualifier, q, iconId, iconId);
    }
}