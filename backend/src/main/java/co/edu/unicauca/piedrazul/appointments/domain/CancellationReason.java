package co.edu.unicauca.piedrazul.appointments.domain;

/**
 * CR-01: el paciente elige el motivo de la cancelación de una lista. Solo con {@link #OTHER} tiene
 * que escribirlo.
 */
public enum CancellationReason {
    TRAVEL("Viaje"),
    HEALTH("Salud"),
    WORK("Trabajo"),
    OTHER("Otro");

    private final String label;

    CancellationReason(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean requiresWrittenReason() {
        return this == OTHER;
    }
}
