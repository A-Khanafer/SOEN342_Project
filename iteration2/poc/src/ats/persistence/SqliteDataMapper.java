package ats.persistence;

import ats.domain.ActivityRecord;
import ats.domain.Appointment;
import ats.domain.AppointmentStatus;
import ats.domain.ClinicLocation;
import ats.domain.HealthcareProfessional;
import ats.domain.Insurance;
import ats.domain.InsuranceType;
import ats.domain.MedSpecialty;
import ats.domain.Patient;
import ats.domain.ReferralType;
import ats.domain.SlotStatus;
import ats.domain.TimeSlot;
import ats.io.CsvImportExport;
import ats.io.WaitlistPatientInfo;
import ats.service.ActivityLog;
import ats.service.AvailabilityService;
import ats.service.ProfessionalRegistry;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAccessor;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Maps the console's shared objects to SQLite at the boundaries of its system operations. */
public final class SqliteDataMapper {
    private final SqliteDatabase database;

    public SqliteDataMapper(Path file) {
        database = new SqliteDatabase(file);
    }

    /** Populate the empty collections shared by the console, registries and CSV importer. */
    public void load(ProfessionalRegistry professionals, AvailabilityService availability,
                     List<Patient> patients, List<Appointment> appointments,
                     CsvImportExport csv, ActivityLog activityLog) throws IOException {
        try {
            database.initialize();
            try (Connection connection = database.open()) {
                connection.setAutoCommit(false);
                Map<Integer, HealthcareProfessional> professionalsById = loadProfessionals(connection);
                Map<String, ClinicLocation> locations = loadLocations(connection);
                Map<Integer, Patient> patientsById = loadPatients(connection);
                Map<Integer, TimeSlot> slots = loadSlots(connection, professionalsById, locations);
                professionalsById.values().forEach(professionals::add);
                patients.addAll(patientsById.values());
                slots.values().forEach(availability::addSlot);
                loadAppointments(connection, patientsById, slots, appointments);
                loadWaitlist(connection, patientsById, csv);
                loadActivity(connection, patientsById, activityLog);
                connection.commit();
            }
        } catch (SQLException | RuntimeException e) {
            throw new IOException("Could not load SQLite data: " + e.getMessage(), e);
        }
    }

    /** Save a successful operation, including all of its related changes, in a single transaction. */
    public void save(ProfessionalRegistry professionals, AvailabilityService availability,
                     CsvImportExport csv, ActivityLog activityLog) throws IOException {
        try (Connection connection = database.open()) {
            connection.setAutoCommit(false);
            try {
                saveProfessionals(connection, professionals.getAll());
                savePatients(connection, csv.getPatients());
                saveSlots(connection, availability.getAllSlots());
                saveAppointments(connection, csv.getAppointments());
                saveWaitlist(connection, csv.getWaitlistPatientInfo());
                saveActivity(connection, activityLog.getAll());
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                SqliteDatabase.rollback(connection, e);
                throw e;
            }
        } catch (SQLException | RuntimeException e) {
            throw new IOException("Could not save SQLite data: " + e.getMessage(), e);
        }
    }

    private static Map<Integer, HealthcareProfessional> loadProfessionals(Connection connection) throws SQLException {
        Map<Integer, HealthcareProfessional> professionals = new LinkedHashMap<>();
        try (PreparedStatement query = connection.prepareStatement(
                "SELECT * FROM healthcare_professionals ORDER BY id");
             ResultSet rows = query.executeQuery()) {
            while (rows.next()) {
                int id = rows.getInt("id");
                professionals.put(id, HealthcareProfessional.restore(id, rows.getString("title"),
                        rows.getString("first_name"), rows.getString("last_name"),
                        rows.getString("license_number"), rows.getString("profession_type")));
            }
        }
        Map<String, MedSpecialty> specialties = new LinkedHashMap<>();
        try (PreparedStatement query = connection.prepareStatement("SELECT * FROM medical_specialties");
             ResultSet rows = query.executeQuery()) {
            while (rows.next()) {
                specialties.put(rows.getString("name_key"), new MedSpecialty(rows.getString("name")));
            }
        }
        try (PreparedStatement query = connection.prepareStatement(
                "SELECT * FROM professional_specialties ORDER BY professional_id, position");
             ResultSet rows = query.executeQuery()) {
            while (rows.next()) {
                professionals.get(rows.getInt("professional_id"))
                        .addSpecialty(specialties.get(rows.getString("specialty_key")));
            }
        }
        return professionals;
    }

    private static Map<String, ClinicLocation> loadLocations(Connection connection) throws SQLException {
        Map<String, ClinicLocation> locations = new LinkedHashMap<>();
        try (PreparedStatement query = connection.prepareStatement("SELECT * FROM clinic_locations");
             ResultSet rows = query.executeQuery()) {
            while (rows.next()) {
                locations.put(rows.getString("name_key"), new ClinicLocation(rows.getString("name"),
                        rows.getString("address"), rows.getString("phone")));
            }
        }
        return locations;
    }

    private static Map<Integer, Patient> loadPatients(Connection connection) throws SQLException {
        Map<Integer, Patient> patients = new LinkedHashMap<>();
        try (PreparedStatement query = connection.prepareStatement("SELECT * FROM patients ORDER BY patient_number");
             ResultSet rows = query.executeQuery()) {
            while (rows.next()) {
                int number = rows.getInt("patient_number");
                String birthDate = rows.getString("date_of_birth");
                patients.put(number, Patient.restore(number, rows.getString("first_name"),
                        rows.getString("last_name"), rows.getString("phone"),
                        birthDate == null ? null : LocalDate.parse(birthDate)));
            }
        }
        try (PreparedStatement query = connection.prepareStatement(
                "SELECT * FROM patient_insurances ORDER BY patient_number, position");
             ResultSet rows = query.executeQuery()) {
            while (rows.next()) {
                patients.get(rows.getInt("patient_number")).addInsurance(
                        new Insurance(InsuranceType.valueOf(rows.getString("type")),
                                rows.getString("number"), rows.getString("provider")));
            }
        }
        return patients;
    }

    private static Map<Integer, TimeSlot> loadSlots(Connection connection,
            Map<Integer, HealthcareProfessional> professionals, Map<String, ClinicLocation> locations) throws SQLException {
        Map<Integer, TimeSlot> slots = new LinkedHashMap<>();
        try (PreparedStatement query = connection.prepareStatement("""
                SELECT time_slots.*, EXISTS (
                    SELECT 1 FROM appointments
                    WHERE slot_id = time_slots.id AND status <> 'CANCELLED'
                ) AS occupied
                FROM time_slots ORDER BY id
                """); ResultSet rows = query.executeQuery()) {
            while (rows.next()) {
                int id = rows.getInt("id");
                SlotStatus status = rows.getBoolean("occupied") ? SlotStatus.BOOKED : SlotStatus.OPEN;
                slots.put(id, TimeSlot.restore(id, professionals.get(rows.getInt("professional_id")),
                        locations.get(rows.getString("location_key")), LocalDate.parse(rows.getString("slot_date")),
                        LocalTime.ofNanoOfDay(rows.getLong("start_nanos")),
                        LocalTime.ofNanoOfDay(rows.getLong("end_nanos")), status));
            }
        }
        return slots;
    }

    private static void loadAppointments(Connection connection, Map<Integer, Patient> patients,
                                         Map<Integer, TimeSlot> slots, List<Appointment> appointments) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement("SELECT * FROM appointments ORDER BY id");
             ResultSet rows = query.executeQuery()) {
            while (rows.next()) {
                String arrival = rows.getString("arrival_time");
                appointments.add(Appointment.restore(rows.getInt("id"), patients.get(rows.getInt("patient_number")),
                        slots.get(rows.getInt("slot_id")), AppointmentStatus.valueOf(rows.getString("status")),
                        arrival == null ? null : LocalDateTime.parse(arrival),
                        ReferralType.valueOf(rows.getString("referral_type")), rows.getString("additional_notes")));
            }
        }
    }

    private static void loadWaitlist(Connection connection, Map<Integer, Patient> patients, CsvImportExport csv)
            throws SQLException {
        try (PreparedStatement query = connection.prepareStatement("SELECT * FROM waitlist_patient_info ORDER BY rowid");
             ResultSet rows = query.executeQuery()) {
            while (rows.next()) {
                csv.addWaitlistPatientInfo(patients.get(rows.getInt("patient_number")),
                        rows.getString("referral_type"), rows.getString("description"));
            }
        }
    }

    private static void loadActivity(Connection connection, Map<Integer, Patient> patients, ActivityLog log)
            throws SQLException {
        try (PreparedStatement query = connection.prepareStatement("SELECT * FROM activity_records ORDER BY position");
             ResultSet rows = query.executeQuery()) {
            while (rows.next()) {
                int patientNumber = rows.getInt("patient_number");
                Patient patient = rows.wasNull() ? null : patients.get(patientNumber);
                log.add(new ActivityRecord(LocalDateTime.parse(rows.getString("recorded_at")),
                        rows.getString("action"), rows.getString("performed_by"), patient));
            }
        }
    }

    private static void saveProfessionals(Connection connection, List<HealthcareProfessional> professionals)
            throws SQLException {
        try (PreparedStatement person = connection.prepareStatement("""
                INSERT INTO healthcare_professionals (id, title, first_name, last_name, license_number, profession_type)
                VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT (id) DO NOTHING
                """);
             PreparedStatement specialty = connection.prepareStatement("""
                INSERT INTO medical_specialties (name_key, name) VALUES (?, ?)
                ON CONFLICT (name_key) DO NOTHING
                """);
             PreparedStatement link = connection.prepareStatement("""
                INSERT INTO professional_specialties (professional_id, specialty_key, position) VALUES (?, ?, ?)
                ON CONFLICT (professional_id, specialty_key) DO NOTHING
                """)) {
            for (HealthcareProfessional professional : professionals) {
                int id = professional.getID();
                queue(person, id, professional.getTitle(), professional.getfName(), professional.getlName(),
                        professional.getLNumber(), professional.getPType());
                List<MedSpecialty> specialties = professional.getSpecialties();
                for (int i = 0; i < specialties.size(); i++) {
                    String name = specialties.get(i).getName();
                    String key = nameKey(name);
                    queue(specialty, key, name);
                    queue(link, id, key, i);
                }
            }
            person.executeBatch();
            specialty.executeBatch();
            link.executeBatch();
        }
    }

    private static void savePatients(Connection connection, List<Patient> patients) throws SQLException {
        try (PreparedStatement person = connection.prepareStatement("""
                INSERT INTO patients (patient_number, first_name, last_name, phone, date_of_birth)
                VALUES (?, ?, ?, ?, ?) ON CONFLICT (patient_number) DO NOTHING
                """);
             PreparedStatement coverage = connection.prepareStatement("""
                INSERT INTO patient_insurances (patient_number, position, type, number, provider)
                VALUES (?, ?, ?, ?, ?) ON CONFLICT (patient_number, position) DO NOTHING
                """)) {
            for (Patient patient : patients) {
                int number = patient.getPatientNumber();
                queue(person, number, patient.getFirstName(), patient.getLastName(),
                        patient.getPhone(), dateText(patient.getDateOfBirth()));
                List<Insurance> insurances = patient.getInsurances();
                for (int i = 0; i < insurances.size(); i++) {
                    Insurance insurance = insurances.get(i);
                    queue(coverage, number, i, insurance.getType().name(), insurance.getNumber(), insurance.getProvider());
                }
            }
            person.executeBatch();
            coverage.executeBatch();
        }
    }

    private static void saveSlots(Connection connection, List<TimeSlot> slots) throws SQLException {
        try (PreparedStatement clinic = connection.prepareStatement("""
                INSERT INTO clinic_locations (name_key, name, address, phone) VALUES (?, ?, ?, ?)
                ON CONFLICT (name_key) DO NOTHING
                """);
             PreparedStatement slot = connection.prepareStatement("""
                INSERT INTO time_slots (id, professional_id, location_key, slot_date, start_nanos, end_nanos)
                VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT (id) DO NOTHING
                """)) {
            Set<String> locations = new HashSet<>();
            for (TimeSlot time : slots) {
                ClinicLocation location = time.getLocation();
                String key = nameKey(location.getName());
                if (locations.add(key)) {
                    queue(clinic, key, location.getName(), location.getAddress(), location.getPhone());
                }
                queue(slot, time.getId(), time.getProfessional().getID(), key, time.getDate().toString(),
                        time.getStartTime().toNanoOfDay(), time.getEndTime().toNanoOfDay());
            }
            clinic.executeBatch();
            slot.executeBatch();
        }
    }

    private static void saveAppointments(Connection connection, List<Appointment> appointments) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO appointments (id, patient_number, slot_id, status, arrival_time, referral_type, additional_notes)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (id) DO UPDATE SET status = excluded.status, arrival_time = excluded.arrival_time,
                    additional_notes = excluded.additional_notes
                WHERE appointments.status IS NOT excluded.status
                   OR appointments.arrival_time IS NOT excluded.arrival_time
                   OR appointments.additional_notes IS NOT excluded.additional_notes
                """)) {
            // Free cancelled slots in the index before writing any replacement bookings.
            for (Appointment appointment : appointments) {
                if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
                    queueAppointment(statement, appointment);
                }
            }
            for (Appointment appointment : appointments) {
                if (appointment.getStatus() != AppointmentStatus.CANCELLED) {
                    queueAppointment(statement, appointment);
                }
            }
            statement.executeBatch();
        }
    }

    private static void queueAppointment(PreparedStatement statement, Appointment appointment) throws SQLException {
        queue(statement, appointment.getId(), appointment.getPatient().getPatientNumber(),
                appointment.getSlot().getId(), appointment.getStatus().name(), dateText(appointment.getArrivalTime()),
                appointment.getReferralType().name(), appointment.getAdditionalNotes());
    }

    private static void saveWaitlist(Connection connection, List<WaitlistPatientInfo> waitlist) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO waitlist_patient_info (patient_number, referral_type, description) VALUES (?, ?, ?)
                ON CONFLICT (patient_number, referral_type, description) DO NOTHING
                """)) {
            for (WaitlistPatientInfo info : waitlist) {
                queue(statement, info.getPatient().getPatientNumber(), info.getReferralType(), info.getDescription());
            }
            statement.executeBatch();
        }
    }

    private static void saveActivity(Connection connection, List<ActivityRecord> activity) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO activity_records (position, recorded_at, action, performed_by, patient_number)
                VALUES (?, ?, ?, ?, ?) ON CONFLICT (position) DO NOTHING
                """)) {
            for (int i = 0; i < activity.size(); i++) {
                ActivityRecord record = activity.get(i);
                Patient patient = record.getPatient();
                queue(statement, i, dateText(record.getTimestamp()), record.getAction(), record.getPerformedBy(),
                        patient == null ? null : patient.getPatientNumber());
            }
            statement.executeBatch();
        }
    }

    private static void queue(PreparedStatement statement, Object... values) throws SQLException {
        for (int i = 0; i < values.length; i++) {
            statement.setObject(i + 1, values[i]);
        }
        statement.addBatch();
    }

    private static String dateText(TemporalAccessor time) {
        return time == null ? null : time.toString();
    }

    private static String nameKey(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
