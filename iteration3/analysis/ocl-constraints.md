# Iteration III: OCL constraints

The six business rules from the Iteration III handout, written in OCL against the Iteration III domain model ([domain-model.svg](domain-model.svg), source [domain-model.puml](domain-model.puml)). Every class, attribute, role name and enumeration literal used below appears in that diagram.

## Model facts the constraints use

| Navigation | Multiplicity | Meaning |
|------------|--------------|---------|
| `Appointment.timeSlot` | 1 | the TimeSlot the appointment is assigned to (*assigned to*). An appointment's date and times are its slot's. |
| `Appointment.professional` | 1 | the HealthcareProfessional the appointment is booked for (*is booked for*) |
| `HealthcareProfessional.appointments` | 0..* | the professional's appointments |
| `HealthcareProfessional.timeSlots` | 0..* | the professional's availability (*has availability*). This set of slots is the professional's schedule. |
| `Referral.internalIssuer` | 0..1 | the clinic's HealthcareProfessional who issued it (UC3) |
| `Referral.externalIssuer` | 0..1 | the ExternalPhysician who issued it (NC6) |
| `Referral.requestedSpecialty` | 0..1 | the MedSpecialty requested |
| `Referral.requestedProfessional` | 0..1 | the HealthcareProfessional requested |
| `Resource.allocatedTo` | 0..* | the appointments the resource unit is allocated to (*allocates for its interval*) |

Types: `TimeSlot.date` is a Date and `startTime`, `endTime` are Times, all compared with `<`, `<=`, `=`. Intervals are half-open `[start, end)`, as the TimeSlot note says. `Appointment.status` is an `AppointmentStatus` (BOOKED, ARRIVED, COMPLETED, CANCELLED). To test that an optional (0..1) end is present we use `->notEmpty()`, which treats the single object as a set of size 0 or 1.

"Cancelled" means `status = AppointmentStatus::CANCELLED`. A cancelled appointment keeps its slot link as history (TimeSlot note), so the rules about booked appointments and double booking leave cancelled ones out.

## Rule 1: start time earlier than end time

> Every appointment must have a start time earlier than its end time.

```ocl
context Appointment
  inv StartBeforeEnd:
    self.timeSlot.startTime < self.timeSlot.endTime
```

The times live on the assigned TimeSlot, so we navigate to it (multiplicity 1, so a dot). The comparison is strict: an appointment that starts and ends at the same time is invalid. It agrees with the TimeSlot note `{endTime > startTime}`, and states the rule for every appointment, including cancelled ones.

| Case | Expected | Result |
|------|----------|--------|
| slot 9:00 to 9:30 | holds | holds |
| slot 23:00 to 23:59 | holds | holds |
| slot 9:30 to 9:00 (start after end) | violated | violated |
| slot 9:00 to 9:00 (start equals end) | violated | violated |

## Rule 2: a referring professional is identified

> Every referral must identify a referring professional.

```ocl
context Referral
  inv HasReferringProfessional:
    self.internalIssuer->notEmpty() or self.externalIssuer->notEmpty()

context Referral
  inv SingleReferringProfessional:
    not (self.internalIssuer->notEmpty() and self.externalIssuer->notEmpty())
```

The referring professional is either a clinic professional (`internalIssuer`, UC3) or an external physician (`externalIssuer`, NC6 Record External Referral). Both ends are optional, so the handout's rule says at least one is present. The second invariant writes the model note `{exactly one internal or external issuer}`: a referral never has two issuers. Together they mean exactly one (the same as `xor`).

| Case | HasReferringProfessional | SingleReferringProfessional |
|------|--------------------------|-----------------------------|
| internal issuer only (UC3) | holds | holds |
| external issuer only (NC6) | holds | holds |
| neither | violated | holds |
| both | holds | violated |

## Rule 3: a requested specialty or professional is identified

> Every referral must identify a requested specialty or professional.

```ocl
context Referral
  inv HasRequestedTarget:
    self.requestedSpecialty->notEmpty() or self.requestedProfessional->notEmpty()
```

The "or" is inclusive, as in the model note `{requests specialty, professional, or both}`. The diagram shows both ends as 0..1, which alone would allow neither; this explicit invariant closes that gap, as the handout asks. This rule is about the Referral object only. It does not involve `Appointment.referralType`, which is a label chosen at booking for selecting appointments (SO35) and not a Referral.

| Case | Expected | Result |
|------|----------|--------|
| specialty only (Cardiology) | holds | holds |
| professional only (Dr. Roy) | holds | holds |
| both | holds | holds |
| neither | violated | violated |

## Rule 4: a booked appointment is within the professional's availability

> A booked appointment must be within the availability period of the professional's schedule.

```ocl
context Appointment
  inv BookedWithinAvailability:
    self.status <> AppointmentStatus::CANCELLED implies
      self.professional.timeSlots->includes(self.timeSlot)
```

The professional's schedule is the set of slots they made available (`professional.timeSlots`). An appointment takes its date and times from the slot it is assigned to, so the appointment lies within that professional's availability exactly when its slot is one of those slots. "Booked" means every appointment that is not cancelled: BOOKED, and also ARRIVED and COMPLETED, which were booked first. Cancelled appointments are left out because the rule is about booked ones (`implies` makes the rule true for them).

We first tried a pure time test, checking that some slot of the professional covers the appointment's date and times:

```ocl
self.professional.timeSlots->exists(s | s.date = self.timeSlot.date
    and s.startTime <= self.timeSlot.startTime and self.timeSlot.endTime <= s.endTime)
```

That version accepted an appointment assigned to another professional's slot whenever this professional happened to have a slot at the same time (last row below). `includes` is stricter and also covers the TimeSlot note "professional/location/time agree with assigned slot". If the model later gives appointments their own times inside a longer availability period, the time test above becomes the right form.

Test setup: Dr. H has availability 9:00 to 9:30 and 9:30 to 10:00 on Nov 2; Dr. O has 9:00 to 9:30 on Nov 2.

| Case (appointment booked for Dr. H) | Expected | Result |
|-------------------------------------|----------|--------|
| assigned to H's 9:00 to 9:30 slot | holds | holds |
| assigned to a slot 8:45 to 9:15 that is not in H's schedule (starts before) | violated | violated |
| assigned to a slot 9:15 to 9:45 that is not in H's schedule (crosses two slots) | violated | violated |
| assigned to a 9:00 to 9:30 slot on Nov 3 (H has nothing that day) | violated | violated |
| assigned to O's 9:00 to 9:30 slot (same times as one of H's) | violated | violated (the time-only form wrongly gives holds) |
| same as the previous case, but cancelled | holds (rule does not apply) | holds |

## Rule 5: a professional is not double booked

> A professional may not be double booked. No two distinct appointments for a given professional may overlap; 9:00 to 9:30 and 9:30 to 10:00 do not overlap.

```ocl
context HealthcareProfessional
  inv NoDoubleBooking:
    self.appointments->select(a | a.status <> AppointmentStatus::CANCELLED)
      ->forAll(a1, a2 | a1 <> a2 implies
           (a1.timeSlot.date <> a2.timeSlot.date
            or a1.timeSlot.endTime <= a2.timeSlot.startTime
            or a2.timeSlot.endTime <= a1.timeSlot.startTime))
```

How it is built:

1. Two intervals `[s1, e1)` and `[s2, e2)` on the same date overlap when `s1 < e2 and s2 < e1`.
2. No overlap is the negation: `e1 <= s2 or e2 <= s1`. Because the intervals are half-open, `<=` lets 9:00 to 9:30 and 9:30 to 10:00 touch (9:30 <= 9:30).
3. A different date never overlaps, so it is the first alternative.
4. `forAll(a1, a2 | ...)` runs over every pair, including an appointment with itself, so `a1 <> a2 implies` skips that pair.
5. `select` removes cancelled appointments first: a cancelled appointment keeps its historical slot link and must not block a new booking of the same time.

The path is the direct association *is booked for* (`self.appointments`), the shortest one. Times come from each appointment's slot.

| Case (two appointments of the same professional) | Expected | Result |
|--------------------------------------------------|----------|--------|
| 9:00 to 9:30 and 9:30 to 10:00 (touching) | holds | holds |
| 9:00 to 9:30 and 9:15 to 9:45 | violated | violated |
| 9:00 to 9:30 twice (identical times) | violated | violated |
| 9:00 to 10:00 and 9:15 to 9:30 (one inside the other) | violated | violated |
| 9:00 to 9:30 on Nov 2 and on Nov 3 | holds | holds |
| a cancelled 9:00 to 9:30 and a booked 9:00 to 9:30 | holds | holds |
| one appointment, or none (forAll on a small or empty set) | holds | holds |

## Rule 6: no resource is double booked

> No resources may be double booked.

```ocl
context Resource
  inv NoDoubleBooking:
    self.allocatedTo->select(a | a.status <> AppointmentStatus::CANCELLED)
      ->forAll(a1, a2 | a1 <> a2 implies
           (a1.timeSlot.date <> a2.timeSlot.date
            or a1.timeSlot.endTime <= a2.timeSlot.startTime
            or a2.timeSlot.endTime <= a1.timeSlot.startTime))
```

Each Resource is one allocatable unit (Resource note), so double booking means one unit allocated to two appointments whose times overlap. The pattern is the same as Rule 5 with a different context and collection (`allocatedTo` instead of `appointments`). The overlap test, the exclusion of the self-pair and the touching-intervals rule stay the same. The rule applies to every kind of resource (room, equipment, role); the handout makes no exception.

The cancellation contract (CO17) already breaks allocation links when an appointment is cancelled, so a cancelled appointment should not appear in `allocatedTo`. The `select` is kept anyway so that the rule does not depend on that contract.

| Case (one resource unit, e.g. Exam Room 2) | Expected | Result |
|--------------------------------------------|----------|--------|
| used 9:00 to 9:30 and 11:00 to 11:30 | holds | holds |
| used 9:00 to 9:30 and 9:30 to 10:00 (touching) | holds | holds |
| used 9:00 to 10:00 and 9:45 to 10:30 | violated | violated |
| a cancelled 9:00 to 9:30 still linked, and a booked 9:00 to 9:30 | holds | holds |
| not used | holds | holds |

## Consistency with the rest of the model

- Rule 1 states the TimeSlot note `{endTime > startTime}` for appointments.
- Rule 4 adds to the note "professional/location/time agree with assigned slot": the slot must be in the schedule of the professional the appointment is booked for.
- Rule 5 uses the same overlap test as the code: `[start, end)` intervals, where touching slots do not overlap.
- Rules 2 and 3 write the two Referral notes as OCL.
- Rule 6 writes the Resource note `{no overlapping active allocations of the same unit}`.

## Which rules the code enforces

| Rule | In the code? | Where |
|------|--------------|-------|
| 1. Start before end | Yes | The `TimeSlot` constructor refuses an end time that is not after the start time. Make Availability and the CSV import check it too. |
| 2. Referring professional identified | No, design only | Referral (UC3) is not coded yet. |
| 3. Requested specialty or professional identified | No, design only | Same as rule 2. |
| 4. Appointment within the professional's availability | Yes | An appointment can only be booked on one of the professional's own open TimeSlots (`BookingController.bookTimeSlot`), so it always lies in that professional's availability. |
| 5. Professional not double booked | Yes | `AvailabilityService.createAvailability` refuses slots that overlap the professional's existing slots, and a slot can hold only one appointment that is not cancelled (`TimeSlot.book`, plus a unique index in the database). The overlap test is `TimeSlot.overlaps`. |
| 6. No resource double booked | No, design only | Resources and their allocation are not coded yet. |

Cancelled appointments never block a slot: cancelling opens the slot again (`Appointment.cancel`), and the overlap checks skip cancelled appointments.

How the cases were checked: each expression was evaluated by hand on the object sets in its table.
