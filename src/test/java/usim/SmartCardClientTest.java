package usim;

import com.bublinoid.usim.apdu.SmartCardClient;
import com.bublinoid.usim.util.HexUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import javax.smartcardio.CardChannel;
import javax.smartcardio.CommandAPDU;
import javax.smartcardio.ResponseAPDU;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SmartCardClientTest {
    SmartCardClient client;
    CardChannel ch;

    @BeforeEach
    void setUp() {
        client = new SmartCardClient();
        ch = mock(CardChannel.class);
    }

    @Test
    void parseFileSize_tag80_twoBytes() {
        byte[] fcp = {(byte)0x80,0x02,0x01,(byte)0xF4};
        assertThat(client.parseFileSizeFromFcp(fcp)).isEqualTo(500);
    }

    @Test
    void parseFileSize_tag81_threeBytes() {
        byte[] fcp = {(byte)0x81,0x03,0x00,0x10,0x00};
        assertThat(client.parseFileSizeFromFcp(fcp)).isEqualTo(4096);
    }

    @Test
    void parseFileSize_notFound_minus1() {
        assertThat(client.parseFileSizeFromFcp(new byte[]{0x6F,0x10, (byte) 0x82,0x01,0x21})).isEqualTo(-1);
    }

    @Test
    void getResponse_dataPresent_returnsIt() throws Exception {
        ResponseAPDU sel = new ResponseAPDU(new byte[]{0x11,0x22,(byte)0x90,0x00});
        assertThat(client.getResponse(ch, sel)).containsExactly((byte)0x11,(byte)0x22);
        verifyNoInteractions(ch);
    }

    @Test
    void getResponse_sw61_readsExactLe() throws Exception {
        ResponseAPDU sel = new ResponseAPDU(new byte[]{(byte)0x61,0x05});
        ResponseAPDU gr  = new ResponseAPDU(new byte[]{1,2,3,4,5,(byte)0x90,0x00});
        when(ch.transmit(any(CommandAPDU.class))).thenReturn(gr);

        byte[] data = client.getResponse(ch, sel);
        assertThat(data).containsExactly((byte)1,(byte)2,(byte)3,(byte)4,(byte)5);

        ArgumentCaptor<CommandAPDU> cap = ArgumentCaptor.forClass(CommandAPDU.class);
        verify(ch).transmit(cap.capture());
        assertThat(cap.getValue().getINS()).isEqualTo(0xC0);
        assertThat(cap.getValue().getNe()).isEqualTo(5);
    }

    @Test
    void getResponse_sw9F_readsExactLe() throws Exception {
        ResponseAPDU sel = new ResponseAPDU(new byte[]{(byte)0x9F,0x02});
        ResponseAPDU gr  = new ResponseAPDU(new byte[]{0x55,(byte)0xAA,(byte)0x90,0x00});
        when(ch.transmit(any(CommandAPDU.class))).thenReturn(gr);

        byte[] data = client.getResponse(ch, sel);
        assertThat(data).containsExactly((byte)0x55,(byte)0xAA);
    }

    @Test
    void getResponse_firstGetResp6C_retryWithSuggestedLe() throws Exception {
        ResponseAPDU sel = new ResponseAPDU(new byte[]{(byte)0x90,0x00});
        ResponseAPDU first = new ResponseAPDU(new byte[]{(byte)0x6C,0x10});
        ResponseAPDU second= new ResponseAPDU(new byte[]{1,2,3,4,(byte)0x90,0x00});
        when(ch.transmit(any(CommandAPDU.class))).thenReturn(first).thenReturn(second);

        byte[] data = client.getResponse(ch, sel);
        assertThat(data).containsExactly((byte)1,(byte)2,(byte)3,(byte)4);
        verify(ch, times(2)).transmit(any(CommandAPDU.class));
    }

    @Test
    void getResponse_nonSuccess_empty() throws Exception {
        ResponseAPDU sel = new ResponseAPDU(new byte[]{(byte)0x90,0x00});
        ResponseAPDU gr  = new ResponseAPDU(new byte[]{(byte)0x6A,(byte)0x82});
        when(ch.transmit(any(CommandAPDU.class))).thenReturn(gr);
        assertThat(client.getResponse(ch, sel)).isEmpty();
    }

    @Test
    void readBinaryTransparent_readsChunks_thenShortChunkStops() throws Exception {
        byte[] c1 = new byte[0xFF];
        for (int i=0;i<c1.length;i++) c1[i]=(byte)i;
        byte[] c2 = new byte[]{9,9,9};

        ResponseAPDU r1 = new ResponseAPDU(concat(c1, (byte)0x90, (byte) 0x00));
        ResponseAPDU r2 = new ResponseAPDU(concat(c2, (byte)0x90, (byte) 0x00));
        when(ch.transmit(any(CommandAPDU.class))).thenReturn(r1).thenReturn(r2);

        byte[] all = client.readBinaryTransparent(ch, 0x200);
        assertThat(all).hasSize(0xFF + 3);
        assertThat(all[0]).isEqualTo((byte)0x00);
        assertThat(all[0xFE]).isEqualTo((byte)0xFE);
        assertThat(all[0xFF]).isEqualTo((byte)9);
    }

    @Test
    void readBinaryTransparent_non9000_firstChunk_stopsEmpty() throws Exception {
        ResponseAPDU bad = new ResponseAPDU(new byte[]{(byte)0x6A,(byte)0x82});
        when(ch.transmit(any(CommandAPDU.class))).thenReturn(bad);
        assertThat(client.readBinaryTransparent(ch, 256)).isEmpty();
    }

    @Test
    void swToString_formats() {
        ResponseAPDU r = new ResponseAPDU(new byte[]{1,2,(byte)0x90,0x00});
        assertThat(SmartCardClient.swToString(r))
                .isEqualTo("SW=9000 DATA=" + HexUtils.toHex(new byte[]{1,2}));
        ResponseAPDU r2 = new ResponseAPDU(new byte[]{(byte)0x90,0x00});
        assertThat(SmartCardClient.swToString(r2)).isEqualTo("SW=9000 DATA=");
    }

    private static byte[] concat(byte[] data, byte... sw) {
        byte[] out = new byte[data.length + sw.length];
        System.arraycopy(data,0,out,0,data.length);
        System.arraycopy(sw,0,out,data.length,sw.length);
        return out;
    }
}