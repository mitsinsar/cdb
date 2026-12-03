package com.mitsinsar.cdb.build.release;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ChecksumLineTest {
    @Test
    @DisplayName("writes a checksum line as sha256sum does")
    void writesAChecksumLineAsSha256sumDoes() {
        String line = ChecksumLine.of("e3b0c442", "cdb-1.2.3.tar.gz");

        assertEquals("e3b0c442  cdb-1.2.3.tar.gz\n", line);
    }
}
