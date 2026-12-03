package co.edu.unicauca.piedrazul.configuration.application;

import co.edu.unicauca.piedrazul.configuration.domain.CancellationPolicy;
import co.edu.unicauca.piedrazul.configuration.domain.CancellationPolicyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CR-01: el administrador define el plazo mínimo para cancelar una cita. El nuevo valor se aplica
 * desde la siguiente cancelación, sin volver a desplegar.
 */
@Service
public class CancellationPolicyService {

    private final CancellationPolicyRepository repository;

    public CancellationPolicyService(CancellationPolicyRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public CancellationPolicy current() {
        return repository.current();
    }

    @Transactional
    public CancellationPolicy update(int minHoursBefore) {
        CancellationPolicy policy = new CancellationPolicy(minHoursBefore);
        repository.save(policy);
        return policy;
    }
}
