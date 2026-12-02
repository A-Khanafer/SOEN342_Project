package ats.service;

import ats.domain.Appointment;
import ats.domain.HealthcareProfessional;
import ats.domain.Patient;
import ats.domain.ReferralType;

/**
 * What the staff member picked to export: one professional, one patient or one referral type.
 * Create it with forProfessional(p), forPatient(p) or forReferralType(t).
 */
public class ExportSelection {

    private final HealthcareProfessional professional;
    private final Patient patient;
    private final ReferralType referralType;

    private ExportSelection(HealthcareProfessional professional, Patient patient, ReferralType referralType) {
        this.professional = professional;
        this.patient = patient;
        this.referralType = referralType;
    }

    public static ExportSelection forProfessional(HealthcareProfessional professional) {
        if (professional == null) {
            throw new IllegalArgumentException("Pick a professional");
        }
        return new ExportSelection(professional, null, null);
    }

    public static ExportSelection forPatient(Patient patient) {
        if (patient == null) {
            throw new IllegalArgumentException("Pick a patient");
        }
        return new ExportSelection(null, patient, null);
    }

    public static ExportSelection forReferralType(ReferralType referralType) {
        if (referralType == null) {
            throw new IllegalArgumentException("Pick a referral type");
        }
        return new ExportSelection(null, null, referralType);
    }

    /** True if the appointment belongs to what was picked. */
    public boolean matches(Appointment a) {
        if (professional != null) {
            return a.getSlot().getProfessional().equals(professional);
        }
        if (referralType != null) {
            return a.getReferralType() == referralType;
        }
        return a.getPatient() == patient;
    }

    /** Patient names are only allowed in a patient's own calendar (not for a professional or a referral type). */
    public boolean includesPatientName() {
        return patient != null;
    }
}