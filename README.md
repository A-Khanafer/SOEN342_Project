# SOEN342_Project: Appointment Tracking System

- Ahmad Khanafer (40312768)
- Elias Nasrallah (40233118)
- Ryan Helou (40315563)

## Iteration III: where everything is

| Handout deliverable | Location |
|---------------------|----------|
| Updated use case diagram | [iteration3/analysis/use-case-diagram.svg](iteration3/analysis/use-case-diagram.svg) (PNG and PlantUML source alongside); changes and revised UC2 in [use-cases-iteration3.md](iteration3/analysis/use-cases-iteration3.md) |
| Updated domain model (payments and prescriptions removed) | [iteration3/analysis/domain-model.svg](iteration3/analysis/domain-model.svg) (PNG and PlantUML source alongside) |
| Updated UML class diagram | [iteration3/design/class-diagram/design-class-diagram.svg](iteration3/design/class-diagram/design-class-diagram.svg), notes in its [README](iteration3/design/class-diagram/README.md) |
| System Data Model in UML | [iteration3/design/data-model/system-data-model.svg](iteration3/design/data-model/system-data-model.svg); persistence classes in [iteration3/design/persistence/](iteration3/design/persistence/persistence-class-diagram.svg) |
| Sequence diagram for the sample export | [iteration3/design/ical-export/sd-so35-export-professional-ical.svg](iteration3/design/ical-export/sd-so35-export-professional-ical.svg) |
| OCL constraints (the six business rules) | [iteration3/analysis/ocl-constraints.md](iteration3/analysis/ocl-constraints.md) |
| Updated SSDs | UC2: [iteration3/analysis/ssd/so04-so07-uc2-conduct-consultation.svg](iteration3/analysis/ssd/so04-so07-uc2-conduct-consultation.svg); UC1 SO02 (referral type): [iteration2/analysis/ssd/](iteration2/analysis/ssd/); SO35: [iteration3/analysis/ssd/](iteration3/analysis/ssd/) |
| Updated operation contracts | [iteration3/analysis/operation-contracts-iteration3.md](iteration3/analysis/operation-contracts-iteration3.md) (CO6 revised; CO19, CO20, CO23 retired); CO2 in [UC1-operation-contracts.pdf](iteration2/analysis/UC1-operation-contracts.pdf) (v2.1); CO35 in [ical-export.md](iteration3/analysis/ical-export.md) |
| Updated interaction diagrams | UC1 SO02 [design/uc1/so02-book-time-slot.svg](iteration2/design/uc1/so02-book-time-slot.svg) (referral type); UC2 SO06 [design/uc2/so06-end-consultation.svg](iteration2/design/uc2/so06-end-consultation.svg) (additional notes) |
| Final code | [iteration2/poc](iteration2/poc/) (see Running the PoC) |

### What changed in Iteration III

- **Payments and prescriptions removed** (Board of Directors' decision). Out of the use case diagram: NC5 Process Uninsured Payment and NC8 Issue Prescription. Out of the domain model: Invoice, Payment, Prescription, PrescriptionItem, Medication and `MedicalService.fee`. Retired contracts: CO19, CO20, CO23. UC2 lost extension 5a.
- **Additional notes** when an appointment is closed and finalized: `Appointment.additionalNotes`, set by `endConsultation(additionalNotes)` (SO06, CO6) through `Appointment.complete(additionalNotes)`.
- **Referral type** saved with each appointment at booking (None or Specialist referral): `Appointment.referralType`, `bookTimeSlot(timeSlot, referralType)` (SO02, CO2). It is what "type of referral" means in the iCal export, and it is not the Referral of UC3.
- **iCal export** with the Gateway pattern (Part 2), now also by referral type.
- **Six OCL constraints**, each tested on example objects.
- **Persistence** with SQLite (Part 1): Data Mapper, data saved after every successful change and loaded at startup. It also saves the referral type and additional notes; a database file from before these columns existed gets them added at startup.

The Iteration II versions of the use case diagram and domain model stay in `iteration2/analysis/` for history; the Iteration III files above replace them.

## Iteration II: where everything is

| Handout deliverable | Location |
|---------------------|----------|
| 1. Updated use case diagram (critical and non-critical) | [iteration2/analysis/use-case-diagram.svg](iteration2/analysis/use-case-diagram.svg), scenarios in [use-case-scenarios.md](iteration2/analysis/use-case-scenarios.md), impact analysis in [impact-analysis.md](iteration2/analysis/impact-analysis.md) |
| 2. Updated domain model | [iteration2/analysis/domain-model.svg](iteration2/analysis/domain-model.svg) (+ waitlist and resource views) |
| 3. Updated SSDs | [iteration2/analysis/ssd/](iteration2/analysis/ssd/): UC1 SO01-SO03 (Part C), SO25-SO26 (Part B), SO17 and SO27-SO34 (Part A) |
| Revised UC1 and its contracts | [UC1-request-appointment-v2.pdf](iteration2/analysis/UC1-request-appointment-v2.pdf), [UC1-operation-contracts.pdf](iteration2/analysis/UC1-operation-contracts.pdf); other contracts in [operation-contracts.md](iteration2/analysis/operation-contracts.md) |
| 4. Interaction diagrams for the 3 critical use cases | [design/uc1](iteration2/design/uc1/) (SO01-SO03, SO18), [design/uc2](iteration2/design/uc2/) (SO04-SO07), [design/uc3](iteration2/design/uc3/) (SO08-SO10); each folder has a README with GRASP notes |
| 5. Design class diagram (partial design model) | [iteration2/design/class-diagram/design-class-diagram.svg](iteration2/design/class-diagram/design-class-diagram.svg); cross-review in [iteration2/design/cross-review.md](iteration2/design/cross-review.md) |
| 6. PoC (Java) | [iteration2/poc](iteration2/poc/) |
| Iteration I fully dressed scenarios as PDF (TA feedback) | [iteration1/](iteration1/) |

Critical use cases: UC1 Request Appointment (booking by Administrative Staff), UC2 Conduct Consultation, UC3 Issue Referral. Non-critical: NC1-NC9, Make Availability, Search Availability, W1-W4, C1-C2, R1 (see the use case diagram).

## Running the PoC

Java 17 or later, plain `javac` (no Maven). From the repository root:

All the code (Iteration II and III) is in `iteration2/poc`. It's one program that keeps growing each iteration, so the Iteration III features (like the iCal export) were added there instead of starting a new copy.

```bash
cd iteration2/poc
javac --release 17 -cp "lib/*" -d out $(find src -name "*.java")
java -cp "out:lib/*" ats.ui.ConsoleMenu
```

The `lib/` folder contains the bundled dependencies, including iCal4j and Xerial SQLite JDBC 3.46.1.3. SQLite JDBC uses the existing SLF4J API and no-op provider. Use `-cp "lib/*"` to compile and `-cp "out:lib/*"` to run. On Windows use `;` as the classpath separator.

Run it from `iteration2/poc` so the sample files in `data/` are found. `java -cp "out:lib/*" ats.App` runs Part B's availability self-check and `java -cp "out:lib/*" ats.io.CsvDemo` runs Part A's CSV demonstration.

Tests (plain Java, no JUnit):

```bash
cd iteration2/poc
javac --release 17 -cp "lib/*" -d out $(find src test -name "*.java")
java -cp "out:lib/*" ats.service.BookingControllerTest
java -cp "out:lib/*" ats.service.CsvBookingIntegrationTest
java -cp "out:lib/*" ats.service.ICalExportControllerTest
java -cp "out:lib/*" ats.persistence.SqlitePersistenceTest
```

## Iteration III persistence (Part 1)

The console initializes `data/ats.sqlite` from [the schema](iteration2/poc/data/schema.sql) and loads saved data at startup. It commits availability, registration, booking, cancellation and CSV import changes as they succeed, including related insurance, waitlist staging records and activity records. The console is designed for one running session per database. Keep database files local because they can contain patient information.

To run the demo with a separate empty database, start the console from `iteration2/poc` with a new filename.

```bash
java -cp "out:lib/*" ats.ui.ConsoleMenu data/demo.sqlite
```

`SqliteDataMapper` keeps SQL out of the domain classes. Identity Fields retain IDs across restarts, and the mapper uses Identity Maps to reconnect shared objects on load. Foreign Key Mapping represents their references. The specialty join table uses Association Table Mapping, and insurance rows use Dependent Mapping. Slot occupancy is derived from the one non-cancelled appointment allowed per slot.

For a new operation that changes existing persisted data, call the mapper save at the same boundary as the successful operation, before reporting success. This applies to calling the existing `Appointment.registerArrival()` from a future workflow. For a new entity, add its table and mapping, update the System Data Model and verify a restart. The current save path handles additions and appointment lifecycle changes, including `Appointment.complete(additionalNotes)`.

[System Data Model](iteration3/design/data-model/system-data-model.svg) ([Mermaid source](iteration3/design/data-model/system-data-model.mmd)) · [Persistence class diagram](iteration3/design/persistence/persistence-class-diagram.svg) ([Mermaid source](iteration3/design/persistence/persistence-class-diagram.mmd))

## Menu

| Option | Feature (handout) | System operation |
|--------|-------------------|------------------|
| 1 | Making Availability | SO25 createAvailability |
| 2 | Searching for Availability | SO26 searchAvailability |
| 3 | Booking an appointment (at the clinic or by phone), with its referral type | SO01 startBooking, SO26, SO02 bookTimeSlot, SO03 cancelBooking |
| 4 | Register a patient | SO18 registerPatient |
| 5 | Find a patient by phone or patient number | SO01 lookup |
| 6 | Cancel an appointment (frees the slot) | SO17 cancelAppointment |
| 7 | Import from CSV (availability, then booked appointments, then waiting list) | SO31 importCsv |
| 8 | Export to CSV (the whole availability database) | SO32 exportAvailabilityCsv |
| 9 | Show imported waiting list information | SO31 result |
| 10 | Activity log | ActivityRecords from SO02, SO17, SO18 |
| 11 | Export appointments to a calendar file (.ics): by professional, patient or referral type | SO35 exportAppointmentsToICal |

## Demo script (about 5 minutes)

Start with an empty database for the counts below.

1. **Import from CSV** (7): press Enter three times to load the handout's sample files in order. Result: 8 slots, 4 booked appointments, 5 waiting list patients.
2. **Search availability** (2): press Enter at every prompt. 4 open slots (the 4 booked ones are not shown).
3. **Book for a new patient on the phone** (3): type `999-999-9999`: "No patient found". Type `new`, register Ana Lopez, 1990-05-02, 514-555-7777, no insurance (no RAMQ). Press Enter at the search prompts and pick slot 1. Booked.
4. **The slot is used up** (2): search again: 3 open slots.
5. **Book for a patient at the desk, found by phone** (3): type `438-555-0103` (Fatima Benali, imported, no RAMQ). Pick a slot.
6. **Make availability** (1): `new`, Dr. Xavier Roy, specialty Cardiology, Enter for Main Clinic, 2026-11-01 to 2026-11-30, pattern 2, `MON`, 09:00 to 12:00, 30 minute slots: 30 slots ("during November, Dr. X is available every Monday 9am to 12pm").
7. **Overlap refused** (3): make availability for another doctor on 2026-11-02 from 09:00 to 10:00, then book Ana (514-555-7777) and pick that doctor's 09:30 slot. Refused: she already has an appointment at that time.
8. **Cancel** (6): type `514-555-7777`, cancel her appointment. Search (2): the slot is open again.
9. **Export to CSV** (8): type `availability-export.csv` and open the file: every slot, with BOOKED rows showing the patient. Exporting to the same name again is refused (no overwrite).
10. **Waiting list information** (9) and **activity log** (10).
11. **Bad input**: type `42`, an empty line, `2026-13-40`, `9h` or `abc` at any prompt. The program explains the format and continues.
12. **Export by referral type** (11): book an appointment with referral type 2 (Specialist referral) in step 3 or 5, then choose 11, then 3, then 2, start date `2026-11-01`. Only that appointment is exported, without the patient's name.

## Part C traceability (UC1)

The Patient asks for the appointment and agrees on a time with Administrative Staff. Staff sends the system operations in both SSDs. [Main success SSD](iteration2/analysis/ssd/so01-so03-uc1-request-appointment-success.svg) · [Extensions SSD](iteration2/analysis/ssd/so01-so03-uc1-request-appointment-extensions.svg)

| UC1 step | System operation | Contract | Diagram | Code |
|----------|------------------|----------|---------|------|
| M1-M2, E1a, E2a | SO01 startBooking(patientKey) | CO1 | design/uc1/so01-start-booking | `BookingController.startBooking`, `PatientRegistry.findByKey` |
| M3, E3a (include Search Availability) | SO26 searchAvailability(criteria) | Part B | Part B SSD | `AvailabilityService.searchAvailability` |
| M4-M8, E5a, E5b | SO02 bookTimeSlot(timeSlot, referralType) | CO2 | design/uc1/so02-book-time-slot | `BookingController.bookTimeSlot`, `AppointmentRegistry.findOverlapping / book`, `Appointment(Patient, TimeSlot, ReferralType)`, `TimeSlot.isOpen / book`, `ActivityLog.record` |
| E*a | SO03 cancelBooking() | CO3 | design/uc1/so03-cancel-booking | `BookingController.cancelBooking` |
| E1a (NC3 Register Patient) | SO18 registerPatient(...) | CO18 | design/uc1/so18-register-patient | `BookingController.registerPatient`, `PatientRegistry.register`, `Patient.addInsurance` |
| E3a (W1 Add Patient to Waitlist) | SO27 addPatientToWaitlist(...) | CO27 | [Waitlist SSD](iteration2/analysis/ssd/so27-add-to-waitlist.svg) | design only |
| E4a (R1 Inspect / Select Resources) | SO33 findAvailableResources(...), SO34 selectAppointmentResources(...) | CO33, CO34 | [Resource SSD](iteration2/analysis/ssd/so33-34-resources.svg) | design only |

## Iteration III – iCal export (Part 2, Elias)

| What | Where |
|------|-------|
| Use case and operation contract CO35 | [iteration3/analysis/ical-export.md](iteration3/analysis/ical-export.md) |
| SSD SO35 | [iteration3/analysis/ssd/so35-export-appointments-ical.svg](iteration3/analysis/ssd/so35-export-appointments-ical.svg) |
| Sequence diagram for the sample export + design notes | [iteration3/design/ical-export/](iteration3/design/ical-export/) |
| Code | `ICalExportController`, `ExportSelection`, `ExportResult`, `ICalGateway` (in `service`), `ICal4jGateway` (in `ical`), `CalendarEvent` (in `domain`) |
| Tests | `test/ats/service/ICalExportControllerTest.java` |

**How to try it:** import the CSV files first (7, then Enter three times). Then choose 11, pick a professional or a patient, and enter `2026-11-01` as the start date, because the sample appointments are at the start of November. Give a file name and open the .ics file. It opens in Google Calendar, Apple Calendar or Outlook.

**Rules:**
- Only appointments from the start date on (today if you leave it empty).
- Cancelled appointments are skipped.
- No RAMQ numbers, insurance or medical info go in the file.
- A professional's calendar doesn't show patient names.

**Gateway pattern:** `ICal4jGateway` is the only class that uses the ical4j library. Everything else only knows the `ICalGateway` interface, so the library can be swapped without touching the domain.

**By referral type:** done in Iteration III. Each appointment gets a referral type when it is booked (menu 3, Enter = None), and option 11 choice 3 exports all appointments of one type, without patient names.

## Git tags

The final commits of Iteration II and Iteration III are tagged (handout, "Notes on commits"):

| Tag | Commit |
|-----|--------|
| `iteration-2-final` | merge of PR #4 (`0a479f3`), the last Iteration II commit |
| `iteration-3-final` | the final Iteration III commit on `main` |

## Known limitations

- UC2 Conduct Consultation and UC3 Issue Referral are designed but not coded, so the console menu has no consultation step yet. The additional notes are in the domain class (`Appointment.complete(additionalNotes)`) and tested in `BookingControllerTest`.
- The CSV files have no referral type column, so imported appointments get None.
