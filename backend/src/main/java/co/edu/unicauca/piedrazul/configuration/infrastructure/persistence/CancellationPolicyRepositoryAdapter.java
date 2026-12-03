package co.edu.unicauca.piedrazul.configuration.infrastructure.persistence;

import co.edu.unicauca.piedrazul.configuration.domain.CancellationPolicy;
import co.edu.unicauca.piedrazul.configuration.domain.CancellationPolicyRepository;
import org.springframework.stereotype.Repository;

@Repository
class CancellationPolicyRepositoryAdapter implements CancellationPolicyRepository {

    private final CancellationSettingsJpaRepository jpaRepository;

    CancellationPolicyRepositoryAdapter(CancellationSettingsJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public CancellationPolicy current() {
        return jpaRepository.findById(CancellationSettingsEntity.SINGLETON_ID)
                .map(entity -> new CancellationPolicy(entity.minHoursBefore()))
                .orElse(CancellationPolicy.DEFAULT);
    }

    @Override
    public void save(CancellationPolicy policy) {
        jpaRepository.save(new CancellationSettingsEntity(policy.minHoursBefore()));
    }
}
