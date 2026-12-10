package ru.sut.passgen;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordGeneratorTest {

    private final PasswordGenerator generator = new PasswordGenerator();
    private final PasswordAnalyzer analyzer = new PasswordAnalyzer();

    @Test
    void passwordHasRequestedLength() {
        PasswordConfig config = PasswordConfig.builder().length(25).build();

        assertEquals(25, generator.generate(config).length());
    }

    @Test
    void everySelectedGroupIsPresent() {
        PasswordConfig config = PasswordConfig.builder()
                .length(8)
                .languages(Language.ENGLISH, Language.RUSSIAN)
                .specialChars("!?")
                .build();

        // повторяем много раз: условие должно выполняться всегда, а не "почти всегда"
        for (int i = 0; i < 500; i++) {
            assertTrue(analyzer.matches(generator.generate(config), config));
        }
    }

    @Test
    void minimalLengthStillContainsAllGroups() {
        PasswordConfig config = PasswordConfig.builder().length(3).build();

        assertTrue(analyzer.matches(generator.generate(config), config));
    }

    @Test
    void onlyChosenDigitsAreUsed() {
        PasswordConfig config = PasswordConfig.builder()
                .length(200)
                .languages()
                .digits("135")
                .build();

        String password = generator.generate(config);

        assertTrue(password.chars().allMatch(c -> c == '1' || c == '3' || c == '5'));
    }

    @Test
    void withoutUpperCaseThereAreNoCapitalLetters() {
        PasswordConfig config = PasswordConfig.builder().length(100).upperCase(false).build();

        PasswordStats stats = analyzer.analyze(generator.generate(config), config.getAlphabetSize());

        assertEquals(0, stats.upperCount());
    }

    @Test
    void russianLettersAppearWhenRussianIsSelected() {
        PasswordConfig config = PasswordConfig.builder()
                .length(50)
                .languages(Language.RUSSIAN)
                .build();

        PasswordStats stats = analyzer.analyze(generator.generate(config), config.getAlphabetSize());

        assertTrue(stats.languageCounts().containsKey(Language.RUSSIAN));
        assertEquals(1, stats.languageCounts().size());
    }

    @Test
    void sameSeedGivesSamePassword() {
        PasswordConfig config = PasswordConfig.builder().length(30).build();

        String first = new PasswordGenerator(new Random(42)).generate(config);
        String second = new PasswordGenerator(new Random(42)).generate(config);

        assertEquals(first, second);
    }

    @Test
    void twoPasswordsDiffer() {
        PasswordConfig config = PasswordConfig.builder().length(40).build();

        assertNotEquals(generator.generate(config), generator.generate(config));
    }

    @Test
    void millionCharactersPasswordIsGenerated() {
        PasswordConfig config = Complexity.MAXIMUM.toConfig(1_000_000);

        String password = generator.generate(config);

        assertEquals(1_000_000, password.length());
        assertTrue(analyzer.matches(password, config));
    }

    @Test
    void generateManyReturnsRequestedCount() {
        PasswordConfig config = PasswordConfig.builder().length(12).build();

        List<String> passwords = generator.generateMany(config, 5);

        assertEquals(5, passwords.size());
    }

    @Test
    void generateManyRejectsZeroCount() {
        PasswordConfig config = PasswordConfig.builder().build();

        assertThrows(IllegalArgumentException.class, () -> generator.generateMany(config, 0));
    }
}
