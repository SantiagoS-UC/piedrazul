package co.edu.unicauca.piedrazul.configuration.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.edu.unicauca.piedrazul.shared.domain.BusinessRuleViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CancellationPolicyTest {

    @Test
    @DisplayName("Por defecto, las citas se cancelan con 48 horas de anticipación")
    void defaultsToFortyEightHours() {
        assertThat(CancellationPolicy.DEFAULT.minHoursBefore()).isEqualTo(48);
    }

    @ParameterizedTest(name = "Acepta {0} horas")
    @ValueSource(ints = {1, 24, 48, 72, 168})
    @DisplayName("Acepta plazos entre 1 y 168 horas")
    void acceptsValidHours(int hours) {
        assertThat(new CancellationPolicy(hours).minHoursBefore()).isEqualTo(hours);
    }

    @ParameterizedTest(name = "Rechaza {0} horas")
    @ValueSource(ints = {-1, 0, 169})
    @DisplayName("Rechaza plazos fuera del rango y dice cuál es")
    void rejectsInvalidHours(int hours) {
        assertThatThrownBy(() -> new CancellationPolicy(hours))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessage("El plazo debe estar entre 1 y 168 horas.");
    }
}
