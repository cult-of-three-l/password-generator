package ru.sut.passgen;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Консольный режим приложения. Понимает две команды: gen (сгенерировать пароль)
 * и bench (замерить время генерации). Параметры передаются в виде "--имя значение".
 */
public class ConsoleRunner {

    private static final Logger log = LogManager.getLogger(ConsoleRunner.class);

    /** Пароли длиннее этого значения на экран не выводятся целиком. */
    private static final int MAX_PRINT_LENGTH = 200;
    private static final int PREVIEW_LENGTH = 60;
    private static final int DEFAULT_REPEATS = 3;

    private static final Set<String> GEN_OPTIONS =
            Set.of("length", "langs", "no-lower", "no-upper", "special", "digits", "out");
    private static final Set<String> BENCH_OPTIONS = Set.of("repeats", "lengths", "csv");

    private final PrintStream out;
    private final PasswordGenerator generator = new PasswordGenerator();
    private final PasswordAnalyzer analyzer = new PasswordAnalyzer();

    /**
     * Создаёт консольный обработчик команд.
     *
     * @param out поток, в который выводятся все сообщения программы
     */
    public ConsoleRunner(PrintStream out) {
        this.out = out;
    }

    /**
     * Выполняет команду из аргументов командной строки.
     *
     * @param args аргументы, первый - название команды
     * @return код завершения: 0 - успех, 1 - неверные параметры, 2 - ошибка записи файла
     */
    public int run(String[] args) {
        if (args.length == 0 || args[0].equals("help")) {
            printUsage();
            return 0;
        }
        try {
            switch (args[0]) {
                case "gen":
                    return generate(parseOptions(args, GEN_OPTIONS));
                case "bench":
                    return benchmark(parseOptions(args, BENCH_OPTIONS));
                default:
                    out.println("Неизвестная команда: " + args[0]);
                    printUsage();
                    return 1;
            }
        } catch (IllegalArgumentException e) {
            log.warn("Неверные параметры: {}", e.getMessage());
            out.println("Ошибка: " + e.getMessage());
            return 1;
        } catch (IOException e) {
            log.error("Не удалось записать файл", e);
            out.println("Не удалось записать файл: " + e.getMessage()
                    + " (" + e.getClass().getSimpleName() + ")");
            return 2;
        }
    }

    /**
     * Команда gen: генерирует пароль и выводит его либо сохраняет в файл.
     *
     * @param options параметры команды
     * @return код завершения
     * @throws IOException если не удалось записать файл
     */
    private int generate(Map<String, String> options) throws IOException {
        PasswordConfig config = buildConfig(options);
        log.info("Генерация пароля: длина {}, алфавит {} символов", config.getLength(), config.getAlphabetSize());
        String password = generator.generate(config);

        String outFile = options.get("out");
        if (outFile != null) {
            FileExporter.savePassword(password, Path.of(outFile));
            out.println("Пароль сохранён в файл: " + outFile);
        } else if (password.length() <= MAX_PRINT_LENGTH) {
            out.println("Пароль: " + password);
        } else {
            out.println("Пароль начинается так: " + password.substring(0, PREVIEW_LENGTH) + "...");
            out.println("Он слишком длинный для экрана, чтобы получить его целиком, добавьте --out файл.txt");
        }
        printStats(analyzer.analyze(password, config.getAlphabetSize()));
        return 0;
    }

    /**
     * Команда bench: замеряет время генерации и печатает таблицу результатов.
     *
     * @param options параметры команды
     * @return код завершения
     * @throws IOException если не удалось записать CSV
     */
    private int benchmark(Map<String, String> options) throws IOException {
        int repeats = options.containsKey("repeats")
                ? parseInt(options.get("repeats"), "repeats") : DEFAULT_REPEATS;
        List<Integer> lengths = options.containsKey("lengths")
                ? parseLengths(options.get("lengths")) : BenchmarkService.DEFAULT_LENGTHS;

        out.printf("%-14s %10s %9s %12s %10s%n", "Сложность", "Длина", "Алфавит", "Время, мс", "Энтропия");
        BenchmarkService service = new BenchmarkService(generator);
        List<BenchmarkResult> results = service.run(lengths, repeats, this::printResultRow);

        String csv = options.get("csv");
        if (csv != null) {
            FileExporter.saveBenchmarkCsv(results, Path.of(csv));
            out.println("Результаты сохранены в файл: " + csv);
        }
        return 0;
    }

    /**
     * Печатает одну строку таблицы результатов замера.
     *
     * @param r результат замера
     */
    private void printResultRow(BenchmarkResult r) {
        out.printf("%-14s %10d %9d %12.2f %10.0f%n",
                r.complexity().getTitle(), r.length(), r.alphabetSize(), r.avgMillis(), r.entropyBits());
    }

    /**
     * Собирает конфигурацию пароля из параметров командной строки.
     *
     * @param options параметры команды gen
     * @return готовая конфигурация
     * @throws IllegalArgumentException если значения параметров неверные
     */
    private PasswordConfig buildConfig(Map<String, String> options) {
        int length = options.containsKey("length") ? parseInt(options.get("length"), "length") : 16;

        List<Language> languages = Stream.of(options.getOrDefault("langs", "en").split(","))
                .map(code -> Language.fromCode(code.trim())
                        .orElseThrow(() -> new IllegalArgumentException("Неизвестный язык: " + code
                                + " (доступны: en, ru, el)")))
                .collect(Collectors.toList());

        String digits = options.getOrDefault("digits", PasswordConfig.DEFAULT_DIGITS);
        if (digits.equals("none")) {
            digits = "";
        }
        String special = "";
        if (options.containsKey("special")) {
            String value = options.get("special");
            special = value.equals("true") ? PasswordConfig.DEFAULT_SPECIAL : value;
        }

        return PasswordConfig.builder()
                .length(length)
                .languages(languages)
                .lowerCase(!options.containsKey("no-lower"))
                .upperCase(!options.containsKey("no-upper"))
                .digits(digits)
                .specialChars(special)
                .build();
    }

    /**
     * Печатает статистику по созданному паролю.
     *
     * @param stats результат анализа пароля
     */
    private void printStats(PasswordStats stats) {
        out.println();
        out.println("Длина: " + stats.length());
        out.println("Строчных: " + stats.lowerCount() + ", заглавных: " + stats.upperCount()
                + ", цифр: " + stats.digitCount() + ", спецсимволов: " + stats.specialCount());
        stats.languageCounts().forEach((language, count) ->
                out.println("  " + language.getTitle() + ": " + count + " букв"));
        out.printf("Энтропия: %.1f бит (%s)%n", stats.entropyBits(),
                PasswordAnalyzer.describeStrength(stats.entropyBits()));
    }

    /**
     * Печатает справку по командам и параметрам.
     */
    private void printUsage() {
        out.println("Генератор паролей. Использование:");
        out.println("  java -jar password-generator.jar gen [параметры]    сгенерировать пароль");
        out.println("  java -jar password-generator.jar bench [параметры]  замерить время генерации");
        out.println("  java -jar password-generator.jar gui                запустить окно JavaFX");
        out.println();
        out.println("Параметры gen:");
        out.println("  --length N        длина пароля, от 1 до 1000000 (по умолчанию 16)");
        out.println("  --langs en,ru,el  языки: английский, русский, греческий (по умолчанию en)");
        out.println("  --no-lower        без строчных букв");
        out.println("  --no-upper        без заглавных букв");
        out.println("  --digits 135      какие цифры использовать, none - без цифр (по умолчанию 0123456789)");
        out.println("  --special [!@#]   спецсимволы; без значения берётся стандартный набор");
        out.println("  --out файл        записать пароль в файл");
        out.println("Параметры bench:");
        out.println("  --repeats N       сколько раз повторять замер (по умолчанию " + DEFAULT_REPEATS + ")");
        out.println("  --lengths a,b,c   свои длины вместо стандартных от 10000 до 1000000");
        out.println("  --csv файл        сохранить результаты в CSV");
    }

    /**
     * Разбирает аргументы вида "--имя значение". Если у параметра нет значения, он считается флагом.
     *
     * @param args    все аргументы командной строки (нулевой - название команды)
     * @param allowed допустимые имена параметров для этой команды
     * @return карта "имя параметра - значение"
     * @throws IllegalArgumentException если встретился неизвестный параметр или лишний аргумент
     */
    private Map<String, String> parseOptions(String[] args, Set<String> allowed) {
        Map<String, String> options = new HashMap<>();
        int i = 1;
        while (i < args.length) {
            String arg = args[i];
            if (!arg.startsWith("--")) {
                throw new IllegalArgumentException("Лишний аргумент: " + arg);
            }
            String name = arg.substring(2);
            if (!allowed.contains(name)) {
                throw new IllegalArgumentException("Неизвестный параметр: " + arg);
            }
            boolean hasValue = i + 1 < args.length && !args[i + 1].startsWith("--");
            options.put(name, hasValue ? args[i + 1] : "true");
            i += hasValue ? 2 : 1;
        }
        return options;
    }

    /**
     * Переводит строку в число и объясняет ошибку, если это не получилось.
     *
     * @param value значение параметра
     * @param name  имя параметра (для сообщения об ошибке)
     * @return число
     * @throws IllegalArgumentException если значение не является целым числом
     */
    private int parseInt(String value, String name) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Параметр --" + name + " должен быть целым числом, а получено: " + value);
        }
    }

    /**
     * Разбирает список длин вида "1000,5000,10000".
     *
     * @param value строка со списком через запятую
     * @return список длин
     */
    private List<Integer> parseLengths(String value) {
        return Arrays.stream(value.split(","))
                .map(part -> parseInt(part, "lengths"))
                .collect(Collectors.toList());
    }
}
