# Тест-план — демо-сервис «Мобильный доктор — астма»

## 1. Цель

Продемонстрировать системный подход к тестированию: от анализа требований и
тест-дизайна до автоматизации API/UI/SQL, регрессионных проверок и баг-репорта.
Объект — демонстрационная версия приложения для пациентов с бронхиальной астмой
(реальный проект нельзя выложить по NDA, данные синтетические).

## 2. Объект тестирования

Синтетический REST API и веб-дашборд:

- аутентификация и роли: `POST /api/auth/login` (пациент/врач, `userId`, `doctorId`);
- встроенный чат: `GET/POST /api/chat/messages` (пациент ↔ его врач);
- дневник показателей: `POST/GET /api/patients/{patientId}/measurements`
  (SpO2, ЧСС, ЧДД, ПСВ, симптомы 0–10; риски `NORMAL`/`WARNING`/`CRITICAL`);
- аналитика пациента: `GET /api/patients/{patientId}/analytics`
  (средние, динамика, зоны ПСВ, риск-сводка, серия точек);
- аналитика врача: `GET /api/doctors/{doctorId}/analytics`
  (только прикреплённые пациенты, тренды, алерты);
- уведомления врача: `GET /api/doctors/{doctorId}/alerts` и
  `POST /api/doctors/{doctorId}/alerts/{alertId}/acknowledge`;
- динамика и предварительный план: `POST /api/patients/{patientId}/treatment-plan/preview`
  (ИИ-ассистент на демо-правилах, `PRELIMINARY`, обязательный дисклеймер);
- запись на приём: `POST/GET/DELETE /api/appointments...` (сохранённый сценарий
  с регрессией BUG-241);
- веб-дашборд «Мобильный доктор — астма»: вход по email/паролю, дневник, аналитика, чат, ИИ-план,
  запись на приём, кабинет врача с двумя пациентами и подписями ролей;
- мобильная версия `/mobile`: авторизация, нижняя панель навигации и переключение разделов
  пациента/врача.

## 3. Что не входит в объём

- реальная интеграция с медицинскими системами и персональные данные;
- медицинская валидность алгоритмов и реальные назначения (ИИ-план — демо);
- нагрузочное тестирование и тестирование безопасности beyond basic auth checks;
- мобильные приложения Android/iOS (в резюме есть опыт, здесь фокус на
  воспроизводимых веб/API-артефактах).

## 4. Виды тестирования

| Вид | Инструменты | Артефакт |
|---|---|---|
| Функциональное API | Java 17, REST Assured, JUnit 5, Allure | `api-tests/src/test/java/qa/portfolio/api/` (`AuthApiTest`, `AppointmentsApiTest`, `AsthmaApiTest`) |
| Права доступа и роли | REST Assured, сценарии 401/403/404 | `AsthmaApiTest`, `AuthApiTest` |
| Unit-тесты логики | JUnit 5, Mockito, AssertJ | `AppointmentServiceTest`, `MeasurementServiceTest`, `AsthmaRiskEvaluatorTest`, `AsthmaDynamicsCalculatorTest`, `TreatmentPlanAdvisorTest` |
| UI | Selenium WebDriver, Page Object, headless Chrome | `AppointmentUiTest`, `AsthmaDashboardUiTest`, `MobileAppUiTest`, `AuthUiTest`, `MobileAuthUiTest` |
| База данных | JDBC, SQL, H2 PostgreSQL mode | `SqlChecksTest`, `AsthmaSqlChecksTest`, `sql/postgresql/` |
| Контрактные/негативные | REST Assured, Hamcrest, JSON path | API-тесты |
| Регрессия | Автотест на BUG-241 | `AppointmentsApiTest.duplicateSlot_returnsConflict` |
| Приёмочные сценарии вручную | Postman / Newman | `postman/` — 24 запроса, 47 проверок |

## 5. Техники тест-дизайна

- классы эквивалентности: валидные/невалидные credentials, email, формат слота,
  диапазоны SpO2/ЧСС/ЧДД/ПСВ/симптомов;
- граничные значения: SpO2 91/92/94/95, ПСВ 49.9%/50%/79.9%/80%, симптомы 6/7,
  `page >= 1`, `1 <= size <= 100`, лимит истории;
- попарное тестирование: комбинации «врач × слот × пациент», «роль × пациент»;
- анализ рисков: двойная запись на слот, критичные показатели без уведомления,
  утечка чужих данных, алерт без подтверждения, ИИ-план без дисклеймера;
- проверка состояния и динамики: первый/последний замер, `IMPROVING` / `WORSENING` /
  `STABLE` / `INSUFFICIENT_DATA`.

## 6. Критерии входа и выхода

**Вход:** собран демо-сервис, поднята тестовая среда, тестовые данные изолированы.

**Выход:** все автоматические тесты зелёные (61 тест), критические дефекты
закрыты и покрыты регрессионными тестами, Newman 24/47 зелёный, результаты
сохранены в отчёте CI.

## 7. Окружение

- JDK 17+ (проверено на JDK 21), Maven 3.9+;
- Chrome/ChromeDriver через Selenium Manager (headless);
- H2 в режиме PostgreSQL для SQL-проверок;
- опционально Docker (образ `maven:3.9-eclipse-temurin-21`).
