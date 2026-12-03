package co.edu.unicauca.piedrazul.configuration.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Tabla de una sola fila, como scheduling_settings: el plazo de cancelación vigente.
@Entity
@Table(name = "cancellation_settings")
class CancellationSettingsEntity {

    static final int SINGLETON_ID = 1;

    @Id
    private Integer id;

    @Column(name = "min_hours_before", nullable = false)
    private Integer minHoursBefore;

    protected CancellationSettingsEntity() {
        // Requerido por JPA.
    }

    CancellationSettingsEntity(int minHoursBefore) {
        this.id = SINGLETON_ID;
        this.minHoursBefore = minHoursBefore;
    }

    int minHoursBefore() {
        return minHoursBefore;
    }
}
