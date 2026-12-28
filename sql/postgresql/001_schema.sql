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
