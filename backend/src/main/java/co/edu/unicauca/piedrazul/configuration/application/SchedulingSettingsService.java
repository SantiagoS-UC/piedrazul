package co.edu.unicauca.piedrazul.configuration.application;

import co.edu.unicauca.piedrazul.configuration.AvailabilitySummary;
import co.edu.unicauca.piedrazul.configuration.SchedulingSettings;
import co.edu.unicauca.piedrazul.configuration.domain.CancellationPolicyRepository;
import co.edu.unicauca.piedrazul.configuration.domain.ProfessionalAvailability;
import co.edu.unicauca.piedrazul.configuration.domain.ProfessionalAvailabilityRepository;
import co.edu.unicauca.piedrazul.configuration.domain.SchedulingWindowRepository;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SchedulingSettingsService implements SchedulingSettings {

    private final SchedulingWindowRepository windowRepository;
    private final ProfessionalAvailabilityRepository availabilityRepository;
    private final CancellationPolicyRepository cancellationPolicyRepository;

    public SchedulingSettingsService(SchedulingWindowRepository windowRepository,
            ProfessionalAvailabilityRepository availabilityRepository,
            CancellationPolicyRepository cancellationPolicyRepository) {
        this.windowRepository = windowRepository;
        this.availabilityRepository = availabilityRepository;
        this.cancellationPolicyRepository = cancellationPolicyRepository;
    }

    @Override
    public int schedulingWindowWeeks() {
        return windowRepository.current().weeks();
    }

    @Override
    public LocalDate lastBookableDate(LocalDate today) {
        return windowRepository.current().lastBookableDate(today);
    }

    // Se lee en cada consulta para que un cambio del administrador aplique de inmediato.
    @Override
    public int minHoursBeforeCancelling() {
        return cancellationPolicyRepository.current().minHoursBefore();
    }

    @Override
    public Optional<AvailabilitySummary> availabilityOf(UUID professionalId) {
        return availabilityRepository.findByProfessionalId(professionalId)
                .map(SchedulingSettingsService::toSummary);
    }

    static AvailabilitySummary toSummary(ProfessionalAvailability availability) {
        return new AvailabilitySummary(
                availability.professionalId(),
                availability.workingDays(),
                availability.startTime(),
                availability.endTime(),
                availability.slotMinutes(),
                availability.slotStartTimes());
    }
}
