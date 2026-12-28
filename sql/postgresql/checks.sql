-- Проверочные запросы для сверки данных после API-операций (PostgreSQL)

-- 1. Дубли активных записей на один слот врача (ожидается 0 строк)
SELECT doctor_id, slot, COUNT(*) AS duplicates
FROM appointments
WHERE status = 'BOOKED'
GROUP BY doctor_id, slot
HAVING COUNT(*) > 1;

-- 2. Записи пациента за последние 24 часа (сверка с ответом API)
SELECT id, doctor_id, slot, status, created_at
FROM appointments
WHERE patient_email = :patient_email
  AND created_at >= now() - interval '24 hours'
ORDER BY created_at DESC;

-- 3. Количество активных записей врача на дату
SELECT doctor_id, COUNT(*) AS booked_count
FROM appointments
WHERE status = 'BOOKED'
  AND slot >= :day_start
  AND slot < :day_start + interval '1 day'
GROUP BY doctor_id
ORDER BY doctor_id;

-- 4. Рассогласование: запись есть в API-выгрузке, но отсутствует в БД
-- (сравнение выполняется на стороне теста по id/doctor_id/slot)
SELECT id, doctor_id, slot, patient_email, status, updated_at
FROM appointments
WHERE id = :appointment_id;
