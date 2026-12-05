package edu.chronicle;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChronicleCliTest {
    @TempDir Path directory;

    private final PrintStream originalOut = System.out;
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    @AfterEach
    void restore() {
        System.setOut(originalOut);
        System.clearProperty("chronicle.file");
    }

    private String runAndCapture(String... args) throws Exception {
        System.setProperty("chronicle.file", directory.resolve("journal.txt").toString());
        System.setOut(new PrintStream(out, true, StandardCharsets.UTF_8));
        ChronicleCli.run(args);
        System.setOut(originalOut);
        return out.toString(StandardCharsets.UTF_8);
    }

    @Test
    void listWithoutLimitPrintsEverything() throws Exception {
        Files.write(directory.resolve("journal.txt"),
                List.of("first", "second", "third"), StandardCharsets.UTF_8);
        assertEquals("first\nsecond\nthird\n", runAndCapture("list"));
    }

    @Test
    void limitPrintsLastEntriesInFileOrder() throws Exception {
        Files.write(directory.resolve("journal.txt"),
                List.of("first", "second", "third"), StandardCharsets.UTF_8);
        assertEquals("second\nthird\n", runAndCapture("list", "--limit", "2"));
    }

    @Test
    void limitLargerThanJournalPrintsEverything() throws Exception {
        Files.write(directory.resolve("journal.txt"),
                List.of("first", "second", "third"), StandardCharsets.UTF_8);
        assertEquals("first\nsecond\nthird\n", runAndCapture("list", "--limit", "5"));
    }

    @Test
    void emptyOrMissingJournalPrintsNothing() throws Exception {
        assertEquals("", runAndCapture("list", "--limit", "5"));
        Files.createFile(directory.resolve("journal.txt"));
        assertEquals("", runAndCapture("list", "--limit", "5"));
    }

    @Test
    void invalidLimitIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> runAndCapture("list", "--limit"));
        assertThrows(IllegalArgumentException.class, () -> runAndCapture("list", "--limit", "0"));
        assertThrows(IllegalArgumentException.class, () -> runAndCapture("list", "--limit", "-1"));
        assertThrows(IllegalArgumentException.class, () -> runAndCapture("list", "--limit", "abc"));
    }

    @Test
    void readingDoesNotChangeJournal() throws Exception {
        Path file = directory.resolve("journal.txt");
        byte[] before = "first\nsecond\n".getBytes(StandardCharsets.UTF_8);
        Files.write(file, before);
        runAndCapture("list", "--limit", "1");
        assertArrayEquals(before, Files.readAllBytes(file));
    }
}
