package dev.cdb.build.release;

final class ChecksumLine {
    private ChecksumLine() {
    }

    static String of(String sha256Hex, String fileName) {
        return sha256Hex + "  " + fileName + "\n";
    }
}
