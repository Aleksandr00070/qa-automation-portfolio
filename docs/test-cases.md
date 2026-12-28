# Тест-кейсы и чек-лист

Примеры тест-дизайна для демо-сервиса «Мобильный доктор — астма». Приоритеты:
P1 — критично для основного сценария, P2 — важно, P3 — дополнительно.

## API

| ID | Проверка | Приоритет | Ожидаемый результат | Автотест |
|---|---|---|---|---|
| API-01 | `POST /api/auth/login` пациента/врача | P1 | 200, `token`, `user.role`, `userId`, `doctorId` | `AuthApiTest`, `AsthmaApiTest.login_returnsRoleMetadata` |
| API-02 | Неверный пароль | P1 | 401 `INVALID_CREDENTIALS` | `AuthApiTest.login_withWrongPassword_returnsUnauthorized` |
| API-03 | Логин без email | P2 | 400 `VALIDATION_ERROR` | `AuthApiTest.login_withoutEmail_returnsValidationError` |
| API-04 | Защищённый endpoint без токена | P1 | 401 `INVALID_TOKEN` | `AuthApiTest`, `AsthmaApiTest.measurements_enforceAuthAndAccess` |
| API-05 | `POST /api/appointments` с валидными данными | P1 | 201, `Location`, `status=BOOKED` | `AppointmentsApiTest.createAppointment_returnsCreated` |
| API-06 | Повторная запись на занятый слот (BUG-241) | P1 | 409 `SLOT_ALREADY_BOOKED`, дубль не создан | `AppointmentsApiTest.duplicateSlot_returnsConflict` |
| API-07 | Неверный формат `slot` | P2 | 400 `VALIDATION_ERROR` | `AppointmentsApiTest.createAppointment_requiresValidFields` |
| API-08 | Фильтры и пагинация записей | P2 | 200, `total`, `items` только подходящих | `AppointmentsApiTest.listAppointments_filtersAndPaginates` |
| API-09 | Повторный POST с `Idempotency-Key` | P1 | 201, тот же `id`, вторая запись не создана | `AppointmentsApiTest.createAppointment_isIdempotent` |
| API-10 | `GET` и `DELETE` записи | P2 | 200 / 204; после удаления 404 | `AppointmentsApiTest.getAndDeleteAppointment_byId` |
| API-11 | `GET /api/health` | P3 | 200 `status=UP` | `AuthApiTest.healthCheck_returnsUp` |
| API-12 | Пациент не может читать/писать чужого пациента; врач не может добавить измерение | P1 | 403 `FORBIDDEN` | `AsthmaApiTest.measurements_enforceAuthAndAccess` |
| API-13 | Пациент добавляет нормальное и критичное измерение | P1 | 201; `NORMAL`/`CRITICAL`, `alertCreated`, `riskReasons`, `peakFlowPercentOfBest` | `AsthmaApiTest.measurements_createListAndValidate` |
| API-14 | Невалидные показатели (SpO2 150) | P1 | 400 `VALIDATION_ERROR`, запись не создана | `AsthmaApiTest.measurements_createListAndValidate` |
| API-15 | История измерений с `from`/`to`/`limit` | P2 | 200, фильтрация по дате и лимиту | `AsthmaApiTest.measurements_createListAndValidate` |
| API-16 | Критичное измерение → алерт прикреплённому врачу | P1 | алерт `CRITICAL`, `unacknowledged=1`; второй врач не видит | `AsthmaApiTest.criticalMeasurement_createsAlertForAttachedDoctor` |
| API-17 | Подтверждение алерта | P1 | 200 `acknowledged=true`, `acknowledgedAt`; фильтр `acknowledged=false` пуст | `AsthmaApiTest.criticalMeasurement_createsAlertForAttachedDoctor` |
| API-18 | Предупреждение не создаёт критичный алерт | P1 | 201 `WARNING`, `alertCreated=false`, алертов нет | `AsthmaApiTest.warningMeasurement_doesNotCreateAlert` |
| API-19 | Чат: сообщения пациента и врача, история, доступ | P1 | 201 роли `PATIENT`/`DOCTOR`; 200 история; 403 чужим; 400 без `patientId`/пустой текст | `AsthmaApiTest.chat_patientAndDoctorExchangeMessages` |
| API-20 | Аналитика пациента | P1 | средние, `WORSENING`, `peakFlowZone=YELLOW`, `series` по порядку | `AsthmaApiTest.patientAnalytics_calculatesDynamicsAndZones` |
| API-21 | Аналитика врача только по прикреплённым | P1 | `patientsCount=1`, корректный риск/тренд/алерты; чужой врач 403 | `AsthmaApiTest.doctorAnalytics_showsOnlyAttachedPatients` |
| API-22 | Предварительный ИИ-план по критичной динамике | P1 | `PRELIMINARY`, `UNCONTROLLED`, дисклеймер, `requiresDoctorApproval=true` | `AsthmaApiTest.treatmentPlanPreview_buildsPreliminaryPlan` |
| API-23 | ИИ-план без измерений | P2 | 409 `INSUFFICIENT_DATA` | `AsthmaApiTest.treatmentPlanPreview_buildsPreliminaryPlan` |

## UI

| ID | Проверка | Приоритет | Ожидаемый результат | Автотест |
|---|---|---|---|---|
| UI-01 | Заполнить форму записи валидными данными | P1 | «Запись создана», строка в таблице | `AppointmentUiTest.bookAppointment_addsRowAndShowsSuccess` |
| UI-02 | Повторно записаться на тот же слот | P1 | «Слот уже занят», таблица не меняется | `AppointmentUiTest.duplicateSlot_showsError` |
| UI-03 | Отправить пустую форму записи | P2 | «Заполните все поля» | `AppointmentUiTest.emptyForm_showsValidationMessage` |
| UI-04 | Добавить нормальное измерение | P1 | «Измерение добавлено», строка в дневнике, аналитика пересчитана, тренд «Стабильно» | `AsthmaDashboardUiTest.addNormalMeasurement_updatesTableAndAnalytics` |
| UI-05 | Добавить критичное измерение и открыть кабинет врача | P1 | статус «Критично», алерт врачу, подтверждение обработки уменьшает счётчик до 0 | `AsthmaDashboardUiTest.criticalMeasurement_createsDoctorAlertAndAcknowledges` |
| UI-06 | Отправить сообщение в чат | P1 | сообщение появляется в чате, статус «Отправлено» | `AsthmaDashboardUiTest.sendChatMessage_appendsMessageAndShowsStatus` |
| UI-07 | Сформировать ИИ-план при критичном измерении | P1 | план предварительный, «Неконтролируемая», есть рекомендации и дисклеймер | `AsthmaDashboardUiTest.buildAiPlan_forCriticalMeasurement_showsPreliminaryPlan` |
| UI-08 | Открыть кабинет врача без критичных событий | P1 | два прикреплённых пациента (Иван Петров и Ольга Кузнецова), переключение пациента, средний SpO2 95.8%, тренд «Ухудшение», алертов 0 | `AsthmaDashboardUiTest.doctorAnalytics_showsAttachedPatientSummary` |
| UI-09 | Нижняя панель навигации в мобильной версии `/mobile`: вкладки пациента и врача | P1 | активная вкладка и соответствующий раздел меняются; у врача — «Пациенты»/«Уведомления» | `MobileAppUiTest.bottomNavigation_switchesPatientAndDoctorSections` |
| UI-10 | Критичное измерение в мобильной версии → бейдж и алерт врачу | P1 | статус «Критично», бейдж «1», алерт в «Уведомлениях», подтверждение обработки; в кабинете два пациента и переключение на Ольгу Кузнецову | `MobileAppUiTest.criticalMeasurement_showsBadgeAndAlert` |
| UI-11 | Вход с пустыми email и паролем | P1 | ошибка «Введите email и пароль», форма входа остаётся | `AuthUiTest.login_withEmptyFields_showsValidationError` |
| UI-12 | Вход с неверным паролем | P1 | ошибка «Неверный email или пароль», интерфейс не открывается | `AuthUiTest.login_withWrongPassword_showsError` |
| UI-13 | Вход пациента (веб) | P1 | открывается интерфейс пациента, подпись «Пациент»; выход возвращает форму входа | `AuthUiTest.login_asPatient_opensPatientInterface` |
| UI-14 | Вход врача (веб) | P1 | открывается кабинет врача, подпись «Врач», два пациента | `AuthUiTest.login_asDoctor_opensDoctorInterface` |
| UI-15 | Неверный пароль в мобильной версии | P1 | ошибка «Неверный email или пароль» | `MobileAuthUiTest.mobileLogin_withWrongPassword_showsError` |
| UI-16 | Вход пациента (мобильная версия) | P1 | подпись «Пациент», нижняя панель пациента, вкладка «Дневник» | `MobileAuthUiTest.mobileLogin_asPatient_opensPatientTab` |
| UI-17 | Вход врача (мобильная версия) | P1 | подпись «Врач», навигация врача, два прикреплённых пациента | `MobileAuthUiTest.mobileLogin_asDoctor_opensDoctorTab` |

## База данных

| ID | Проверка | Приоритет | Ожидаемый результат | Автотест |
|---|---|---|---|---|
| DB-01 | Вставка дубля `(doctor_id, slot)` | P1 | Ошибка уникального ограничения | `SqlChecksTest.uniqueConstraint_preventsDuplicateSlot` |
| DB-02 | Выборка `BOOKED`-записей врача за период | P2 | Только активные записи в диапазоне дат | `SqlChecksTest.selectBookedAppointments_returnsOnlyActiveInRange` |
| DB-03 | CHECK-ограничения показателей | P1 | SpO2 150 и симптомы 11 отклоняются; валидная запись сохраняется | `AsthmaSqlChecksTest.checkConstraints_rejectInvalidMeasurements` |
| DB-04 | Уникальность алерта и `risk_level='CRITICAL'` | P1 | Дубль `measurement_id` и `NORMAL`-алерт отклоняются | `AsthmaSqlChecksTest.alerts_requireCriticalAndUniqueMeasurement` |
| DB-05 | Необработанные алерты и последнее измерение | P2 | Запросы возвращают ожидаемые строки | `AsthmaSqlChecksTest.queries_returnUnacknowledgedAlertsAndLatestMeasurement` |

## Чек-лист ручной проверки (Postman / UI)

- [ ] Health-check возвращает 200.
- [ ] Логин пациента и врача сохраняет токены; роли и `doctorId` корректны.
- [ ] Логин с неверным паролем — 401.
- [ ] Создание записи — 201; повторный слот — 409; удаление — 204; повторный `GET` — 404.
- [ ] Чат: сообщение пациента и ответ врача отображаются в истории.
- [ ] Измерения: нормальное — `NORMAL` без алерта; критичное — `CRITICAL` с алертом; SpO2 150 — 400.
- [ ] История измерений фильтруется по датам и лимиту.
- [ ] Аналитика пациента: средние, тренд, зона ПСВ, серия.
- [ ] Алерт виден прикреплённому врачу и не виден второму врачу; подтверждение работает.
- [ ] Аналитика врача содержит только его пациента.
- [ ] ИИ-план: статус `PRELIMINARY`, дисклеймер «не является медицинским назначением», есть рекомендации.
- [ ] UI: дневник, аналитика, чат, кабинет врача, алерты и форма записи работают.
