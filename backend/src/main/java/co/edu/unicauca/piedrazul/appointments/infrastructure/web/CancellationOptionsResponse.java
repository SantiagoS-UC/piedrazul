package co.edu.unicauca.piedrazul.appointments.infrastructure.web;

import co.edu.unicauca.piedrazul.appointments.domain.CancellationReason;
import java.util.Arrays;
import java.util.List;

/**
 * CR-01: lo que el paciente necesita para cancelar: el plazo vigente y los motivos de la lista, para
 * que el frontend no los repita.
 */
public record CancellationOptionsResponse(int minHoursBefore, List<ReasonOption> reasons) {

    /**
     * @param requiresWrittenReason si el paciente debe escribir el motivo, como con «Otro»
     */
    public record ReasonOption(String code, String label, boolean requiresWrittenReason) {
    }

    static CancellationOptionsResponse withMinHoursBefore(int minHoursBefore) {
        List<ReasonOption> reasons = Arrays.stream(CancellationReason.values())
                .map(reason -> new ReasonOption(reason.name(), reason.label(), reason.requiresWrittenReason()))
                .toList();
        return new CancellationOptionsResponse(minHoursBefore, reasons);
    }
}
