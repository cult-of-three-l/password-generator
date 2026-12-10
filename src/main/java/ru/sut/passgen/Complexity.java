package ru.sut.passgen;

/**
 * Готовые уровни сложности пароля. Нужны для замера времени генерации:
 * чем выше уровень, тем больше алфавит и тем больше групп символов приходится учитывать.
 */
public enum Complexity {
    LOW("Низкая", false, false, false, Language.ENGLISH),
    MEDIUM("Средняя", true, true, false, Language.ENGLISH),
    HIGH("Высокая", true, true, true, Language.ENGLISH, Language.RUSSIAN),
    MAXIMUM("Максимальная", true, true, true, Language.ENGLISH, Language.RUSSIAN, Language.GREEK);

    private final String title;
    private final boolean upperCase;
    private final boolean digits;
    private final boolean special;
    private final Language[] languages;

    /**
     * Описание уровня сложности.
     *
     * @param title     название уровня
     * @param upperCase используются ли заглавные буквы
     * @param digits    используются ли цифры
     * @param special   используются ли спецсимволы
     * @param languages языки, из которых набираются буквы
     */
    Complexity(String title, boolean upperCase, boolean digits, boolean special, Language... languages) {
        this.title = title;
        this.upperCase = upperCase;
        this.digits = digits;
        this.special = special;
        this.languages = languages;
    }

    /**
     * Возвращает: название уровня сложности для вывода пользователю.
     *
     * @return название уровня сложности для вывода пользователю
     */
    public String getTitle() {
        return title;
    }

    /**
     * Собирает конфигурацию пароля для этого уровня сложности.
     * На низком уровне пароль состоит только из строчных английских букв.
     *
     * @param length нужная длина пароля
     * @return готовая конфигурация
     */
    public PasswordConfig toConfig(int length) {
        return PasswordConfig.builder()
                .length(length)
                .languages(languages)
                .lowerCase(true)
                .upperCase(upperCase)
                .digits(digits ? PasswordConfig.DEFAULT_DIGITS : "")
                .specialChars(special ? PasswordConfig.DEFAULT_SPECIAL : "")
                .build();
    }
}
