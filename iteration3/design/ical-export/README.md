# Iteration 3 – iCal export design

Sequence diagram (sample: exporting a professional's calendar): [sd-so35-export-professional-ical.svg](sd-so35-export-professional-ical.svg)

This realizes system operation SO35 `exportAppointmentsToICal` (see [contract CO35](../../analysis/ical-export.md)).

## Classes

| Class | Layer | What it does |
| --- | --- | --- |
| ConsoleMenu | Presentation | Asks the staff member what to export and shows the result. Already exists; gets a new menu option. |
| ICalExportController | Domain (controller) | Receives `exportAppointmentsToICal(selection, startDate, file)`. Finds the matching appointments and sends them to the gateway. |
| ExportSelection | Domain | Remembers what was picked (a professional, a patient or a referral type). `matches(a)` and `includesPatientName()`. Created with `forProfessional(p)`, `forPatient(p)` or `forReferralType(t)`. |
| AppointmentRegistry | Domain | Already exists. `getAll()` gives every appointment. |
| Appointment | Domain | Already exists. New: `isExportableFrom(date)` and `toCalendarEvent(includePatientName)`. |
| TimeSlot | Domain | Already exists. Gives the date, times, professional and location. |
| HealthcareProfessional | Domain | Already exists. `matches(a)` compares it with `equals(p)`, and `toCalendarEvent` uses `getID()` for the event id and its name for the title. |
| ClinicLocation | Domain | Already exists. `getName()` gives the location written in the event. |
| CalendarEvent | Domain | Simple object with only what goes in the file: uid, date, start, end, location, summary. |
| «interface» ICalGateway | Domain / technical boundary | `export(events, file)`: writes the .ics file and returns how many events were written. |
| ICal4jGateway | Technical services | Implements ICalGateway. The only class that uses the iCal library. ConsoleMenu creates it and gives it to the controller. |
| ExportResult | Domain | What the export returns: the file path and how many appointments were exported. The menu uses `getCount()` and `getFile()`. |

## Design decisions (GRASP)

- **Controller:** ICalExportController handles the export so the menu does not contain export logic.
- **Information Expert:** Appointment knows its status and its slot, so it decides if it can be exported. ExportSelection knows what was picked, so it decides if an appointment matches and if patient names are allowed.
- **Creator:** Appointment creates its CalendarEvent because it has all the data for it.
- **Gateway (Protected Variations):** the domain only talks to ICalGateway. Only ICal4jGateway knows about the iCal library, so the library can change without changing the domain.

## Privacy

CalendarEvent has no fields for RAMQ numbers, insurance or medical information, so they can never end up in the file. For a professional's calendar or a referral type, `includesPatientName()` is false, so the event title has no patient name.

## Notes

- The start date is read in ConsoleMenu (`askDate`). If the format is wrong it asks again, and an empty answer gives null, so the controller uses today. The controller never gets an invalid date.
- If the file already exists, the controller refuses it before reading any appointment (the alt in the diagram) and the menu shows "Not exported".
- The sample in the sequence diagram is a professional's calendar. Exporting a patient's calendar works the same way with `forPatient(p)`, and patient names are allowed.
- Exporting by referral type uses `Appointment.getReferralType()`, set when the appointment is booked (CO2, Iteration III). Menu option 11, choice 3.