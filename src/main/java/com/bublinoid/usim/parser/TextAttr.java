package com.bublinoid.usim.parser;

import com.bublinoid.usim.util.HexUtils;

public final class TextAttr {
    private TextAttr() {}

    /**
     * Builds a short, human-readable dump of the Text Attribute value.
     *
     * @param v
     * @return
     */
    public static String describe(byte[] v) {
        if (v == null)
            return "";
        return "len=" + v.length + ", hex=" + HexUtils.toHex(v);
    }
}