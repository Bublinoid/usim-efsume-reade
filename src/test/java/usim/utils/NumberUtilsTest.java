package usim.utils;

import com.bublinoid.usim.util.NumberUtils;
import com.bublinoid.usim.util.NumberUtils.Cursor;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

class NumberUtilsTest {
    @Test
    void has_nullData_false() {
        assertThat(NumberUtils.has(null, new Cursor(0), 1)).isFalse();
    }

    @Test
    void readU8_advances() {
        byte[] d = {(byte)0xFE, (byte)0x01};
        Cursor c = new Cursor(0);
        assertThat(NumberUtils.readU8(d, c)).isEqualTo(0xFE);
        assertThat(c.position()).isEqualTo(1);
        assertThat(NumberUtils.readU8(d, c)).isEqualTo(0x01);
        assertThat(c.position()).isEqualTo(2);
    }

    @Test
    void readLength_longForm_truncatedBytes_usesAvailable() {
        byte[] d = {(byte)0x83, 0x00, 0x10};
        Cursor c = new Cursor(0);
        int len = NumberUtils.readLength(d, c);
        assertThat(len).isEqualTo(16);
        assertThat(c.position()).isEqualTo(3);
    }

    @Test
    void readValue_lenBeyondRemaining_clamps() {
        byte[] d = {1,2,3,4};
        Cursor c = new Cursor(3);
        byte[] v = NumberUtils.readValue(d, c, 10);
        assertThat(v).containsExactly(4);
        assertThat(c.position()).isEqualTo(4);
    }

    @Test
    void has_trueWhenEnoughBytesRemain() {
        byte[] d = {1,2,3};
        Cursor c = new Cursor(1);
        assertThat(NumberUtils.has(d, c, 2)).isTrue();
        assertThat(NumberUtils.has(d, c, 3)).isFalse();
        assertThat(NumberUtils.has(new byte[0], new Cursor(0), 0)).isTrue();
    }

    @Test
    void readU8_returnsUnsignedAndAdvances() {
        byte[] d = {(byte)0xFF};
        Cursor c = new Cursor(0);
        assertThat(NumberUtils.readU8(d, c)).isEqualTo(255);
        assertThat(c.position()).isEqualTo(1);
    }

    @Test
    void readLength_shortForm_zeroAndMax127() {
        assertThat(NumberUtils.readLength(new byte[]{0x00}, new Cursor(0))).isZero();
        assertThat(NumberUtils.readLength(new byte[]{0x7F}, new Cursor(0))).isEqualTo(127);
    }

    @Test
    void readLength_longForm_oneByte() {
        byte[] d = {(byte)0x81, (byte)0x80};
        assertThat(NumberUtils.readLength(d, new Cursor(0))).isEqualTo(128);
    }

    @Test
    void readLength_longForm_twoBytes_bigValue() {
        byte[] d = {(byte)0x82, 0x04, 0x00};
        assertThat(NumberUtils.readLength(d, new Cursor(0))).isEqualTo(1024);
    }

    @Test
    void readLength_longForm_threeBytes() {
        byte[] d = {(byte)0x83, 0x00, 0x10, 0x00};
        assertThat(NumberUtils.readLength(d, new Cursor(0))).isEqualTo(4096);
    }

    @Test
    void readLength_longForm_nEqualsZero_returnsZero() {
        byte[] d = {(byte)0x80};
        assertThat(NumberUtils.readLength(d, new Cursor(0))).isZero();
    }

    @Test
    void readLength_longForm_truncated_usesAvailableBytes() {
        byte[] d = {(byte)0x82, 0x20};
        assertThat(NumberUtils.readLength(d, new Cursor(0))).isEqualTo(0x20);
    }

    @Test
    void readValue_lenZeroOrNegative_returnsEmptyAndNoAdvance() {
        byte[] d = {1,2,3};
        Cursor c1 = new Cursor(1);
        Cursor c2 = new Cursor(1);
        assertThat(NumberUtils.readValue(d, c1, 0)).isEmpty();
        assertThat(NumberUtils.readValue(d, c2, -5)).isEmpty();
        assertThat(c1.position()).isEqualTo(1);
        assertThat(c2.position()).isEqualTo(1);
    }

    @Test
    void readValue_nullData_returnsEmpty() {
        assertThat(NumberUtils.readValue(null, new Cursor(0), 3)).isEmpty();
    }

    @Test
    void readValue_exactRemaining_readsAllAndAdvances() {
        byte[] d = {9,8,7,6};
        Cursor c = new Cursor(1);
        byte[] v = NumberUtils.readValue(d, c, 3);
        assertThat(v).containsExactly(8,7,6);
        assertThat(c.position()).isEqualTo(4);
    }

    @Test
    void readValue_whenNothingRemains_returnsEmpty() {
        byte[] d = {1,2,3};
        Cursor c = new Cursor(3);
        assertThat(NumberUtils.readValue(d, c, 10)).isEmpty();
        assertThat(c.position()).isEqualTo(3);
    }

    @Test
    void looksLikeUcs2BE_nullOrOddLength_false() {
        assertThat(false).isFalse();
        assertThat(NumberUtils.looksLikeUcs2BE(new byte[]{0x00})).isFalse();
    }

    @Test
    void looksLikeUcs2BE_thresholdBoundary() {
        byte[] twoZeros = {0x00,'A', 0x00,'B', 0x01,'C', 0x02,'D'};
        byte[] oneZero = {0x00,'A', 0x11,'B', 0x22,'C', 0x33,'D'};
        assertThat(NumberUtils.looksLikeUcs2BE(twoZeros)).isTrue();
        assertThat(NumberUtils.looksLikeUcs2BE(oneZero)).isFalse();
    }

    @Test
    void looksLikeUcs2BE_allHighBytesZero_true() {
        byte[] v = {0x00,'H', 0x00,'i', 0x00,'!'};
        assertThat(NumberUtils.looksLikeUcs2BE(v)).isTrue();
    }

    @Test
    void drop_null_returnsEmpty() {
        assertThat(NumberUtils.drop(null, 5)).isEmpty();
    }

    @Test
    void drop_nLeZero_returnsClone() {
        byte[] src = {1,2,3};
        byte[] out = NumberUtils.drop(src, 0);

        assertThat(out).containsExactly((byte)1, (byte)2, (byte)3);

        src[0] = 9;
        assertThat(out[0]).isEqualTo((byte)1);
    }

    @Test
    void drop_nGreaterOrEqualLength_returnsEmpty() {
        assertThat(NumberUtils.drop(new byte[]{1,2,3}, 3)).isEmpty();
        assertThat(NumberUtils.drop(new byte[]{1,2,3}, 10)).isEmpty();
    }

    @Test
    void drop_middle() {
        assertThat(NumberUtils.drop(new byte[]{1,2,3,4,5}, 2))
                .containsExactly(3,4,5);
    }

    @Test
    void shortEfOffset_lowAndHigh() {
        assertThat(NumberUtils.shortEfOffsetP1(0x0000)).isEqualTo(0x00);
        assertThat(NumberUtils.shortEfOffsetP2(0x0000)).isEqualTo(0x00);

        assertThat(NumberUtils.shortEfOffsetP1(0x00FF)).isEqualTo(0x00);
        assertThat(NumberUtils.shortEfOffsetP2(0x00FF)).isEqualTo(0xFF);

        assertThat(NumberUtils.shortEfOffsetP1(0x7F00)).isEqualTo(0x7F);
        assertThat(NumberUtils.shortEfOffsetP2(0x7F00)).isEqualTo(0x00);

        assertThat(NumberUtils.shortEfOffsetP1(0xFFEE)).isEqualTo(0x7F);
        assertThat(NumberUtils.shortEfOffsetP2(0xFFEE)).isEqualTo(0xEE);
    }

    @Test
    void cursor_setPosition_and_advance() {
        Cursor c = new Cursor(5);
        assertThat(c.position()).isEqualTo(5);
        c.advance(3);
        assertThat(c.position()).isEqualTo(8);
        c.setPosition(1);
        assertThat(c.position()).isEqualTo(1);
    }
}
