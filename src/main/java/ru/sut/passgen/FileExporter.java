package ru.sut.passgen;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Запись паролей и результатов замеров в файлы.
 */
public final class FileExporter {

    /**
     * Утилитный класс, создавать объекты не нужно.
     */
    private FileExporter() {
    }

    /**
     * Сохраняет пароль в текстовый файл (UTF-8). Недостающие папки создаются.
     *
     * @param password пароль
     * @param path     путь к файлу
     * @throws IOException если файл не удалось записать
     */
    public static void savePassword(String password, Path path) throws IOException {
        createParentDirectories(path);
        Files.writeString(path, password + System.lineSeparator(), StandardCharsets.UTF_8);
    }

    /**
     * Сохраняет результаты замеров в CSV с разделителем ";" (удобно открывать в Excel).
     *
     * @param results результаты замеров
     * @param path    путь к файлу
     * @throws IOException если файл не удалось записать
     */
    public static void saveBenchmarkCsv(List<BenchmarkResult> results, Path path) throws IOException {
        createParentDirectories(path);
        List<String> lines = new ArrayList<>();
        lines.add("complexity;length;alphabet;avg_ms;entropy_bits");
        results.stream()
                .map(r -> String.format(Locale.ROOT, "%s;%d;%d;%.3f;%.1f",
                        r.complexity().name(), r.length(), r.alphabetSize(), r.avgMillis(), r.entropyBits()))
                .forEach(lines::add);
        Files.write(path, lines, StandardCharsets.UTF_8);
    }

    /**
     * Создаёт папки, в которых должен лежать файл.
     *
     * @param path путь к файлу
     * @throws IOException если папки создать не удалось
     */
    private static void createParentDirectories(Path path) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
    }
}
