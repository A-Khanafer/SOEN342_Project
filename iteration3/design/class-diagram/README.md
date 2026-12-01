# Design class diagram, Iteration III

[design-class-diagram.svg](design-class-diagram.svg) (source `design-class-diagram.mmd`, PNG alongside). It replaces the Iteration II diagram in `iteration2/design/class-diagram/` and keeps everything in it except the changes below.

## Changes from Iteration II

| Change | Classes | Source |
|--------|---------|--------|
| iCal export added (Gateway pattern) | `ICalExportController`, `ExportSelection`, `ExportResult`, `CalendarEvent`, «interface» `ICalGateway`, `ICal4jGateway`; `Appointment.isExportableFrom`, `Appointment.toCalendarEvent` | Part 2, [../ical-export/README.md](../ical-export/README.md) |
| Export by referral type | `ExportSelection.forReferralType(referralType)` | CO35, Iteration III |
| Referral type saved at booking | enumeration `ReferralType`; `Appointment.referralType`, `getReferralType()`, new constructor; `AppointmentRegistry.book(patient, slot, referralType)`; `BookingController.bookTimeSlot(ts, referralType)` | CO2 |
| Additional notes when closing an appointment | `Appointment.additionalNotes`, `getAdditionalNotes()`, `complete(additionalNotes)` (replaces the design-only `complete(c)`); `ConsultationController.endConsultation(additionalNotes)` | CO6, SO06 diagram |
| Payments and prescriptions | No class to remove: the Iteration II design diagram had none. The domain model lost Invoice, Payment, Prescription, PrescriptionItem, Medication and MedicalService.fee. | Board decision |
| Persistence (Part 1) | Not drawn yet. The SQLite data source classes are added from the code once Part 1 is merged, so the diagram never shows classes that do not exist. | Part 1 |

The Gateway: `ICalExportController` depends only on the `ICalGateway` interface; `ICal4jGateway` realizes it and is the only class that imports ical4j.

## Diagram against code

Checked on Dec 1 against `iteration2/poc/src`: every class marked Part A, B, C or 2 exists in Java with the attributes and operations shown, checked with a script that compares the diagram to the source. The exceptions are the operations used only by the UC2 and UC3 designs, which are not coded yet: `AppointmentRegistry.find`, `Appointment.canStart`, `Appointment.isAssignedTo`, `Patient.getClinicalRecord`, `findOpenReferral`, `makeReferral` and `addReferral` (see `iteration2/design/cross-review.md`). Classes marked "design only" are not coded yet. The tests in `iteration2/poc/test` cover booking with a referral type, closing with additional notes, and export by referral type.
