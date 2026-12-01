package ats.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Appointment {

    private static int nextId = 1;
    private final int id;
    private final Patient patient;
    private final TimeSlot slot;
    private AppointmentStatus status;
    private LocalDateTime arrivalTime;   // null until the patient arrives

    /** Creating an appointment books its slot; it fails if the slot is already taken. */
    public Appointment(Patient patient, TimeSlot slot) {
        this(nextId, patient, slot, AppointmentStatus.BOOKED, null);
        slot.book();
        nextId++;
    }

    private Appointment(int id, Patient patient, TimeSlot slot, AppointmentStatus status, LocalDateTime arrivalTime) {
        if (patient == null || slot == null || status == null) {
            throw new IllegalArgumentException("Patient, time slot and status are required");
        }
        this.id = id;
        this.patient = patient;
        this.slot = slot;
        this.status = status;
        this.arrivalTime = arrivalTime;
    }

    /** Reconstitutes history without changing the slot's restored occupancy. */
    public static Appointment restore(int id, Patient patient, TimeSlot slot,
                                      AppointmentStatus status, LocalDateTime arrivalTime) {
        Appointment appointment = new Appointment(id, patient, slot, status, arrivalTime);
        nextId = Math.max(nextId, id + 1);
        return appointment;
    }

    public void registerArrival() {
        if (status != AppointmentStatus.BOOKED) {
            throw new IllegalStateException("Only a booked appointment can be checked in");
        }
        status = AppointmentStatus.ARRIVED;
        arrivalTime = LocalDateTime.now();
    }

    public void cancel() {
        
        if (status != AppointmentStatus.BOOKED) {
        
            throw new IllegalStateException("Only a booked appointment can be cancelled");
        }
    
        status = AppointmentStatus.CANCELLED;
        slot.release();
    
    }

        /** True if this appointment can go in a calendar export starting on the given date. */
    public boolean isExportableFrom(LocalDate from) {
        return status != AppointmentStatus.CANCELLED && !slot.getDate().isBefore(from);
    }

    /**
     * Builds the calendar event for this appointment.
     * The patient's name is only included when includePatientName is true.
     */
    public CalendarEvent toCalendarEvent(boolean includePatientName) {
        HealthcareProfessional professional = slot.getProfessional();
        String summary;
        if (includePatientName) {
            summary = "Appointment: " + patient.getFullName() + " with " + professional;
        } else {
            summary = "Appointment with " + professional + " (patient not shown)";
        }
        String uid = "appt-" + professional.getID() + "-" + slot.getDate() + "-"
                + slot.getStartTime().toString().replace(":", "") + "@ats.soen342";
        return new CalendarEvent(uid, slot.getDate(), slot.getStartTime(), slot.getEndTime(),
                slot.getLocation().getName(), summary);
    }
    
    
    public int getId() {
        return id;
    }

    public Patient getPatient() {
        return patient;
    }

    public TimeSlot getSlot() {
        return slot;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public LocalDateTime getArrivalTime() {
        return arrivalTime;
    }

    @Override
    public String toString() {
        return patient + " | " + slot + " | " + status;
    }
}
