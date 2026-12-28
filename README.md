# QA Automation Portfolio — Java, REST Assured, Selenium, SQL

**Демонстрационная версия приложения:** реальный проект нельзя выложить по NDA.
В репозитории — публичное портфолио **QA Automation Engineer (Middle)**: примеры
автотестов, Page Object, SQL-проверок, Postman-коллекции, тест-дизайна и баг-репорта.

> **Важно:** приложение в репозитории — демонстрационная версия, поскольку
> реальный проект нельзя выложить по NDA. Все данные, врачи, пациенты, записи
> и API — синтетические. Репозиторий не содержит кода, данных, переписки или
> артефактов работодателей. Домен «запись к врачу» вдохновлён опытом тестирования
> медицинских сервисов, но реализация полностью демонстрационная.

## Скриншоты

Демонстрационная версия приложения (реальный проект нельзя выложить по NDA):

| UI-тесты (Selenium + Page Object) | Postman/Newman: 9 запросов, 17 проверок |
|---|---|
| ![UI-тесты](docs/screenshots/01-ui-tests.png) | ![Newman-отчёт](docs/screenshots/02-newman-report.png) |

**CI GitHub Actions:** зелёный прогон Maven-тестов (API, UI, SQL, Mockito).

![CI GitHub Actions](docs/screenshots/03-ci-actions.png)

## Что подтверждает портфолио

| Навык из резюме | Где подтверждение |
|---|---|
| Java 17, REST Assured, JUnit 5, Allure | `api-tests/src/test/java/qa/portfolio/api/` — API-регрессия: аутентификация, CRUD, валидация, пагинация, идемпотентность, регрессия BUG-241 |
| Mockito, unit-тесты бизнес-логики | `api-tests/src/test/java/qa/portfolio/service/AppointmentServiceTest.java` + `qa/portfolio/service/` |
| Selenium WebDriver, Page Object | `api-tests/src/test/java/qa/portfolio/ui/` — UI-тесты локальной демо-формы в headless Chrome |
| SQL, PostgreSQL-совместимые проверки | `api-tests/src/test/java/qa/portfolio/sql/SqlChecksTest.java` + `sql/postgresql/` |
| Postman / Newman | `postman/collections/` и `postman/environments/` |
| Тест-дизайн, чек-листы, баг-репорты | `docs/test-plan.md`, `docs/test-cases.md`, `docs/checklists.md`, `docs/bug-reports/BUG-241.md` |
| CI/CD | `.github/workflows/tests.yml`, `Jenkinsfile` |
| Docker | `Dockerfile` (API/SQL/unit-тесты в контейнере Maven) |

## Структура

```text
.
├── api-tests/                 # Maven-проект: Java 17, JUnit 5, REST Assured, Mockito, Selenium, H2
│   ├── pom.xml
│   └── src/
│       ├── main/java/qa/portfolio/
│       │   ├── demo/DemoApiServer.java      # самодостаточный демо-REST API (JDK HttpServer)
│       │   └── service/                     # AppointmentService и интерфейсы
│       └── test/java/qa/portfolio/
│           ├── api/                         # REST Assured API-тесты
│           ├── service/                     # Mockito unit-тесты
│           ├── sql/                         # JDBC/SQL-проверки (H2 PostgreSQL mode)
│           └── ui/                          # Selenium WebDriver + Page Object
├── docs/                      # тест-план, тест-кейсы, чек-листы, баг-репорт
├── postman/                   # коллекция и окружение для Newman
├── sql/postgresql/            # схема и проверочные SQL-запросы для PostgreSQL
├── .github/workflows/         # CI: mvn test + генерация Allure-результатов
├── Dockerfile                 # запуск API/SQL/unit-тестов в Maven-контейнере
└── Jenkinsfile                # пример pipeline для Jenkins
```

## Быстрый запуск

### 1. Все тесты (API + service + SQL + UI)

Нужны JDK 17+, Maven 3.9+ и установленный Google Chrome (для UI-тестов).

```bash
cd api-tests
mvn test
```

Локальный прогон: **19 тестов, 0 ошибок** (5 auth API, 6 CRUD/regression API,
3 Mockito unit, 2 SQL, 3 Selenium UI). Postman/Newman: **9 запросов, 17 проверок,
0 ошибок**. Результаты Maven — в `api-tests/target/surefire-reports/`,
Allure-аннотации (`@Epic`, `@Feature`, `@Story`, `@Severity`) — в тестах.

Только API/service/SQL (без Chrome):

```bash
cd api-tests
mvn -Dtest=AuthApiTest,AppointmentsApiTest,AppointmentServiceTest,SqlChecksTest test
```

### 2. Демо-API для Postman/Newman

```bash
cd api-tests
mvn -q compile exec:java -Dexec.mainClass=qa.portfolio.demo.DemoApiServer -Dexec.args="8080"
```

В другом терминале:

```bash
npx newman run postman/collections/QA_Portfolio_Demo_API.postman_collection.json \
  -e postman/environments/Local.postman_environment.json
```

Демо-пользователь: `qa.patient@example.com` / `DemoPass123!`.

### 3. Docker (API/SQL/unit без Chrome)

```bash
docker build -t qa-automation-portfolio .
docker run --rm qa-automation-portfolio
```

## Что именно проверяется

### REST API (`REST Assured` + `JUnit 5` + `Allure`)

- логин с валидными/невалидными credentials, выдача Bearer-токена;
- защита endpoint’ов без токена и с неверным токеном;
- создание записи `POST /api/appointments` (201, `Location`, контракт полей);
- регрессия **BUG-241**: повторная запись на занятый слот возвращает `409 SLOT_ALREADY_BOOKED`,
  а не `200` с дублем в БД;
- валидация обязательных полей и формата `slot` / `email`;
- пагинация и фильтры `doctorId`, `date`;
- идемпотентность `Idempotency-Key` (повторный POST не создаёт вторую запись);
- чтение и удаление записи по ID, 404 на отсутствующую запись.

### Unit (`JUnit 5` + `Mockito`)

- свободный слот сохраняется и отправляется уведомление;
- занятый слот отклоняется без сохранения и уведомления;
- пустые обязательные поля отлавливаются валидацией до обращения к репозиторию.

### UI (`Selenium WebDriver` + Page Object)

- позитивный сценарий записи: строка появляется в таблице, показывается успех;
- дубль слота: ошибка «Слот уже занят», таблица не меняется;
- пустая форма: ошибка «Заполните все поля».

### SQL

- уникальный индекс `UNIQUE (doctor_id, slot)` не даёт создать дубль записи;
- выборка активных (`BOOKED`) записей врача за период;
- PostgreSQL-версии схемы и проверочных запросов — в `sql/postgresql/`.

## Ограничения демо

- Демо-API хранит данные в памяти и не является production-сервисом.
- SQL-тест использует H2 в режиме PostgreSQL, чтобы запускаться без внешней СУБД;
  PostgreSQL-диалект и примеры запросов лежат в `sql/postgresql/`.
- UI-тест использует локальную HTML-форму из `src/test/resources/ui/appointments.html`.
- Это учебные примеры, а не выдержки из рабочих проектов.
