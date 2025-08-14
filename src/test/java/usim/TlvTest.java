package usim;

import com.bublinoid.usim.parser.Tlv;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

class TlvTest {
    @Test
    void equality_hash_defensiveCopy() {
        byte[] v = {(byte)1,(byte)2,(byte)3};
        Tlv a = new Tlv(0x85, v);
        Tlv b = new Tlv(0x85, 0x05, true, new byte[]{1,2,3});
        Tlv c = new Tlv(0x1E, new byte[]{1,2,3});

        assertThat(a).isEqualTo(b);
        assertThat(a).hasSameHashCodeAs(b);
        assertThat(a).isNotEqualTo(c);

        v[0]=(byte)9;
        assertThat(a.value()).containsExactly((byte)1,(byte)2,(byte)3);
    }

    @Test
    void toString_hasKeyFields() {
        String s = new Tlv(0x85, new byte[]{1}).toString();
        assertThat(s).contains("tag=0x85").contains("base=0x5").contains("len=1");
    }
}