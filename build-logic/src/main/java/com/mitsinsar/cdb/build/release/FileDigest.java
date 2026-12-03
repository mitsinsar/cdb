package com.mitsinsar.cdb.build.release;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

final class FileDigest {
    private static final String SHA_256 = "SHA-256";

    private FileDigest() {
    }

    static String sha256Hex(Path file) {
        try {
            byte[] digest = MessageDigest.getInstance(SHA_256).digest(Files.readAllBytes(file));
            return HexFormat.of().formatHex(digest);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }
}
