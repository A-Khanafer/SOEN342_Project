# Design class diagram (partial design model)

[Design class diagram](design-class-diagram.svg) ([Mermaid source](design-class-diagram.mmd), [PNG export](design-class-diagram.png)). The baseline comes from the SO01–SO10 and SO18 interaction diagrams and the PoC in `iteration2/poc/src`. The feedback revision adds the waitlist and resource design for W1–W4 and R1. Classes and proposed members labeled `design only` describe planned Java design. Solid arrows show navigability and have multiplicities at both ends. Dashed arrows show dependencies.

## Where each class comes from

| Class | Interaction diagrams that use it | In PoC code |
|-------|----------------------------------|-------------|
| BookingController | SO01, SO02, SO03, SO18 | yes (Part C) |
| PatientRegistry | SO01, SO18 | yes (Part C) |
| AppointmentRegistry | SO02, SO04 | yes (Part C); `find(appointmentId)` is UC2 design only |
| ActivityLog | SO02, SO18, SO04, SO06 | yes (Part C) |
| ActivityRecord | SO02, SO04, SO06, SO08, SO09 | yes (Part C) |
| Patient | SO01, SO02, SO18, SO04, SO08, SO09 | yes (Part B) |
| Insurance, InsuranceType | SO18 | yes (Part B) |
| TimeSlot, SlotStatus | SO02, SO04 | yes (Part B) |
| Appointment, AppointmentStatus | SO02, SO04, SO06 | yes (Part B) |
| HealthcareProfessional | SO04, SO08, SO09 | yes (Part B) |
| MedSpecialty | SO09 | yes (Part B) |
| ConsultationController, UserAccount, ConsultationNotes, ClinicalRecord, Consultation | SO04-SO07 | design only (UC2) |
| ReferralController, UserSession, ClinicRecords, Referral | SO08-SO10 | design only (UC3) |
| ClinicLocation | reached through TimeSlot in SO02 and SO04 | yes (Part B) |
| AvailabilityService, SearchCriteria | SO26 searchAvailability (included in UC1 at M3); SO25 | yes (Part B) |
| ProfessionalRegistry | SO09 (ClinicRecords keeps it); SO25 | yes (Part B) |
| RecurrencePattern, DailyPattern, WeeklyPattern, MonthlyPattern | SO25 createAvailability parameter | yes (Part B) |
| CsvImportExport, ImportResult, WaitlistPatientInfo | SO31, SO32 (Part A SSDs) | yes (Part A) |
| ConsoleMenu | UI for the PoC system operations | yes (Part C) |
| WaitlistController, WaitingList, WaitlistEntry, WaitlistOffer, WaitlistStatus, OfferOutcome | W1–W4, SO27–SO30 / CO27–CO30 | design only |
| MedicalService, ResourceRequirement, Resource, ResourceKind, ResourceAvailability | R1, SO33–SO34 / CO33–CO34, UC1 booking and NC2 cancellation | design only |

## Waitlist and resource traceability

| Scenario and contract | Design responsibilities and constraints |
|-----------------------|-----------------------------------------|
| W1 / CO27 | `WaitlistController` coordinates the waitlist use cases and delegates patient lookup, availability and audit to the existing services. `WaitingList` holds entries and rejects equivalent active patient/service/criteria entries. Placement requires the patient's request, no suitable opening and at least one professional, specialty or date criterion. |
| W2 / CO28 | `WaitlistEntry.matches` checks WAITING status, service and all supplied criteria, with inclusive date bounds. `WaitingList.rankCandidates` orders those matches by priority. The controller validates the open slot and service and filters that ordered result using patient overlap and applicable referral and resource checks. The design represents the agreed priority order as an integer. The contracts leave the scale and tie-breaker open. |
| W3 / CO29 | After rechecking eligibility, `WaitlistEntry.recordOffer` records the staff member's telephone offer and outcome for one slot. The controller uses `ActivityLog` to audit the outcome. ACCEPTED leaves the entry WAITING and creates no hold. DECLINED removes the entry only when staff explicitly requests removal. Successful SO02 may fulfil one explicitly linked entry. A failed booking leaves the entry WAITING. |
| W4 / CO30 | `WaitlistEntry.changePriority` updates a WAITING entry with a valid priority. The controller records the change through `ActivityLog`. |
| R1 / CO33–CO34 | `MedicalService` owns the requirements and each `ResourceRequirement` checks kind and permitted units. `Resource` represents one predefined room, equipment or role unit at one clinic location. `BookingController` returns one `ResourceAvailability` query result per requirement with the available units and any quantity shortfall. `AppointmentRegistry` knows active allocations and checks for intersecting intervals on the same date. |
| UC1 SO02 / CO2 and NC2 SO17 / revised CO17 | The pending resource selection belongs to the unfinished booking and its proposed slot. SO02 rechecks the slot, location, distinct permitted units, quantities and availability. Success records the appointment with one medical service and its allocations together with slot occupancy. Cancellation releases both occupancy and active allocations in the design, retains the appointment's service and historical slot, and allows the waitlist query to run after release. |

`WaitlistPatientInfo` is the Java CSV staging class. The diagram's service and allocation associations on `Appointment`, the resource-selection context on `BookingController`, and waitlist fulfilment describe proposed behavior. Existing Java appointments and CSV imports represent bookings using patients and slots.

[Domain waitlist view](../../analysis/domain-waitlist-view.svg) · [Domain resource view](../../analysis/domain-resource-view.svg) · [Use-case scenarios](../../../../iteration2/analysis/use-case-scenarios.pdf) · [Operation contracts](../../../../iteration2/analysis/operation-contracts.pdf)

## Message to operation check

Every message in the UC1, UC2 and UC3 design interaction diagrams is an operation of its receiving class. Signatures for implemented behavior can be checked against the PoC. See the [cross-review](../cross-review.md) for documented differences.
