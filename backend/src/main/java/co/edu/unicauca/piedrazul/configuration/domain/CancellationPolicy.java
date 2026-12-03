package co.edu.unicauca.piedrazul.configuration.domain;

import co.edu.unicauca.piedrazul.shared.domain.BusinessRuleViolationException;

/**
 * CR-01: con cuántas horas de anticipación un paciente puede cancelar una cita. Lo define el
 * administrador, así que la regla ya no depende de un valor fijo en el código.
 */
public record CancellationPolicy(int minHoursBefore) {

    public static final int MIN_HOURS = 1;
    /** Una semana. */
    public static final int MAX_HOURS = 168;
    public static final CancellationPolicy DEFAULT = new CancellationPolicy(48);

    public CancellationPolicy {
        if (minHoursBefore < MIN_HOURS || minHoursBefore > MAX_HOURS) {
            throw new BusinessRuleViolationException("hours",
                    "El plazo debe estar entre " + MIN_HOURS + " y " + MAX_HOURS + " horas.");
        }
    }
}
