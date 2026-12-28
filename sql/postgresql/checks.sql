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

-- 5. Критичные измерения пациента за период (для проверки алертов)
SELECT m.id, m.patient_id, m.measured_at, m.spo2, m.heart_rate,
       m.respiratory_rate, m.peak_flow, m.symptom_score, m.risk_level
FROM asthma_measurements m
WHERE m.patient_id = :patient_id
  AND m.risk_level = 'CRITICAL'
  AND m.measured_at >= now() - interval '7 days'
ORDER BY m.measured_at DESC;

-- 6. Необработанные уведомления врача (ожидается сверка с API /alerts)
SELECT a.id, a.patient_id, p.full_name, a.measurement_id, a.message,
       a.created_at
FROM doctor_alerts a
JOIN patient_profiles p ON p.id = a.patient_id
WHERE a.doctor_id = :doctor_id
  AND a.acknowledged = FALSE
ORDER BY a.created_at DESC;

-- 7. Последнее измерение по каждому прикреплённому пациенту врача
SELECT patient_id, measured_at, spo2, heart_rate, respiratory_rate,
       peak_flow, symptom_score, risk_level
FROM (
    SELECT m.*,
           ROW_NUMBER() OVER (
               PARTITION BY m.patient_id
               ORDER BY m.measured_at DESC, m.id DESC
           ) AS rn
    FROM asthma_measurements m
    JOIN patient_profiles p ON p.id = m.patient_id
    WHERE p.doctor_id = :doctor_id
) latest
WHERE rn = 1
ORDER BY patient_id;

-- 8. Динамика ПСВ: первое и последнее измерение пациента за период
WITH ordered AS (
    SELECT m.*,
           FIRST_VALUE(peak_flow) OVER (
               PARTITION BY patient_id ORDER BY measured_at, id
           ) AS first_peak_flow,
           LAST_VALUE(peak_flow) OVER (
               PARTITION BY patient_id
               ORDER BY measured_at, id
               ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING
           ) AS last_peak_flow
    FROM asthma_measurements m
    WHERE m.patient_id = :patient_id
)
SELECT DISTINCT patient_id, first_peak_flow, last_peak_flow,
       ROUND((last_peak_flow - first_peak_flow) * 100.0
             / NULLIF(first_peak_flow, 0), 1) AS peak_flow_percent_change
FROM ordered;
