package ats.service;

import ats.domain.Appointment;
import ats.domain.CalendarEvent;
import ats.domain.ClinicLocation;
import ats.domain.HealthcareProfessional;
import ats.domain.Insurance;
import ats.domain.InsuranceType;
import ats.domain.Patient;
import ats.domain.ReferralType;
import ats.domain.TimeSlot;
import ats.ical.ICal4jGateway;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Plain-Java tests for the iCal export (SO35). Run from iteration2/poc:
 *   javac -cp "lib/*" -d out $(find src test -name "*.java") && java -cp "out:lib/*" ats.service.ICalExportControllerTest
 */
public class ICalExportControllerTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws IOException {
        professionalExportHasOnlyTheirAppointmentsWithoutPatientNames();
        patientExportHasOnlyTheirAppointmentsWithTheirName();
        cancelledAndPastAppointmentsAreSkipped();
        startDateDefaultsToToday();
        existingFileIsRefused();
        realFileIsValidAndHasNoConfidentialData();
        referralTypeExportHasOnlyThatTypeWithoutPatientNames();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    // --- fixtures -------------------------------------------------------------------------------

    /** Fake gateway: remembers the events instead of writing a file. */
    private static class FakeGateway implements ICalGateway {
        List<CalendarEvent> received = null;

        @Override
        public int export(List<CalendarEvent> events, Path file) {
            received = new ArrayList<>(events);
            return events.size();
        }
    }

    private static ClinicLocation clinic;
    private static HealthcareProfessional tremblay;
    private static HealthcareProfessional bouchard;
    private static Patient emilie;
    private static Patient olivier;
    private static AppointmentRegistry appointments;
    private static FakeGateway fake;
    private static ICalExportController controller;
    private static final LocalDate DEC_1 = LocalDate.of(2026, 12, 1);

    private static void setUp() {
        clinic = new ClinicLocation("Main Clinic", null, null);
        ProfessionalRegistry pros = new ProfessionalRegistry();
        tremblay = pros.findOrCreate("Dr.", "Amélie", "Tremblay", "Physician");
        bouchard = pros.findOrCreate("Dr.", "Marc", "Bouchard", "Physician");
        emilie = new Patient("Émilie", "Lavoie", "514-555-0101", null);
        emilie.addInsurance(new Insurance(InsuranceType.RAMQ, "LAVE99010101", null));
        olivier = new Patient("Olivier", "Côté", "514-555-0102", null);
        appointments = new AppointmentRegistry();
        fake = new FakeGateway();
        controller = new ICalExportController(appointments, fake);
    }

    private static Appointment book(Patient p, HealthcareProfessional h, LocalDate date, int hour) {
        return appointments.book(p, new TimeSlot(h, clinic, date, LocalTime.of(hour, 0), LocalTime.of(hour, 30)));
    }

    private static Path missingFile() throws IOException {
        Path dir = Files.createTempDirectory("ical-test");
        return dir.resolve("export.ics");
    }

    // --- tests ----------------------------------------------------------------------------------

    private static void referralTypeExportHasOnlyThatTypeWithoutPatientNames() throws IOException {
        setUp();
        LocalDate dec7 = LocalDate.of(2026, 12, 7);
        appointments.book(emilie, new TimeSlot(tremblay, clinic, dec7, LocalTime.of(9, 0), LocalTime.of(9, 30)),
                ReferralType.SPECIALIST_REFERRAL);
        appointments.book(olivier, new TimeSlot(bouchard, clinic, dec7, LocalTime.of(9, 0), LocalTime.of(9, 30)),
                ReferralType.SPECIALIST_REFERRAL).cancel();
        book(olivier, tremblay, dec7, 10);   // referral type None
        controller.exportAppointmentsToICal(ExportSelection.forReferralType(ReferralType.SPECIALIST_REFERRAL), DEC_1, missingFile());
        check("referral type export has only the non-cancelled specialist referral", fake.received.size() == 1);
        check("referral type export has no patient names", !fake.received.get(0).getSummary().contains("Lavoie"));
        controller.exportAppointmentsToICal(ExportSelection.forReferralType(ReferralType.NONE), DEC_1, missingFile());
        check("referral type None export has only the None appointment", fake.received.size() == 1
                && fake.received.get(0).getStartTime().equals(LocalTime.of(10, 0)));
    }

    private static void professionalExportHasOnlyTheirAppointmentsWithoutPatientNames() throws IOException {
        setUp();
        book(emilie, tremblay, LocalDate.of(2026, 12, 7), 9);
        book(olivier, tremblay, LocalDate.of(2026, 12, 7), 10);
        book(olivier, bouchard, LocalDate.of(2026, 12, 7), 9);
        ExportResult r = controller.exportAppointmentsToICal(ExportSelection.forProfessional(tremblay), DEC_1, missingFile());
        check("professional export has their 2 appointments", r.getCount() == 2 && fake.received.size() == 2);
        boolean noNames = true;
        for (CalendarEvent e : fake.received) {
            if (e.getSummary().contains("Lavoie") || e.getSummary().contains("Côté")) noNames = false;
        }
        check("professional export has no patient names", noNames);
    }

    private static void patientExportHasOnlyTheirAppointmentsWithTheirName() throws IOException {
        setUp();
        book(emilie, tremblay, LocalDate.of(2026, 12, 7), 9);
        book(olivier, bouchard, LocalDate.of(2026, 12, 8), 9);
        controller.exportAppointmentsToICal(ExportSelection.forPatient(emilie), DEC_1, missingFile());
        check("patient export has only their appointment", fake.received.size() == 1);
        check("patient export shows their name", fake.received.get(0).getSummary().contains("Émilie Lavoie"));
    }

    private static void cancelledAndPastAppointmentsAreSkipped() throws IOException {
        setUp();
        book(emilie, tremblay, LocalDate.of(2026, 12, 7), 9).cancel();
        book(emilie, tremblay, LocalDate.of(2026, 11, 20), 9);
        book(emilie, tremblay, LocalDate.of(2026, 12, 1), 9);
        controller.exportAppointmentsToICal(ExportSelection.forProfessional(tremblay), DEC_1, missingFile());
        check("cancelled and earlier appointments skipped, start date included", fake.received.size() == 1
                && fake.received.get(0).getDate().equals(DEC_1));
    }

    private static void startDateDefaultsToToday() throws IOException {
        setUp();
        LocalDate today = LocalDate.now();
        book(emilie, tremblay, today.minusDays(1), 9);
        book(emilie, tremblay, today, 9);
        book(emilie, tremblay, today.plusDays(1), 9);
        controller.exportAppointmentsToICal(ExportSelection.forProfessional(tremblay), null, missingFile());
        check("no start date means from today", fake.received.size() == 2);
    }

    private static void existingFileIsRefused() throws IOException {
        setUp();
        book(emilie, tremblay, LocalDate.of(2026, 12, 7), 9);
        Path existing = missingFile();
        Files.writeString(existing, "keep me");
        boolean refused = false;
        try {
            controller.exportAppointmentsToICal(ExportSelection.forProfessional(tremblay), DEC_1, existing);
        } catch (IOException e) {
            refused = true;
        }
        check("existing file is refused", refused);
        check("existing file is untouched", Files.readString(existing).equals("keep me"));
        check("gateway not called", fake.received == null);
    }

    private static void realFileIsValidAndHasNoConfidentialData() throws IOException {
        setUp();
        book(emilie, tremblay, LocalDate.of(2026, 12, 7), 9);
        ICalExportController real = new ICalExportController(appointments, new ICal4jGateway());
        Path file = missingFile();
        ExportResult r = real.exportAppointmentsToICal(ExportSelection.forProfessional(tremblay), DEC_1, file);
        String ics = Files.readString(file, StandardCharsets.UTF_8);
        check("file was written with 1 event", r.getCount() == 1 && Files.exists(file));
        check("file starts and ends like an iCalendar",
                ics.startsWith("BEGIN:VCALENDAR") && ics.trim().endsWith("END:VCALENDAR"));
        check("file has one VEVENT", ics.split("BEGIN:VEVENT", -1).length - 1 == 1);
        check("time saved in UTC (9:00 Montreal = 14:00 UTC in December)", ics.contains("DTSTART:20261207T140000Z"));
        check("no RAMQ number in the file", !ics.contains("LAVE99010101"));
        check("no patient name in a professional's file", !ics.contains("Lavoie"));
        check("lines end with CRLF as the standard requires", ics.contains("\r\n"));
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("PASS " + name);
        } else {
            failed++;
            System.out.println("FAIL " + name);
        }
    }
}


/*
What it tests: (one test per contract rule)
- A professional's export only has their appointments, with no patient names.
- A patient's export only has theirs, with their name.
- Cancelled and earlier appointments are skipped, and the start date itself counts.
- No start date means today.
- An existing file is refused and left untouched.
- A real file through ical4j is valid iCalendar, with UTC times, no RAMQ number and CRLF line endings.
*/