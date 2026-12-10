package ru.sut.passgen;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

/**
 * Замеряет, сколько времени занимает генерация паролей разной длины и сложности.
 */
public class BenchmarkService {

    /** Длины паролей из задания: от 10 тысяч до миллиона символов. */
    public static final List<Integer> DEFAULT_LENGTHS =
            List.of(10_000, 50_000, 100_000, 250_000, 500_000, 750_000, 1_000_000);

    private static final int WARM_UP_LENGTH = 200_000;
    private static final int WARM_UP_RUNS = 5;

    private static final Logger log = LogManager.getLogger(BenchmarkService.class);

    private final PasswordGenerator generator;

    /**
     * Создаёт сервис замеров.
     *
     * @param generator генератор, время работы которого замеряется
     */
    public BenchmarkService(PasswordGenerator generator) {
        this.generator = generator;
    }

    /**
     * Прогоняет все уровни сложности для всех переданных длин.
     *
     * @param lengths  длины паролей
     * @param repeats  сколько раз повторять замер для усреднения
     * @param listener вызывается сразу после каждого готового замера (например, чтобы показать прогресс)
     * @return результаты в порядке "уровень сложности, длина"
     */
    public List<BenchmarkResult> run(List<Integer> lengths, int repeats, Consumer<BenchmarkResult> listener) {
        if (repeats < 1) {
            throw new IllegalArgumentException("Число повторов должно быть не меньше 1: " + repeats);
        }
        if (lengths.isEmpty()) {
            throw new IllegalArgumentException("Список длин пустой");
        }
        log.info("Старт замеров: длин {}, повторов {}", lengths.size(), repeats);
        warmUp();

        List<BenchmarkResult> results = Arrays.stream(Complexity.values())
                .flatMap(complexity -> lengths.stream().map(length -> measure(complexity, length, repeats)))
                .peek(listener)
                .collect(Collectors.toList());

        log.info("Замеры закончены, получено результатов: {}", results.size());
        return results;
    }

    /**
     * Замеряет среднее время генерации для одной пары "сложность - длина".
     *
     * @param complexity уровень сложности
     * @param length     длина пароля
     * @param repeats    число повторов
     * @return результат замера
     */
    public BenchmarkResult measure(Complexity complexity, int length, int repeats) {
        PasswordConfig config = complexity.toConfig(length);
        generator.generate(config); // прогрев, чтобы JIT не портил первый замер

        double avgNanos = LongStream.range(0, repeats)
                .map(i -> timeOneRun(config))
                .average()
                .orElse(0);

        double avgMillis = avgNanos / 1_000_000.0;
        int alphabetSize = config.getAlphabetSize();
        log.debug("{} / {} символов: {} мс", complexity, length, avgMillis);
        return new BenchmarkResult(complexity, length, alphabetSize, avgMillis,
                PasswordAnalyzer.entropyBits(length, alphabetSize));
    }

    /**
     * Несколько "холостых" генераций до замеров: без них первые результаты получаются
     * завышенными, потому что JVM ещё не успела скомпилировать горячий код.
     */
    private void warmUp() {
        PasswordConfig config = Complexity.MAXIMUM.toConfig(WARM_UP_LENGTH);
        IntStream.range(0, WARM_UP_RUNS).forEach(i -> generator.generate(config));
    }

    /**
     * Замеряет одну генерацию пароля.
     *
     * @param config параметры пароля
     * @return время генерации в наносекундах
     */
    private long timeOneRun(PasswordConfig config) {
        long start = System.nanoTime();
        generator.generate(config);
        return System.nanoTime() - start;
    }
}
