package co.edu.unicauca.piedrazul.appointments.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * CR-05: límite de citas por paciente, para que nadie acapare franjas que otros pacientes necesitan.
 * Aplica igual cuando agenda el paciente y cuando agenda el agendador.
 *
 * <ul>
 *   <li>Un paciente tiene como máximo {@value #MAX_ACTIVE_APPOINTMENTS} citas activas: futuras y no
 *   canceladas.</li>
 *   <li>Un paciente no tiene dos citas el mismo día con el mismo profesional.</li>
 * </ul>
 */
public final class PatientAppointmentLimit {

    public static final int MAX_ACTIVE_APPOINTMENTS = 2;

    private PatientAppointmentLimit() {
    }

    /**
     * Valida las dos reglas antes de registrar una cita nueva.
     *
     * @param patientAppointments citas del paciente desde hoy; las canceladas no cuentan
     * @param now                 fecha y hora actual en la zona horaria de la clínica
     * @throws AppointmentLimitExceededException si se incumple alguna regla; la cita no se crea
     */
    public static void checkNewAppointment(List<Appointment> patientAppointments, UUID professionalId,
            LocalDate date, LocalDateTime now) {
        if (hasAppointmentWith(patientAppointments, professionalId, date, null)) {
            throw AppointmentLimitExceededException.sameDayWithProfessional();
        }
        long active = patientAppointments.stream()
                .filter(appointment -> !appointment.isCancelled() && appointment.isUpcomingAt(now))
                .count();
        if (active >= MAX_ACTIVE_APPOINTMENTS) {
            throw AppointmentLimitExceededException.tooManyActive();
        }
    }

    /**
     * Al reagendar, el paciente sigue con las mismas citas activas; solo puede quedar con dos citas el
     * mismo día con el mismo profesional.
     *
     * @param patientAppointments citas del paciente desde hoy; las canceladas no cuentan
     * @param appointment         la cita que se mueve, que no cuenta contra sí misma
     * @throws AppointmentLimitExceededException si el paciente ya tiene otra cita con el profesional ese día
     */
    public static void checkReschedule(List<Appointment> patientAppointments, Appointment appointment,
            LocalDate newDate) {
        if (hasAppointmentWith(patientAppointments, appointment.professionalId(), newDate, appointment.id())) {
            throw AppointmentLimitExceededException.sameDayWithProfessional();
        }
    }

    private static boolean hasAppointmentWith(List<Appointment> patientAppointments, UUID professionalId,
            LocalDate date, UUID ignoredAppointmentId) {
        return patientAppointments.stream()
                .filter(appointment -> !appointment.id().equals(ignoredAppointmentId))
                .anyMatch(appointment -> !appointment.isCancelled() && appointment.date().equals(date)
                        && appointment.professionalId().equals(professionalId));
    }
}
