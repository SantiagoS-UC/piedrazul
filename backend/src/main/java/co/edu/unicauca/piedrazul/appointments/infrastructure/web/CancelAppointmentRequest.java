package co.edu.unicauca.piedrazul.appointments.infrastructure.web;

import co.edu.unicauca.piedrazul.appointments.domain.CancellationReason;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * @param category motivo elegido de la lista
 * @param reason   obligatorio solo si el motivo es OTHER; la regla está en Appointment
 */
public record CancelAppointmentRequest(
        @NotNull(message = "Elige el motivo de la cancelación.")
        CancellationReason category,
        @Size(max = 500, message = "El motivo puede tener máximo 500 caracteres.")
        String reason) {
}
