package usim.service;

import com.bublinoid.usim.apdu.SmartCardClient;
import com.bublinoid.usim.service.SimReaderService;
import com.bublinoid.usim.service.SimReaderServiceImpl;
import com.bublinoid.usim.util.HexUtils;
import org.junit.jupiter.api.Test;

import javax.smartcardio.ATR;
import javax.smartcardio.Card;
import javax.smartcardio.CardChannel;
import javax.smartcardio.CardTerminal;
import javax.smartcardio.ResponseAPDU;

import java.lang.reflect.Field;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SimReaderServiceImplTest {

    @Test
    void readEfSume_happyPath_parsesAndLogs() throws Exception {
        byte[] alpha = new byte[]{(byte)0x80, 0x00,'T', 0x00,'E'};
        byte[] icon  = new byte[]{0x02, 0x10};
        byte[] content = concat(
            new byte[]{ (byte)0x85, (byte)alpha.length }, alpha,
            new byte[]{ (byte)0x1E, (byte)icon.length }, icon
        );

        byte[] fcp = new byte[]{(byte)0x81, 0x01, 0x08};
        ResponseAPDU ok = new ResponseAPDU(new byte[]{(byte)0x90, 0x00});

        CardTerminal term = new StubTerminal(true);
        StubCard card = new StubCard(new ATR(new byte[]{(byte)0x3B, 0x00}));

        SmartCardClient client = mock(SmartCardClient.class);

        when(client.connect(term)).thenReturn(card);
        when(client.selectByFid(any(CardChannel.class), eq(0x3F00))).thenReturn(ok);
        when(client.selectByFid(any(CardChannel.class), eq(0x7F10))).thenReturn(ok);
        when(client.selectByFid(any(CardChannel.class), eq(0x6F54))).thenReturn(ok);
        when(client.getResponse(any(CardChannel.class), any(ResponseAPDU.class))).thenReturn(fcp);
        when(client.parseFileSizeFromFcp(any(byte[].class))).thenReturn(8);
        when(client.readBinaryTransparent(any(CardChannel.class), anyInt())).thenReturn(content);

        SimReaderServiceImpl svc = new SimReaderServiceImpl();
        injectClient(svc, client);

        SimReaderService.ReadResult res = svc.readEfSume(term);

        assertThat(res.content()).isEqualTo(content);

        assertThat(res.log())
                .contains("ATR: " + HexUtils.toHex(card.getATR().getBytes()))
                .contains("SELECT MF" + "SW=9000")
                .contains("SELECT DFTELECOM" + "SW=9000")
                .contains("SELECT EFSUME" + "SW=9000")
                .contains("FCP: " + HexUtils.toHex(fcp))
                .contains("Parsed file size from FCP: 8")
                .contains("READ BINARY len=" + content.length);

        assertThat(res.parsedDump())
                .contains("== Comprehension TLV dump ==")
                .contains("Alpha Identifier: \"TE\"")
                .contains("Icon Identifier: qualifier=2 (icon self-explanatory), iconId=16 (0x10)")
                .contains("NOTE:");

        assertThat(card.disconnected).isTrue();
        assertThat(res.log()).doesNotContain("Error:");
    }

    @Test
    void readEfSume_cardNotPresent_returnsEarly() {
        CardTerminal term = new StubTerminal(false);

        SimReaderServiceImpl svc = new SimReaderServiceImpl();
        SimReaderService.ReadResult res = svc.readEfSume(term);

        assertThat(res.content()).isEmpty();
        assertThat(res.parsedDump()).isEmpty();
        assertThat(res.log()).contains("Card is not present.");
    }

    private static void injectClient(SimReaderServiceImpl svc, SmartCardClient mockClient) throws Exception {
        Field f = SimReaderServiceImpl.class.getDeclaredField("client");
        f.setAccessible(true);
        f.set(svc, mockClient);
    }

    private static byte[] concat(byte[]... parts) {
        int n = 0;
        for (byte[] p : parts) n += p.length;
        byte[] out = new byte[n];
        int off = 0;
        for (byte[] p : parts) {
            System.arraycopy(p, 0, out, off, p.length);
            off += p.length;
        }
        return out;
    }

    private static class StubTerminal extends CardTerminal {
        private final boolean present;

        StubTerminal(boolean present) {
            this.present = present;
        }

        @Override public String getName() {
            return "stub";
        }

        @Override public Card connect(String protocol) {
            throw new UnsupportedOperationException();
        }

        @Override public boolean isCardPresent() {
            return present;
        }

        @Override public boolean waitForCardPresent(long timeout) {
            return present;
        }

        @Override public boolean waitForCardAbsent(long timeout) {
            return !present;
        }
    }

    private static class StubCard extends Card {
        private final ATR atr;
        private final CardChannel ch = mock(CardChannel.class);
        private boolean disconnected = false;

        StubCard(ATR atr) {
            this.atr = atr;
        }

        @Override public ATR getATR() {
            return atr;
        }

        @Override
        public String getProtocol() {
            return "";
        }

        @Override public CardChannel getBasicChannel() {
            return ch;
        }

        @Override public CardChannel openLogicalChannel() {
            throw new UnsupportedOperationException();
        }

        @Override public void beginExclusive() {
            throw new UnsupportedOperationException();
        }

        @Override public void endExclusive() {
            throw new UnsupportedOperationException();
        }

        @Override public byte[] transmitControlCommand(int controlCode, byte[] command) {
            throw new UnsupportedOperationException();
        }

        @Override public void disconnect(boolean reset) {
            disconnected = true;
        }
    }
}