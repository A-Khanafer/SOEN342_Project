# Design class diagram, Iteration III

[design-class-diagram.svg](design-class-diagram.svg) (source `design-class-diagram.mmd`, PNG alongside). It starts from the Iteration II diagram (now in `archives/iteration2/design/class-diagram/`) as corrected for the TA feedback (PR #7: Waitlist and Resource design classes added) and adds the changes below.

## Changes from Iteration II

| Change | Classes | Source |
|--------|---------|--------|
| iCal export added (Gateway pattern) | `ICalExportController`, `ExportSelection`, `ExportResult`, `CalendarEvent`, «interface» `ICalGateway`, `ICal4jGateway`; `Appointment.isExportableFrom`, `Appointment.toCalendarEvent` | Part 2, [../ical-export/README.md](../ical-export/README.md) |
| Export by referral type | `ExportSelection.forReferralType(referralType)` | CO35, Iteration III |
| Referral type saved at booking | `ReferralType`, `Appointment.referralType` and constructor, `AppointmentRegistry.book(patient, slot, referralType)`, `BookingController.bookTimeSlot(ts, referralType)` | CO2 |
| Additional notes when closing an appointment | `Appointment.additionalNotes`, `Appointment.complete(additionalNotes)`, `ConsultationController.endConsultation(additionalNotes)` | CO6, SO06 diagram |
| Payments and prescriptions | No class to remove: the Iteration II design diagram had none. The domain model lost Invoice, Payment, Prescription, PrescriptionItem, Medication and MedicalService.fee. | Board decision |
| Persistence (Part 1, Data Mapper) | `SqliteDataMapper`, `SqliteDatabase`, `restore(...)` on `HealthcareProfessional`, `Patient`, `TimeSlot` and `Appointment`, `ProfessionalRegistry.add`, `ActivityLog.add`, `CsvImportExport.addWaitlistPatientInfo` | Part 1, [../persistence/](../persistence/persistence-class-diagram.svg) |
| Front desk operations | `PatientRegistry.search`, `BookingController.searchPatients`, `BookingController.registerArrival`, `BookingController.cancelAppointment` | SO11, SO14 and SO17 |
| CSV file and booking failures | `CsvFile`, `OverlappingAppointmentException`, `SlotUnavailableException` | SO31, SO32 and UC1 E5a and E5b |
| TA feedback (Iteration II) | Waitlist and Resource design classes (`WaitlistController`, `WaitingList`, `WaitlistEntry`, `WaitlistOffer`, `MedicalService`, `ResourceRequirement`, `Resource`, ...) | PR #7 |

The Gateway: `ICalExportController` depends only on the `ICalGateway` interface; `ICal4jGateway` realizes it and is the only class that imports ical4j.

## Diagram against code

The implemented classes and operations shown were checked by hand against the code in `iteration2/poc/src`. The «design only» label marks planned behavior in UC2, UC3, NC6, waitlist and resources. The tests in `iteration2/poc/test` cover booking with a referral type, closing with additional notes, and export by referral type.
