[README.md](https://github.com/user-attachments/files/35831235/README.md)
# ModDonate

ModDonate — платформа поддержки авторов игровых модификаций. Она объединяет каталог проектов, учёт пожертвований, доступ к файлам и публикациям по сумме поддержки, личные кабинеты и общение пользователей. Платёжные операции выполняются в демонстрационном режиме без списания реальных средств.

## Требования

- JDK 21 (проверить `java -version`; `JAVA_HOME` должен указывать на JDK 21).
- PostgreSQL, запущенный на `localhost:5432` (исходная среда: 18.6).
- Git либо архив исходников. При первом запуске нужен интернет для загрузки Maven 3.10.2 и зависимостей с Maven Central. Maven Wrapper включён в исходники.
- Свободный порт 8080, возможность записи в локальную папку материалов.

## 1. Получение проекта

```powershell
git clone https://github.com/kirvelikii/ModDonate.git
cd ModDonate
```

Либо распаковать архив `ModDonate-main.zip` и открыть каталог с `pom.xml`. Для воспроизведения версии, использованной в отчёте: `git checkout b736975` (не обязательно для запуска текущей версии).

## 2. Создание пустой базы данных

В pgAdmin подключиться к локальному PostgreSQL под `postgres`, открыть Query Tool базы `postgres` и выполнить вне транзакции:

```sql
CREATE DATABASE moddonate;
```

Если база уже существует, **не удаляйте её**. Для чистой проверки создайте другую пустую базу `moddonate_smoke` и задайте `SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/moddonate_smoke` (см. ниже). При настройке PostgreSQL используйте парольную аутентификацию.

## 3. Сборка и запуск на Windows

В PowerShell из папки с `pom.xml`:

```powershell
java -version
$env:DB_PASSWORD = Read-Host "Пароль пользователя postgres"
.\mvnw.cmd -version
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

`clean verify` включает тест `contextLoads`, которому требуется доступная база. Если сборка успешна, откройте http://localhost:8080. Ожидаются строки `Tomcat started on port 8080` и `Started ModdonateApplication` в журнале. Остановка: Ctrl+C. Не публикуйте реальный пароль и не записывайте его в `application.properties`.

Альтернатива через собранный JAR (после успешной `clean verify`):

```powershell
java -jar target/moddonate-0.0.1-SNAPSHOT.jar
```

## Linux / macOS

```bash
chmod +x mvnw
read -rs -p 'Пароль PostgreSQL: ' DB_PASSWORD; echo
export DB_PASSWORD
./mvnw clean verify
./mvnw spring-boot:run
```

На macOS при использовании zsh вместо bash можно задать переменную через `export DB_PASSWORD` после безопасного ввода пароля удобным способом. Для запуска команд выше используйте bash.

При отличающихся параметрах БД используйте переменные `SPRING_DATASOURCE_URL` и `SPRING_DATASOURCE_USERNAME`. Файлы по умолчанию сохраняются в `${user.home}/.moddonate/uploads`; переопределение: `MODDONATE_UPLOAD_DIR`. База автоматически получает 12 таблиц (`ddl-auto=update`) и 10 исходных игр. Отдельная миграция SQL не требуется для пустой БД.

## 4. Первый сценарий

1. Зарегистрировать пользователя `demo_author` с ролью автора, уникальной тестовой почтой и паролем от 8 символов.
2. Войти, создать модификацию с целью 20 000 ₽, при желании загрузить PNG и тестовый ZIP.
3. Создать закрытую публикацию и файл с порогом 100 ₽.
4. Выйти, зарегистрировать `demo_donor` с ролью донатера и другой тестовой почтой. Проверить, что закрытые материалы недоступны.
5. Отправить 2 500 ₽ (демо) проекту. Должны появиться сообщение об успешной операции, сумма 2 500,00 и индикатор 12 %. В кабинете должна быть строка операции, а закрытая публикация должна стать доступной.
6. Войти под автором и проверить входящее пожертвование и уведомление.

### Администратор

Зарегистрировать аккаунт `test_admin` как донатера. В Query Tool базы `moddonate` (или `moddonate_smoke` при чистой проверке) выполнить:

```sql
UPDATE users SET role = 'ADMIN' WHERE username = 'test_admin';
```

Выйти и войти повторно. Открыть http://localhost:8080/admin. Назначение роли автора и добавление игр доступны администратору. Встроенного пароля администратора нет.

## 5. Проверка запуска с нуля

Остановить основное приложение. В pgAdmin создать отдельную пустую базу `moddonate_smoke` командой `CREATE DATABASE moddonate_smoke;`. В новой папке распаковать исходники заново или клонировать репозиторий. В новом PowerShell:

```powershell
$env:DB_PASSWORD = Read-Host "Пароль PostgreSQL"
$env:SPRING_DATASOURCE_URL = "jdbc:postgresql://localhost:5432/moddonate_smoke"
$env:MODDONATE_UPLOAD_DIR = Join-Path (Get-Location) "smoke-uploads"
.\mvnw.cmd clean verify
if ($LASTEXITCODE -ne 0) { throw "Сборка или тест завершились ошибкой" }
.\mvnw.cmd spring-boot:run
```

В другом окне PowerShell после запуска выполнить `curl.exe -I http://localhost:8080/` (ожидается HTTP 200). В pgAdmin выполнить на новой базе:

```sql
SELECT count(*) FROM information_schema.tables
WHERE table_schema = 'public' AND table_type = 'BASE TABLE';
SELECT count(*) FROM games;
SELECT count(*) FROM donations;
SELECT count(*) FROM payment_records;
```

Ожидаемые результаты на пустой БД после запуска: 12, 10, 0, 0. Затем выполнить первый сценарий из пункта 4. После него ожидается одна операция в обеих платёжных таблицах. Сохраните журнал сборки и запуска как подтверждение независимой проверки. После остановки закройте окно PowerShell, чтобы убрать временные переменные. Не добавляйте `smoke-uploads` в Git.

## 6. Диагностика

- `release version ... not supported`: проверить JDK 21 и JAVA_HOME; выполнить `mvnw.cmd -version`.
- `password authentication failed`: проверить пароль, имя пользователя и настройки локального PostgreSQL.
- `database ... does not exist`: создать БД или исправить JDBC URL.
- `Port 8080 was already in use`: остановить другой процесс или задать `SERVER_PORT=8081`.
- Maven не скачивает зависимости: проверить сетевой доступ к `repo.maven.apache.org` и настройки прокси.
- Нет обложек или скачиваемых файлов: файлы не хранятся в Git, их необходимо загрузить через интерфейс автора или импортировать отдельно.

## Архитектура и ограничения

Java 21, Spring Boot 4.2.0, Spring MVC, Security, Data JPA, Hibernate, PostgreSQL, Thymeleaf, HTML5 и CSS3. Пакеты: `config`, `controller`, `dto`, `model`, `repository`, `service`. Приложение использует ролевую модель и проверку доступа к материалам по накопленной сумме пожертвований.

Текущая версия использует локальное файловое хранилище и обычные HTTP-запросы для переписки. Антивирусная проверка файлов, полная пагинация и идемпотентность платежей пока не реализованы. Перед публичным развёртыванием необходимы дополнительная проверка безопасности и настройка инфраструктуры.
