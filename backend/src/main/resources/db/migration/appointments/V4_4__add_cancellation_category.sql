-- CR-01: el motivo de la cancelación se elige de una lista (Viaje, Salud, Trabajo u Otro).
-- cancellation_reason sigue guardando el texto que se muestra en el historial: el nombre del motivo
-- o lo que escribió el paciente si eligió «Otro». Las cancelaciones anteriores eran texto libre, por
-- eso quedan como «Otro».

ALTER TABLE appointments
    ADD COLUMN cancellation_category VARCHAR(20)
        CHECK (cancellation_category IN ('TRAVEL', 'HEALTH', 'WORK', 'OTHER'));

UPDATE appointments SET cancellation_category = 'OTHER' WHERE status = 'CANCELLED';
