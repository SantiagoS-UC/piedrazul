package co.edu.unicauca.piedrazul.appointments.domain;

import co.edu.unicauca.piedrazul.shared.domain.BusinessRuleViolationException;

/**
 * CR-05: la cita no se crea porque el paciente llegó al límite. El mensaje explica el motivo.
 */
public class AppointmentLimitExceededException extends BusinessRuleViolationException {

    private final boolean sameDay;

    private AppointmentLimitExceededException(boolean sameDay, String field, String message) {
        super(field, message);
        this.sameDay = sameDay;
    }

    public static AppointmentLimitExceededException sameDayWithProfessional() {
        return new AppointmentLimitExceededException(true, "date",
                "Ya tienes una cita con este profesional ese día. Elige otro día.");
    }

    public static AppointmentLimitExceededException tooManyActive() {
        return new AppointmentLimitExceededException(false, null,
                "Ya tienes " + PatientAppointmentLimit.MAX_ACTIVE_APPOINTMENTS + " citas activas, que es el máximo. "
                        + "Podrás agendar otra cuando pase alguna de ellas o si cancelas una.");
    }

    /**
     * El mismo error, redactado para el agendador o el profesional que maneja la cita del paciente.
     */
    public AppointmentLimitExceededException forStaff() {
        if (sameDay) {
            return new AppointmentLimitExceededException(true, "date",
                    "El paciente ya tiene una cita con este profesional ese día. Elige otro día.");
        }
        return new AppointmentLimitExceededException(false, null,
                "El paciente ya tiene " + PatientAppointmentLimit.MAX_ACTIVE_APPOINTMENTS + " citas activas, que es "
                        + "el máximo. Podrá agendar otra cuando pase alguna de ellas o si la cancela.");
    }
}
