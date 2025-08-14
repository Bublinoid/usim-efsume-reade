package com.bublinoid.usim.parser;

import com.bublinoid.usim.util.HexUtils;
import com.bublinoid.usim.util.NumberUtils;

import java.nio.charset.StandardCharsets;

public final class AlphaDecoder {
    private static final String UNDECODABLE = "(undecodable) HEX=";

    private AlphaDecoder() {}

    public static String guessAlphaString(byte[] val) {
        if (val == null || val.length == 0)
            return "";

        try {
            if (val[0] == (byte) 0x80) {
                if (val.length == 1) {
                    return UNDECODABLE + HexUtils.toHex(val);
                }
                byte[] cut = NumberUtils.drop(val, 1);
                if ((cut.length & 1) != 0) {
                    return UNDECODABLE + HexUtils.toHex(val);
                }
                return new String(cut, StandardCharsets.UTF_16BE).trim();
            }

            if ((val.length & 1) == 0 && NumberUtils.looksLikeUcs2BE(val)) {
                return new String(val, StandardCharsets.UTF_16BE)
                        .replace('\u0000', ' ')
                        .trim();
            }

            // Fallback
            return new String(val, StandardCharsets.ISO_8859_1).trim();

        } catch (Exception e) {
            return UNDECODABLE + HexUtils.toHex(val);
        }
    }
}
