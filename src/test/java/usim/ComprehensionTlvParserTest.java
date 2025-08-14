package usim;

import com.bublinoid.usim.parser.ComprehensionTlvParser;
import com.bublinoid.usim.parser.Tlv;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

class ComprehensionTlvParserTest {

    @Test
    void parseAll_basic_manyCases() {
        byte[] data = {
                (byte)0x85, 0x03, 0x01, 0x02, 0x03,
                (byte)0x1E, 0x01, (byte)0xFF,
                (byte)0x50, 0x00, 0x12
        };
        List<Tlv> tlvs = ComprehensionTlvParser.parseAll(data);

        assertThat(tlvs).hasSize(3);
        Tlv t1 = tlvs.getFirst();
        assertThat(t1.rawTag()).isEqualTo(0x85);
        assertThat(t1.baseTag()).isEqualTo(0x05);
        assertThat(t1.comprehensionRequired()).isTrue();
        assertThat(t1.length()).isEqualTo(3);
        assertThat(t1.value()).containsExactly((byte)1,(byte)2,(byte)3);

        Tlv t2 = tlvs.get(1);
        assertThat(t2.baseTag()).isEqualTo(0x1E);
        assertThat(t2.value()).containsExactly((byte)0xFF);

        Tlv t3 = tlvs.get(2);
        assertThat(t3.baseTag()).isEqualTo(0x50);
        assertThat(t3.length()).isZero();
    }

    @Test
    void parseAll_truncatedLength_takesAvailable() {
        byte[] d = {(byte)0x85, 0x05, 0x01, 0x02};
        List<Tlv> tlvs = ComprehensionTlvParser.parseAll(d);
        assertThat(tlvs).hasSize(1);
        assertThat(tlvs.getFirst().length()).isEqualTo(2);
        assertThat(tlvs.getFirst().value()).containsExactly((byte)1,(byte)2);
    }

    @Test
    void parseAll_longFormLength_0x82_0100() {
        int payloadLen = 256;
        byte[] d = new byte[1 + 3 + payloadLen];
        d[0] = (byte) 0x85;
        d[1] = (byte) 0x82;
        d[2] = 0x01;
        d[3] = 0x00;

        List<Tlv> tlvs = ComprehensionTlvParser.parseAll(d);
        assertThat(tlvs).hasSize(1);
        assertThat(tlvs.getFirst().length()).isEqualTo(payloadLen);
        assertThat(tlvs.getFirst().value()).hasSize(payloadLen);
    }

    @Test
    void parseAll_nullOrEmpty_returnsEmpty() {
        assertThat(ComprehensionTlvParser.parseAll(null)).isEmpty();
        assertThat(ComprehensionTlvParser.parseAll(new byte[0])).isEmpty();
    }
}