package co.edu.unicauca.piedrazul.appointments.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PatientAppointmentLimitTest {

    // Lunes 28 de septiembre de 2026 a las 9:10 a. m.
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 9, 28, 9, 10);
    private static final LocalDate TODAY = NOW.toLocalDate();
    private static final UUID PATIENT = UUID.randomUUID();
    private static final UUID LAURA = UUID.randomUUID();
    private static final UUID ANDRES = UUID.randomUUID();

    @Test
    @DisplayName("Con una cita activa, el paciente puede agendar otra")
    void allowsSecondAppointment() {
        List<Appointment> appointments = List.of(appointment(LAURA, TODAY.plusDays(2), 10));

        assertThatCode(() -> PatientAppointmentLimit.checkNewAppointment(appointments, ANDRES, TODAY.plusDays(3), NOW))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Con dos citas activas, no deja agendar una tercera y explica el motivo")
    void rejectsThirdActiveAppointment() {
        List<Appointment> appointments = List.of(appointment(LAURA, TODAY.plusDays(2), 10),
                appointment(ANDRES, TODAY.plusDays(4), 14));

        assertThatThrownBy(() -> PatientAppointmentLimit.checkNewAppointment(appointments, LAURA, TODAY.plusDays(7),
                NOW))
                .isInstanceOf(AppointmentLimitExceededException.class)
                .hasMessage("Ya tienes 2 citas activas, que es el máximo. Podrás agendar otra cuando pase alguna "
                        + "de ellas o si cancelas una.");
    }

    @Test
    @DisplayName("Una cita que ya pasó o una cancelada no cuentan como activas")
    void pastAndCancelledDoNotCount() {
        Appointment earlierToday = appointment(LAURA, TODAY, 8);
        Appointment cancelled = appointment(ANDRES, TODAY.plusDays(5), 14)
                .cancel(CancellationReason.TRAVEL, null, NOW, Instant.now(), 48);
        List<Appointment> appointments = List.of(earlierToday, cancelled, appointment(ANDRES, TODAY.plusDays(2), 14));

        assertThatCode(() -> PatientAppointmentLimit.checkNewAppointment(appointments, ANDRES, TODAY.plusDays(3), NOW))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("No deja tener dos citas el mismo día con el mismo profesional")
    void rejectsSameDayWithSameProfessional() {
        List<Appointment> appointments = List.of(appointment(LAURA, TODAY.plusDays(2), 8));

        assertThatThrownBy(() -> PatientAppointmentLimit.checkNewAppointment(appointments, LAURA, TODAY.plusDays(2),
                NOW))
                .isInstanceOf(AppointmentLimitExceededException.class)
                .hasMessage("Ya tienes una cita con este profesional ese día. Elige otro día.");
    }

    @Test
    @DisplayName("El mismo día con otro profesional sí se puede")
    void allowsSameDayWithOtherProfessional() {
        List<Appointment> appointments = List.of(appointment(LAURA, TODAY.plusDays(2), 8));

        assertThatCode(() -> PatientAppointmentLimit.checkNewAppointment(appointments, ANDRES, TODAY.plusDays(2), NOW))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Al reagendar, la cita no cuenta contra sí misma y no cambia el número de citas activas")
    void rescheduleIgnoresTheMovedAppointment() {
        Appointment moved = appointment(LAURA, TODAY.plusDays(2), 8);
        List<Appointment> appointments = List.of(moved, appointment(ANDRES, TODAY.plusDays(4), 14));

        assertThatCode(() -> PatientAppointmentLimit.checkReschedule(appointments, moved, TODAY.plusDays(2)))
                .doesNotThrowAnyException();
        assertThatCode(() -> PatientAppointmentLimit.checkReschedule(appointments, moved, TODAY.plusDays(9)))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Al reagendar, no deja mover la cita a un día con otra cita del mismo profesional")
    void rescheduleRejectsSameDayWithSameProfessional() {
        Appointment moved = appointment(LAURA, TODAY.plusDays(2), 8);
        List<Appointment> appointments = List.of(moved, appointment(LAURA, TODAY.plusDays(4), 9));

        assertThatThrownBy(() -> PatientAppointmentLimit.checkReschedule(appointments, moved, TODAY.plusDays(4)))
                .isInstanceOf(AppointmentLimitExceededException.class);
    }

    @Test
    @DisplayName("El mensaje para el agendador habla del paciente")
    void staffMessage() {
        List<Appointment> appointments = List.of(appointment(LAURA, TODAY.plusDays(2), 10),
                appointment(ANDRES, TODAY.plusDays(4), 14));

        assertThatThrownBy(() -> {
            try {
                PatientAppointmentLimit.checkNewAppointment(appointments, LAURA, TODAY.plusDays(7), NOW);
            } catch (AppointmentLimitExceededException ex) {
                throw ex.forStaff();
            }
        })
                .isInstanceOf(AppointmentLimitExceededException.class)
                .hasMessageStartingWith("El paciente ya tiene 2 citas activas");
    }

    private static Appointment appointment(UUID professionalId, LocalDate date, int hour) {
        return Appointment.book(UUID.randomUUID(), PATIENT, professionalId, date, LocalTime.of(hour, 0), 30,
                Instant.parse("2026-09-20T15:00:00Z"));
    }
}
