package usim;

import com.bublinoid.usim.parser.AlphaDecoder;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AlphaDecoderTest {

    @Test
    void guessAlphaString_0x80Prefix_withOddBytes_undecodable() {
        byte[] v = new byte[]{(byte)0x80, 0x00};
        String s = AlphaDecoder.guessAlphaString(v);
        assertThat(s).startsWith("(undecodable) HEX=");
    }

    @Test
    void guessAlphaString_iso8859_trimAndSpaces() {
        byte[] v = "  Hi  ".getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);
        assertThat(AlphaDecoder.guessAlphaString(v)).isEqualTo("Hi");
    }

    @Test
    void guessAlphaString_ucs2be_replacesZerosWithSpacesThenTrim() {
        byte[] v = new byte[]{0x00,'A', 0x00,' ', 0x00,'B'};
        assertThat(AlphaDecoder.guessAlphaString(v)).isEqualTo("A B");
    }

    @Test
    void guessAlphaString_plainUcs2be_evenLength_ok() {
        byte[] v = new byte[]{0x00,'Z', 0x00,'Z'};
        assertThat(AlphaDecoder.guessAlphaString(v)).isEqualTo("ZZ");
    }

    @Test
    void guessAlphaString_oddLength_noPrefix_fallsBackToIso8859() {
        byte[] v = new byte[]{' ', 'A', 'B'};
        assertThat(AlphaDecoder.guessAlphaString(v)).isEqualTo("AB");
    }
}
