CREATE TABLE IF NOT EXISTS healthcare_professionals (
    id INTEGER PRIMARY KEY CHECK (id > 0),
    title TEXT,
    first_name TEXT NOT NULL,
    last_name TEXT NOT NULL,
    license_number TEXT,
    profession_type TEXT
);

CREATE TABLE IF NOT EXISTS medical_specialties (
    name_key TEXT PRIMARY KEY NOT NULL,
    name TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS professional_specialties (
    professional_id INTEGER NOT NULL REFERENCES healthcare_professionals(id),
    specialty_key TEXT NOT NULL REFERENCES medical_specialties(name_key),
    position INTEGER NOT NULL CHECK (position >= 0),
    PRIMARY KEY (professional_id, specialty_key),
    UNIQUE (professional_id, position)
);

CREATE TABLE IF NOT EXISTS clinic_locations (
    name_key TEXT PRIMARY KEY NOT NULL,
    name TEXT NOT NULL,
    address TEXT,
    phone TEXT
);

CREATE TABLE IF NOT EXISTS patients (
    patient_number INTEGER PRIMARY KEY CHECK (patient_number > 0),
    first_name TEXT NOT NULL,
    last_name TEXT NOT NULL,
    phone TEXT,
    date_of_birth TEXT
);

CREATE TABLE IF NOT EXISTS patient_insurances (
    patient_number INTEGER NOT NULL REFERENCES patients(patient_number),
    position INTEGER NOT NULL CHECK (position >= 0),
    type TEXT NOT NULL CHECK (type IN ('RAMQ', 'PRIVATE')),
    number TEXT,
    provider TEXT,
    PRIMARY KEY (patient_number, position),
    CHECK (type <> 'RAMQ' OR (number IS NOT NULL AND length(trim(number)) > 0)),
    CHECK (type <> 'PRIVATE' OR (provider IS NOT NULL AND length(trim(provider)) > 0))
);

CREATE TABLE IF NOT EXISTS time_slots (
    id INTEGER PRIMARY KEY CHECK (id > 0),
    professional_id INTEGER NOT NULL REFERENCES healthcare_professionals(id),
    location_key TEXT NOT NULL REFERENCES clinic_locations(name_key),
    slot_date TEXT NOT NULL,
    start_nanos INTEGER NOT NULL CHECK (start_nanos >= 0),
    end_nanos INTEGER NOT NULL CHECK (end_nanos < 86400000000000),
    CHECK (start_nanos < end_nanos),
    UNIQUE (professional_id, slot_date, start_nanos, end_nanos)
);

CREATE TABLE IF NOT EXISTS appointments (
    id INTEGER PRIMARY KEY CHECK (id > 0),
    patient_number INTEGER NOT NULL REFERENCES patients(patient_number),
    slot_id INTEGER NOT NULL REFERENCES time_slots(id),
    status TEXT NOT NULL CHECK (status IN ('BOOKED', 'ARRIVED', 'COMPLETED', 'CANCELLED')),
    arrival_time TEXT,
    referral_type TEXT NOT NULL DEFAULT 'NONE' CHECK (referral_type IN ('NONE', 'SPECIALIST_REFERRAL')),
    additional_notes TEXT,
    CHECK (status <> 'ARRIVED' OR arrival_time IS NOT NULL)
);

CREATE UNIQUE INDEX IF NOT EXISTS one_occupant_per_slot
    ON appointments(slot_id) WHERE status <> 'CANCELLED';

CREATE TABLE IF NOT EXISTS waitlist_patient_info (
    patient_number INTEGER NOT NULL REFERENCES patients(patient_number),
    referral_type TEXT NOT NULL,
    description TEXT NOT NULL,
    PRIMARY KEY (patient_number, referral_type, description)
);

CREATE TABLE IF NOT EXISTS activity_records (
    position INTEGER PRIMARY KEY CHECK (position >= 0),
    recorded_at TEXT NOT NULL,
    action TEXT NOT NULL,
    performed_by TEXT NOT NULL,
    patient_number INTEGER REFERENCES patients(patient_number)
);
