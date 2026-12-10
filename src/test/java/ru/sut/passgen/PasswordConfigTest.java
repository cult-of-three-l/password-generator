package ru.sut.passgen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordConfigTest {

    @Test
    void defaultConfigUsesEnglishLettersAndDigits() {
        PasswordConfig config = PasswordConfig.builder().build();

        assertEquals(16, config.getLength());
        // 26 строчных + 26 заглавных + 10 цифр
        assertEquals(62, config.getAlphabetSize());
        assertEquals(3, config.getCharGroups().size());
    }

    @Test
    void alphabetGrowsWithEachLanguage() {
        PasswordConfig config = PasswordConfig.builder()
                .languages(Language.ENGLISH, Language.RUSSIAN, Language.GREEK)
                .specialChars("!@#")
                .build();

        // (26 + 33 + 24) * 2 буквы + 10 цифр + 3 спецсимвола
        assertEquals(179, config.getAlphabetSize());
    }

    @Test
    void duplicatedDigitsAreRemoved() {
        PasswordConfig config = PasswordConfig.builder().digits("112233").build();

        assertEquals("123", config.getDigits());
    }

    @Test
    void zeroLengthIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> PasswordConfig.builder().length(0).build());
    }

    @Test
    void lengthAboveMillionIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> PasswordConfig.builder().length(PasswordConfig.MAX_LENGTH + 1).build());
    }

    @Test
    void lengthSmallerThanNumberOfGroupsIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> PasswordConfig.builder().length(2).build());

        assertTrue(e.getMessage().contains("слишком мала"));
    }

    @Test
    void languageWithoutCaseIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> PasswordConfig.builder().lowerCase(false).upperCase(false).build());
    }

    @Test
    void nothingSelectedIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> PasswordConfig.builder().languages().digits("").specialChars("").build());
    }

    @Test
    void lettersInDigitsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> PasswordConfig.builder().digits("12a").build());
    }

    @Test
    void letterAsSpecialCharIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> PasswordConfig.builder().specialChars("!a").build());
    }
}
