import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;

public class TerminalFrames {
    private static final int PIXEL_DENSITY = 2;
    private static final int DEFAULT_FRAMES_WIDTH = 560;
    private static final int DEFAULT_FRAMES_HEIGHT = 600;
    private static final int MINIMUM_STILL_WIDTH = 320;
    private static final int PADDING = 16;
    private static final int FONT_SIZE = 15;
    private static final int LINE_HEIGHT = 21;
    private static final int CHROME_HEIGHT = 32;
    private static final int DOT_DIAMETER = 12;
    private static final int DOT_SPACING = 20;
    private static final int DOT_LEFT = 14;
    private static final int TAB_WIDTH = 8;
    private static final long TYPING_MS_PER_CHARACTER = 30;
    private static final long CURSOR_BLINK_MS = 500;
    private static final int EXIT_FAILURE = 1;
    private static final int EXIT_USAGE = 2;

    private static final Color BACKGROUND = new Color(0x1e1e2e);
    private static final Color CHROME = new Color(0x181825);
    private static final Color TEXT = new Color(0xcdd6f4);
    private static final Color PROMPT = new Color(0xa6e3a1);
    private static final Color[] DOTS = {new Color(0xf38ba8), new Color(0xf9e2af), new Color(0xa6e3a1)};

    private static final String PROMPT_SYMBOL = "$";
    private static final String PROMPT_PREFIX = PROMPT_SYMBOL + " ";
    private static final String SIZE_FLAG = "--size";
    private static final String COMMAND_STILL = "still";
    private static final String COMMAND_FRAMES = "frames";
    private static final String KIND_TYPE = "type";
    private static final String KIND_OUT = "out";
    private static final String PRIMARY_FONT = "Menlo";
    private static final String FRAME_FILE_PATTERN = "frame-%05d.png";
    private static final String IMAGE_FORMAT = "png";
    private static final char MEASURING_CHARACTER = 'M';
    private static final String USAGE = "usage: java TerminalFrames.java " + COMMAND_STILL
            + " <input.txt> <output.png> [--size WxH] | " + COMMAND_FRAMES
            + " <timeline.tsv> <fps> <frameCount> <outputDir> [--size WxH]";

    private record Size(int width, int height) {}

    private record TimelineEntry(long startMs, String kind, String text) {}

    private record ScreenLine(String text, boolean isPrompt) {
        String drawnText() {
            return isPrompt ? PROMPT_PREFIX + text : text;
        }
    }

    private record Screen(List<ScreenLine> lines, boolean isCursorVisible) {}

    private static class UsageException extends Exception {
        UsageException(String message) {
            super(message);
        }
    }

    private static class FailureException extends Exception {
        FailureException(String message) {
            super(message);
        }
    }

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true");
        try {
            run(new ArrayList<>(List.of(args)));
        } catch (UsageException error) {
            System.err.println(error.getMessage());
            System.err.println(USAGE);
            System.exit(EXIT_USAGE);
        } catch (FailureException error) {
            System.err.println("error: " + error.getMessage());
            System.exit(EXIT_FAILURE);
        }
    }

    private static void run(List<String> args) throws UsageException, FailureException {
        Size requestedSize = takeSize(args);
        if (args.isEmpty()) throw new UsageException("missing command");
        String command = args.remove(0);
        switch (command) {
            case COMMAND_STILL -> runStill(args, requestedSize);
            case COMMAND_FRAMES -> runFrames(args, requestedSize);
            default -> throw new UsageException("unknown command: " + command);
        }
    }

    private static Size takeSize(List<String> args) throws UsageException {
        int flagIndex = args.indexOf(SIZE_FLAG);
        if (flagIndex < 0) return null;
        if (flagIndex + 1 >= args.size()) throw new UsageException(SIZE_FLAG + " needs a value like 560x600");
        String value = args.get(flagIndex + 1);
        args.subList(flagIndex, flagIndex + 2).clear();
        return parseSize(value);
    }

    private static Size parseSize(String value) throws UsageException {
        String[] parts = value.split("x");
        if (parts.length != 2) throw new UsageException("bad size: " + value);
        return new Size(parsePositive(parts[0], "size"), parsePositive(parts[1], "size"));
    }

    private static int parsePositive(String value, String name) throws UsageException {
        try {
            int number = Integer.parseInt(value);
            if (number > 0) return number;
        } catch (NumberFormatException error) {
            throw new UsageException("bad " + name + ": " + value);
        }
        throw new UsageException("bad " + name + ": " + value);
    }

    private static void runStill(List<String> args, Size requestedSize) throws UsageException, FailureException {
        if (args.size() != 2) throw new UsageException("still takes an input and an output file");
        List<ScreenLine> lines = readStillLines(Path.of(args.get(0)));
        Font font = terminalFont();
        Size size = requestedSize != null ? requestedSize : sizeToText(lines, font);
        requireAllLinesFit(lines, size);
        writePng(render(new Screen(lines, false), size, font), Path.of(args.get(1)));
    }

    private static List<ScreenLine> readStillLines(Path file) throws FailureException {
        List<ScreenLine> lines = new ArrayList<>();
        for (String line : readLines(file)) lines.add(parseStillLine(expandTabs(line)));
        return lines;
    }

    private static ScreenLine parseStillLine(String line) {
        if (line.equals(PROMPT_SYMBOL)) return new ScreenLine("", true);
        if (line.startsWith(PROMPT_PREFIX)) return new ScreenLine(line.substring(PROMPT_PREFIX.length()), true);
        return new ScreenLine(line, false);
    }

    private static void requireAllLinesFit(List<ScreenLine> lines, Size size) throws UsageException {
        int capacity = lineCapacity(size);
        if (lines.size() <= capacity) return;
        throw new UsageException("a " + size.width() + "x" + size.height() + " still fits " + capacity
                + " lines but the input has " + lines.size() + "; use a taller --size");
    }

    private static void runFrames(List<String> args, Size requestedSize) throws UsageException, FailureException {
        if (args.size() != 4) throw new UsageException("frames takes a timeline, fps, frame count and output directory");
        List<TimelineEntry> timeline = readTimeline(Path.of(args.get(0)));
        int framesPerSecond = parsePositive(args.get(1), "fps");
        int frameCount = parsePositive(args.get(2), "frame count");
        Path outputDirectory = Path.of(args.get(3));
        createDirectory(outputDirectory);
        Size size = requestedSize != null ? requestedSize : new Size(DEFAULT_FRAMES_WIDTH, DEFAULT_FRAMES_HEIGHT);
        writeFrames(timeline, framesPerSecond, frameCount, outputDirectory, size);
    }

    private static void writeFrames(List<TimelineEntry> timeline, int framesPerSecond, int frameCount,
            Path outputDirectory, Size size) throws FailureException {
        Font font = terminalFont();
        for (int index = 0; index < frameCount; index++) {
            long timeMs = index * 1000L / framesPerSecond;
            BufferedImage image = render(screenAt(timeline, timeMs), size, font);
            String fileName = String.format(Locale.ROOT, FRAME_FILE_PATTERN, index + 1);
            writePng(image, outputDirectory.resolve(fileName));
        }
    }

    private static List<TimelineEntry> readTimeline(Path file) throws FailureException {
        List<TimelineEntry> entries = new ArrayList<>();
        List<String> lines = readLines(file);
        for (int index = 0; index < lines.size(); index++) {
            if (lines.get(index).isBlank()) continue;
            entries.add(parseTimelineLine(lines.get(index), file, index + 1));
        }
        entries.sort(Comparator.comparingLong(TimelineEntry::startMs));
        return entries;
    }

    private static TimelineEntry parseTimelineLine(String line, Path file, int lineNumber) throws FailureException {
        String where = file + " line " + lineNumber + ": ";
        String[] fields = line.split("\t", 3);
        if (fields.length != 3) throw new FailureException(where + "expected <startMs>, <kind> and <text> separated by tabs");
        if (!fields[1].equals(KIND_TYPE) && !fields[1].equals(KIND_OUT)) {
            throw new FailureException(where + "kind must be " + KIND_TYPE + " or " + KIND_OUT + ", not " + fields[1]);
        }
        return new TimelineEntry(parseStartMs(fields[0], where), fields[1], expandTabs(fields[2]));
    }

    private static long parseStartMs(String value, String where) throws FailureException {
        try {
            long startMs = Long.parseLong(value);
            if (startMs >= 0) return startMs;
        } catch (NumberFormatException error) {
            throw new FailureException(where + "start time is not a number: " + value);
        }
        throw new FailureException(where + "start time must not be negative: " + value);
    }

    private static String expandTabs(String text) {
        StringBuilder expanded = new StringBuilder();
        for (char character : text.toCharArray()) {
            if (character != '\t') {
                expanded.append(character);
                continue;
            }
            int spaces = TAB_WIDTH - expanded.length() % TAB_WIDTH;
            expanded.append(" ".repeat(spaces));
        }
        return expanded.toString();
    }

    private static Screen screenAt(List<TimelineEntry> timeline, long timeMs) {
        List<TimelineEntry> started = timeline.stream().filter(entry -> entry.startMs() <= timeMs).toList();
        List<ScreenLine> lines = new ArrayList<>(started.stream().map(entry -> screenLine(entry, timeMs)).toList());
        TimelineEntry last = started.isEmpty() ? null : started.get(started.size() - 1);
        TimelineEntry next = started.size() < timeline.size() ? timeline.get(started.size()) : null;
        boolean isTyping = last != null && isStillTyping(last, timeMs);
        if (!isTyping && needsFreshPrompt(last, next)) lines.add(new ScreenLine("", true));
        boolean hasLines = !lines.isEmpty();
        return new Screen(lines, hasLines && (isTyping || isCursorOn(timeMs)));
    }

    private static boolean needsFreshPrompt(TimelineEntry last, TimelineEntry next) {
        if (next != null) return next.kind().equals(KIND_TYPE);
        return last != null && last.kind().equals(KIND_OUT);
    }

    private static ScreenLine screenLine(TimelineEntry entry, long timeMs) {
        if (entry.kind().equals(KIND_OUT)) return new ScreenLine(entry.text(), false);
        long typedCount = (timeMs - entry.startMs()) / TYPING_MS_PER_CHARACTER;
        int visibleCount = (int) Math.min(typedCount, entry.text().length());
        return new ScreenLine(entry.text().substring(0, visibleCount), true);
    }

    private static boolean isStillTyping(TimelineEntry entry, long timeMs) {
        if (!entry.kind().equals(KIND_TYPE)) return false;
        return (timeMs - entry.startMs()) / TYPING_MS_PER_CHARACTER < entry.text().length();
    }

    private static boolean isCursorOn(long timeMs) {
        return (timeMs / CURSOR_BLINK_MS) % 2 == 0;
    }

    private static Font terminalFont() {
        Font preferred = new Font(PRIMARY_FONT, Font.PLAIN, FONT_SIZE);
        if (preferred.getFamily().equals(PRIMARY_FONT)) return preferred;
        return new Font(Font.MONOSPACED, Font.PLAIN, FONT_SIZE);
    }

    private static Size sizeToText(List<ScreenLine> lines, Font font) {
        int widestLine = 0;
        Graphics2D graphics = scratchGraphics(font);
        try {
            FontMetrics metrics = graphics.getFontMetrics();
            for (ScreenLine line : lines) widestLine = Math.max(widestLine, metrics.stringWidth(line.drawnText()));
        } finally {
            graphics.dispose();
        }
        int width = Math.max(MINIMUM_STILL_WIDTH, widestLine + 2 * PADDING);
        int height = CHROME_HEIGHT + 2 * PADDING + lines.size() * LINE_HEIGHT;
        return new Size(width, height);
    }

    private static Graphics2D scratchGraphics(Font font) {
        Graphics2D graphics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
        applyTextQuality(graphics);
        graphics.setFont(font);
        return graphics;
    }

    private static void applyTextQuality(Graphics2D graphics) {
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    }

    private static BufferedImage render(Screen screen, Size size, Font font) {
        BufferedImage image = new BufferedImage(
                size.width() * PIXEL_DENSITY, size.height() * PIXEL_DENSITY, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.scale(PIXEL_DENSITY, PIXEL_DENSITY);
        applyTextQuality(graphics);
        graphics.setFont(font);
        drawBackground(graphics, size);
        drawChrome(graphics, size);
        drawLines(graphics, screen, size);
        graphics.dispose();
        return image;
    }

    private static void drawBackground(Graphics2D graphics, Size size) {
        graphics.setColor(BACKGROUND);
        graphics.fillRect(0, 0, size.width(), size.height());
    }

    private static void drawChrome(Graphics2D graphics, Size size) {
        graphics.setColor(CHROME);
        graphics.fillRect(0, 0, size.width(), CHROME_HEIGHT);
        int top = (CHROME_HEIGHT - DOT_DIAMETER) / 2;
        for (int index = 0; index < DOTS.length; index++) {
            graphics.setColor(DOTS[index]);
            graphics.fillOval(DOT_LEFT + index * DOT_SPACING, top, DOT_DIAMETER, DOT_DIAMETER);
        }
    }

    private static int lineCapacity(Size size) {
        return Math.max(1, (size.height() - CHROME_HEIGHT - 2 * PADDING) / LINE_HEIGHT);
    }

    private static void drawLines(Graphics2D graphics, Screen screen, Size size) {
        int firstLine = Math.max(0, screen.lines().size() - lineCapacity(size));
        graphics.setClip(PADDING, CHROME_HEIGHT, size.width() - 2 * PADDING, size.height() - CHROME_HEIGHT);
        int ascent = graphics.getFontMetrics().getAscent();
        for (int row = 0; row < screen.lines().size() - firstLine; row++) {
            int baseline = CHROME_HEIGHT + PADDING + row * LINE_HEIGHT + ascent;
            drawLine(graphics, screen.lines().get(firstLine + row), baseline);
        }
        if (screen.isCursorVisible()) drawCursor(graphics, screen, firstLine);
    }

    private static void drawLine(Graphics2D graphics, ScreenLine line, int baseline) {
        if (!line.isPrompt()) {
            drawText(graphics, line.text(), PADDING, baseline, TEXT);
            return;
        }
        int symbolWidth = graphics.getFontMetrics().stringWidth(PROMPT_SYMBOL);
        drawText(graphics, PROMPT_SYMBOL, PADDING, baseline, PROMPT);
        String rest = line.drawnText().substring(PROMPT_SYMBOL.length());
        drawText(graphics, rest, PADDING + symbolWidth, baseline, TEXT);
    }

    private static void drawText(Graphics2D graphics, String text, int left, int baseline, Color color) {
        graphics.setColor(color);
        graphics.drawString(text, left, baseline);
    }

    private static void drawCursor(Graphics2D graphics, Screen screen, int firstLine) {
        FontMetrics metrics = graphics.getFontMetrics();
        ScreenLine lastLine = screen.lines().get(screen.lines().size() - 1);
        int row = screen.lines().size() - 1 - firstLine;
        int left = PADDING + metrics.stringWidth(lastLine.drawnText());
        int top = CHROME_HEIGHT + PADDING + row * LINE_HEIGHT;
        graphics.setColor(TEXT);
        graphics.fillRect(left, top, metrics.charWidth(MEASURING_CHARACTER), LINE_HEIGHT);
    }

    private static List<String> readLines(Path file) throws FailureException {
        try {
            return Files.readAllLines(file);
        } catch (IOException error) {
            throw new FailureException("cannot read " + file + ": " + describe(error));
        }
    }

    private static void createDirectory(Path directory) throws FailureException {
        try {
            Files.createDirectories(directory);
        } catch (IOException error) {
            throw new FailureException("cannot create directory " + directory + ": " + describe(error));
        }
    }

    private static void writePng(BufferedImage image, Path file) throws FailureException {
        try {
            if (!ImageIO.write(image, IMAGE_FORMAT, file.toFile())) {
                throw new FailureException("cannot write " + file + ": no " + IMAGE_FORMAT + " writer available");
            }
        } catch (IOException error) {
            throw new FailureException("cannot write " + file + ": " + describe(error));
        }
    }

    private static String describe(IOException error) {
        if (error instanceof NoSuchFileException) return "no such file or directory";
        String message = error.getMessage();
        return message != null ? message : error.getClass().getSimpleName();
    }
}
