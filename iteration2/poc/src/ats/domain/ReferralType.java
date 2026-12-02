package ats.domain;

/**
 * The type of referral saved with an appointment when it is booked. The values are the ones used
 * in the handout's sample data ("None", "Specialist referral"). This is not the Referral issued in
 * UC3: it is a label on the Appointment that staff can use to select appointments (SO35 export).
 */
public enum ReferralType {
    NONE("None"),
    SPECIALIST_REFERRAL("Specialist referral");

    private final String label;

    ReferralType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
