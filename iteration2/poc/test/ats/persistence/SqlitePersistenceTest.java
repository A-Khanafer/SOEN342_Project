package ats.persistence;

import ats.domain.Appointment;
import ats.domain.AppointmentStatus;
import ats.domain.ClinicLocation;
import ats.domain.HealthcareProfessional;
import ats.domain.Insurance;
import ats.domain.InsuranceType;
import ats.domain.MedSpecialty;
import ats.domain.Patient;
import ats.domain.ReferralType;
import ats.domain.TimeSlot;
import ats.io.CsvImportExport;
import ats.service.ActivityLog;
import ats.service.AppointmentRegistry;
import ats.service.AvailabilityService;
import ats.service.BookingController;
import ats.service.OverlappingAppointmentException;
import ats.service.PatientRegistry;
import ats.service.ProfessionalRegistry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class SqlitePersistenceTest {
    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("ats-persistence-");
        try {
            mapperRoundTrip(directory.resolve("mapper.sqlite"));
            consoleRestarts(directory.resolve("console test.sqlite"));
            csvRestarts(directory);
            oldDatabaseGetsNewColumns(directory.resolve("old.sqlite"));
        } finally {
            try (var paths = Files.walk(directory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
        System.out.println("SqlitePersistenceTest passed.");
    }

    private static void mapperRoundTrip(Path file) throws Exception {
        State initial = new State(file);
        check(Files.isRegularFile(file) && initial.patients.isEmpty(), "initialize an empty database");
        HealthcareProfessional doctor = new HealthcareProfessional("Dr.", "Éva", "Example", "TEST-1", "Physician");
        HealthcareProfessional other = new HealthcareProfessional("Dr.", "Noah", "Example", null, "Physician");
        doctor.addSpecialty(new MedSpecialty("Cardiology"));
        doctor.addSpecialty(new MedSpecialty("Family Medicine"));
        other.addSpecialty(new MedSpecialty("cardiology"));
        initial.professionals.add(doctor);
        initial.professionals.add(other);
        ClinicLocation location = new ClinicLocation("Test Clinic", "1 Example Street", "514-555-0101");
        LocalDate date = LocalDate.of(2027, 1, 4);
        LocalTime start = LocalTime.of(9, 0, 0, 987_654_321);
        TimeSlot first = new TimeSlot(doctor, location, date, start, start.plusMinutes(30));
        TimeSlot next = new TimeSlot(doctor, location, date, first.getEndTime(), start.plusHours(1));
        TimeSlot overlapping = new TimeSlot(other, location, date, start, start.plusMinutes(30));
        initial.availability.addSlot(first);
        initial.availability.addSlot(next);
        initial.availability.addSlot(overlapping);
        Patient patient = initial.booking.registerPatient("Jo", "Example", LocalDate.of(1990, 4, 5),
                "514-555-0102", new Insurance(InsuranceType.RAMQ, "DEMO-RAMQ", "RAMQ"));
        patient.addInsurance(new Insurance(InsuranceType.PRIVATE, null, "Test Insurance"));
        Appointment booked = initial.booking.bookTimeSlot(first, ReferralType.SPECIALIST_REFERRAL);
        initial.booking.startBooking(Integer.toString(patient.getPatientNumber()));
        try {
            initial.booking.bookTimeSlot(overlapping, ReferralType.NONE);
            throw new AssertionError("a patient could book overlapping appointments");
        } catch (OverlappingAppointmentException expected) {
            check(overlapping.isOpen(), "a rejected booking leaves the slot open");
        }
        Appointment arrived = initial.booking.bookTimeSlot(next, ReferralType.NONE);
        arrived.registerArrival();
        LocalDateTime arrivalTime = arrived.getArrivalTime();
        initial.csv.addWaitlistPatientInfo(patient, "Test referral type", "Test description");
        initial.log.record("test staff", "system message", null);
        initial.save();
        initial.save();
        check(count(file, "patients") == 1 && count(file, "medical_specialties") == 2
                && count(file, "professional_specialties") == 3, "stable keys prevent duplicate rows");
        check(count(file, "clinic_locations") == 1 && count(file, "time_slots") == 3
                && count(file, "appointments") == 2 && count(file, "activity_records") == 4, "idempotent save");

        State restored = new State(file);
        Patient restoredPatient = restored.patientRegistry.findByKey(Integer.toString(patient.getPatientNumber())).get(0);
        TimeSlot restoredFirst = restored.availability.getAllSlots().get(0);
        HealthcareProfessional restoredDoctor = restored.professionals.find("Éva", "Example");
        Appointment restoredBooking = restored.appointments.get(0);
        Appointment restoredArrival = restored.appointments.get(1);
        check(restoredDoctor.getID() == doctor.getID() && "TEST-1".equals(restoredDoctor.getLNumber()),
                "restore professional identity and licence");
        check(restoredDoctor.getSpecialties().size() == 2
                && restoredDoctor.getSpecialties().get(0)
                   == restored.professionals.find("Noah", "Example").getSpecialties().get(0),
                "restore specialty order and shared references");
        check(restoredFirst.getId() == first.getId() && restoredFirst.getProfessional() == restoredDoctor
                && restoredFirst.getStartTime().equals(start) && !restoredFirst.isOpen(),
                "restore precise timing, occupancy and professional");
        check(restoredFirst.getLocation() == restored.availability.getAllSlots().get(1).getLocation()
                && restoredFirst.getLocation().getAddress().equals(location.getAddress())
                && restoredFirst.getLocation().getPhone().equals(location.getPhone()), "restore a shared clinic");
        check(restoredPatient.getDateOfBirth().equals(patient.getDateOfBirth())
                && "DEMO-RAMQ".equals(restoredPatient.getRamqNumber())
                && restoredPatient.getInsurances().get(1).getNumber() == null
                && restoredPatient.getInsurances().get(1).getProvider().equals("Test Insurance"),
                "restore patient and both types of insurance");
        check(restoredBooking.getId() == booked.getId() && restoredBooking.getSlot() == restoredFirst
                && restoredBooking.getPatient() == restoredPatient && restoredBooking.getStatus() == AppointmentStatus.BOOKED,
                "restore booking with shared patient and slot");
        check(restoredBooking.getReferralType() == ReferralType.SPECIALIST_REFERRAL
                && restoredArrival.getReferralType() == ReferralType.NONE
                && restoredBooking.getAdditionalNotes() == null, "restore the referral type");
        check(restoredArrival.getStatus() == AppointmentStatus.ARRIVED && arrivalTime.equals(restoredArrival.getArrivalTime()),
                "restore the exact arrival timestamp");
        check(restored.csv.getWaitlistPatientInfo().get(0).getPatient() == restoredPatient
                && restored.csv.getWaitlistPatientInfo().get(0).getDescription().equals("Test description"),
                "restore waitlist information with shared patient");
        check(restored.log.getAll().get(0).getPatient() == restoredPatient
                && restored.log.getAll().get(3).getPatient() == null, "restore log with optional shared patient");

        rejectSql(file, "INSERT INTO appointments (id, patient_number, slot_id, status, arrival_time) VALUES (1000, " + patient.getPatientNumber() + ", "
                + first.getId() + ", 'BOOKED', NULL)");
        rejectSql(file, "INSERT INTO waitlist_patient_info VALUES (1000, 'unknown', 'unknown')");
        check(queryInt(file, "SELECT COUNT(*) FROM pragma_foreign_key_check") == 0, "foreign key integrity");

        restoredBooking.cancel();
        restored.appointments.set(1, Appointment.restore(restoredArrival.getId(), restoredPatient,
                restoredArrival.getSlot(), AppointmentStatus.COMPLETED, arrivalTime, ReferralType.NONE,
                "Paid at the desk; see again in 2 weeks"));
        restored.booking.startBooking(Integer.toString(restoredPatient.getPatientNumber()));
        Appointment replacement = restored.booking.bookTimeSlot(restoredFirst, ReferralType.NONE);
        restored.save();
        State afterRebooking = new State(file);
        check(afterRebooking.appointments.get(0).getStatus() == AppointmentStatus.CANCELLED
                && afterRebooking.appointments.get(1).getStatus() == AppointmentStatus.COMPLETED
                && afterRebooking.appointments.get(2).getId() == replacement.getId()
                && afterRebooking.appointments.get(0).getSlot() == afterRebooking.appointments.get(2).getSlot()
                && !afterRebooking.appointments.get(2).getSlot().isOpen(), "restore history alongside the replacement");
        check("Paid at the desk; see again in 2 weeks".equals(afterRebooking.appointments.get(1).getAdditionalNotes()),
                "restore the additional notes of a closed appointment");

        afterRebooking.patients.add(new Patient("Must", "Rollback", "514-555-0198", null));
        afterRebooking.log.record("test staff", "bad reference", new Patient("Orphan", "Example", null, null));
        try {
            afterRebooking.save();
            throw new AssertionError("saving a dangling activity record succeeded");
        } catch (IOException expected) {
            check(expected.getCause() instanceof SQLException, "rollback is triggered by a database error");
        }
        State afterFailure = new State(file);
        check(afterFailure.patients.size() == 1 && afterFailure.appointments.size() == 3
                && afterFailure.log.getAll().size() == 5, "roll back earlier writes and retain previous commits");
    }

    private static void consoleRestarts(Path file) throws Exception {
        String changed = console(file,
                "1", "new", "Dr.", "Ada", "Example", "Cardiology", "", "2027-01-04", "2027-01-04", "1", "09:00", "10:00", "30",
                "4", "Alex", "Sample", "2000-01-02", "514-555-0100", "2", "Demo Plan", "",
                "3", "1", "", "", "", "", "1", "", "0");
        check(changed.contains("2 time slot(s) created") && changed.contains("Registered: #1 Alex Sample")
                && changed.contains("Booked:"), changed);

        String cancelled = console(file, "5", "1", "6", "1", "1",
                "4", "Taylor", "Sample", "2001-06-01", "514-555-0130", "",
                "1", "new", "Dr.", "Ari", "Sample", "", "", "2027-01-05", "2027-01-05", "1", "13:00", "13:30", "30",
                "0");
        check(cancelled.contains("BOOKED | patient #1 Alex Sample")
                && cancelled.contains("Cancelled. The time slot is open again.")
                && cancelled.contains("Registered: #2 Taylor Sample"), cancelled);
        check(queryInt(file, "SELECT MAX(id) FROM healthcare_professionals") == 2
                && queryInt(file, "SELECT MAX(id) FROM time_slots") == 3, "resume professional and slot IDs in a new JVM");

        String restarted = console(file, "5", "1", "2", "1", "", "", "10", "0");
        check(restarted.contains("CANCELLED | patient #1 Alex Sample") && restarted.contains("2 open time slot(s)")
                && restarted.contains("appointment cancelled"), restarted);

        String rebooked = console(file, "3", "2", "1", "", "", "1", "", "0");
        check(rebooked.contains("Booked:") && queryInt(file, "SELECT MAX(id) FROM appointments") == 2,
                "resume appointment IDs and book a released slot: " + rebooked);

        String refused = console(file, "1", "new", "Dr.", "Ada", "Example", "Uncommitted Specialty", "",
                "2027-01-04", "2027-01-04", "1", "09:00", "09:30", "30",
                "4", "Sam", "Sample", "2002-07-01", "514-555-0140", "", "0");
        check(refused.contains("Availability overlaps") && refused.contains("Registered: #3 Sam Sample")
                && count(file, "medical_specialties") == 1, "a later save excludes a failed operation: " + refused);

        try (Connection connection = new SqliteDatabase(file).open(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TRIGGER fail_test_save BEFORE INSERT ON activity_records
                    WHEN NEW.action = 'patient registered'
                    BEGIN SELECT RAISE(ABORT, 'test save failure'); END
                    """);
        }
        String failedSave = console(file, "4", "Failed", "Sample", "2003-08-01", "514-555-0150", "", "5", "4", "0");
        check(failedSave.contains("Database error:") && !failedSave.contains("Registered: #4")
                && !failedSave.contains("Phone number or patient number:") && count(file, "patients") == 3,
                "a failed save exits the session before reporting success: " + failedSave);
    }

    private static void csvRestarts(Path directory) throws Exception {
        Path file = directory.resolve("csv.sqlite");
        Path availability = Files.writeString(directory.resolve("availability.csv"), """
                First Name,Last Name,Title,Specialty,Date,Start,End
                Dana,Example,Dr.,Neurology,2027-02-01,09:00,09:30
                Rejected,Example,Dr.,Neurology,2027-02-01,09:00,08:30
                Dana,Example,Dr.,Cardiology,2027-02-01,09:00,09:30
                """);
        Path appointments = Files.writeString(directory.resolve("appointments.csv"), """
                Professional,Date,Start,End,Patient,Telephone,RAMQ No.
                Dana Example,2027-02-01,09:00,09:30,Sky Demo,514-555-0133,
                """);
        Path waitlist = Files.writeString(directory.resolve("waitlist.csv"), """
                First Name,Last Name,Telephone,RAMQ,Insurance,Referral Type,Description
                Sky,Demo,514-555-0133,,Example Plan,Test Referral,Call next week
                """);

        String imported = console(file, "7", availability.toString(), appointments.toString(), waitlist.toString(), "0");
        check(imported.contains("imported=1, skipped=1, rejected=1") && imported.contains("waitlist information=1"), imported);
        String reopened = console(file, "9", "5", "514-555-0133",
                "7", availability.toString(), appointments.toString(), waitlist.toString(), "0");
        check(reopened.contains("BOOKED | patient #1 Sky Demo") && reopened.contains("Test Referral | Call next week")
                && reopened.contains("imported=0, skipped=1, rejected=0"), reopened);
        State restored = new State(file);
        Patient patient = restored.patients.get(0);
        check(restored.patients.size() == 1 && patient.getDateOfBirth() == null && patient.getRamqNumber() == null
                && restored.appointments.get(0).getPatient() == patient
                && restored.csv.getWaitlistPatientInfo().get(0).getPatient() == patient
                && patient.getInsurances().size() == 1, "preserve imported identity and optional fields");
        check(count(file, "time_slots") == 1 && count(file, "appointments") == 1
                && count(file, "waitlist_patient_info") == 1 && count(file, "professional_specialties") == 2
                && count(file, "healthcare_professionals") == 1, "retain accepted changes and skip duplicate records");
    }

    /** A database file made before Iteration III gets the referral_type and additional_notes columns. */
    private static void oldDatabaseGetsNewColumns(Path file) throws Exception {
        try (Connection connection = new SqliteDatabase(file).open(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE appointments (
                        id INTEGER PRIMARY KEY CHECK (id > 0),
                        patient_number INTEGER NOT NULL,
                        slot_id INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        arrival_time TEXT
                    )""");
            statement.executeUpdate("INSERT INTO appointments VALUES (1, 1, 1, 'BOOKED', NULL)");
        }
        new SqliteDatabase(file).initialize();
        check(queryInt(file, "SELECT COUNT(*) FROM pragma_table_info('appointments') "
                + "WHERE name IN ('referral_type', 'additional_notes')") == 2, "add the Iteration III columns");
        check(queryInt(file, "SELECT COUNT(*) FROM appointments WHERE referral_type = 'NONE' "
                + "AND additional_notes IS NULL") == 1, "old appointments get referral type NONE and no notes");
    }

    private static String console(Path file, String... lines) throws Exception {
        Path output = Files.createTempFile(file.getParent(), "console-", ".log");
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Process process = new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
                "ats.ui.ConsoleMenu", file.toString()).redirectErrorStream(true).redirectOutput(output.toFile()).start();
        try {
            try (var input = process.getOutputStream()) {
                input.write((String.join("\n", lines) + "\n").getBytes(StandardCharsets.UTF_8));
            }
            check(process.waitFor(15, TimeUnit.SECONDS), "console process timed out");
            String result = Files.readString(output);
            check(process.exitValue() == 0, result);
            return result;
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly();
                process.waitFor();
            }
        }
    }

    private static int count(Path file, String table) throws SQLException {
        return queryInt(file, "SELECT COUNT(*) FROM " + table);
    }

    private static int queryInt(Path file, String sql) throws SQLException {
        try (Connection connection = new SqliteDatabase(file).open();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            check(result.next(), "expected an aggregate result");
            return result.getInt(1);
        }
    }

    private static void rejectSql(Path file, String sql) throws SQLException {
        try (Connection connection = new SqliteDatabase(file).open(); Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
            throw new AssertionError("invalid insert succeeded: " + sql);
        } catch (SQLException expected) {
            check(expected.getErrorCode() == 19, "expected a SQLite constraint violation: " + expected);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class State {
        final ProfessionalRegistry professionals = new ProfessionalRegistry();
        final AvailabilityService availability = new AvailabilityService();
        final List<Patient> patients = new ArrayList<>();
        final List<Appointment> appointments = new ArrayList<>();
        final PatientRegistry patientRegistry = new PatientRegistry(patients);
        final ActivityLog log = new ActivityLog();
        final BookingController booking = new BookingController(
                patientRegistry, new AppointmentRegistry(appointments), log, "test staff");
        final CsvImportExport csv = new CsvImportExport(professionals, availability,
                new ClinicLocation("Test Default", null, null), patients, appointments);
        final SqliteDataMapper mapper;

        State(Path file) throws IOException {
            mapper = new SqliteDataMapper(file);
            mapper.load(professionals, availability, patients, appointments, csv, log);
        }

        void save() throws IOException {
            mapper.save(professionals, availability, csv, log);
        }
    }
}
