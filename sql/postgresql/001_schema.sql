-- Демо-схема для PostgreSQL (синтетические данные, без данных работодателей)

CREATE TABLE IF NOT EXISTS doctors (
    id          VARCHAR(64) PRIMARY KEY,
    full_name   VARCHAR(200) NOT NULL,
    specialty   VARCHAR(200) NOT NULL
);

CREATE TABLE IF NOT EXISTS patients (
    id          BIGSERIAL PRIMARY KEY,
    full_name   VARCHAR(200) NOT NULL,
    email       VARCHAR(200) NOT NULL UNIQUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS appointments (
    id           BIGSERIAL PRIMARY KEY,
    doctor_id    VARCHAR(64) NOT NULL REFERENCES doctors(id),
    patient_id   BIGINT REFERENCES patients(id),
    slot         TIMESTAMPTZ NOT NULL,
    patient_name VARCHAR(200) NOT NULL,
    patient_email VARCHAR(200) NOT NULL,
    status       VARCHAR(16) NOT NULL DEFAULT 'BOOKED'
                 CHECK (status IN ('BOOKED', 'CANCELLED', 'COMPLETED')),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_appointments_doctor_slot UNIQUE (doctor_id, slot)
);

CREATE INDEX IF NOT EXISTS ix_appointments_doctor_slot
    ON appointments (doctor_id, slot);

CREATE INDEX IF NOT EXISTS ix_appointments_status_created
    ON appointments (status, created_at);

CREATE TABLE IF NOT EXISTS patient_profiles (
    id                       VARCHAR(64) PRIMARY KEY,
    full_name                VARCHAR(200) NOT NULL,
    email                    VARCHAR(200) NOT NULL UNIQUE,
    doctor_id                VARCHAR(64) NOT NULL REFERENCES doctors(id),
    personal_best_peak_flow  INT NOT NULL CHECK (personal_best_peak_flow > 0),
    controller_therapy       VARCHAR(200) NOT NULL,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS asthma_measurements (
    id                          BIGSERIAL PRIMARY KEY,
    patient_id                  VARCHAR(64) NOT NULL REFERENCES patient_profiles(id),
    measured_at                 TIMESTAMPTZ NOT NULL,
    spo2                        INT NOT NULL CHECK (spo2 BETWEEN 70 AND 100),
    heart_rate                  INT NOT NULL CHECK (heart_rate BETWEEN 30 AND 220),
    respiratory_rate            INT NOT NULL CHECK (respiratory_rate BETWEEN 5 AND 60),
    peak_flow                   INT NOT NULL CHECK (peak_flow BETWEEN 50 AND 800),
    symptom_score               INT NOT NULL CHECK (symptom_score BETWEEN 0 AND 10),
    note                        VARCHAR(500) NOT NULL DEFAULT '',
    risk_level                  VARCHAR(16) NOT NULL
                                CHECK (risk_level IN ('NORMAL', 'WARNING', 'CRITICAL')),
    peak_flow_percent_of_best   NUMERIC(5,1) NOT NULL,
    created_at                  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS ix_asthma_measurements_patient_time
    ON asthma_measurements (patient_id, measured_at DESC);

CREATE TABLE IF NOT EXISTS doctor_alerts (
    id               BIGSERIAL PRIMARY KEY,
    doctor_id        VARCHAR(64) NOT NULL REFERENCES doctors(id),
    patient_id       VARCHAR(64) NOT NULL REFERENCES patient_profiles(id),
    measurement_id   BIGINT NOT NULL UNIQUE REFERENCES asthma_measurements(id),
    risk_level       VARCHAR(16) NOT NULL CHECK (risk_level = 'CRITICAL'),
    message          VARCHAR(1000) NOT NULL,
    acknowledged     BOOLEAN NOT NULL DEFAULT FALSE,
    acknowledged_at  TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS ix_doctor_alerts_doctor_ack
    ON doctor_alerts (doctor_id, acknowledged, created_at DESC);

CREATE TABLE IF NOT EXISTS chat_messages (
    id           BIGSERIAL PRIMARY KEY,
    doctor_id    VARCHAR(64) NOT NULL REFERENCES doctors(id),
    patient_id   VARCHAR(64) NOT NULL REFERENCES patient_profiles(id),
    sender_role  VARCHAR(16) NOT NULL CHECK (sender_role IN ('PATIENT', 'DOCTOR')),
    sender_id    VARCHAR(64) NOT NULL,
    text         VARCHAR(1000) NOT NULL,
    sent_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS ix_chat_messages_patient_doctor_time
    ON chat_messages (patient_id, doctor_id, sent_at);
