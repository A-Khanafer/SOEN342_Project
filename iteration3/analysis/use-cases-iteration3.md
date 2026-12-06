# Iteration III: use case changes

Use case diagram: [use-case-diagram.svg](use-case-diagram.svg) (PNG alongside, PlantUML source [use-case-diagram.puml](use-case-diagram.puml)). It replaces the Iteration II diagram, now in `archives/iteration2/analysis/use-case-diagram.svg`.

## What changed and why

| Change | Reason | Where it shows |
|--------|--------|----------------|
| NC5 Process Uninsured Payment removed, with its actor link | Board of Directors: no fees for uninsured services, no invoices, no transfer to RAMQ or other external systems | use case diagram; contracts CO19 and CO20 retired |
| NC8 Issue Prescription removed, with its «extend» to UC2 ([medication needed, step 5]) | Board of Directors: no prescription tracking, no transfer to pharmacies | use case diagram; UC2 extension 5a removed; contract CO23 retired |
| Additional notes when closing an appointment | Board of Directors: extra details are written as free text when the appointment is closed and finalized | UC2 step 6 and contract CO6 (`endConsultation(additionalNotes)`); `Appointment.additionalNotes` |
| C3 Export Appointments to iCal (SO35) added, actor Administrative Staff | Iteration III handout, iCal integration (Part 2) | use case diagram; scenario and CO35 in [ical-export.md](ical-export.md) |
| Referral type saved with an appointment | Needed to export by type of referral (SO35); agreed with Elias | UC1 step M4 below; contract CO2 (`bookTimeSlot(timeSlot, referralType)`); `Appointment.referralType` |

C3 has no «include» or «extend»: it is its own staff goal, started from the menu, and it reuses no other use case's steps. It is named in the same style as C1 and C2 (import and export features).

Every other use case, actor link and relationship of Iteration II is unchanged.

## UC2 Conduct Consultation (revised)

The full revised use case is in [UC2-conduct-consultation-v2.pdf](UC2-conduct-consultation-v2.pdf) (source [UC2-conduct-consultation-v2.md](UC2-conduct-consultation-v2.md)). It replaces the Iteration 1 version, now in `archives/iteration1/UC2-conduct-consultation.pdf`. The changes are summarized below.

**Stakeholders and interests.** Administrative Staff: wants the Appointment marked completed so the schedule is right, and can read the additional notes. Does not see the clinical content. *(Iteration I said "so the Schedule and any Invoice are right".)*

**Success guarantee.**
- A Consultation is recorded, linked to the Appointment, with the Healthcare Professional's notes.
- The Patient's ClinicalRecord includes the new Consultation.
- The Appointment is marked completed, with the additional notes if any were given.
- ActivityRecords are saved for opening the ClinicalRecord and for recording the Consultation.
- Any follow-up Appointment made through Request Follow-up Appointment is linked to the Consultation. *(The Prescription is removed from this line.)*

**Main success scenario** (steps 2 and 6 to 8 change):

1. Unchanged.
2. The System verifies that the Appointment is booked or that the Patient has arrived (status BOOKED or ARRIVED), that it is scheduled for today, and that it is assigned to this HealthcareProfessional. *(Iteration I said "confirmed". The system has no confirmed status.)*
3. to 5. Unchanged.
6. The Healthcare Professional requests to end the consultation and, if needed, writes additional notes about the appointment (free text, optional), such as advice about medication or instructions for the Patient.
7. The System records a Consultation with the notes, links it to the Appointment, and adds it to the Patient's ClinicalRecord.
8. The System marks the Appointment completed and saves the additional notes with it.
9. and 10. Unchanged.

**Extensions.**
- 5a (Issue Prescription) is removed. Medication advice can go in the consultation's treatment recommendations or in the additional notes; the system no longer records prescriptions.
- 5b (Request Follow-up Appointment) is unchanged and keeps its label 5b.
- 7a: the additional notes are not saved either; the Appointment stays as it was.
- \*a: unsaved notes and additional notes are discarded.

**Open issues.** The Iteration I question "For uninsured services, is the Invoice made at the end of the Consultation or later?" is closed: invoices are out of scope (Board decision).

SSD: [ssd/so04-so07-uc2-conduct-consultation.svg](ssd/so04-so07-uc2-conduct-consultation.svg). Contracts: [operation-contracts-iteration3.md](operation-contracts-iteration3.md).

## UC1 Request Appointment (revised step)

Edited in place in `iteration2/analysis/UC1-request-appointment-v2.md` (version 2.1, PDF regenerated). Step 4 now reads:

> 4. The Administrative Staff agrees on one TimeSlot with the Patient and selects it, giving the type of referral for the appointment (None or Specialist referral; None if not given).

Step 6 records the Appointment with that referral type.

The referral type is a label on the Appointment so that staff can select appointments by it (SO35). It does not create or check a Referral (UC3). SSDs: `iteration2/analysis/ssd/so01-so03-uc1-request-appointment-*.svg` now show `bookTimeSlot(timeSlot, referralType)`.

## Non-critical use cases (brief format, changes to `iteration1/non_critical_usecases.md`)

- **Process Uninsured Payment:** removed.
- **Issue Prescription (extends Conduct Consultation):** removed.
- **View Clinical Record:** the system shows the record's consultations, including observations, diagnoses and treatment recommendations. *(Prescriptions are removed from the list.)* The appointment's additional notes are not clinical information and are visible to staff.
- **Manage Appointment:** unchanged. Cancelling never touches an invoice (there are none).
