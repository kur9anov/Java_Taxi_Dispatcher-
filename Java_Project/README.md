# Учет заказов службы такси (диспетчерская)

Учебное веб-приложение на чистом Java SE 21 (сборка Maven) со встроенным HTTP-сервером `com.sun.net.httpserver.HttpServer`, чистым JDBC для PostgreSQL, библиотекой Gson и статическим фронтендом на HTML5/CSS3/JavaScript (`fetch` API). Приложение полностью работает локально без доступа к интернету.

Тема курсового проекта: **«Учет заказов службы такси, диспетчерская. База поездок: адреса, тариф, водитель, стоимость и статус»**.

## Возможности приложения

- Работа с 4 связанными сущностями в отдельных вкладках веб-интерфейса: **«Заказы»**, **«Водители»**, **«Тарифы»**, **«Клиенты»**.
- Полный набор операций CRUD (просмотр, добавление, редактирование, удаление) через модальные окна и REST API.
- Поиск, фильтрация и сортировка заказов строго на уровне SQL (`WHERE`, `ILIKE`, `ORDER BY`):
  - поиск по адресу подачи или назначения (без учета регистра);
  - фильтр по статусу заказа;
  - фильтр по тарифу;
  - фильтр по водителю;
  - фильтр по интервалу дат («Дата с» — «Дата по», формат `ГГГГ-ММ-ДД`);
  - сортировка по дате (сначала новые / старые) или по стоимости (по возрастанию / убыванию).
- Строгая валидация всех данных на стороне Java (`InputValidator`): обязательные поля и длины, денежные суммы через `BigDecimal`, форматы телефона и госномера по регулярным выражениям, даты `yyyy-MM-dd'T'HH:mm`, `yyyy-MM-dd HH:mm`, `yyyy-MM-dd` и проверка интервала дат. Все HTML-формы имеют атрибут `novalidate`, чтобы проверка выполнялась на сервере.
- Централизованная обработка исключений с возвратом понятных русскоязычных сообщений в JSON `{"error": "..."}` (HTTP 400 / 404 / 409 / 500) и отображением их в интерфейсе без `alert()`.

## Стек и структура проекта

- Java 21 LTS (`maven.compiler.release = 21`)
- Maven (`pom.xml` содержит ровно 2 внешние зависимости: `org.postgresql:postgresql:42.7.4` и `com.google.code.gson:gson:2.11.0`)
- Встроенный веб-сервер JDK: `com.sun.net.httpserver.HttpServer`
- PostgreSQL + чистый JDBC (`Connection`, `PreparedStatement`, `ResultSet`, `try-with-resources`)
- Статический фронтенд: чистые HTML5, CSS3 и JavaScript (`src/main/resources/static`)

Структура пакетов (`com.taxi.dispatcher`):

- `Main.java` — точка входа: загрузка `DatabaseConfig`, создание DAO и `WebServer`, запуск сервера с логированием через `java.util.logging.Logger`.
- `config/DatabaseConfig.java` — чтение `config.properties` (`db.url`, `db.user`, `db.password`, `server.port`), нестатические методы `getConnection()` и `getServerPort()`.
- `model/` — сущности `Order`, `Driver`, `Tariff`, `Client` и перечисления `OrderStatus`, `OrderSortOption`.
- `exception/` — иерархия исключений `DispatcherException`, `ValidationException` (400), `EntityNotFoundException` (404), `DataAccessException` (409 / 500).
- `validation/InputValidator.java` — валидация текстовых полей, сумм `BigDecimal`, идентификаторов, статусов, сортировки, телефонов, госномеров и дат.
- `dao/` — `OrderDao`, `DriverDao`, `TariffDao`, `ClientDao` и `SqlErrorTranslator` (вся работа с `java.sql.*` сосредоточена только здесь).
- `web/` — `WebServer`, `JsonUtil` (кастомные `TypeAdapter` для `LocalDateTime` и `BigDecimal`), `BaseApiHandler`, `OrderHandler`, `DriverHandler`, `TariffHandler`, `ClientHandler`, `StaticFileHandler`.

### Основные маршруты API

- `GET /` — главная страница интерфейса (`index.html`, `styles.css`, `app.js`).
- `/api/orders` — `GET` (с query-параметрами `address`, `status`, `tariffId`, `driverId`, `dateFrom`, `dateTo`, `sort`), `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`.
- `/api/drivers` — `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`.
- `/api/tariffs` — `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`.
- `/api/clients` — `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`.

## Структура базы данных (3НФ)

Схема описана в `sql/schema.sql`, тестовые данные — в `sql/data.sql`.

### Таблицы

1. **`tariffs`** — справочник тарифов:
   - `id` `SERIAL PRIMARY KEY`
   - `name` `VARCHAR(100) UNIQUE NOT NULL`
   - `base_price` `NUMERIC(10, 2) NOT NULL CHECK (base_price >= 0)`
   - `price_per_km` `NUMERIC(10, 2) NOT NULL CHECK (price_per_km >= 0)`
   - `description` `VARCHAR(255)`

2. **`drivers`** — водители службы такси:
   - `id` `SERIAL PRIMARY KEY`
   - `full_name` `VARCHAR(150) NOT NULL`
   - `phone` `VARCHAR(20) UNIQUE NOT NULL`
   - `car_model` `VARCHAR(100) NOT NULL`
   - `license_plate` `VARCHAR(20) UNIQUE NOT NULL`
   - `is_active` `BOOLEAN NOT NULL DEFAULT TRUE`

3. **`clients`** — клиенты:
   - `id` `SERIAL PRIMARY KEY`
   - `full_name` `VARCHAR(150) NOT NULL`
   - `phone` `VARCHAR(20) UNIQUE NOT NULL`

4. **`orders`** — заказы (поездки):
   - `id` `SERIAL PRIMARY KEY`
   - `client_id` `INT NOT NULL REFERENCES clients(id) ON DELETE RESTRICT`
   - `driver_id` `INT NOT NULL REFERENCES drivers(id) ON DELETE RESTRICT`
   - `tariff_id` `INT NOT NULL REFERENCES tariffs(id) ON DELETE RESTRICT`
   - `pickup_address` `VARCHAR(255) NOT NULL`
   - `dropoff_address` `VARCHAR(255) NOT NULL`
   - `cost` `NUMERIC(10, 2) NOT NULL CHECK (cost > 0)`
   - `status` `VARCHAR(20) NOT NULL CHECK (status IN ('NEW', 'ASSIGNED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'))`
   - `created_at` `TIMESTAMP NOT NULL`

### Связи (1:N)

- `clients (1) — (N) orders` по ключу `orders.client_id -> clients.id` (`ON DELETE RESTRICT`).
- `drivers (1) — (N) orders` по ключу `orders.driver_id -> drivers.id` (`ON DELETE RESTRICT`).
- `tariffs (1) — (N) orders` по ключу `orders.tariff_id -> tariffs.id` (`ON DELETE RESTRICT`).

## Развертывание БД и запуск

### 1. Создание базы данных в PostgreSQL через DataGrip

1. Запустите локальный сервер PostgreSQL и подключитесь к нему в DataGrip.
2. Создайте базу данных `taxi_dispatcher` (`CREATE DATABASE taxi_dispatcher;`).
3. Выберите `taxi_dispatcher` как текущую БД в консоли DataGrip.
4. Откройте и выполните скрипт `sql/schema.sql`.
5. Откройте и выполните скрипт `sql/data.sql` (4 тарифа, 6 водителей, 6 клиентов, 14 заказов).

### 2. Настройка `config.properties`

Скопируйте `config.properties.example` в `config.properties` в корне проекта и укажите параметры подключения:

```properties
db.url=jdbc:postgresql://localhost:5432/taxi_dispatcher
db.user=postgres
db.password=ваш_пароль
server.port=8080
```

При отсутствии `config.properties` приложение завершится с понятным сообщением об ошибке в логе (`java.util.logging.Logger`).

### 3. Запуск в IntelliJ IDEA (JDK 21)

1. Откройте папку проекта в IntelliJ IDEA (`File` -> `Open`) и дождитесь импорта Maven (`pom.xml`).
2. В `File` -> `Project Structure` -> `Project` выберите **SDK: JDK 21** и **Language level: 21**.
3. Убедитесь, что `Working Directory` в конфигурации запуска указывает на корень проекта (где расположен `config.properties`).
4. Запустите класс `com.taxi.dispatcher.Main`.
5. Откройте в браузере адрес [http://localhost:8080](http://localhost:8080).

### 4. Сборка через Maven

```bash
mvn compile
```

## Использование ИИ

ИИ применялся как вспомогательный инструмент при подготовке проекта: для генерации реалистичных тестовых SQL-данных (`sql/data.sql`), проверки синтаксиса JDBC и `com.sun.net.httpserver.HttpServer`, а также уточнения граничных случаев валидации ввода (`BigDecimal`, форматы дат и регулярные выражения).
