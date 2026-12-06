---
title: "UC2: Conduct Consultation (revised for Iteration III)"
subtitle: "SOEN 342 Appointment Tracking System (Ryan Helou)"
date: "Version 2, December 6, 2026. Replaces the Iteration 1 version (archives/iteration1/UC2-conduct-consultation.pdf)."
---

**Scope:** Appointment Tracking System

**Level:** User goal

**Primary actor:** Healthcare Professional

**Related use cases:** extended by NC9 Request Follow-up Appointment (5b), as in the Iteration III use case diagram. The system operations are SO04 startConsultation, SO05 enterConsultationNotes, SO06 endConsultation and SO07 abandonConsultation.

# Stakeholders and interests

- **Healthcare Professional:** wants quick access to the Patient's ClinicalRecord and wants to record what happened in the visit accurately.
- **Patient:** wants to be treated, and wants their clinical information seen only by authorized Healthcare Professionals.
- **Administrative Staff:** wants the Appointment marked completed so the schedule is right, and can read the additional notes. Does not see the clinical content.
- **Clinic:** wants every access to clinical information saved in the ActivityRecord, for accountability and confidentiality.

# Preconditions

- The Healthcare Professional has been identified by the system.
- The Patient is present at the ClinicLocation.

# Success guarantee (postconditions)

- A Consultation is recorded, linked to the Appointment, with the Healthcare Professional's notes.
- The Patient's ClinicalRecord includes the new Consultation.
- The Appointment is marked completed, with the additional notes if any were given.
- ActivityRecords are saved for opening the ClinicalRecord and for recording the Consultation.
- Any follow-up Appointment made through NC9 Request Follow-up Appointment is linked to the Consultation.

# Main success scenario

1. The Healthcare Professional requests to start the consultation and gives the Appointment.
2. The System verifies that the Appointment is booked or that the Patient has arrived (status BOOKED or ARRIVED), that it is scheduled for today, and that it is assigned to this HealthcareProfessional.
3. The System verifies that the Healthcare Professional is authorized to see clinical information and presents the Patient's ClinicalRecord.
4. The System saves an ActivityRecord that the Healthcare Professional opened the Patient's ClinicalRecord.
5. The Healthcare Professional gives the consultation notes (reason for the visit, findings, diagnosis).
6. The Healthcare Professional requests to end the consultation and, if needed, writes additional notes about the appointment (optional free text, for example advice about medication or instructions for the Patient).
7. The System records a Consultation with the notes, links it to the Appointment, and adds it to the Patient's ClinicalRecord.
8. The System marks the Appointment completed and saves the additional notes with it.
9. The System saves an ActivityRecord of the Consultation being recorded.
10. The System confirms to the Healthcare Professional that the Consultation is recorded.

# Extensions

**2a.** The Appointment is not found, or its status is not BOOKED or ARRIVED (for example, it was cancelled or is already completed):

> 1. The System informs the Healthcare Professional that the Appointment can't be used for a consultation.
> 2. Use case ends (failure: no Consultation recorded, nothing changed).

**2b.** The Appointment is assigned to a different HealthcareProfessional:

> 1. The System refuses and saves an ActivityRecord of the refused attempt.
> 2. Use case ends (failure: no Consultation recorded, ClinicalRecord not shown).

**3a.** The user's role does not give access to clinical information (for example, Administrative Staff):

> 1. The System refuses to show the ClinicalRecord and saves an ActivityRecord of the refused attempt.
> 2. Use case ends (failure: no Consultation recorded, ClinicalRecord not shown).

**5b.** The Healthcare Professional decides the Patient needs to come back:

> 1. The Healthcare Professional performs NC9 Request Follow-up Appointment.
> 2. Resume at step 5.

**7a.** The System cannot save the Consultation:

> 1. The System reports the problem to the Healthcare Professional and records nothing. The additional notes are not saved either.
> 2. The Appointment keeps its status (BOOKED or ARRIVED).
> 3. Use case ends (failure: no Consultation recorded, Appointment not completed).

**\*a.** At any time before step 7, the Healthcare Professional abandons the consultation:

> 1. The System discards the unsaved notes and additional notes.
> 2. The Appointment keeps its status (BOOKED or ARRIVED). The ActivityRecord of the ClinicalRecord being opened is kept.
> 3. Use case ends (no Consultation recorded).

# Special requirements

- Only Healthcare Professionals can see the content of a ClinicalRecord or a Consultation.
- Every access to a ClinicalRecord, allowed or refused, is saved in the ActivityRecord.
- The additional notes are plain text. They are not clinical data, so Administrative Staff can read them.

# Technology and data variations

- In step 5 the notes may be typed or dictated.

# Frequency of occurrence

Many times a day, once for every Patient a Healthcare Professional sees.

# Open issues

- Can a Consultation happen without an Appointment, like a walk-in?
- Who marks a no-show, and does that belong to another use case?
- Should unsaved notes be kept as a draft if saving fails in 7a?

# Change log (Iteration 1 to Iteration III)

| Where | Change | Why |
|-------|--------|-----|
| Steps 2, 2a, 7a, \*a | "Confirmed" replaced by status BOOKED or ARRIVED. | The system has no confirmed status. An Appointment is BOOKED, ARRIVED, COMPLETED or CANCELLED. |
| Step 6, step 8, success guarantee | Additional notes added when the appointment is closed. | Board of Directors: extra details are written as free text when the appointment is closed and finalized (SO06, CO6). |
| Extension 5a | Removed (Issue Prescription). | Board of Directors: no prescription tracking. |
| Stakeholders, open issues | Invoice removed. | Board of Directors: no fees for uninsured services and no invoices. |
| Success guarantee | Prescription removed from the linked items. | Same as 5a. |
| Frequency of occurrence | Added. | Missing from the Iteration 1 version. |
