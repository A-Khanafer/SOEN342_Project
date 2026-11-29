package ats.domain;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * What one appointment looks like in an exported calendar.
 * It only has fields that are safe to export: there is no RAMQ number,
 * insurance or medical information, so those can never end up in the file.
 */
public class CalendarEvent {

    private final String uid;
    private final LocalDate date;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final String location;
    private final String summary;

    public CalendarEvent(String uid, LocalDate date, LocalTime startTime, LocalTime endTime,
                         String location, String summary) {
        if (uid == null || date == null || startTime == null || endTime == null || summary == null) {
            throw new IllegalArgumentException("Calendar event fields are required");
        }
        this.uid = uid;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.location = location;
        this.summary = summary;
    }

    public String getUid() {
        return uid;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public String getLocation() {
        return location;
    }

    public String getSummary() {
        return summary;
    }
}