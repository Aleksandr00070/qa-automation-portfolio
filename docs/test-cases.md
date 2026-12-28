# Тест-кейсы и чек-лист

Примеры тест-дизайна для демо-сервиса записи на приём. Приоритеты: P1 — критично
для основного сценария, P2 — важно, P3 — дополнительно.

## API

| ID | Проверка | Приоритет | Ожидаемый результат | Автотест |
|---|---|---|---|---|
| API-01 | `POST /api/auth/login` с валидными email/паролем | P1 | 200, `token` и `tokenType=Bearer` | `AuthApiTest.login_withValidCredentials_returnsToken` |
| API-02 | `POST /api/auth/login` с неверным паролем | P1 | 401 `INVALID_CREDENTIALS` | `AuthApiTest.login_withWrongPassword_returnsUnauthorized` |
| API-03 | `POST /api/auth/login` без email | P2 | 400 `VALIDATION_ERROR` | `AuthApiTest.login_withoutEmail_returnsValidationError` |
| API-04 | `GET /api/appointments` без токена | P1 | 401 `INVALID_TOKEN` | `AuthApiTest.appointments_withoutToken_returnsUnauthorized` |
| API-05 | `POST /api/appointments` с валидными данными | P1 | 201, `Location`, `status=BOOKED` | `AppointmentsApiTest.createAppointment_returnsCreated` |
| API-06 | Повторная запись на занятый слот (BUG-241) | P1 | 409 `SLOT_ALREADY_BOOKED`, дубль не создаётся | `AppointmentsApiTest.duplicateSlot_returnsConflict` |
| API-07 | `POST /api/appointments` с неверным форматом `slot` | P2 | 400 `VALIDATION_ERROR` | `AppointmentsApiTest.createAppointment_requiresValidFields` |
| API-08 | `GET /api/appointments` с фильтрами и пагинацией | P2 | 200, `total`, `items` только подходящих врачу/дате | `AppointmentsApiTest.listAppointments_filtersAndPaginates` |
| API-09 | Повторный POST с тем же `Idempotency-Key` | P1 | 201, тот же `id`, вторая запись не создана | `AppointmentsApiTest.createAppointment_isIdempotent` |
| API-10 | `GET` и `DELETE` записи по ID | P2 | 200 / 204; после удаления 404 | `AppointmentsApiTest.getAndDeleteAppointment_byId` |
| API-11 | `GET /api/health` | P3 | 200 `status=UP` | `AuthApiTest.healthCheck_returnsUp` |

## UI

| ID | Проверка | Приоритет | Ожидаемый результат | Автотест |
|---|---|---|---|---|
| UI-01 | Заполнить форму валидными данными и отправить | P1 | Сообщение «Запись создана», строка в таблице | `AppointmentUiTest.bookAppointment_addsRowAndShowsSuccess` |
| UI-02 | Повторно записаться на тот же слот | P1 | Ошибка «Слот уже занят», таблица не меняется | `AppointmentUiTest.duplicateSlot_showsError` |
| UI-03 | Отправить пустую форму | P2 | Ошибка «Заполните все поля» | `AppointmentUiTest.emptyForm_showsValidationMessage` |

## База данных

| ID | Проверка | Приоритет | Ожидаемый результат | Автотест |
|---|---|---|---|---|
| DB-01 | Вставка дубля `(doctor_id, slot)` | P1 | Ошибка уникального ограничения | `SqlChecksTest.uniqueConstraint_preventsDuplicateSlot` |
| DB-02 | Выборка `BOOKED`-записей врача за период | P2 | Только активные записи в диапазоне дат | `SqlChecksTest.selectBookedAppointments_returnsOnlyActiveInRange` |

## Чек-лист ручной проверки (Postman)

- [ ] Health-check возвращает 200.
- [ ] Логин с валидными данными сохраняет токен в переменную коллекции.
- [ ] Логин с неверным паролем — 401.
- [ ] Создание записи — 201, `id` сохраняется в переменную.
- [ ] Повторный слот — 409.
- [ ] Список записей содержит созданную запись.
- [ ] Удаление записи — 204.
- [ ] Повторный `GET` удалённой записи — 404.
