package com.bublinoid.usim.service;

import com.bublinoid.usim.util.HexUtils;

import javax.smartcardio.CardTerminal;
import java.util.Arrays;
import java.util.Objects;

public interface SimReaderService {
    ReadResult readEfSume(CardTerminal terminal);
    record ReadResult(byte[] content, String log, String parsedDump) {
        public ReadResult {
            content = content == null ? new byte[0] : content.clone();
            log = log == null ? "" : log;
            parsedDump = parsedDump == null ? "" : parsedDump;
        }

        @Override
        public boolean equals(Object o) {
            if (o == this)
                return true;
            return (o instanceof ReadResult(byte[] c, String l, String p))
                    && Arrays.equals(this.content, c)
                    && Objects.equals(this.log, l)
                    && Objects.equals(this.parsedDump, p);
        }

        @Override
        public int hashCode() {
            int result = Arrays.hashCode(content);
            result = 31 * result + Objects.hash(log, parsedDump);
            return result;
        }

        @Override
        public String toString() {
            String hex = HexUtils.toHex(content);
            if (hex.length() > 128) hex = hex.substring(0, 128) + "...";
            return "ReadResult{contentHex=" + hex +
                    ", logLen=" + log.length() +
                    ", parsedDumpLen=" + parsedDump.length() + "}";
        }
    }
}