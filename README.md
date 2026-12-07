# SOEN342_Project: Appointment Tracking System

- Ahmad Khanafer (40312768)
- Elias Nasrallah (40233118)
- Ryan Helou (40315563)

## Iteration IV: Final Demo

The demonstration showcases the final implementation of the Appointment Tracking System, including availability management, patient registration, appointment booking, conflict prevention, cancellation, patient arrival, CSV and iCal exports, activity logging, and SQLite persistence.

[Download the demonstration video](iteration4/SOEN342-Iteration4-Demo.mp4)

## Final artifacts

Every file in this table is the final version. Older versions we replaced during the project are in the [archives](archives/) folder so they don't get mixed up with the final ones.

Critical use cases: UC1 Request Appointment, UC2 Conduct Consultation and UC3 Issue Referral. Everything else on the use case diagram is non-critical.

| Artifact | Final file |
|----------|------------|
| Use case diagram | [iteration3/analysis/use-case-diagram.svg](iteration3/analysis/use-case-diagram.svg) (PNG and PlantUML source in the same folder) |
| Domain model | [iteration3/analysis/domain-model.svg](iteration3/analysis/domain-model.svg) (PNG and PlantUML source in the same folder) |
| Fully dressed scenarios | UC1: [UC1-request-appointment-v2.pdf](iteration2/analysis/UC1-request-appointment-v2.pdf). UC2: [UC2-conduct-consultation-v2.pdf](iteration3/analysis/UC2-conduct-consultation-v2.pdf). UC3: [UC3-issue-referral.pdf](iteration1/UC3-issue-referral.pdf) |
| Non-critical use cases | [non_critical_usecases.pdf](iteration1/non_critical_usecases.pdf), [use-case-scenarios.pdf](iteration2/analysis/use-case-scenarios.pdf) (waitlist, CSV, resources) and the changes in [use-cases-iteration3.pdf](iteration3/analysis/use-cases-iteration3.pdf) |
| SSDs | UC1: [iteration2/analysis/ssd/](iteration2/analysis/ssd/) (SO01 to SO03, success and extensions). UC2: [so04-so07-uc2-conduct-consultation.svg](iteration3/analysis/ssd/so04-so07-uc2-conduct-consultation.svg). UC3: in [ssds-and-operation-contracts-final.pdf](iteration3/analysis/ssds-and-operation-contracts-final.pdf). Availability, waitlist, CSV and resources: [iteration2/analysis/ssd/](iteration2/analysis/ssd/). iCal export: [iteration3/analysis/ssd/](iteration3/analysis/ssd/) |
| Operation contracts | UC1: [UC1-operation-contracts.pdf](iteration2/analysis/UC1-operation-contracts.pdf). SO17 and SO27 to SO34: [operation-contracts.pdf](iteration2/analysis/operation-contracts.pdf). Changed and retired in Iteration III: [operation-contracts-iteration3.pdf](iteration3/analysis/operation-contracts-iteration3.pdf). iCal export (CO35): [ical-export.pdf](iteration3/analysis/ical-export.pdf). The rest: [ssds-and-operation-contracts-final.pdf](iteration3/analysis/ssds-and-operation-contracts-final.pdf) |
| Interaction diagrams | UC1: [iteration2/design/uc1](iteration2/design/uc1/). UC2: [iteration2/design/uc2](iteration2/design/uc2/). UC3: [iteration2/design/uc3](iteration2/design/uc3/). Each folder has a PDF with our GRASP notes (uc1-design-notes.pdf, uc2-design-notes.pdf, uc3-design-notes.pdf) |
| Class diagram | [iteration3/design/class-diagram/design-class-diagram.svg](iteration3/design/class-diagram/design-class-diagram.svg), notes in [class-diagram-notes.pdf](iteration3/design/class-diagram/class-diagram-notes.pdf) |
| System data model | [iteration3/design/data-model/system-data-model.svg](iteration3/design/data-model/system-data-model.svg) |
| Persistence classes | [iteration3/design/persistence/persistence-class-diagram.svg](iteration3/design/persistence/persistence-class-diagram.svg) |
| Sequence diagram for the iCal export | [iteration3/design/ical-export/sd-so35-export-professional-ical.svg](iteration3/design/ical-export/sd-so35-export-professional-ical.svg) |
| OCL constraints | [iteration3/analysis/ocl-constraints.pdf](iteration3/analysis/ocl-constraints.pdf) |
| Code | [iteration2/poc](iteration2/poc/) (see Running the PoC below) |

## What changed in Iteration III

- **Payments and prescriptions removed** (Board of Directors' decision). Out of the use case diagram: NC5 Process Uninsured Payment and NC8 Issue Prescription. Out of the domain model: Invoice, Payment, Prescription, PrescriptionItem, Medication and `MedicalService.fee`. Retired contracts: CO19, CO20, CO23. UC2 lost extension 5a.
- **Additional notes** when an appointment is closed and finalized: `Appointment.additionalNotes`, set by `endConsultation(additionalNotes)` (SO06, CO6) through `Appointment.complete(additionalNotes)`.
- **Referral type** saved with each appointment at booking (None or Specialist referral): `Appointment.referralType`, `bookTimeSlot(timeSlot, referralType)` (SO02, CO2). This is what "type of referral" means in the iCal export. It is not the Referral of UC3.
- **iCal export** with the Gateway pattern (Part 2), now also by referral type.
- **Six OCL constraints**, each tested on example objects.
- **Persistence** with SQLite (Part 1): Data Mapper, data saved after every successful change and loaded at startup. It also saves the referral type and additional notes. A database file from before these columns existed gets them added at startup.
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

[System Data Model](iteration3/design/data-model/system-data-model.svg) ([Mermaid source](iteration3/design/data-model/system-data-model.mmd)) and [Persistence class diagram](iteration3/design/persistence/persistence-class-diagram.svg) ([Mermaid source](iteration3/design/persistence/persistence-class-diagram.mmd))

## Menu

| Option | Feature (handout) | System operation |
|--------|-------------------|------------------|
| 1 | Making Availability | SO25 createAvailability |
| 2 | Searching for Availability | SO26 searchAvailability |
| 3 | Booking an appointment (at the clinic or by phone), with its referral type | SO01 startBooking, SO26, SO02 bookTimeSlot, SO03 cancelBooking |
| 4 | Register a patient | SO18 registerPatient |
| 5 | Find a patient by phone, patient number, insurance number, date of birth or part of the name, and see their appointments | SO11 searchPatients |
| 6 | Cancel an appointment (frees the slot) | SO17 cancelAppointment |
| 7 | Import from CSV (availability, then booked appointments, then waiting list) | SO31 importCsv |
| 8 | Export to CSV (the whole availability database) | SO32 exportAvailabilityCsv |
| 9 | Show imported waiting list information | SO31 result |
| 10 | Activity log | ActivityRecords from SO02, SO17, SO18 |
| 11 | Export appointments to a calendar file (.ics): by professional, patient or referral type | SO35 exportAppointmentsToICal |
| 12 | Register a patient's arrival on the day of the appointment | SO14 registerArrival |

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

The Patient asks for the appointment and agrees on a time with Administrative Staff. Staff sends the system operations in both SSDs. [Main success SSD](iteration2/analysis/ssd/so01-so03-uc1-request-appointment-success.svg) and [Extensions SSD](iteration2/analysis/ssd/so01-so03-uc1-request-appointment-extensions.svg)

| UC1 step | System operation | Contract | Diagram | Code |
|----------|------------------|----------|---------|------|
| M1-M2, E1a, E2a | SO01 startBooking(patientKey) | CO1 | design/uc1/so01-start-booking | `BookingController.startBooking`, `PatientRegistry.findByKey` |
| M3, E3a (include Search Availability) | SO26 searchAvailability(criteria) | Part B | Part B SSD | `AvailabilityService.searchAvailability` |
| M4-M8, E5a, E5b | SO02 bookTimeSlot(timeSlot, referralType) | CO2 | design/uc1/so02-book-time-slot | `BookingController.bookTimeSlot`, `AppointmentRegistry.findOverlapping / book`, `Appointment(Patient, TimeSlot, ReferralType)`, `TimeSlot.isOpen / book`, `ActivityLog.record` |
| E*a | SO03 cancelBooking() | CO3 | design/uc1/so03-cancel-booking | `BookingController.cancelBooking` |
| E1a (NC3 Register Patient) | SO18 registerPatient(...) | CO18 | design/uc1/so18-register-patient | `BookingController.registerPatient`, `PatientRegistry.register`, `Patient.addInsurance` |
| E3a (W1 Add Patient to Waitlist) | SO27 addPatientToWaitlist(...) | CO27 | [Waitlist SSD](iteration2/analysis/ssd/so27-add-to-waitlist.svg) | design only |
| E4a (R1 Inspect / Select Resources) | SO33 findAvailableResources(...), SO34 selectAppointmentResources(...) | CO33, CO34 | [Resource SSD](iteration2/analysis/ssd/so33-34-resources.svg) | design only |

## Iteration III iCal export (Part 2, Elias)

| What | Where |
|------|-------|
| Use case and operation contract CO35 | [iteration3/analysis/ical-export.pdf](iteration3/analysis/ical-export.pdf) |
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
| `iter2` | merge of PR #4 (`97e6026`), the last Iteration II commit |
| `iter3` | the final Iteration III commit on `main` |

## Known limitations

These parts are designed (use cases, SSDs, contracts, interaction and class diagrams) but not coded yet:

- UC2 Conduct Consultation and UC3 Issue Referral, so the console menu has no consultation or referral step. The additional notes are already in the domain class (`Appointment.complete(additionalNotes)`) and tested in `BookingControllerTest`.
- The waiting list flow (W1 to W4: add a patient, find eligible patients when a slot opens, record the offer, change the priority). The CSV import only loads the waiting list information so it can be shown with option 9.
- Resources and their allocation to appointments (R1).
- Role-based access. The console runs as the front desk.
- Confirming and rescheduling an appointment (NC2).

Because Referral and Resource are not coded, OCL rules 2, 3 and 6 are only in the design. Rules 1, 4 and 5 are enforced in the code.

The CSV files have no referral type column, so imported appointments get None.
