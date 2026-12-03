package co.edu.unicauca.piedrazul.configuration.infrastructure.web;

import co.edu.unicauca.piedrazul.configuration.domain.CancellationPolicy;

/**
 * Incluye los límites permitidos para que el formulario los muestre sin repetirlos en el frontend.
 */
public record CancellationPolicyResponse(int hours, int minHours, int maxHours) {

    static CancellationPolicyResponse from(CancellationPolicy policy) {
        return new CancellationPolicyResponse(policy.minHoursBefore(), CancellationPolicy.MIN_HOURS,
                CancellationPolicy.MAX_HOURS);
    }
}
