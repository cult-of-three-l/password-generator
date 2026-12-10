package ru.sut.passgen;

import java.util.BitSet;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Считает состав пароля и проверяет, что он соответствует заданной конфигурации.
 */
public class PasswordAnalyzer {

    /**
     * Анализатор не хранит состояния, поэтому конструктор пустой.
     */
    public PasswordAnalyzer() {
    }

    /**
     * Считает, сколько в пароле символов каждого вида.
     *
     * @param password     пароль
     * @param alphabetSize размер алфавита, из которого пароль был создан (нужен для энтропии)
     * @return статистика по паролю
     */
    public PasswordStats analyze(String password, int alphabetSize) {
        long lower = password.chars().filter(Character::isLowerCase).count();
        long upper = password.chars().filter(Character::isUpperCase).count();
        long digits = password.chars().filter(Character::isDigit).count();
        long special = password.chars().filter(c -> !Character.isLetterOrDigit(c)).count();

        Map<Language, Long> perLanguage = password.chars()
                .mapToObj(c -> Language.of((char) c))
                .flatMap(Optional::stream)
                .collect(Collectors.groupingBy(Function.identity(),
                        () -> new EnumMap<>(Language.class), Collectors.counting()));

        double entropy = entropyBits(password.length(), alphabetSize);
        return new PasswordStats(password.length(), lower, upper, digits, special, perLanguage, entropy);
    }

    /**
     * Проверяет, что пароль построен строго по конфигурации: нужной длины,
     * без посторонних символов и с хотя бы одним символом из каждой группы.
     *
     * @param password пароль
     * @param config   конфигурация, по которой он создавался
     * @return true, если все условия выполнены
     */
    public boolean matches(String password, PasswordConfig config) {
        if (password.length() != config.getLength()) {
            return false;
        }
        BitSet allowed = new BitSet();
        config.getCharGroups().forEach(group -> group.chars().forEach(allowed::set));

        boolean onlyAllowed = password.chars().allMatch(allowed::get);
        boolean everyGroupUsed = config.getCharGroups().stream()
                .allMatch(group -> password.chars().anyMatch(c -> group.indexOf(c) >= 0));
        return onlyAllowed && everyGroupUsed;
    }

    /**
     * Энтропия пароля: H = L * log2(N), где L - длина, N - размер алфавита.
     *
     * @param length       длина пароля
     * @param alphabetSize размер алфавита
     * @return энтропия в битах
     */
    public static double entropyBits(int length, int alphabetSize) {
        if (alphabetSize < 1) {
            return 0;
        }
        return length * (Math.log(alphabetSize) / Math.log(2));
    }

    /**
     * Словесная оценка стойкости по энтропии.
     *
     * @param bits энтропия в битах
     * @return короткое описание
     */
    public static String describeStrength(double bits) {
        if (bits < 40) {
            return "слабый";
        }
        if (bits < 70) {
            return "средний";
        }
        if (bits < 100) {
            return "хороший";
        }
        return "отличный";
    }
}
