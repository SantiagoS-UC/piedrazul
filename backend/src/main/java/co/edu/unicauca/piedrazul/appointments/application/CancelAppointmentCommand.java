package co.edu.unicauca.piedrazul.appointments.application;

import co.edu.unicauca.piedrazul.appointments.domain.CancellationReason;
import java.util.UUID;

/**
 * @param patientId paciente que hace la petición, tomado del token
 * @param category  motivo elegido de la lista
 * @param reason    lo que escribió el paciente; solo se usa si eligió «Otro»
 */
public record CancelAppointmentCommand(UUID patientId, UUID appointmentId, CancellationReason category,
        String reason) {
}
