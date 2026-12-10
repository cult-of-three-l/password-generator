package ru.sut.passgen;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sut.passgen.gui.PasswordGeneratorApp;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/**
 * Точка входа. Команда gui открывает окно JavaFX, все остальные команды работают в консоли.
 */
public class Main {

    /**
     * Класс только запускает программу, создавать его объекты не нужно.
     */
    private Main() {
    }

    private static final Logger log = LogManager.getLogger(Main.class);

    /**
     * Запускает программу.
     *
     * @param args аргументы командной строки: gen, bench, gui или help
     */
    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("gui")) {
            log.info("Запуск графического интерфейса");
            PasswordGeneratorApp.launchGui(args);
            return;
        }

        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        int exitCode = new ConsoleRunner(out).run(args);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }
}
