package co.edu.unicauca.piedrazul.appointments.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.edu.unicauca.piedrazul.shared.domain.BusinessRuleViolationException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AppointmentTest {

    private static final LocalDate DATE = LocalDate.of(2026, 9, 28);

    @Test
    @DisplayName("Al reagendarla conserva su id, su paciente y su fecha de creación")
    void reschedulesKeepingIdentity() {
        Appointment appointment = appointmentAt(LocalTime.of(8, 0), 30);

        Appointment moved = appointment.rescheduleTo(DATE.plusDays(2), LocalTime.of(10, 0), 20);

        assertThat(moved.id()).isEqualTo(appointment.id());
        assertThat(moved.patientId()).isEqualTo(appointment.patientId());
        assertThat(moved.createdAt()).isEqualTo(appointment.createdAt());
        assertThat(moved.startsAt(DATE.plusDays(2), LocalTime.of(10, 0))).isTrue();
        assertThat(moved.endTime()).isEqualTo(LocalTime.of(10, 20));
        assertThat(appointment.startsAt(DATE, LocalTime.of(8, 0))).isTrue();
    }

    @Test
    @DisplayName("Registra la cita con su duración y calcula la hora de fin")
    void booksAppointment() {
        Appointment appointment = appointmentAt(LocalTime.of(8, 0), 30);

        assertThat(appointment.date()).isEqualTo(DATE);
        assertThat(appointment.startTime()).isEqualTo(LocalTime.of(8, 0));
        assertThat(appointment.endTime()).isEqualTo(LocalTime.of(8, 30));
    }

    @Test
    @DisplayName("No acepta una duración de cero minutos")
    void rejectsZeroDuration() {
        assertThatThrownBy(() -> appointmentAt(LocalTime.of(8, 0), 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Se cruza con una franja que empieza a la misma hora")
    void overlapsSameStart() {
        assertThat(appointmentAt(LocalTime.of(8, 0), 30).overlaps(DATE, LocalTime.of(8, 0), 30)).isTrue();
    }

    @Test
    @DisplayName("Se cruza con una franja que empieza antes de que la cita termine")
    void overlapsPartially() {
        // La cita se agendó con 45 minutos y hoy el profesional atiende cada 30.
        Appointment appointment = appointmentAt(LocalTime.of(8, 0), 45);

        assertThat(appointment.overlaps(DATE, LocalTime.of(8, 30), 30)).isTrue();
        assertThat(appointment.overlaps(DATE, LocalTime.of(7, 30), 45)).isTrue();
    }

    @Test
    @DisplayName("No se cruza con franjas contiguas")
    void doesNotOverlapAdjacentSlots() {
        Appointment appointment = appointmentAt(LocalTime.of(8, 30), 30);

        assertThat(appointment.overlaps(DATE, LocalTime.of(8, 0), 30)).isFalse();
        assertThat(appointment.overlaps(DATE, LocalTime.of(9, 0), 30)).isFalse();
    }

    @Test
    @DisplayName("No se cruza con una franja de otra fecha")
    void doesNotOverlapOtherDate() {
        assertThat(appointmentAt(LocalTime.of(8, 0), 30).overlaps(DATE.plusDays(1), LocalTime.of(8, 0), 30))
                .isFalse();
    }

    @Test
    @DisplayName("Es próxima mientras no haya llegado su hora de inicio")
    void isUpcomingBeforeStart() {
        Appointment appointment = appointmentAt(LocalTime.of(8, 0), 30);

        assertThat(appointment.isUpcomingAt(DATE.atTime(7, 59))).isTrue();
        assertThat(appointment.isUpcomingAt(DATE.minusDays(1).atTime(18, 0))).isTrue();
    }

    @Test
    @DisplayName("Deja de ser próxima desde su hora de inicio")
    void isPastFromStart() {
        Appointment appointment = appointmentAt(LocalTime.of(8, 0), 30);

        assertThat(appointment.isUpcomingAt(DATE.atTime(8, 0))).isFalse();
        assertThat(appointment.isUpcomingAt(DATE.plusDays(1).atTime(7, 0))).isFalse();
    }

    @Test
    @DisplayName("Se cancela con un motivo de la lista y deja de estar vigente")
    void cancelsWithListedReason() {
        Appointment appointment = appointmentAt(LocalTime.of(8, 0), 30);
        Instant now = Instant.parse("2026-09-25T13:00:00Z");

        Appointment cancelled = appointment.cancel(CancellationReason.HEALTH, "Este texto no se guarda",
                DATE.minusDays(3).atTime(8, 0), now, 48);

        assertThat(cancelled.isCancelled()).isTrue();
        assertThat(cancelled.status()).isEqualTo(AppointmentStatus.CANCELLED);
        assertThat(cancelled.cancellation()).contains(new Cancellation(CancellationReason.HEALTH, "Salud", now));
        assertThat(cancelled.id()).isEqualTo(appointment.id());
        assertThat(appointment.isCancelled()).isFalse();
    }

    @Test
    @DisplayName("Con el motivo «Otro» guarda lo que escribió el paciente, sin espacios sobrantes")
    void cancelsWithWrittenReason() {
        Appointment appointment = appointmentAt(LocalTime.of(8, 0), 30);
        Instant now = Instant.parse("2026-09-25T13:00:00Z");

        Appointment cancelled = appointment.cancel(CancellationReason.OTHER, "  Tengo una diligencia familiar  ",
                DATE.minusDays(3).atTime(8, 0), now, 48);

        assertThat(cancelled.cancellation())
                .contains(new Cancellation(CancellationReason.OTHER, "Tengo una diligencia familiar", now));
    }

    @ParameterizedTest(name = "Con un plazo de {0} horas")
    @ValueSource(ints = {24, 48, 72})
    @DisplayName("Se puede cancelar hasta las horas configuradas antes de la cita, no después")
    void respectsConfiguredDeadline(int hours) {
        Appointment appointment = appointmentAt(LocalTime.of(8, 0), 30);
        LocalDateTime deadline = DATE.atTime(8, 0).minusHours(hours);

        assertThat(appointment.canBeCancelledAt(deadline.minusMinutes(1), hours)).isTrue();
        assertThat(appointment.canBeCancelledAt(deadline, hours)).isTrue();
        assertThat(appointment.canBeCancelledAt(deadline.plusMinutes(1), hours)).isFalse();
        assertThatThrownBy(() -> appointment.cancel(CancellationReason.TRAVEL, null, deadline.plusMinutes(1),
                Instant.now(), hours))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessage("Las citas se cancelan con mínimo " + hours + " horas de anticipación. Si no puedes "
                        + "asistir, comunícate con la clínica.");
    }

    @Test
    @DisplayName("Si el administrador cambia el plazo, la misma cita se evalúa con el nuevo plazo")
    void deadlineDependsOnConfiguration() {
        Appointment appointment = appointmentAt(LocalTime.of(8, 0), 30);
        LocalDateTime twoDaysBefore = DATE.minusDays(2).atTime(8, 0);

        assertThat(appointment.canBeCancelledAt(twoDaysBefore, 48)).isTrue();
        assertThat(appointment.canBeCancelledAt(twoDaysBefore, 72)).isFalse();
        assertThat(appointment.canBeCancelledAt(twoDaysBefore, 24)).isTrue();
    }

    @Test
    @DisplayName("Con un plazo de una hora, el mensaje la nombra en singular")
    void singularHour() {
        Appointment appointment = appointmentAt(LocalTime.of(8, 0), 30);

        assertThatThrownBy(() -> appointment.cancel(CancellationReason.WORK, null, DATE.atTime(7, 30),
                Instant.now(), 1))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("mínimo 1 hora de anticipación");
    }

    @Test
    @DisplayName("Exige elegir el motivo de la lista")
    void requiresCategory() {
        Appointment appointment = appointmentAt(LocalTime.of(8, 0), 30);

        assertThatThrownBy(() -> appointment.cancel(null, "Tengo un viaje de trabajo", DATE.minusDays(5).atTime(8, 0),
                Instant.now(), 48))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessage("Elige el motivo de la cancelación.");
    }

    @Test
    @DisplayName("Con «Otro» exige escribir un motivo de al menos 10 caracteres")
    void otherRequiresWrittenReason() {
        Appointment appointment = appointmentAt(LocalTime.of(8, 0), 30);
        LocalDateTime now = DATE.minusDays(5).atTime(8, 0);

        assertThatThrownBy(() -> appointment.cancel(CancellationReason.OTHER, "   ", now, Instant.now(), 48))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessage("Escribe el motivo de la cancelación.");
        assertThatThrownBy(() -> appointment.cancel(CancellationReason.OTHER, "No puedo", now, Instant.now(), 48))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("al menos 10 caracteres");
    }

    @Test
    @DisplayName("Una cita cancelada no se vuelve a cancelar ni se puede reagendar")
    void cancelledIsFinal() {
        LocalDateTime now = DATE.minusDays(5).atTime(8, 0);
        Appointment cancelled = appointmentAt(LocalTime.of(8, 0), 30)
                .cancel(CancellationReason.TRAVEL, null, now, Instant.now(), 48);

        assertThat(cancelled.canBeCancelledAt(now, 48)).isFalse();
        assertThatThrownBy(() -> cancelled.cancel(CancellationReason.WORK, null, now, Instant.now(), 48))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessage("Esta cita ya estaba cancelada.");
        assertThatThrownBy(() -> cancelled.rescheduleTo(DATE.plusDays(1), LocalTime.of(9, 0), 30))
                .isInstanceOf(BusinessRuleViolationException.class);
    }

    private static Appointment appointmentAt(LocalTime start, int minutes) {
        return Appointment.book(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), DATE, start, minutes,
                Instant.parse("2026-09-26T15:00:00Z"));
    }
}
