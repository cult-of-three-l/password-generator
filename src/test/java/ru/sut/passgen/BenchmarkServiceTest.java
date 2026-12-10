package ru.sut.passgen;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BenchmarkServiceTest {

    private final BenchmarkService service = new BenchmarkService(new PasswordGenerator());

    @Test
    void runReturnsResultForEveryComplexityAndLength() {
        List<BenchmarkResult> results = service.run(List.of(1000, 2000), 1, r -> { });

        assertEquals(Complexity.values().length * 2, results.size());
    }

    @Test
    void listenerIsCalledForEachResult() {
        List<BenchmarkResult> received = new ArrayList<>();

        service.run(List.of(1000), 1, received::add);

        assertEquals(Complexity.values().length, received.size());
    }

    @Test
    void measuredTimeIsPositive() {
        BenchmarkResult result = service.measure(Complexity.HIGH, 100_000, 2);

        assertTrue(result.avgMillis() > 0);
        assertEquals(100_000, result.length());
    }

    @Test
    void higherComplexityMeansHigherEntropy() {
        BenchmarkResult low = service.measure(Complexity.LOW, 1000, 1);
        BenchmarkResult max = service.measure(Complexity.MAXIMUM, 1000, 1);

        assertTrue(max.entropyBits() > low.entropyBits());
    }

    @Test
    void zeroRepeatsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.run(List.of(1000), 0, r -> { }));
    }

    @Test
    void emptyLengthListIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.run(List.of(), 1, r -> { }));
    }

    @Test
    void csvFileContainsHeaderAndRows() throws IOException {
        List<BenchmarkResult> results = service.run(List.of(1000), 1, r -> { });
        Path file = Files.createTempFile("bench", ".csv");

        FileExporter.saveBenchmarkCsv(results, file);

        List<String> lines = Files.readAllLines(file);
        assertEquals(results.size() + 1, lines.size());
        assertTrue(lines.get(0).startsWith("complexity;"));
        Files.deleteIfExists(file);
    }
}
