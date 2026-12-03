package co.edu.unicauca.piedrazul.configuration.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface CancellationSettingsJpaRepository extends JpaRepository<CancellationSettingsEntity, Integer> {
}
