package co.edu.unicauca.piedrazul.configuration.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.unicauca.piedrazul.configuration.domain.CancellationPolicy;
import co.edu.unicauca.piedrazul.configuration.domain.CancellationPolicyRepository;
import co.edu.unicauca.piedrazul.shared.domain.BusinessRuleViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CancellationPolicyServiceTest {

    @Mock
    private CancellationPolicyRepository repository;

    private CancellationPolicyService service;

    @BeforeEach
    void setUp() {
        service = new CancellationPolicyService(repository);
    }

    @Test
    @DisplayName("Devuelve el plazo vigente")
    void returnsCurrentPolicy() {
        when(repository.current()).thenReturn(CancellationPolicy.DEFAULT);

        assertThat(service.current().minHoursBefore()).isEqualTo(48);
    }

    @Test
    @DisplayName("Guarda el nuevo plazo que define el administrador")
    void savesNewPolicy() {
        CancellationPolicy saved = service.update(72);

        assertThat(saved.minHoursBefore()).isEqualTo(72);
        verify(repository).save(new CancellationPolicy(72));
    }

    @Test
    @DisplayName("No guarda un plazo fuera del rango permitido")
    void rejectsInvalidPolicy() {
        assertThatThrownBy(() -> service.update(0)).isInstanceOf(BusinessRuleViolationException.class);
        verify(repository, never()).save(any());
    }
}
