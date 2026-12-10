package ru.sut.passgen;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.security.SecureRandom;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Генератор паролей. По умолчанию использует {@link SecureRandom},
 * потому что обычный {@link Random} предсказуем и для паролей не подходит.
 */
public class PasswordGenerator {

    private static final Logger log = LogManager.getLogger(PasswordGenerator.class);

    private final Random random;

    /**
     * Создаёт генератор на основе криптостойкого {@link SecureRandom}.
     */
    public PasswordGenerator() {
        this(new SecureRandom());
    }

    /**
     * Конструктор для тестов: можно передать Random с фиксированным seed,
     * чтобы результат был повторяемым.
     *
     * @param random источник случайных чисел
     */
    public PasswordGenerator(Random random) {
        this.random = random;
    }

    /**
     * Генерирует один пароль по заданным параметрам. Сначала в пароль кладётся по одному
     * символу из каждой выбранной группы (так выполняются все условия), потом остаток
     * добирается из общего алфавита, и в конце всё перемешивается.
     *
     * @param config параметры пароля
     * @return готовый пароль
     */
    public String generate(PasswordConfig config) {
        long start = System.nanoTime();

        List<String> groups = config.getCharGroups();
        char[] alphabet = String.join("", groups).toCharArray();
        char[] password = new char[config.getLength()];

        int filled = 0;
        for (String group : groups) {
            password[filled++] = group.charAt(random.nextInt(group.length()));
        }
        // здесь обычный цикл, а не Stream: при длине в миллион символов он заметно быстрее
        for (int i = filled; i < password.length; i++) {
            password[i] = alphabet[random.nextInt(alphabet.length)];
        }
        shuffle(password);

        long millis = (System.nanoTime() - start) / 1_000_000;
        log.debug("Сгенерирован пароль длиной {} за {} мс", password.length, millis);
        return new String(password);
    }

    /**
     * Генерирует несколько паролей с одинаковыми параметрами.
     *
     * @param config параметры пароля
     * @param count  сколько паролей нужно
     * @return список паролей
     */
    public List<String> generateMany(PasswordConfig config, int count) {
        if (count < 1) {
            throw new IllegalArgumentException("Количество паролей должно быть положительным: " + count);
        }
        return Stream.generate(() -> generate(config))
                .limit(count)
                .collect(Collectors.toList());
    }

    /**
     * Перемешивание по алгоритму Фишера - Йетса.
     *
     * @param chars массив, который перемешивается на месте
     */
    private void shuffle(char[] chars) {
        for (int i = chars.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            char tmp = chars[i];
            chars[i] = chars[j];
            chars[j] = tmp;
        }
    }
}
