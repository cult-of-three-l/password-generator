package ru.sut.passgen;

import java.util.Map;

/**
 * Результат анализа готового пароля.
 *
 * @param length         длина пароля
 * @param lowerCount     количество строчных букв
 * @param upperCount     количество заглавных букв
 * @param digitCount     количество цифр
 * @param specialCount   количество специальных символов
 * @param languageCounts сколько букв каждого языка встретилось в пароле
 * @param entropyBits    оценка энтропии в битах
 */
public record PasswordStats(int length,
                            long lowerCount,
                            long upperCount,
                            long digitCount,
                            long specialCount,
                            Map<Language, Long> languageCounts,
                            double entropyBits) {
}
