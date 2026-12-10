package ru.sut.passgen;

/**
 * Одна строка результатов замера времени генерации.
 *
 * @param complexity   уровень сложности пароля
 * @param length       длина пароля
 * @param alphabetSize размер алфавита
 * @param avgMillis    среднее время одной генерации, мс
 * @param entropyBits  энтропия пароля, бит
 */
public record BenchmarkResult(Complexity complexity,
                              int length,
                              int alphabetSize,
                              double avgMillis,
                              double entropyBits) {
}
