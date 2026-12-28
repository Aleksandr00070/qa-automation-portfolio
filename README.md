# QA Automation Portfolio — «Мобильный доктор — астма» (Java, REST Assured, Selenium, SQL)

**Демонстрационная версия приложения:** реальный проект нельзя выложить по NDA.
В репозитории — публичное портфолио **QA Automation Engineer (Middle)**: примеры
автотестов, Page Object, SQL-проверок, Postman-коллекции, тест-дизайна и баг-репорта
для учебного сервиса «Мобильный доктор — астма».

> **Важно:** приложение в репозитории — демонстрационная версия, поскольку
> реальный проект нельзя выложить по NDA. Все данные, врачи, пациенты, записи,
> показатели, сообщения и планы — синтетические. Репозиторий не содержит кода,
> данных, переписки или артефактов работодателей. ИИ-ассистент в демо — это
> детерминированные правила по мотивам клинических рекомендаций, а не
> медицинское назначение и не медицинское изделие.

## Возможности демо-приложения

1. **Связь с доктором (встроенный чат)** — пациент и его лечащий врач обмениваются
   сообщениями; доступ к чату только у участников пары «пациент ↔ его врач».
2. **Дневник показателей пациента** — SpO2, ЧСС, ЧДД, ПСВ (пиковая скорость
   выдоха), симптомы 0–10 и заметка; автоматическая оценка риска
   `NORMAL` / `WARNING` / `CRITICAL`.
3. **Аналитика для пациента** — средние значения, динамика от первого к последнему
   измерению, зона ПСВ (зелёная/жёлтая/красная), сводка рисков и графики.
4. **Аналитика для врача** — сводка только по прикреплённым пациентам
   (в демо у `doctor-1` два пациента: Иван Петров и Ольга Кузнецова):
   последние показатели, тренд, риск, количество необработанных уведомлений.
5. **Уведомление врача при критичных показателях** — при критичном измерении
   создаётся алерт для прикреплённого врача; врач может подтвердить его обработку.
6. **Динамика и предварительный план лечения** — расчёт динамики показателей;
   ИИ-ассистент предлагает предварительный план по демо-правилам клинических
   рекомендаций (оценка контроля, зоны ПСВ, ступенчатая терапия). План всегда
   помечен как `PRELIMINARY`, содержит дисклеймер и требует подтверждения врачом.
7. **Веб-дашборд и мобильная версия** — основной веб-дашборд остаётся широким
   (дневник, аналитика, чат, ИИ-план, запись, кабинет врача); дополнительно есть
   адаптивная мобильная версия `/mobile` с нижней панелью навигации: у пациента
   вкладки «Дневник», «Аналитика», «Чат», «ИИ-план», «Запись»; у врача —
   «Пациенты» и «Уведомления» с бейджем активных алертов.
8. **Авторизация и роли** — вход по email и паролю: пациент попадает в интерфейс
   с подписью «Пациент», врач — в интерфейс с подписью «Врач»; есть выход из
   аккаунта. В кабинете врача отображаются два прикреплённых пациента
   (Иван Петров и Ольга Кузнецова).

## Что подтверждает портфолио

| Навык из резюме | Где подтверждение |
|---|---|
| Java 17, REST Assured, JUnit 5, Allure | `api-tests/src/test/java/qa/portfolio/api/` — API-тесты: аутентификация, роли и доступ, запись на приём, показатели, чат, аналитика, алерты, ИИ-план |
| Mockito, unit-тесты бизнес-логики | `AppointmentServiceTest`, `MeasurementServiceTest`, `AsthmaRiskEvaluatorTest`, `AsthmaDynamicsCalculatorTest`, `TreatmentPlanAdvisorTest` |
| Selenium WebDriver, Page Object | `api-tests/src/test/java/qa/portfolio/ui/` — UI-тесты формы записи и дашборда «Мобильный доктор — астма» |
| SQL, PostgreSQL-совместимые проверки | `AsthmaSqlChecksTest`, `SqlChecksTest`, `sql/postgresql/` — схема и проверочные запросы |
| Postman / Newman | `postman/collections/`, `postman/environments/` — 24 запроса, 47 проверок |
| Тест-дизайн, чек-листы, баг-репорты | `docs/test-plan.md`, `docs/test-cases.md`, `docs/checklists.md`, `docs/bug-reports/BUG-241.md` |
| CI/CD | `.github/workflows/tests.yml`, `Jenkinsfile` |
| Docker | `Dockerfile` (API/SQL/unit-тесты в контейнере Maven) |

## Скриншоты

Демонстрационная версия приложения (реальный проект нельзя выложить по NDA):

### Веб-дашборд и авторизация

| Вход | Веб-дашборд (пациент) | Кабинет врача (два пациента) |
|---|---|---|
| <img src="docs/screenshots/12-web-login.png" width="280" alt="Вход в веб-дашборд"> | <img src="docs/screenshots/01-ui-tests.png" width="420" alt="Веб-дашборд пациента"> | <img src="docs/screenshots/13-web-doctor.png" width="420" alt="Кабинет врача"> |

### Мобильная версия (`/mobile`)

| Вход | Дневник | Аналитика |
|---|---|---|
| <img src="docs/screenshots/11-mobile-login.png" width="200" alt="Вход в мобильное приложение"> | <img src="docs/screenshots/04-mobile-interface.png" width="200" alt="Мобильный дневник"> | <img src="docs/screenshots/05-mobile-analytics.png" width="200" alt="Мобильная аналитика"> |
| **Чат с врачом** | **ИИ-план** | **Запись на приём** |
| <img src="docs/screenshots/06-mobile-chat.png" width="200" alt="Мобильный чат"> | <img src="docs/screenshots/07-mobile-ai-plan.png" width="200" alt="Мобильный ИИ-план"> | <img src="docs/screenshots/10-mobile-appointment.png" width="200" alt="Мобильная запись"> |
| **Пациенты врача** | **Уведомления врача** | |
| <img src="docs/screenshots/08-mobile-doctor-patients.png" width="200" alt="Мобильный кабинет врача"> | <img src="docs/screenshots/09-mobile-doctor-alerts.png" width="200" alt="Мобильные уведомления врача"> | |

### Артефакты тестирования

| Postman/Newman | CI GitHub Actions | Allure-отчёт |
|---|---|---|
| <img src="docs/screenshots/02-newman-report.png" width="280" alt="Newman-отчёт"> | <img src="docs/screenshots/03-ci-actions.png" width="280" alt="CI GitHub Actions"> | <img src="docs/screenshots/14-allure-report.png" width="280" alt="Allure-отчёт"> |

**Лог CI-прогона с итогом 61 теста:** `docs/screenshots/15-ci-tests-log.png`

## Структура

```text
.
├── api-tests/                 # Maven-проект: Java 17, JUnit 5, REST Assured, Mockito, Selenium, H2
│   ├── pom.xml
│   └── src/
│       ├── main/java/qa/portfolio/
│       │   ├── demo/DemoApiServer.java      # самодостаточный демо-REST API (JDK HttpServer)
│       │   ├── service/                     # AppointmentService, запись на приём
│       │   └── asthma/                      # риск, динамика, MeasurementService, TreatmentPlanAdvisor
│       └── test/java/qa/portfolio/
│           ├── api/                         # REST Assured API-тесты (запись, астма, роли)
│           ├── asthma/                      # unit-тесты логики астма-дневника и ИИ-плана
│           ├── service/                     # Mockito unit-тесты записи
│           ├── sql/                         # JDBC/SQL-проверки (H2 PostgreSQL mode)
│           └── ui/                          # Selenium WebDriver + Page Object
├── docs/                      # тест-план, тест-кейсы, чек-листы, баг-репорт, скриншоты
├── postman/                   # коллекция и окружение для Newman
├── sql/postgresql/            # схема и проверочные SQL-запросы для PostgreSQL
├── .github/workflows/         # CI: mvn test + генерация Allure-результатов
├── Dockerfile                 # запуск API/SQL/unit-тестов в Maven-контейнере
└── Jenkinsfile                # пример pipeline для Jenkins
```

## Быстрый запуск

### 1. Все тесты (API + unit + SQL + UI)

Нужны JDK 17+, Maven 3.9+ и установленный Google Chrome (для UI-тестов).

```bash
cd api-tests
mvn test
```

Локальный прогон: **61 тест, 0 ошибок**:

- API: 20 тестов (5 auth, 6 записей на приём, 9 «Мобильный доктор — астма»);
- unit: 19 тестов (3 `AppointmentService` + 16 астма-логики и Mockito);
- SQL: 5 тестов (2 записи + 3 астма-дневник/алерты);
- UI: 17 тестов (3 форма записи + 5 веб-дашборд + 2 мобильная версия
  + 4 авторизация веб + 3 авторизация мобильной версии).

Postman/Newman: **24 запроса, 47 проверок, 0 ошибок**.
Результаты Maven — в `api-tests/target/surefire-reports/`,
Allure-аннотации (`@Epic`, `@Feature`, `@Story`, `@Severity`) — в тестах.

Только API/service/SQL (без Chrome):

```bash
cd api-tests
mvn -Dtest=AuthApiTest,AppointmentsApiTest,AsthmaApiTest,AppointmentServiceTest,MeasurementServiceTest,AsthmaRiskEvaluatorTest,AsthmaDynamicsCalculatorTest,TreatmentPlanAdvisorTest,SqlChecksTest,AsthmaSqlChecksTest test
```

### 2. Демо-API для Postman/Newman и ручной проверки

```bash
cd api-tests
mvn -q compile exec:java -Dexec.mainClass=qa.portfolio.demo.DemoApiServer -Dexec.args="8080"
```

В другом терминале:

```bash
npx newman run postman/collections/QA_Portfolio_Demo_API.postman_collection.json \
  -e postman/environments/Local.postman_environment.json
```

Демо-аккаунты (пароль у всех `DemoPass123!`):

| Роль | Email | ID | Примечание |
|---|---|---|---|
| Пациент | `qa.patient@example.com` | `patient-1` | прикреплён к `doctor-1`, лучший ПСВ 480 л/мин |
| Врач | `qa.doctor@example.com` | `doctor-1` | пульмонолог, видит только `patient-1` |
| Пациент 2 | `patient2@example.com` | `patient-2` | прикреплён к `doctor-2` (для проверок доступа) |
| Врач 2 | `doctor2@example.com` | `doctor-2` | пульмонолог, видит только `patient-2` |
| Пациент 3 | `patient3@example.com` | `patient-3` | прикреплён к `doctor-1` (второй пациент в кабинете врача) |

### 3. Docker (API/SQL/unit без Chrome)

```bash
docker build -t qa-automation-portfolio .
docker run --rm qa-automation-portfolio
```

## API «Мобильный доктор — астма»

Аутентификация: `POST /api/auth/login` возвращает Bearer-токен и объект `user`
с `role` (`PATIENT` / `DOCTOR`), `userId` и `doctorId`. Все защищённые endpoints
требуют `Authorization: Bearer <token>` и проверяют доступ к пациенту/врачу.

| Метод и путь | Назначение |
|---|---|
| `POST /api/auth/login` | Вход пациента или врача, выдача токена и роли |
| `POST/GET/DELETE /api/appointments...` | Запись на приём (CRUD, валидация, идемпотентность, BUG-241) |
| `GET /api/chat/messages` | История чата пациента и его врача (врач передаёт `patientId`) |
| `POST /api/chat/messages` | Отправка сообщения пациентом или врачом |
| `POST /api/patients/{patientId}/measurements` | Добавление измерения пациентом (только сам пациент) |
| `GET /api/patients/{patientId}/measurements` | История измерений с фильтрами `from`, `to`, `limit` |
| `GET /api/patients/{patientId}/analytics` | Аналитика пациента: средние, динамика, риски, зоны ПСВ, серия |
| `GET /api/doctors/{doctorId}/analytics` | Аналитика врача только по прикреплённым пациентам |
| `GET /api/doctors/{doctorId}/alerts` | Уведомления врача (`acknowledged=true/false`) |
| `POST /api/doctors/{doctorId}/alerts/{alertId}/acknowledge` | Подтверждение обработки алерта |
| `POST /api/patients/{patientId}/treatment-plan/preview` | Динамика + предварительный план ИИ-ассистента |

### Демо-правила оценки риска

Пороговые значения — учебные и не являются медицинской рекомендацией.

| Показатель | `WARNING` | `CRITICAL` |
|---|---|---|
| SpO2 | 92–94% | < 92% |
| ЧСС | 101–120 уд/мин | > 120 уд/мин |
| ЧДД | 21–24 /мин | > 24 /мин |
| ПСВ (% от лучшего) | 50–79% | < 50% |
| Симптомы (0–10) | 4–6 | ≥ 7 |

- **Динамика** считается между первым и последним измерением периода:
  изменения SpO2, ЧСС, ЧДД, ПСВ, симптомов и тренд
  `IMPROVING` / `WORSENING` / `STABLE` / `INSUFFICIENT_DATA`.
- **Алерт врачу** создаётся только при `CRITICAL`; при `WARNING` уведомление
  не создаётся, но показатели видны в аналитике.
- **ИИ-план** — детерминированный демо-советник `TreatmentPlanAdvisor`:
  использует последнее измерение, динамику и пороги риска, выдаёт
  `status=PRELIMINARY`, `requiresDoctorApproval=true`, дисклеймер, рекомендации,
  варианты для обсуждения терапии, план мониторинга и «красные флаги».

## Что именно проверяется

### REST API (`REST Assured` + `JUnit 5` + `Allure`)

- логин пациента/врача, роль, `userId`, `doctorId`; неверные credentials;
- защита endpoints без токена и разграничение доступа: пациент не видит чужого
  пациента/врача, врач видит только своих прикреплённых пациентов;
- запись на приём: создание, `Location`, `BOOKED`, регрессия **BUG-241** (409 на
  занятый слот), валидация, пагинация, идемпотентность, `GET`/`DELETE`;
- измерения: диапазоны и обязательные поля, `riskLevel`, `riskReasons`,
  `peakFlowPercentOfBest`, фильтры `from`/`to`/`limit`;
- критичное измерение → алерт прикреплённому врачу, предупреждение → без алерта,
  подтверждение алерта, изоляция алертов между врачами;
- чат: обмен сообщениями пациент ↔ врач, порядок сообщений, проверки доступа;
- аналитика пациента: средние, тренд, риск-сводка, зона ПСВ, серия; пустая выборка;
- аналитика врача: только прикреплённые пациенты, тренды, алерты;
- ИИ-план: `PRELIMINARY`, `UNCONTROLLED`/`PARTIAL`/`CONTROLLED`, дисклеймер,
  `requiresDoctorApproval`, 409 `INSUFFICIENT_DATA` без измерений.

### Unit (`JUnit 5` + `Mockito`)

- запись на приём: свободный слот, занятый слот, валидация;
- `AsthmaRiskEvaluator`: `NORMAL` / `WARNING` / `CRITICAL`, границы SpO2, причины;
- `AsthmaDynamicsCalculator`: `WORSENING` / `IMPROVING` / `STABLE` / `INSUFFICIENT_DATA`;
- `TreatmentPlanAdvisor`: срочный план при критичных показателях, step-up при
  предупреждении и отрицательной динамике, продолжение терапии при контроле,
  отсутствие данных;
- `MeasurementService`: валидация, сохранение, уведомление врача только при
  критичном измерении (Mockito).

### UI (`Selenium WebDriver` + Page Object)

- форма записи на приём: успешная запись, дубль слота, пустая форма;
- дашборд «Мобильный доктор — астма»: добавление измерения, пересчёт аналитики,
  критичное измерение → уведомление в кабинете врача → подтверждение обработки,
  отправка сообщения в чат, ИИ-план с дисклеймером, сводка врача по пациенту;
- мобильная версия `/mobile`: нижняя панель навигации, переключение вкладок
  пациента и врача, бейдж активных уведомлений и критичное измерение → алерт;
- авторизация: пустые поля, неверный пароль, вход пациента и врача, подписи
  ролей «Пациент»/«Врач», выход из аккаунта; кабинет врача с двумя пациентами.

### SQL

- уникальный индекс `UNIQUE (doctor_id, slot)` для записей;
- `CHECK`-ограничения показателей (SpO2, ЧСС, ЧДД, ПСВ, симптомы, риск);
- `UNIQUE (measurement_id)` и `CHECK (risk_level = 'CRITICAL')` для алертов;
- выборка необработанных алертов врача и последнего измерения пациента;
- PostgreSQL-версии схемы и проверочных запросов — в `sql/postgresql/`.

## Ограничения демо

- Демо-API хранит данные в памяти и не является production-сервисом;
  при старте сервера загружаются синтетические примеры для `patient-1`.
- SQL-тесты используют H2 в режиме PostgreSQL, чтобы запускаться без внешней СУБД;
  PostgreSQL-диалект и примеры запросов лежат в `sql/postgresql/`.
- UI-тесты работают со статическими HTML-страницами `appointments.html`
  (веб-дашборд) и `mobile.html` (`/mobile`, мобильная версия с нижней навигацией)
  — клиентская демонстрация сценариев без реального бэкенда; авторизация и
  состояние демо-аккаунтов хранятся в `sessionStorage` браузера.
- ИИ-ассистент — это демонстрационные детерминированные правила, без внешних
  LLM/API-ключей; план не является медицинским назначением и требует проверки врачом.
- Это учебные примеры, а не выдержки из рабочих проектов.
