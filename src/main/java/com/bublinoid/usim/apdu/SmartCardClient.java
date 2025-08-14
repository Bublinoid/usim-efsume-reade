package com.bublinoid.usim.apdu;

import com.bublinoid.usim.util.HexUtils;
import com.bublinoid.usim.util.NumberUtils;

import javax.smartcardio.Card;
import javax.smartcardio.CardChannel;
import javax.smartcardio.CardException;
import javax.smartcardio.CardTerminal;
import javax.smartcardio.CommandAPDU;
import javax.smartcardio.ResponseAPDU;
import javax.smartcardio.TerminalFactory;
import java.util.List;

/**
 * PC/SC helpers: readers, SELECT/GET RESPONSE, READ BINARY.
 */
public class SmartCardClient {

    public List<CardTerminal> listReaders() throws CardException {
        TerminalFactory tf = TerminalFactory.getDefault();
        return tf.terminals().list();
    }


    /**
     * Connect to a card (auto T=0/T=1).
     *
     * @param terminal chosen reader
     * @return opened {@link Card}
     * @throws CardException if connect fails
     */
    public Card connect(CardTerminal terminal) throws CardException {
        return terminal.connect("*");
    }

    public ResponseAPDU transmit(CardChannel ch, CommandAPDU apdu) throws CardException {
        return ch.transmit(apdu);
    }

    /**
     * @param ch channel
     * @param fid two-byte File ID
     * @return SELECT RAPDU
     */
    public ResponseAPDU selectByFid(CardChannel ch, int fid) throws CardException {
        byte p1 = 0x00;
        byte p2 = 0x0C;
        byte[] data = new byte[]{ (byte)((fid >> 8) & 0xFF), (byte)(fid & 0xFF) };
        CommandAPDU cmd = new CommandAPDU(0x00, 0xA4, p1, p2, data);
        return ch.transmit(cmd);
    }

    /**
     * Get FCP/extra data after SELECT.
     * Handles 61xx/9Fxx (GET RESPONSE with SW2) and 6Cxx (retry with correct Le).
     *
     * @param ch channel
     * @param selRapdu initial SELECT response
     * @return payload bytes (or empty)
     * @throws CardException I/O errors
     */
    public byte[] getResponse(CardChannel ch, ResponseAPDU selRapdu) throws CardException {
        byte[] data = selRapdu.getData();
        if (data.length > 0) return data;

        int sw1 = selRapdu.getSW1() & 0xFF;
        int sw2 = selRapdu.getSW2() & 0xFF;

        if (sw1 == 0x61 || sw1 == 0x9F) {
            // more bytes available ask for SW2
            ResponseAPDU r = ch.transmit(new CommandAPDU(0x00, 0xC0, 0x00, 0x00, sw2));
            return r.getData();
        }

        // generic GET RESPONSE
        ResponseAPDU r = ch.transmit(new CommandAPDU(0x00, 0xC0, 0x00, 0x00, 0));
        int grSW1 = r.getSW1() & 0xFF;
        int grSW2 = r.getSW2() & 0xFF;

        if (grSW1 == 0x6C) {
            // wrong Le
            ResponseAPDU r2 = ch.transmit(new CommandAPDU(0x00, 0xC0, 0x00, 0x00, grSW2));
            return r2.getData();
        }
        if (r.getSW() == 0x9000) {
            return r.getData();
        }

        return new byte[0];
    }

    /**
     * Extract file size from FCP (tags 0x80/0x81).
     *
     * @param fcp FCP bytes
     * @return size or -1 if not found
     */
    public int parseFileSizeFromFcp(byte[] fcp) {
        if (fcp == null) return -1;
        for (int i = 0; i < fcp.length - 2; i++) {
            int tag = fcp[i] & 0xFF;
            if (tag == 0x80 || tag == 0x81) {
                int len = fcp[i + 1] & 0xFF;
                if (i + 2 + len <= fcp.length) {
                    int val = 0;
                    for (int j = 0; j < len; j++) val = (val << 8) | (fcp[i + 2 + j] & 0xFF);
                    return val;
                }
            }
        }
        return -1;
    }

    /**
     * Uses short offset (P1=(off>>8)&0x7F, P2=off&0xFF).
     *
     * @param ch channel
     * @param sizeHint
     * @return bytes read
     * @throws CardException I/O errors
     */
    public byte[] readBinaryTransparent(CardChannel ch, int sizeHint) throws CardException {
        int off = 0;
        final int maxChunk = 0xFF;
        if (sizeHint <= 0) sizeHint = 0x400;
        byte[] out = new byte[sizeHint];

        boolean stop = false;
        while (off < sizeHint && !stop) {
            int le = Math.min(maxChunk, sizeHint - off);
            int p1 = NumberUtils.shortEfOffsetP1(off);
            int p2 = NumberUtils.shortEfOffsetP2(off);

            ResponseAPDU r = ch.transmit(new CommandAPDU(0x00, 0xB0, p1, p2, le));
            int sw = r.getSW();

            if (sw == 0x9000) {
                byte[] chunk = r.getData();
                System.arraycopy(chunk, 0, out, off, chunk.length);
                off += chunk.length;
                if (chunk.length < le) stop = true;
            } else {
                stop = true;
            }
        }

        byte[] cut = new byte[off];
        System.arraycopy(out, 0, cut, 0, off);
        return cut;
    }

    public static String swToString(ResponseAPDU r) {
        return String.format("SW=%04X DATA=%s", r.getSW(), HexUtils.toHex(r.getData()));
    }
}