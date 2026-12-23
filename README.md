# Художественная галерея

Курсовой проект по Java. Full-stack веб-приложение для изучения произведений живописи с каталогом, фильтрацией по жанрам, личным списком избранного, автоматической генерацией тестов (в том числе по избранным картинам) и статистикой прохождения попыток.

Выполнила: Дождикова А. О., ИКПИ-43.

Использовала: Java 17, Servlet API 4.0.1 (javax.servlet), Apache Tomcat 9, MySQL (в составе AMPPS), JDBC (mysql-connector-java), Gson, jBCrypt, Maven, HTML5, CSS3, JavaScript (fetch).

## Что нужно установить

- Java 17 — https://adoptium.net
- Apache Maven — https://maven.apache.org/download.cgi
- MySQL 8 (или локальный стек AMPPS, порт 3306)
- Apache Tomcat 9 — https://tomcat.apache.org/download-90.cgi (версии 10 и новее не подойдут: проект использует `javax.servlet`)

Проверить, что всё установилось:

```
java -version
mvn -version
mysql --version
```

## Настройка базы данных

Используется MySQL, база `art_gallery`, кодировка utf8mb4. Структура таблиц и начальные данные лежат в одном файле `art_gallery.sql` в корне проекта. Саму базу он не создаёт, её нужно создать заранее.

1. Создать базу и импортировать данные (команды выполняются в папке проекта и попросят пароль от root в MySQL):

```
mysql -u root -p -e "CREATE DATABASE art_gallery CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
mysql -u root -p art_gallery < art_gallery.sql
```

В PowerShell на Windows вторая команда выглядит так:

```
cmd /c "mysql -u root -p art_gallery < art_gallery.sql"
```

Либо через phpMyAdmin / MySQL Workbench: создать базу `art_gallery`, выбрать её и импортировать `art_gallery.sql`.

2. Проверить параметры подключения в `src/main/java/com/mycompany/artgallery/DBConnection.java`: адрес `localhost:3306/art_gallery`, пользователь `root`, пароль `mysql`. Если у вашего MySQL/AMPPS другой пароль, указать его до сборки.

## Сборка и запуск

1. В папке проекта собрать WAR-архив:

```
mvn clean package
```

2. Скопировать полученный `target/ArtGallery-1.0-SNAPSHOT.war` в директорию `webapps` вашего Apache Tomcat 9 под именем `ArtGallery.war` (либо развернуть контекст `/ArtGallery` из IDE).

3. Запустить Tomcat 9 и открыть в браузере http://localhost:8080/ArtGallery/

4. Войти на `login.html` под тестовым пользователем (email `anastasia@example.com`, пароль `demo12345`) или зарегистрироваться на `register.html`. Каталог доступен и без входа.

## Возможные проблемы

- **Каталог пишет «Ничего не найдено» или не получается войти с верным паролем** — скорее всего, нет подключения к базе. Проверить его можно на странице http://localhost:8080/ArtGallery/TestDbServlet, там будет текст ошибки.
- **Access denied for user 'root'** — неверный пароль или пользователь в `DBConnection.java`. После исправления пересобрать WAR.
- **Communications link failure** — не запущен MySQL / AMPPS на порту 3306.
- **Unknown database 'art_gallery'** — база не создана, см. раздел «Настройка базы данных».
- **404 по адресу /ArtGallery/...** — WAR развёрнут не под контекстным путём `/ArtGallery` или Tomcat не успел поднять приложение.
- **«Не авторизован» или переход на страницу входа в избранном, тестах и статистике** — сессия истекла (таймаут 30 минут в `web.xml`) или пользователь не вошёл в систему.
- **В тесте встречаются старые варианты ответов** — сгенерировать тест заново после пересборки WAR.
- **Ошибки с путями или кодировкой на Windows** — держать проект в пути без кириллицы и проверять UTF-8 в `pom.xml`.

## Структура проекта

- `src/main/java/com/mycompany/artgallery` — сервлеты (`@WebServlet`), DAO (UserDao, PaintingDao, FavoriteDao, TestDao, FavoritesTestDao, StatsDao), модели (User, Painting, Question) и DBConnection
- `src/main/webapp` — клиентские страницы со стилями (index.html, register.html, login.html, catalog.html, favorites.html, test.html, stats.html) и изображения
- `art_gallery.sql` — структура таблиц, ограничения и начальные данные (художники, картины, пользователи, тесты)
- `pom.xml` — зависимости (javax.servlet-api, mysql-connector-java, gson, jbcrypt) и плагины сборки WAR
