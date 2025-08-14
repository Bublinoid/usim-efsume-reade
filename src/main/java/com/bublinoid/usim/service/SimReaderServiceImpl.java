package com.bublinoid.usim.service;

import com.bublinoid.usim.apdu.SmartCardClient;
import com.bublinoid.usim.parser.AlphaDecoder;
import com.bublinoid.usim.parser.ComprehensionTlvParser;
import com.bublinoid.usim.parser.IconIdParser;
import com.bublinoid.usim.parser.TextAttr;
import com.bublinoid.usim.parser.Tlv;
import com.bublinoid.usim.util.HexUtils;

import javax.smartcardio.Card;
import javax.smartcardio.CardChannel;
import javax.smartcardio.CardTerminal;
import javax.smartcardio.ResponseAPDU;
import java.util.List;

public class SimReaderServiceImpl implements SimReaderService {
    private static final int MF = 0x3F00;
    private static final int DF_TELECOM = 0x7F10;
    private static final int EF_SUME = 0x6F54;

    private static final String NL = System.lineSeparator();

    private final SmartCardClient client = new SmartCardClient();


    /**
     * Reads EF-SUME and returns raw bytes
     * Steps:
     * <ol>
     *   <li>Select MF - DF-TELECOM - EF-SUME</li>
     *   <li>GET RESPONSE to obtain FCP and file size</li>
     *   <li>READ BINARY (transparent EF)</li>
     *   <li>Parse Comprehension TLVs </li>
     * </ol>
     *
     * @param terminal PC/SC card terminal
     * @return {@link ReadResult} with content, log and parsed dump
     */
    @Override
    public ReadResult readEfSume(CardTerminal terminal) {
        StringBuilder log = new StringBuilder();
        byte[] content = new byte[0];
        String parsed = "";

        try {
            terminal.waitForCardPresent(3000);
            if (!terminal.isCardPresent()) {
                log.append("Card is not present.").append(NL);
                return new ReadResult(content, log.toString(), parsed);
            }

            Card card = client.connect(terminal);
            try {
                log.append("ATR: ").append(HexUtils.toHex(card.getATR().getBytes())).append(NL);
                CardChannel ch = card.getBasicChannel();

                // SELECT MF
                ResponseAPDU r = client.selectByFid(ch, MF);
                log.append("SELECT MF").append(SmartCardClient.swToString(r)).append(NL);

                // SELECT DF-TELECOM
                r = client.selectByFid(ch, DF_TELECOM);
                log.append("SELECT DFTELECOM").append(SmartCardClient.swToString(r)).append(NL);

                // SELECT EF-SUME
                r = client.selectByFid(ch, EF_SUME);
                log.append("SELECT EFSUME").append(SmartCardClient.swToString(r)).append(NL);

                // FCP + size
                byte[] fcp = client.getResponse(ch, r);
                log.append("FCP: ").append(HexUtils.toHex(fcp)).append(NL);

                int fileSize = client.parseFileSizeFromFcp(fcp);
                log.append("Parsed file size from FCP: ").append(fileSize).append(NL);

                // READ BINARY
                content = client.readBinaryTransparent(ch, fileSize);
                log.append("READ BINARY len=").append(content.length)
                        .append(" DATA=").append(HexUtils.toHex(content)).append(NL);

                // Parse TLV (TS 102 223 Comprehension TLV)
                List<Tlv> tlvs = ComprehensionTlvParser.parseAll(content);
                StringBuilder dump = new StringBuilder("== Comprehension TLV dump ==").append(NL);
                for (Tlv tlv : tlvs) {
                    dump.append(String.format(
                            "TAG=%02X (base=%02X, CR=%s) LEN=%d VAL=%s%n",
                            tlv.rawTag(), tlv.baseTag(), tlv.comprehensionRequired(),
                            tlv.length(), HexUtils.toHex(tlv.value())));

                    switch (tlv.baseTag()) {
                        case 0x05 -> dump.append("Alpha Identifier: \"")
                                .append(AlphaDecoder.guessAlphaString(tlv.value()))
                                .append('"').append(NL);
                        case 0x1E -> dump.append("Icon Identifier: ")
                                .append(IconIdParser.describe(tlv.value()))
                                .append(NL);
                        case 0x50 -> dump.append("Text Attribute: ")
                                .append(TextAttr.describe(tlv.value()))
                                .append(NL);
                        default -> dump.append(String.format("Unhandled tag 0x%02X%n", tlv.baseTag()));
                    }
                }
                dump.append(NL)
                        .append("NOTE: ")
                        .append(NL);
                parsed = dump.toString();

            } finally {
                disconnectQuietly(card, log);
            }

        } catch (Exception e) {
            log.append("Error: ").append(e).append(NL);
        }
        return new ReadResult(content, log.toString(), parsed);
    }

    private static void disconnectQuietly(Card card, StringBuilder log) {
        if (card == null)
            return;
        try {
            card.disconnect(false);
        } catch (Exception e) {
            if (log != null) {
                log.append("warn: card disconnect failed: ")
                        .append(e.getMessage())
                        .append(NL);
            }
        }
    }
}
