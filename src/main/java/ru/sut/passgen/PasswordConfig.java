package ru.sut.passgen;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Параметры, по которым генерируется пароль: длина, языки, регистры,
 * набор цифр и специальные символы. Объект неизменяемый, создаётся через {@link Builder}.
 */
public final class PasswordConfig {

    public static final int MIN_LENGTH = 1;
    public static final int MAX_LENGTH = 1_000_000;
    public static final String DEFAULT_DIGITS = "0123456789";
    public static final String DEFAULT_SPECIAL = "!@#$%^&*()-_=+?";

    private final int length;
    private final Set<Language> languages;
    private final boolean useLowerCase;
    private final boolean useUpperCase;
    private final String digits;
    private final String specialChars;
    private final List<String> charGroups;

    /**
     * Создаёт конфигурацию из построителя и сразу проверяет параметры.
     *
     * @param builder построитель с заданными параметрами
     * @throws IllegalArgumentException если параметры противоречивы
     */
    private PasswordConfig(Builder builder) {
        this.length = builder.length;
        EnumSet<Language> chosen = EnumSet.noneOf(Language.class);
        chosen.addAll(builder.languages);
        this.languages = Collections.unmodifiableSet(chosen);
        this.useLowerCase = builder.useLowerCase;
        this.useUpperCase = builder.useUpperCase;
        this.digits = removeDuplicates(builder.digits);
        this.specialChars = removeDuplicates(builder.specialChars);

        checkParameters();
        this.charGroups = Collections.unmodifiableList(collectGroups());
    }

    /**
     * Создаёт построитель конфигурации.
     *
     * @return новый построитель с настройками по умолчанию (длина 16, английский язык, оба регистра, цифры)
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Возвращает: длина пароля.
     *
     * @return длина пароля
     */
    public int getLength() {
        return length;
    }

    /**
     * Возвращает: выбранные языки (неизменяемое множество).
     *
     * @return выбранные языки (неизменяемое множество)
     */
    public Set<Language> getLanguages() {
        return languages;
    }

    /**
     * Возвращает: true, если в пароле нужны строчные буквы.
     *
     * @return true, если в пароле нужны строчные буквы
     */
    public boolean isUseLowerCase() {
        return useLowerCase;
    }

    /**
     * Возвращает: true, если в пароле нужны заглавные буквы.
     *
     * @return true, если в пароле нужны заглавные буквы
     */
    public boolean isUseUpperCase() {
        return useUpperCase;
    }

    /**
     * Возвращает: цифры, которые могут встречаться в пароле (без повторов).
     *
     * @return цифры, которые могут встречаться в пароле (без повторов)
     */
    public String getDigits() {
        return digits;
    }

    /**
     * Возвращает: специальные символы пароля (без повторов).
     *
     * @return специальные символы пароля (без повторов)
     */
    public String getSpecialChars() {
        return specialChars;
    }

    /**
     * Наборы символов, из каждого из которых в пароле должен быть хотя бы один символ.
     * Наборы между собой не пересекаются.
     *
     * @return неизменяемый список наборов
     */
    public List<String> getCharGroups() {
        return charGroups;
    }

    /**
     * Размер алфавита нужен для расчёта энтропии.
     *
     * @return общее количество различных символов, из которых строится пароль
     */
    public int getAlphabetSize() {
        return charGroups.stream().mapToInt(String::length).sum();
    }

    /**
     * Проверяет длину и содержимое наборов символов.
     *
     * @throws IllegalArgumentException если какой-то параметр недопустим
     */
    private void checkParameters() {
        if (length < MIN_LENGTH || length > MAX_LENGTH) {
            throw new IllegalArgumentException("Длина пароля должна быть от " + MIN_LENGTH
                    + " до " + MAX_LENGTH + ", а передано " + length);
        }
        if (!languages.isEmpty() && !useLowerCase && !useUpperCase) {
            throw new IllegalArgumentException("Выбран язык, но не выбран ни строчный, ни заглавный регистр");
        }
        if (digits.chars().anyMatch(c -> c < '0' || c > '9')) {
            throw new IllegalArgumentException("В наборе цифр допустимы только символы от 0 до 9: " + digits);
        }
        if (specialChars.chars().anyMatch(c -> Character.isLetterOrDigit(c) || Character.isWhitespace(c))) {
            throw new IllegalArgumentException("Специальные символы не могут быть буквами, цифрами или пробелами: "
                    + specialChars);
        }
    }

    /**
     * Собирает наборы символов по выбранным параметрам и проверяет, что их хватает на пароль.
     *
     * @return список непустых наборов
     * @throws IllegalArgumentException если наборов нет или длина меньше их количества
     */
    private List<String> collectGroups() {
        Stream<String> letterGroups = languages.stream()
                .flatMap(language -> Stream.of(
                        useLowerCase ? language.getLower() : "",
                        useUpperCase ? language.getUpper() : ""));

        List<String> groups = Stream.concat(letterGroups, Stream.of(digits, specialChars))
                .filter(group -> !group.isEmpty())
                .collect(Collectors.toList());

        if (groups.isEmpty()) {
            throw new IllegalArgumentException("Не выбран ни один набор символов для пароля");
        }
        if (length < groups.size()) {
            throw new IllegalArgumentException("Длина " + length + " слишком мала: чтобы в пароле встретился каждый "
                    + "выбранный набор, минимальная длина - " + groups.size());
        }
        return groups;
    }

    /**
     * Убирает повторяющиеся символы, сохраняя порядок.
     *
     * @param text исходная строка
     * @return строка без повторов
     */
    private static String removeDuplicates(String text) {
        return text.chars()
                .distinct()
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
    }

    /**
     * Построитель {@link PasswordConfig}. Проверка параметров выполняется в {@link #build()}.
     */
    public static final class Builder {
        private int length = 16;
        private final Set<Language> languages = EnumSet.of(Language.ENGLISH);
        private boolean useLowerCase = true;
        private boolean useUpperCase = true;
        private String digits = DEFAULT_DIGITS;
        private String specialChars = "";

        /**
         * Закрытый конструктор: построитель создаётся через {@link PasswordConfig#builder()}.
         */
        private Builder() {
        }

        /**
         * Задаёт длину пароля.
         *
         * @param length длина от {@value PasswordConfig#MIN_LENGTH} до {@value PasswordConfig#MAX_LENGTH}
         * @return этот же построитель
         */
        public Builder length(int length) {
            this.length = length;
            return this;
        }

        /**
         * Задаёт языки пароля. Прежний выбор языков полностью заменяется.
         *
         * @param languages выбранные языки (может быть пустым, если нужны только цифры и спецсимволы)
         * @return этот же построитель
         */
        public Builder languages(Collection<Language> languages) {
            this.languages.clear();
            this.languages.addAll(languages);
            return this;
        }

        /**
         * То же самое, но языки перечисляются через запятую.
         *
         * @param languages выбранные языки
         * @return этот же построитель
         */
        public Builder languages(Language... languages) {
            return languages(List.of(languages));
        }

        /**
         * Включает или выключает строчные буквы.
         *
         * @param useLowerCase true - использовать
         * @return этот же построитель
         */
        public Builder lowerCase(boolean useLowerCase) {
            this.useLowerCase = useLowerCase;
            return this;
        }

        /**
         * Включает или выключает заглавные буквы.
         *
         * @param useUpperCase true - использовать
         * @return этот же построитель
         */
        public Builder upperCase(boolean useUpperCase) {
            this.useUpperCase = useUpperCase;
            return this;
        }

        /**
         * Задаёт цифры, которые могут встречаться в пароле.
         *
         * @param digits цифры 0-9; пустая строка - без цифр
         * @return этот же построитель
         */
        public Builder digits(String digits) {
            this.digits = digits;
            return this;
        }

        /**
         * Задаёт специальные символы пароля.
         *
         * @param specialChars спецсимволы; пустая строка - без спецсимволов
         * @return этот же построитель
         */
        public Builder specialChars(String specialChars) {
            this.specialChars = specialChars;
            return this;
        }

        /**
         * Проверяет параметры и создаёт конфигурацию.
         *
         * @return готовая неизменяемая конфигурация
         * @throws IllegalArgumentException если параметры противоречивы
         */
        public PasswordConfig build() {
            return new PasswordConfig(this);
        }
    }
}
