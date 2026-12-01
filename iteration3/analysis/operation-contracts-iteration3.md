# Iteration III: operation contracts

Contracts changed or retired in Iteration III, in the same format as the earlier contracts (lecture 8: preconditions, then postconditions in the past tense as instance creation or deletion, attribute modification, and associations formed or broken). Names refer to the Iteration III domain model ([domain-model.svg](domain-model.svg)). Contracts not listed here are unchanged.

## Index

| Contract | Status in Iteration III | Where |
|----------|-------------------------|-------|
| CO2 bookTimeSlot(timeSlot, referralType) | changed: new parameter and postcondition | `iteration2/analysis/UC1-operation-contracts.md` (edited in place, version 2.1) |
| CO4 startConsultation(appointment) | unchanged | `iteration1/SOEN342-SSDs-and-Operation-Contracts.pdf` |
| CO5 enterConsultationNotes(reasonForVisit, findings, diagnosis) | unchanged | same |
| CO6 endConsultation(additionalNotes) | changed: new parameter and postcondition; prescription note removed | below |
| CO7 abandonConsultation() | clarified: additional notes are discarded | below |
| CO19 generateInvoice(appointment) | retired (Board decision) | below |
| CO20 recordPayment(invoice, amount, method) | retired (Board decision) | below |
| CO23 issuePrescription(consultation, items, instructions) | retired (Board decision) | below |
| CO22 viewClinicalRecord(patientNumber) | unchanged; the record has no prescriptions to show | `iteration1/SOEN342-SSDs-and-Operation-Contracts.pdf` |
| CO35 exportAppointmentsToICal(selection, startDate, destinationFile) | new (Part 2) | [ical-export.md](ical-export.md) |

## Contract CO6: endConsultation

**Operation:** endConsultation(additionalNotes: Optional\<Text\>)

**Cross references:** UC2 Conduct Consultation, M6 to M10; E7a.1-2. SO06. SSD: [ssd/so04-so07-uc2-conduct-consultation.svg](ssd/so04-so07-uc2-conduct-consultation.svg).

**Preconditions:**
- SO04 established the consultation context for Appointment a, Patient p and the authorized Healthcare Professional.
- SO05 supplied the consultation notes.
- The consultation has not been abandoned or ended; no Consultation has been recorded for a.
- a.status is BOOKED or ARRIVED.

**Postconditions (successful save):**
1. Instances: a Consultation c and an ActivityRecord ar were created. Nothing was deleted.
2. Attributes:
   - c.diagnosis was set to the submitted diagnosis; c.observations was set to the submitted reason for visit and findings.
   - a.status was set to COMPLETED.
   - a.additionalNotes was set to additionalNotes, if non-empty text was given. If none was given, a.additionalNotes was left empty (no text).
   - ar.timestamp, ar.action and ar.performedBy were set to the recording time, "recorded Consultation" and the identified professional.
3. Associations: a was associated with c (Appointment *results in* Consultation); the Patient's ClinicalRecord cr was associated with c (*contains*); ar was associated with p (*concerns*).

**Failures:** E7a (save failure): no Consultation or link was recorded, a.status and a.additionalNotes stayed unchanged, no success ActivityRecord was created.

**Notes:** additionalNotes is the free-text field the Board asked for when an appointment is closed and finalized. It replaces the removed payment and prescription tracking: details such as an amount paid at the desk or medication advice are written there as text, and no Invoice, Payment or Prescription exists. The Iteration I note that prescriptions and follow-ups are staged and linked to c is reduced to follow-ups (NC9). The notes are kept on the Appointment and not on the Consultation, because they belong to the appointment as a whole (staff can read them) and not to the clinical content.

## Contract CO7: abandonConsultation (clarified)

**Operation:** abandonConsultation()

**Postconditions:** unchanged from Iteration I (no instance, attribute or association changed). Clarification: any additional notes typed before abandoning are discarded with the unsaved consultation notes; a.additionalNotes is unchanged.

## Retired contracts

| Contract | Why it is retired | What replaces it |
|----------|-------------------|------------------|
| CO19 generateInvoice(appointment) | The Board excluded fees for uninsured services and invoices. Invoice is no longer in the domain model, and MedicalService no longer has a fee. | none; details go in `Appointment.additionalNotes` (CO6) |
| CO20 recordPayment(invoice, amount, method) | Payments are excluded; Payment is no longer in the domain model. | none; same as above |
| CO23 issuePrescription(consultation, items, instructions) | Prescription tracking and transfer to pharmacies are excluded; Prescription, PrescriptionItem and Medication are no longer in the domain model. | none; medication advice goes in the consultation's treatment recommendations or in the additional notes |

System operations SO19, SO20 and SO23 are retired with them. Their numbers are not reused.
