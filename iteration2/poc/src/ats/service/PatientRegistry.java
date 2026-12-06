package ats.service;

import ats.domain.Insurance;
import ats.domain.Patient;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * In-memory store of Patients (Pure Fabrication). Information Expert for finding Patients and
 * Creator of Patient. Patients are keyed by patientNumber and can be found by phone, insurance
 * number, date of birth or name, because some have no RAMQ number. The list is shared with CsvImportExport, so imported patients are found too.
 */
public class PatientRegistry {
    private final List<Patient> patients;

    public PatientRegistry() {
        this(new ArrayList<>());
    }

    /** @param shared the same mutable list given to CsvImportExport */
    public PatientRegistry(List<Patient> shared) {
        this.patients = Objects.requireNonNull(shared);
    }

    /** SO01: patientKey is a patient number or a phone number (punctuation in phone numbers is ignored). */
    public List<Patient> findByKey(String patientKey) {
        List<Patient> matches = new ArrayList<>();
        if (patientKey == null || patientKey.isBlank()) return matches;
        String key = patientKey.trim();
        String keyDigits = digits(key);
        for (Patient p : patients) {
            if (matchesNumberOrPhone(p, key, keyDigits)) matches.add(p);
        }
        return matches;
    }

    /**
     * SO11 searchPatients (NC4 Search Patient). The text can be a patient number, a phone number,
     * an insurance number (RAMQ or private), a date of birth (YYYY-MM-DD) or part of a first and/or
     * last name. Names are compared without case or accents, so "amelie" also finds Amélie.
     */
    public List<Patient> search(String text) {
        List<Patient> matches = new ArrayList<>();
        if (text == null || text.isBlank()) return matches;
        String key = text.trim();
        String keyDigits = digits(key);
        LocalDate date = parseDate(key);
        boolean hasLetters = key.chars().anyMatch(Character::isLetter);
        String[] words = plain(key).split("\\s+");
        for (Patient p : patients) {
            boolean match = matchesNumberOrPhone(p, key, keyDigits)
                    || matchesInsurance(p, key)
                    || (date != null && date.equals(p.getDateOfBirth()))
                    || (hasLetters && matchesName(p, words));
            if (match) matches.add(p);
        }
        return matches;
    }

    private static boolean matchesNumberOrPhone(Patient p, String key, String keyDigits) {
        boolean numberMatch = String.valueOf(p.getPatientNumber()).equals(key);
        boolean phoneMatch = keyDigits.length() >= 7 && keyDigits.equals(digits(p.getPhone()));
        return numberMatch || phoneMatch;
    }

    private static boolean matchesInsurance(Patient p, String key) {
        String wanted = compact(key);
        for (Insurance insurance : p.getInsurances()) {
            if (insurance.getNumber() != null && compact(insurance.getNumber()).equals(wanted)) return true;
        }
        return false;
    }

    /** Every word typed must be part of the patient's first or last name. */
    private static boolean matchesName(Patient p, String[] words) {
        String first = plain(p.getFirstName());
        String last = plain(p.getLastName());
        for (String word : words) {
            if (!first.contains(word) && !last.contains(word)) return false;
        }
        return true;
    }

    private static LocalDate parseDate(String s) {
        try {
            return LocalDate.parse(s);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String compact(String s) {
        return s.replaceAll("\\s", "").toUpperCase();
    }

    private static String plain(String s) {
        if (s == null) return "";
        String noAccents = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return noAccents.toLowerCase().trim();
    }

    public List<Patient> findByPhone(String phone) {
        List<Patient> matches = new ArrayList<>();
        String d = digits(phone);
        for (Patient p : patients) {
            if (!d.isEmpty() && d.equals(digits(p.getPhone()))) matches.add(p);
        }
        return matches;
    }

    /** SO18: creates the Patient, or returns the existing one when the same person is already registered. */
    public Patient register(String firstName, String lastName, LocalDate dateOfBirth, String phone) {
        Patient existing = findDuplicate(firstName, lastName, dateOfBirth);
        if (existing != null) return existing;
        Patient p = new Patient(firstName, lastName, phone, dateOfBirth);
        patients.add(p);
        return p;
    }

    /** Same first name, last name and date of birth. Imported patients have no date of birth, so they never match here. */
    public Patient findDuplicate(String firstName, String lastName, LocalDate dateOfBirth) {
        if (firstName == null || lastName == null || dateOfBirth == null) return null;
        for (Patient p : patients) {
            if (p.getFirstName().equalsIgnoreCase(firstName.trim())
                    && p.getLastName().equalsIgnoreCase(lastName.trim())
                    && Objects.equals(p.getDateOfBirth(), dateOfBirth)) {
                return p;
            }
        }
        return null;
    }

    public List<Patient> getAll() {
        return Collections.unmodifiableList(patients);
    }

    private static String digits(String s) {
        return s == null ? "" : s.replaceAll("[^0-9]", "");
    }
}
