package co.edu.unicauca.piedrazul.configuration.infrastructure.web;

import jakarta.validation.constraints.NotNull;

public record CancellationPolicyRequest(
        @NotNull(message = "Escribe el número de horas.") Integer hours) {
}
