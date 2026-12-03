package co.edu.unicauca.piedrazul.appointments.infrastructure.persistence;

import co.edu.unicauca.piedrazul.appointments.domain.Appointment;
import co.edu.unicauca.piedrazul.appointments.domain.AppointmentStatus;
import co.edu.unicauca.piedrazul.appointments.domain.Cancellation;
import co.edu.unicauca.piedrazul.appointments.domain.CancellationReason;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "appointments")
class AppointmentEntity {

    @Id
    private UUID id;

    @Column(name = "patient_id", nullable = false)
    private UUID patientId;

    @Column(name = "professional_id", nullable = false)
    private UUID professionalId;

    @Column(name = "appointment_date", nullable = false)
    private LocalDate appointmentDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private AppointmentStatus status;

    // Nula en las citas canceladas antes de CR-01: se leen como «Otro», con el texto que escribió el paciente.
    @Enumerated(EnumType.STRING)
    @Column(name = "cancellation_category")
    private CancellationReason cancellationCategory;

    @Column(name = "cancellation_reason")
    private String cancellationReason;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    protected AppointmentEntity() {
        // Requerido por JPA.
    }

    static AppointmentEntity fromDomain(Appointment appointment) {
        AppointmentEntity entity = new AppointmentEntity();
        entity.id = appointment.id();
        entity.patientId = appointment.patientId();
        entity.professionalId = appointment.professionalId();
        entity.appointmentDate = appointment.date();
        entity.startTime = appointment.startTime();
        entity.durationMinutes = appointment.durationMinutes();
        entity.createdAt = appointment.createdAt();
        entity.status = appointment.status();
        appointment.cancellation().ifPresent(cancellation -> {
            entity.cancellationCategory = cancellation.category();
            entity.cancellationReason = cancellation.reason();
            entity.cancelledAt = cancellation.cancelledAt();
        });
        return entity;
    }

    Appointment toDomain() {
        Cancellation cancellation = status == AppointmentStatus.CANCELLED
                ? new Cancellation(cancellationCategory == null ? CancellationReason.OTHER : cancellationCategory,
                        cancellationReason, cancelledAt)
                : null;
        return Appointment.restore(id, patientId, professionalId, appointmentDate, startTime, durationMinutes,
                createdAt, cancellation);
    }
}
