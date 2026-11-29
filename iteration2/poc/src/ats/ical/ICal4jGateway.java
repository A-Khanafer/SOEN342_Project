package ats.ical;

import ats.domain.CalendarEvent;
import ats.service.ICalGateway;

import net.fortuna.ical4j.data.CalendarOutputter;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.model.property.Location;
import net.fortuna.ical4j.model.property.ProdId;
import net.fortuna.ical4j.model.property.Uid;
import net.fortuna.ical4j.model.property.immutable.ImmutableCalScale;
import net.fortuna.ical4j.model.property.immutable.ImmutableVersion;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

/**
 * The only class that uses the ical4j library (Gateway pattern).
 * Times are saved in UTC so every calendar app shows them at the right local time.
 */
public class ICal4jGateway implements ICalGateway {

    private static final ZoneId CLINIC_ZONE = ZoneId.of("America/Toronto");

    @Override
    public int export(List<CalendarEvent> events, Path file) throws IOException {
        Calendar calendar = new Calendar();
        calendar.add(new ProdId("-//SOEN342//Appointment Tracking System//EN"));
        calendar.add(ImmutableVersion.VERSION_2_0);
        calendar.add(ImmutableCalScale.GREGORIAN);

        for (CalendarEvent e : events) {
            Instant start = e.getDate().atTime(e.getStartTime()).atZone(CLINIC_ZONE).toInstant();
            Instant end = e.getDate().atTime(e.getEndTime()).atZone(CLINIC_ZONE).toInstant();
            VEvent event = new VEvent(start, end, e.getSummary());
            event.add(new Uid(e.getUid()));
            if (e.getLocation() != null) {
                event.add(new Location(e.getLocation()));
            }
            calendar.add(event);
        }

        // CREATE_NEW refuses to overwrite an existing file.
        try (Writer out = Files.newBufferedWriter(file, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW)) {
            new CalendarOutputter().output(calendar, out);
        }
        return events.size();
    }
}