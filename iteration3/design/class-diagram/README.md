# Design class diagram, Iteration III

[design-class-diagram.svg](design-class-diagram.svg) (source `design-class-diagram.mmd`, PNG alongside). It starts from the Iteration II diagram (now in `archives/iteration2/design/class-diagram/`) as corrected for the TA feedback (PR #7: Waitlist and Resource design classes added) and adds the changes below.

## Changes from Iteration II

| Change | Classes | Source |
|--------|---------|--------|
| iCal export added (Gateway pattern) | `ICalExportController`, `ExportSelection`, `ExportResult`, `CalendarEvent`, «interface» `ICalGateway`, `ICal4jGateway`; `Appointment.isExportableFrom`, `Appointment.toCalendarEvent` | Part 2, [../ical-export/README.md](../ical-export/README.md) |
| Export by referral type | `ExportSelection.forReferralType(referralType)` | CO35, Iteration III |
| Referral type saved at booking | enumeration `ReferralType`; `Appointment.referralType`, `getReferralType()`, new constructor; `AppointmentRegistry.book(patient, slot, referralType)`; `BookingController.bookTimeSlot(ts, referralType)` | CO2 |
| Additional notes when closing an appointment | `Appointment.additionalNotes`, `getAdditionalNotes()`, `complete(additionalNotes)` (replaces the design-only `complete(c)`); `ConsultationController.endConsultation(additionalNotes)` | CO6, SO06 diagram |
| Payments and prescriptions | No class to remove: the Iteration II design diagram had none. The domain model lost Invoice, Payment, Prescription, PrescriptionItem, Medication and MedicalService.fee. | Board decision |
| Persistence (Part 1, Data Mapper) | `SqliteDataMapper`, `SqliteDatabase`; `restore(...)` and id getters on `HealthcareProfessional`, `Patient`, `TimeSlot`, `Appointment`; `ProfessionalRegistry.add`, `ActivityLog.add`, `CsvImportExport.getPatients/getAppointments/addWaitlistPatientInfo`; `ConsoleMenu.save()` | Part 1, [../persistence/](../persistence/persistence-class-diagram.svg) |
| TA feedback (Iteration II) | Waitlist and Resource design classes (`WaitlistController`, `WaitingList`, `WaitlistEntry`, `WaitlistOffer`, `MedicalService`, `ResourceRequirement`, `Resource`, ...) | PR #7 |

The Gateway: `ICalExportController` depends only on the `ICalGateway` interface; `ICal4jGateway` realizes it and is the only class that imports ical4j.

## Diagram against code

Checked on Dec 1 against `iteration2/poc/src` after merging Parts 1 and 2: every class marked Part A, B, C, 1 or 2 exists in Java with the attributes and operations shown, checked with a script that compares the diagram to the source. Operations and classes that are designed but not coded (UC2, UC3, waitlist and resources) are marked «design only». Classes marked "design only" are not coded yet. The tests in `iteration2/poc/test` cover booking with a referral type, closing with additional notes, and export by referral type.
