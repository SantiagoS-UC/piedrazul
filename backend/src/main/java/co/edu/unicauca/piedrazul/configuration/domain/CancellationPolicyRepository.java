package co.edu.unicauca.piedrazul.configuration.domain;

public interface CancellationPolicyRepository {

    /**
     * El plazo vigente, o {@link CancellationPolicy#DEFAULT} si nunca se ha configurado.
     */
    CancellationPolicy current();

    void save(CancellationPolicy policy);
}
