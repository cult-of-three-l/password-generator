package ru.sut.passgen;

import java.util.Arrays;
import java.util.Optional;

/**
 * Алфавиты, из которых можно собирать пароль.
 * Для каждого языка хранятся отдельно строчные и заглавные буквы.
 */
public enum Language {
    ENGLISH("en", "Английский", "abcdefghijklmnopqrstuvwxyz", "ABCDEFGHIJKLMNOPQRSTUVWXYZ"),
    RUSSIAN("ru", "Русский", "абвгдеёжзийклмнопрстуфхцчшщъыьэюя", "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ"),
    GREEK("el", "Греческий", "αβγδεζηθικλμνξοπρστυφχψω", "ΑΒΓΔΕΖΗΘΙΚΛΜΝΞΟΠΡΣΤΥΦΧΨΩ");

    private final String code;
    private final String title;
    private final String lower;
    private final String upper;

    /**
     * Описание алфавита.
     *
     * @param code  короткий код языка
     * @param title название языка
     * @param lower строчные буквы
     * @param upper заглавные буквы
     */
    Language(String code, String title, String lower, String upper) {
        this.code = code;
        this.title = title;
        this.lower = lower;
        this.upper = upper;
    }

    /**
     * Короткий код нужен для параметра --langs.
     *
     * @return короткий код языка, который используется в параметрах командной строки
     */
    public String getCode() {
        return code;
    }

    /**
     * Название показывается в окне и в консоли.
     *
     * @return название языка для вывода пользователю
     */
    public String getTitle() {
        return title;
    }

    /**
     * Строчные буквы алфавита.
     *
     * @return строка со всеми строчными буквами алфавита
     */
    public String getLower() {
        return lower;
    }

    /**
     * Заглавные буквы алфавита.
     *
     * @return строка со всеми заглавными буквами алфавита
     */
    public String getUpper() {
        return upper;
    }

    /**
     * Ищет язык по коду из командной строки.
     *
     * @param code код вида "en", "ru", "el" (регистр не важен)
     * @return найденный язык или пустой Optional, если такого кода нет
     */
    public static Optional<Language> fromCode(String code) {
        return Arrays.stream(values())
                .filter(language -> language.code.equalsIgnoreCase(code))
                .findFirst();
    }

    /**
     * Определяет, к какому алфавиту относится символ.
     *
     * @param symbol проверяемый символ
     * @return язык или пустой Optional, если символ не буква ни одного из алфавитов
     */
    public static Optional<Language> of(char symbol) {
        return Arrays.stream(values())
                .filter(language -> language.lower.indexOf(symbol) >= 0 || language.upper.indexOf(symbol) >= 0)
                .findFirst();
    }
}
