# System Sequence Diagrams and Operation Contracts

SOEN 342 Appointment Tracking System, Iteration III

![UC3 success, correction and cancellation](ssd/uc3-issue-referral-success.png){ width=90% }

\newpage

![UC3 terminal failures](ssd/uc3-issue-referral-failure.png){ width=94% }

\newpage

## Operation contracts

### CO4 startConsultation

**Operation** `startConsultation(appointment: AppointmentRef)`

**Cross references** UC2 M1 to M4, E2a.1, E2b.1 and E3a.1. SO04.

**Preconditions** The requesting user is identified. The Patient is present at the ClinicLocation for the intended consultation. The system checks the Appointment's eligibility and the user's clinical authorization.

**Postconditions**

1. Instances. For allowed access or an E2b or E3a refusal, an ActivityRecord ar was created. No Consultation was created and nothing was deleted.
2. Attributes. For those outcomes, ar.timestamp recorded the attempt time, ar.action recorded the outcome, and ar.performedBy identified the actor. The Appointment and clinical attributes were unchanged.
3. Associations. If the Patient p was known, ar was associated with p through concerns. No clinical association changed.

**Failures** E2a ends the use case with no changes if the Appointment is missing or its status is outside BOOKED or ARRIVED. E2b refuses an Appointment assigned to another professional, logs the refusal and ends the use case. E3a refuses a disallowed role, logs the refusal and ends the use case. The system returns no ClinicalRecord and creates no Consultation on refusal.

**Notes** Success requires status BOOKED or ARRIVED, an Appointment scheduled for today and assigned to the current HealthcareProfessional h, and clinical authorization. The system returns p's ClinicalRecord and establishes unfinished consultation context. The scenario does not specify a separate outcome for an Appointment on a different day.

### CO5 enterConsultationNotes

**Operation** `enterConsultationNotes(reasonForVisit: Text, findings: Text, diagnosis: Text)`

**Cross references** UC2 M5 and E5b returning to M5. SO05.

**Preconditions** SO04 established unfinished consultation context for the authorized HealthcareProfessional, Appointment a and Patient p. The consultation has not ended or been abandoned.

**Postconditions**

1. Instances. No persistent instance was created or deleted.
2. Attributes. No persistent attribute changed.
3. Associations. No persistent association was formed or broken.

**Failures** The scenario specifies no note validation failure or required field.

**Notes** The submitted reason, findings and diagnosis became unsaved notes available to SO06. The reason and findings go into Consultation.observations when saved. How repeated submissions are combined is unspecified. The scenario provides no inputs for treatmentRecommendations or followUpRequired.

\newpage

### CO8 beginReferral

**Operation** `beginReferral(patientNumber: PatientNumber)`

**Cross references** UC3 M1 to M2, E2a.1 and E2b.1. SO08.

**Preconditions** The requesting user is identified. The system checks authorization and looks for a Patient with the given patientNumber.

**Postconditions**

1. Instances. An accepted start created no persistent instance. On E2a or E2b refusal, an ActivityRecord ar was created. No Patient or Referral was created.
2. Attributes. An accepted start changed no persistent attributes. On refusal, ar.timestamp recorded the attempt time, ar.action recorded the refusal reason, and ar.performedBy identified the actor.
3. Associations. An accepted start formed no persistent association. On refusal, ar was associated with the Patient through concerns if a Patient was found. Otherwise the optional Patient endpoint stayed empty.

**Failures** E2a refuses an unauthorized role and ends the use case. E2b reports that the Patient must be registered and ends the use case. A disallowed role receives no clinical information.

**Notes** An accepted start established unfinished internal referral context for the authorized HealthcareProfessional h and Patient p. No Referral was recorded. The system can ask for referral details. If the Patient is missing, the submitted number can appear in ar.action.

### CO9 issueReferral

**Operation** `issueReferral(medSpecialty: MedSpecialtyRef, clinicalReason: Text, receivingProfessional: Optional<HealthcareProfessionalRef>)`

**Cross references** UC3 M3 to M8, E3a.1, E3b.1, E3c.1, E4a.1, E5a.1 and E6a.1. SO09.

**Preconditions** SO08 established context for registered Patient p and authorized issuing HealthcareProfessional h. The references identify existing MedSpecialty s and, if supplied, an existing HealthcareProfessional receiver.

**Postconditions**

1. Instances. On success, a Referral r and an ActivityRecord ar were created. On E3a, E3c, E4a or E5a refusal, only ar was created. Nothing was deleted.
2. Attributes. On success, r.clinicalReason was set to clinicalReason and r.issueDate to today's date. Initial priority and status were unspecified. On success or one of those refusals, ar.timestamp recorded the attempt time, ar.action recorded the outcome, and ar.performedBy identified the actor.
3. Associations. On success, p was associated with r through concerns, h was associated with r through refers, and r was associated with s through requests specialty. If a receiver was supplied, r was associated with the receiver through requests professional. No ExternalPhysician issuer was linked. On success or one of those refusals, ar was associated with p through concerns.

**Failures** E3a asks for a missing reason and returns to M3. E3c asks for another receiver or none if the receiver lacks the specialty, then returns to M3. E4a ends the use case if the specialty is unavailable. E5a presents the existing open Referral and ends the use case. E6a reports a save failure and ends the use case. No new Referral or links were recorded on failure. Earlier audits remained. The source leaves the E6a audit unresolved.

**Notes** The system checks the reason, any receiver's specialty, specialty availability, and whether an open duplicate exists. Specialty availability requires a HealthcareProfessional with s who practises at a ClinicLocation. A matching optional receiver continues at M4 (E3b). Success presents r without booking an Appointment. The source leaves the meaning of open undefined.

\newpage

### CO10 cancelReferral

**Operation** `cancelReferral()`

**Cross references** UC3 E\*a.1, before M6. SO10.

**Preconditions** The requesting HealthcareProfessional and Patient have unfinished internal referral context. No Referral has been recorded for it.

**Postconditions**

1. Instances. No persistent Referral or other business instance was created or deleted.
2. Attributes. No persistent attribute changed. No existing Referral was assigned a cancelled status.
3. Associations. No association was formed or broken. Previously saved refusal ActivityRecords and their associations remained.

**Failures** The scenario specifies no failure when the preconditions hold.

**Notes** The unfinished referral was discarded and UC3 ended. The scenario does not specify an audit for voluntary cancellation. Earlier domain changes remained.

### CO11 searchPatients

**Operation** `searchPatients(text: String)`

**Cross references** NC4 S1 to S3a, NC1 S2, NC6 S2 and NC7 S1a. SO11.

**Preconditions** The identified actor is Administrative Staff or a HealthcareProfessional performing a patient search.

**Postconditions**

1. Instances. No persistent instance or ActivityRecord was created or deleted.
2. Attributes. No Patient, Insurance or other persistent attribute changed.
3. Associations. No persistent association was formed or broken.

**Result** The system returned Patients matching a phone number, patient number, insurance number, date of birth (`YYYY-MM-DD`), or part of a first or last name. Name matching ignores case and accents. Blank text or a search with no matches returned an empty list.

**Notes** This search returns administrative matches. Clinical access is handled separately.

\newpage

### CO12 selectPatient

**Operation** `selectPatient(patientNumber: PatientNumber)`

**Cross references** NC4 S3b to S4 and NC1 S2 to S3a. SO12.

**Preconditions** The identified staff member or HealthcareProfessional selects Patient p from the preceding search results using p.patientNumber.

**Postconditions**

1. Instances. No persistent instance was created or deleted by administrative selection.
2. Attributes. No persistent attribute changed.
3. Associations. No persistent association was formed or broken. The selected Patient became the interaction context.

**Failures** The scenario specifies no response for an unknown or stale selection.

**Notes** The system returns permitted Patient details. Administrative Staff receive administrative information. In Register Arrival, the response includes today's Appointments. Clinical disclosure requires authorization and auditing.

### CO13 findAppointments

**Operation** `findAppointments(patientNumber: PatientNumber)`

**Cross references** NC2 S1a. SO13.

**Preconditions** An identified Administrative Staff member is managing Appointments for the existing Patient p identified by patientNumber.

**Postconditions**

1. Instances. No persistent instance was created or deleted.
2. Attributes. No persistent attribute changed.
3. Associations. No persistent association was formed or broken.

**Failures** Unknown patients, empty results and retrieval failures are unspecified.

**Notes** The system returns administrative information about p's existing Appointments through books. This lookup is inferred from NC2. A separate incoming event still needs an expanded scenario and SSD. The lookup does not filter by date, confirm or cancel an Appointment, or create an audit.

\newpage

### CO14 registerArrival

**Operation** `registerArrival(appointment: AppointmentRef)`

**Cross references** NC1 S3b to S4. SO14.

**Preconditions** An identified Administrative Staff member registers Patient p's arrival and selects existing Appointment a from p's Appointments for today.

**Postconditions**

1. Instances. ActivityRecord ar was created. Appointment a and Patient p were retained.
2. Attributes. a.arrivalTime was set to arrival registration time t and a.status was set to ARRIVED. ar.timestamp was set to t, ar.action described arrival registration, and ar.performedBy identified the actor.
3. Associations. ar was associated with p through concerns. Existing Appointment associations were retained.

**Failures** Repeated arrival, invalid prior status and save failure behavior are unspecified.

### CO15 confirmAppointment

**Operation** `confirmAppointment(appointment: AppointmentRef)`

**Cross references** NC2 S1b and S4 to S5. SO15.

**Preconditions** An identified Administrative Staff member has found existing Appointment a for Patient p and chosen confirmation.

**Postconditions in the original NC2 contract**

1. Instances. ActivityRecord ar was created. Appointment a was retained.
2. Attributes. a.status was set to confirmed. ar.timestamp recorded the event time, ar.action described Appointment confirmation, and ar.performedBy identified the actor.
3. Associations. ar was associated with p through concerns. Existing Appointment associations were retained.

**Failures** Permitted prior statuses, repeat confirmation and save failure outcomes are unspecified.

**Notes** The original confirmation records a status change. It reserves no second slot and changes no schedule attributes. Iteration III has no confirmed status. The NC2 confirmation outcome needs to be specified for the current model.

\newpage

### CO16 rescheduleAppointment

**Operation** `rescheduleAppointment(appointment: AppointmentRef, newDateTime: DateTime)`

**Cross references** NC2 S1b, S2 to S3 and S5. SO16.

**Preconditions** An identified Administrative Staff member has selected existing Appointment a for Patient p. The same HealthcareProfessional h and ClinicLocation l are used.

**Postconditions**

1. Instances. On accepted rescheduling, ActivityRecord ar was created and a retained its identity.
2. Attributes. a.dateTime was set to newDateTime. ar.timestamp recorded the event time, ar.action described rescheduling, and ar.performedBy identified the actor.
3. Associations. ar was associated with p through concerns. a retained its existing Patient, HealthcareProfessional, ClinicLocation and MedicalService associations.

**Failures** If the requested time fails validation, the proposed guarantee is that a.dateTime stays the same. The brief leaves the refusal response, retry, auditing and storage failure behavior unspecified.

**Notes** The brief leaves the rescheduled status and interval duration unspecified. Booking occupancy is derived from the Appointment. Working hours stay the same.

### CO21 recordExternalReferral

**Operation**\
`recordExternalReferral(patientNumber: PatientNumber, physician: ExternalPhysicianInput,`\
`issueDate: Date, clinicalReason: Text, priority: ReferralPriority,`\
`requestedSpecialty: Optional<MedSpecialtyRef>,`\
`requestedProfessional: Optional<HealthcareProfessionalRef>)`

**Cross references** NC6 S2 to S4. SO21.

**Preconditions** An identified Administrative Staff member has found registered Patient p and is recording the Patient's externally issued referral.

**Postconditions**

1. Instances. On accepted recording with a resolved issuer, Referral r and ActivityRecord ar were created. ExternalPhysician e was created if new. Otherwise the existing e was reused.
2. Attributes. r.issueDate, r.clinicalReason and r.priority were set to the supplied values, and r.status was set to pending. A new e received physician.name, licenseNumber and contact. An existing e kept its values. ar.timestamp recorded the event time, ar.action described the recording, and ar.performedBy identified the actor.
3. Associations. p was associated with r through concerns and e was associated with r through refers. If supplied, r was associated with requestedSpecialty through requests specialty, requestedProfessional through requests professional, or both. ar was associated with p through concerns. No internal issuer association was formed.

**Failures** Duplicate external Referrals, unresolved physicians, invalid targets and save failure behavior are unspecified.

**Notes** The model requires exactly one issuer and at least one requested target. Physician matching and Administrative Staff clinical permissions need clarification. Recording the Referral creates no Appointment. Expiry and single use are unspecified.

\newpage

### CO22 viewClinicalRecord

**Operation** `viewClinicalRecord(patientNumber: PatientNumber)`

**Cross references** NC7 S1b to S4 and the UC2 special requirement on ClinicalRecord access. SO22.

**Preconditions** The identified actor has found Patient p, who has ClinicalRecord cr. The system checks clinical authorization during the operation.

**Postconditions**

1. Instances. For permitted access, ActivityRecord ar was created and the clinical objects were retained.
2. Attributes. ar.timestamp recorded the access time, ar.action described opening cr, and ar.performedBy identified the actor. Clinical content stayed the same.
3. Associations. ar was associated with p through concerns. Existing clinical associations were retained.

**Failures** Denied access returned no clinical content. Under the UC2 special requirement, a denial ActivityRecord was created with the attempt time, the refusal and the actor. It was associated with p through concerns when p was known. Unknown patients and audit failures have no specified outcome.

**Notes** The system returns permitted Consultations. UC2 opens its record through startConsultation.

### CO24 requestFollowUpAppointment

**Operation**\
`requestFollowUpAppointment(consultation: ConsultationRef,`\
`medicalService: MedicalServiceRef, timeFrame: DateRange)`

**Cross references** NC9 S1 to S3 and UC2 E5b. SO24.

**Preconditions** The actor is the HealthcareProfessional h conducting the consultation for Patient p. When a successful booking is saved, Consultation c must exist or be saved at the same time. UC2 E5b occurs before that point.

**Postconditions**

1. Instances. On a successful booking, a follow-up Appointment f and an ActivityRecord ar were created.
2. Attributes. Under an agreed selection and lifecycle rule, f.dateTime was set to chosenTime within timeFrame and f.status was set to chosenStatus. Those values are unspecified. ar.timestamp recorded the booking time, ar.action described follow-up booking, and ar.performedBy identified the actor. No unconditional change to c.followUpRequired was specified.
3. Associations. p was associated with f through books. h was associated with f through is booked for. f was associated with medicalService through is for and chosenLocation through held at. c was associated with f through requests follow-up. ar was associated with p through concerns. The original Consultation and Appointment stayed linked.

**Failures** Unavailable times, concurrent slot loss, cancellation and save failures are unspecified.

**Notes** The brief supplies a service and time frame, looks up open times and states that a booking is made. It leaves the exact time, location and initial status unspecified. Consultation timing and the applicable scheduling and referral rules need clarification.

\newpage

### CO25 createAvailability

**Operation**\
`createAvailability(professional: HealthcareProfessional, location: ClinicLocation,`\
`startDate: LocalDate, endDate: LocalDate, pattern: RecurrencePattern,`\
`startTime: LocalTime, endTime: LocalTime, slotMinutes: int)`

**Cross references** Make Availability, SO25. [Make Availability SSD](../../iteration2/analysis/ssd/so25-make-availability.svg).

**Preconditions** The system has identified the Administrative Staff member and resolved the HealthcareProfessional and ClinicLocation for the request.

**Postconditions**

1. Instances. A TimeSlot was created for each full slot that fit the time window on a date selected by pattern, including either date bound if it matched. No existing instance was deleted.
2. Attributes. Each TimeSlot's date was set to its matching date. Its startTime was set to the corresponding slot boundary in the daily window. Its endTime was set to startTime plus slotMinutes, and its status was set to OPEN.
3. Associations. Each TimeSlot was associated with professional through has availability and with location through applies at.

**Failures** Missing input, a reversed date range, an end time at or before the start time, or a nonpositive slot length caused an input error. If any new TimeSlot overlapped an existing slot for the same professional on that date, the whole request was rejected and the conflicting slots were reported. Slots that only touch may share a boundary. On failure, no TimeSlot was added to the schedule.

**Result** The created TimeSlots were returned. The list was empty if no date matched or no full slot fit.

### CO26 searchAvailability

**Operation** `searchAvailability(criteria: SearchCriteria)`

**Cross references** Search Availability, SO26, and UC1 M3. [Search Availability SSD](../../iteration2/analysis/ssd/so26-search-availability.svg).

**Preconditions** The system has identified the Administrative Staff member. The slot schedule is available for searching and may be empty.

**Postconditions**

1. Instances. No domain instance was created or deleted.
2. Attributes. No domain attribute was modified.
3. Associations. No domain association was formed or broken.

**Result** The system returned the OPEN TimeSlots that matched all supplied criteria, sorted by date and startTime. The optional fields were professional, specialty, fromDate and toDate. A specialty matched through the slot's HealthcareProfessional. Date bounds were inclusive. Empty criteria returned all OPEN slots. A search with no matching slot returned an empty list.
