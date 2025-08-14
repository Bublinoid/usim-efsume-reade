package com.bublinoid.usim.parser;

import com.bublinoid.usim.util.NumberUtils.Cursor;
import com.bublinoid.usim.util.NumberUtils;

import java.util.ArrayList;
import java.util.List;


public final class ComprehensionTlvParser {

    private ComprehensionTlvParser() {}

    /**
     * Parses a buffer of Comprehension TLVs into a list of {@link Tlv}.
     *
     * @param data
     * @return
     */

    public static List<Tlv> parseAll(byte[] data) {
        ArrayList<Tlv> out = new ArrayList<>();
        if (data == null || data.length == 0) return out;

        Cursor c = new Cursor(0);
        boolean stop = false;

        while (c.position() < data.length && !stop) {
            int start = c.position();

            int rawTag = NumberUtils.readU8(data, c);

            // need at least one byte for length
            if (!NumberUtils.has(data, c, 1))
                break;

            int len = NumberUtils.readLength(data, c);
            byte[] val = NumberUtils.readValue(data, c, len);

            out.add(new Tlv(rawTag, rawTag & 0x7F, (rawTag & 0x80) != 0, val));

            // guard against tiny trailing garbage
            if (val.length == 0 && (data.length - start) < 3) {
                stop = true;
            }
        }
        return out;
    }
}