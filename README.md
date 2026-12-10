# Генератор паролей

Курсовая работа, тема № 29. Исполнитель: Румянцева А. М., группа ИБ-2514.

Программа генерирует случайный пароль по заданным условиям (длина до 1 000 000 символов, языки
en/ru/el, регистры, набор цифр, спецсимволы) и считает, сколько времени занимает генерация паролей
длиной от 10 тысяч до 1 миллиона символов на разных уровнях сложности.

## Окружение, в котором проверялся проект

| Компонент | Версия |
|---|---|
| ОС | Windows |
| JDK | 17 |
| Gradle (wrapper) | 8.10.2 |
| Целевая версия Java | 17 |
| JavaFX | 21.0.2 |
| log4j 2 | 2.23.1 |
| JUnit | 5.10.2 |

## Сборка и запуск

Нужен JDK 17-21. Gradle ставить не обязательно: используйте `.\gradlew.bat shadowJar` (Windows) или `./gradlew shadowJar`
(Linux, macOS).

    ./gradlew build          # компиляция + тесты + jar
    ./gradlew shadowJar      # build/libs/password-generator-1.0.jar
    ./gradlew test           # только тесты JUnit
    ./gradlew javadoc        # документация в build/docs/javadoc
    ./gradlew run --args="gui"

## Примеры

    java -jar build/libs/password-generator-1.0.jar gen
    java -jar build/libs/password-generator-1.0.jar gen --length 24 --langs en,ru --special
    java -jar build/libs/password-generator-1.0.jar gen --length 14 --no-upper --digits 135
    java -jar build/libs/password-generator-1.0.jar gen --length 1000000 --langs en,ru,el --special --out pass.txt
    java -jar build/libs/password-generator-1.0.jar bench --repeats 5 --csv benchmark.csv
    java -jar build/libs/password-generator-1.0.jar gui

Для корректного вывода русских букв в PowerShell перед запуском выполните `[Console]::OutputEncoding = [System.Text.Encoding]::UTF8`.

Логи пишутся в консоль (INFO и выше) и в файл `logs/passgen.log` (всё). Сами пароли в лог не попадают.

В папке `docs/` лежит `benchmark.csv` (результаты замеров из отчёта) и `javadoc/` (HTML-документация
основных классов; полная версия вместе с окном JavaFX собирается командой `./gradlew javadoc`).
