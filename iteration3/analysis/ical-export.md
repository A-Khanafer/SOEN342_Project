# Iteration 3 – Export Appointments to iCal

This file has the use case and the operation contract for the iCal export.
It continues the numbering from Iteration 2, so the new system operation is **SO35** and its contract is **CO35**.
SSD: [so35-export-appointments-ical.svg](ssd/so35-export-appointments-ical.svg)

## Use case: Export Appointments to iCal (SO35)

**Actor:** Administrative Staff

**Goal:** Export booked appointments to a .ics file so patients or professionals can see them in Google Calendar, Apple Calendar or Outlook.

**Main scenario:**

1. The staff member chooses to export appointments.
2. The staff member picks one of these: a professional, a patient, or a type of referral. They can also enter a start date, and they enter where to save the file.
3. The system finds the appointments that match. It only takes appointments from the start date on (or from today if no date was given), and it skips cancelled appointments.
4. The system creates the .ics file with one event for each appointment and shows how many appointments were exported.

**Alternative flows:**

- No appointments match: the system still creates the file, but it has no events, and it says 0 appointments were exported.
- The input is wrong (nothing picked, more than one thing picked, unknown professional or patient, bad date, or the file already exists): the system shows an error and does not create a file.

## Operation contract CO35: exportAppointmentsToICal

**Operation:** `exportAppointmentsToICal(selection, startDate, destinationFile)`
- `selection` is one professional, one patient, or one referral type
- `startDate` is optional (today if empty)
- `destinationFile` is where the .ics file is saved

**Cross references:** Use case Export Appointments to iCal, SSD SO35

**Preconditions:**
- The staff member is identified in the system.
- The appointments are loaded in the system.

**Postconditions:**
- No objects were created or deleted.
- No attributes were changed.
- No associations were created or removed.
- A .ics file was saved at `destinationFile`. It has one event for every appointment that matches the selection, is not cancelled, and is on or after the start date.
- Each event has the date, start time, end time, clinic location and a short title.

**Privacy rules:**
- No event has a RAMQ number, insurance information, a diagnosis or any other medical information.
- When exporting a professional's calendar, patient names are not included.

**Assumptions (to confirm with the TA):**
- "Type of referral" means the referral type saved with the appointment, like "None" or "Specialist referral" in the sample data. Done in Iteration III: `Appointment.referralType` is set when booking (CO2) and `ExportSelection.forReferralType(t)` selects by it.
- Exporting by referral type can include many patients, so patient names are left out there too.
- Exporting a patient's own calendar can show their name and the professional's name.