package usim.utils;

import com.bublinoid.usim.util.HexUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
class HexUtilsTest {

    @Test
    void toHex_basic() {
        assertThat(HexUtils.toHex(new byte[]{0x00, 0x0F, (byte)0xA5})).isEqualTo("000FA5");
    }

    @Test
    void fromHex_ignoresNonHex() {
        byte[] bytes = HexUtils.fromHex(" 00-af\nZZ11");
        assertThat(bytes).containsExactly( (byte)0x00, (byte)0xAF, (byte)0x11 );
    }

    @Test
    void roundTrip() {
        byte[] src = new byte[]{(byte)0xDE,(byte)0xAD,(byte)0xBE,(byte)0xEF};
        assertThat(HexUtils.fromHex(HexUtils.toHex(src))).isEqualTo(src);
    }

    @Test
    void toHex_null_returnsNull() {
        assertThat(HexUtils.toHex(null)).isNull();
    }

    @Test
    void toHex_empty_returnsEmptyString() {
        assertThat(HexUtils.toHex(new byte[0])).isEmpty();
    }

    @Test
    void toHex_boundaries_00_and_FF() {
        assertThat(HexUtils.toHex(new byte[]{0x00})).isEqualTo("00");
        assertThat(HexUtils.toHex(new byte[]{(byte) 0xFF})).isEqualTo("FF");
        assertThat(HexUtils.toHex(new byte[]{0x00, (byte) 0xFF})).isEqualTo("00FF");
    }

    @Test
    void fromHex_empty_returnsEmptyArray() {
        assertThat(HexUtils.fromHex("")).isEmpty();
    }

    @Test
    void fromHex_onlyGarbage_returnsEmptyArray() {
        assertThat(HexUtils.fromHex("zzz --- !!!")).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"aa", "AA", "aA", "Aa"})
    void fromHex_mixedCase_isCaseInsensitive(String s) {
        assertThat(HexUtils.fromHex(s)).containsExactly((byte) 0xAA);
    }

    @Test
    void fromHex_singleByte() {
        assertThat(HexUtils.fromHex("0F")).containsExactly((byte) 0x0F);
        assertThat(HexUtils.fromHex("f0")).containsExactly((byte) 0xF0);
    }

    @Test
    void fromHex_oddNumberOfDigits_truncatesLastNibble() {
        assertThat(HexUtils.fromHex("A B C")).containsExactly((byte) 0xAB);
    }

    @Test
    void fromHex_ignoresSeparatorsAndWhitespace() {
        assertThat(HexUtils.fromHex("  00-af\nZZ11  "))
                .containsExactly( (byte)0x00, (byte)0xAF, (byte)0x11 );
    }

    @Test
    void roundTrip_extremes() {
        byte[] src = new byte[]{ (byte)0x00, (byte)0x01, (byte)0x7F, (byte)0x80, (byte)0xFE, (byte)0xFF };
        assertThat(HexUtils.fromHex(HexUtils.toHex(src))).isEqualTo(src);
    }
}