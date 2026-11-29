package ats.service;

import ats.domain.Appointment;
import ats.domain.HealthcareProfessional;
import ats.domain.Patient;

/**
 * What the staff member picked to export: one professional or one patient.
 * Create it with forProfessional(p) or forPatient(p).
 */
public class ExportSelection {

    private final HealthcareProfessional professional;
    private final Patient patient;

    private ExportSelection(HealthcareProfessional professional, Patient patient) {
        this.professional = professional;
        this.patient = patient;
    }

    public static ExportSelection forProfessional(HealthcareProfessional professional) {
        if (professional == null) {
            throw new IllegalArgumentException("Pick a professional");
        }
        return new ExportSelection(professional, null);
    }

    public static ExportSelection forPatient(Patient patient) {
        if (patient == null) {
            throw new IllegalArgumentException("Pick a patient");
        }
        return new ExportSelection(null, patient);
    }

    /** True if the appointment belongs to what was picked. */
    public boolean matches(Appointment a) {
        if (professional != null) {
            return a.getSlot().getProfessional().equals(professional);
        }
        return a.getPatient() == patient;
    }

    /** Patient names are only allowed in a patient's own calendar. */
    public boolean includesPatientName() {
        return patient != null;
    }
}