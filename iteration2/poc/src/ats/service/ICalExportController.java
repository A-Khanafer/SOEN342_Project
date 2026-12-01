package ats.service;

import ats.domain.Appointment;
import ats.domain.CalendarEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Controller for SO35 exportAppointmentsToICal (contract CO35). */
public class ICalExportController {

    private final AppointmentRegistry appointments;
    private final ICalGateway gateway;

    public ICalExportController(AppointmentRegistry appointments, ICalGateway gateway) {
        this.appointments = appointments;
        this.gateway = gateway;
    }

    /**
     * Exports the matching, non-cancelled appointments from startDate on
     * (today if startDate is null) to a new .ics file.
     */
    public ExportResult exportAppointmentsToICal(ExportSelection selection, LocalDate startDate, Path file)
            throws IOException {
        if (selection == null) {
            throw new IllegalArgumentException("Pick a professional or a patient");
        }
        if (file == null) {
            throw new IllegalArgumentException("Enter a file name");
        }
        if (Files.exists(file)) {
            throw new IOException("The file already exists: " + file);
        }

        LocalDate from = (startDate != null) ? startDate : LocalDate.now();

        List<CalendarEvent> events = new ArrayList<>();
        for (Appointment a : appointments.getAll()) {
            if (a.isExportableFrom(from) && selection.matches(a)) {
                events.add(a.toCalendarEvent(selection.includesPatientName()));
            }
        }

        int n = gateway.export(events, file);
        return new ExportResult(file.toAbsolutePath().normalize(), n);
    }
}