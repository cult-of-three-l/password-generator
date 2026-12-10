package ru.sut.passgen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordAnalyzerTest {

    private final PasswordAnalyzer analyzer = new PasswordAnalyzer();

    @Test
    void countsEachKindOfSymbol() {
        PasswordStats stats = analyzer.analyze("aB3!яЯ", 100);

        assertEquals(6, stats.length());
        assertEquals(2, stats.lowerCount());
        assertEquals(2, stats.upperCount());
        assertEquals(1, stats.digitCount());
        assertEquals(1, stats.specialCount());
        assertEquals(2L, stats.languageCounts().get(Language.ENGLISH));
        assertEquals(2L, stats.languageCounts().get(Language.RUSSIAN));
    }

    @Test
    void entropyOfTenDigitsIsAboutThreeAndAHalfBits() {
        double bits = PasswordAnalyzer.entropyBits(1, 10);

        assertEquals(3.32, bits, 0.01);
    }

    @Test
    void entropyGrowsLinearlyWithLength() {
        double one = PasswordAnalyzer.entropyBits(10, 62);
        double two = PasswordAnalyzer.entropyBits(20, 62);

        assertEquals(one * 2, two, 0.0001);
    }

    @Test
    void emptyAlphabetGivesZeroEntropy() {
        assertEquals(0.0, PasswordAnalyzer.entropyBits(10, 0), 0.0);
    }

    @Test
    void matchesRejectsWrongLength() {
        PasswordConfig config = PasswordConfig.builder().length(10).build();

        assertFalse(analyzer.matches("aB3", config));
    }

    @Test
    void matchesRejectsForeignSymbols() {
        PasswordConfig config = PasswordConfig.builder().length(6).build();

        assertFalse(analyzer.matches("aB3яяя", config));
    }

    @Test
    void matchesRejectsMissingGroup() {
        PasswordConfig config = PasswordConfig.builder().length(6).build();

        // нет цифр
        assertFalse(analyzer.matches("abcDEF", config));
    }

    @Test
    void matchesAcceptsCorrectPassword() {
        PasswordConfig config = PasswordConfig.builder().length(6).build();

        assertTrue(analyzer.matches("aBc123", config));
    }

    @Test
    void strengthLabelsFollowEntropy() {
        assertEquals("слабый", PasswordAnalyzer.describeStrength(20));
        assertEquals("средний", PasswordAnalyzer.describeStrength(50));
        assertEquals("хороший", PasswordAnalyzer.describeStrength(80));
        assertEquals("отличный", PasswordAnalyzer.describeStrength(150));
    }
}
