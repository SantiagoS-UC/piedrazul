package co.edu.unicauca.piedrazul.appointments.application;

import co.edu.unicauca.piedrazul.appointments.domain.Appointment;
import co.edu.unicauca.piedrazul.appointments.domain.AppointmentRepository;
import co.edu.unicauca.piedrazul.configuration.SchedulingSettings;
import co.edu.unicauca.piedrazul.professionals.ProfessionalCatalog;
import co.edu.unicauca.piedrazul.shared.domain.AccessForbiddenException;
import co.edu.unicauca.piedrazul.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * RF6 y CR-01: el paciente cancela una cita propia dentro del plazo que configuró el administrador
 * y eligiendo el motivo. Las reglas están en Appointment; aquí se valida que la cita sea suya.
 */
@Service
public class CancelAppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final ProfessionalCatalog professionalCatalog;
    private final SchedulingSettings schedulingSettings;
    private final Clock clock;

    CancelAppointmentService(AppointmentRepository appointmentRepository, ProfessionalCatalog professionalCatalog,
            SchedulingSettings schedulingSettings, Clock clock) {
        this.appointmentRepository = appointmentRepository;
        this.professionalCatalog = professionalCatalog;
        this.schedulingSettings = schedulingSettings;
        this.clock = clock;
    }

    /** Plazo vigente en horas, para explicarlo al paciente antes de que intente cancelar. */
    @Transactional(readOnly = true)
    public int minHoursBefore() {
        return schedulingSettings.minHoursBeforeCancelling();
    }

    @Transactional
    public PatientHistoryEntry cancel(CancelAppointmentCommand command) {
        Appointment appointment = appointmentRepository.findById(command.appointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("La cita que quieres cancelar no existe."));
        if (!appointment.patientId().equals(command.patientId())) {
            throw new AccessForbiddenException("Solo puedes cancelar tus propias citas.");
        }
        // El plazo se lee en cada cancelación: si el administrador lo cambia, aplica de inmediato.
        int minHoursBefore = schedulingSettings.minHoursBeforeCancelling();
        Appointment cancelled = appointment.cancel(command.category(), command.reason(), LocalDateTime.now(clock),
                clock.instant(), minHoursBefore);
        appointmentRepository.save(cancelled);
        return new PatientHistoryEntry(cancelled, professionalCatalog.findById(cancelled.professionalId()), false,
                false);
    }
}
