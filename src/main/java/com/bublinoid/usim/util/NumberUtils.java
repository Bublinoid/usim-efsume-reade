package com.bublinoid.usim.util;

public class NumberUtils {
    private NumberUtils() {}


    public static boolean has(byte[] d, Cursor c, int need) {
        return c.pos + need <= (d == null ? 0 : d.length);
    }

    public static int readU8(byte[] d, Cursor c) {
        return d[c.pos++] & 0xFF;
    }

    public static int readLength(byte[] d, Cursor c) {
        int lenByte = readU8(d, c);
        if ((lenByte & 0x80) == 0) {
            return lenByte;
        }
        int n = lenByte & 0x7F;
        int len = 0;
        for (int k = 0; k < n && has(d, c, 1); k++) {
            len = (len << 8) | readU8(d, c);
        }
        return len;
    }

    public static byte[] readValue(byte[] d, Cursor c, int len) {
        if (d == null || len <= 0)
            return new byte[0];
        int remaining = d.length - c.position();
        int take = Math.clamp(len, 0, remaining);
        if (take == 0)
            return new byte[0];

        byte[] val = new byte[take];
        System.arraycopy(d, c.position(), val, 0, take);
        c.advance(take);
        return val;
    }

    public static boolean looksLikeUcs2BE(byte[] v) {
        if (v == null || (v.length & 1) != 0)
            return false;
        int zeros = 0;
        for (int i = 0; i < v.length; i += 2)
            if (v[i] == 0x00) zeros++;
        int needed = Math.max(1, v.length / 4);
        return zeros >= needed;
    }

    public static byte[] drop(byte[] src, int n) {
        if (src == null)
            return new byte[0];
        if (n <= 0)
            return src.clone();
        if (n >= src.length)
            return new byte[0];
        byte[] out = new byte[src.length - n];
        System.arraycopy(src, n, out, 0, out.length);
        return out;
    }

    public static int shortEfOffsetP1(int offset) {
        return (offset >> 8) & 0x7F;
    }

    public static int shortEfOffsetP2(int offset) {
        return offset & 0xFF;
    }

    public static final class Cursor {
        private int pos;

        public Cursor(int p) {
            this.pos = p;
        }

        public int position() {
            return pos;
        }

        public void setPosition(int p) {
            this.pos = p;
        }

        public void advance(int n) {
            this.pos += n;
        }
    }
}