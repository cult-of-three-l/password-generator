package ru.sut.passgen;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleRunnerTest {

    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private final ConsoleRunner runner = new ConsoleRunner(new PrintStream(buffer, true, StandardCharsets.UTF_8));

    private String output() {
        return buffer.toString(StandardCharsets.UTF_8);
    }

    @Test
    void genPrintsPasswordAndStats() {
        int code = runner.run(new String[]{"gen", "--length", "20"});

        assertEquals(0, code);
        assertTrue(output().contains("Пароль: "));
        assertTrue(output().contains("Энтропия"));
    }

    @Test
    void noArgumentsPrintHelp() {
        int code = runner.run(new String[]{});

        assertEquals(0, code);
        assertTrue(output().contains("Использование"));
    }

    @Test
    void unknownCommandReturnsError() {
        assertEquals(1, runner.run(new String[]{"hack"}));
        assertTrue(output().contains("Неизвестная команда"));
    }

    @Test
    void nonNumericLengthReturnsError() {
        assertEquals(1, runner.run(new String[]{"gen", "--length", "abc"}));
        assertTrue(output().contains("целым числом"));
    }

    @Test
    void tooLargeLengthReturnsError() {
        assertEquals(1, runner.run(new String[]{"gen", "--length", "5000000"}));
    }

    @Test
    void unknownLanguageReturnsError() {
        assertEquals(1, runner.run(new String[]{"gen", "--langs", "fr"}));
        assertTrue(output().contains("Неизвестный язык"));
    }

    @Test
    void unknownOptionReturnsError() {
        assertEquals(1, runner.run(new String[]{"gen", "--color", "red"}));
    }

    @Test
    void longPasswordIsNotPrintedFully() {
        int code = runner.run(new String[]{"gen", "--length", "10000"});

        assertEquals(0, code);
        assertTrue(output().contains("слишком длинный"));
    }

    @Test
    void passwordIsWrittenToFile() throws IOException {
        Path file = Files.createTempFile("pass", ".txt");

        int code = runner.run(new String[]{"gen", "--length", "30", "--out", file.toString()});

        assertEquals(0, code);
        assertEquals(30, Files.readString(file).trim().length());
        Files.deleteIfExists(file);
    }

    @Test
    void benchWorksWithCustomLengths() {
        int code = runner.run(new String[]{"bench", "--lengths", "1000,2000", "--repeats", "1"});

        assertEquals(0, code);
        assertTrue(output().contains("Максимальная"));
    }
}
