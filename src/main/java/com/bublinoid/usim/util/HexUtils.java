package com.bublinoid.usim.util;

import static java.lang.Integer.parseInt;

public final class HexUtils {
    private static final char[] HEX = "0123456789ABCDEF".toCharArray();

    private HexUtils() {}

    public static String toHex(byte[] b) {
        if (b == null)
            return null;
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (byte x : b) {
            sb.append(HEX[(x >>> 4) & 0x0F]).append(HEX[x & 0x0F]);
        }
        return sb.toString();
    }

    public static byte[] fromHex(String s) {
        s = s.replaceAll("[^0-9A-Fa-f]", "");
        int n = s.length();
        byte[] out = new byte[n / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) parseInt(s.substring(2 * i, 2 * i + 2), 16);
        }
        return out;
    }
}