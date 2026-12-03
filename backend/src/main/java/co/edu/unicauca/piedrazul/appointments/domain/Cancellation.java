package co.edu.unicauca.piedrazul.appointments.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * Motivo y momento en que el paciente canceló la cita.
 *
 * @param category motivo elegido de la lista
 * @param reason   texto que se muestra en el historial: el nombre del motivo, o lo que escribió el
 *                 paciente si eligió «Otro»
 */
public record Cancellation(CancellationReason category, String reason, Instant cancelledAt) {

    public Cancellation {
        Objects.requireNonNull(category);
        Objects.requireNonNull(reason);
        Objects.requireNonNull(cancelledAt);
    }
}
