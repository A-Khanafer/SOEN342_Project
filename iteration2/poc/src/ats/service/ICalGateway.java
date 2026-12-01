package ats.service;

import ats.domain.CalendarEvent;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Gateway to the iCalendar library. The domain only talks to this interface,
 * so the library can be changed without changing any domain class.
 */
public interface ICalGateway {

    /**
     * Writes the events to a NEW .ics file.
     *
     * @return the number of events written
     * @throws IOException if the file already exists or cannot be written
     */
    int export(List<CalendarEvent> events, Path file) throws IOException;
}