package com.bublinoid.usim.parser;

import java.util.Arrays;

public final class Tlv {
    private final int rawTag;
    private final int baseTag;
    private final boolean comprehensionRequired;
    private final int length;
    private final byte[] value;

    public Tlv(int rawTag, int baseTag, boolean comprehensionRequired, byte[] value) {
        this.rawTag = rawTag & 0xFF;
        this.baseTag = baseTag & 0xFF;
        this.comprehensionRequired = comprehensionRequired;
        this.length = value == null ? 0 : value.length;
        this.value = value == null ? new byte[0] : value.clone();
    }

    public Tlv(int rawTag, byte[] value) {
        this(rawTag, rawTag & 0x7F, (rawTag & 0x80) != 0, value);
    }

    public int rawTag() {
        return rawTag;
    }
    public int baseTag() {
        return baseTag;
    }
    public boolean comprehensionRequired() {
        return comprehensionRequired;
    }
    public int length() {
        return length;
    }
    public byte[] value() {
        return value.clone();
    }

    @Override public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof Tlv tlv))
            return false;
        return rawTag == tlv.rawTag
                && baseTag == tlv.baseTag
                && comprehensionRequired == tlv.comprehensionRequired
                && length == tlv.length
                && Arrays.equals(value, tlv.value);
    }

    @Override public int hashCode() {
        int result = (rawTag << 16) ^ (baseTag << 8) ^ (comprehensionRequired ? 1 : 0) ^ length;
        return 31 * result + Arrays.hashCode(value);
    }

    @Override public String toString() {
        return "Tlv{tag=0x" + Integer.toHexString(rawTag).toUpperCase()
                + ", base=0x" + Integer.toHexString(baseTag).toUpperCase()
                + ", CR=" + comprehensionRequired
                + ", len=" + length + "}";
    }
}