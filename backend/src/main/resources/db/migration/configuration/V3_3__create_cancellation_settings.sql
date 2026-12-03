-- CR-01: el plazo mínimo para cancelar una cita deja de estar fijo en el código y lo configura el
-- administrador. Tabla de una sola fila, igual que scheduling_settings. El valor inicial son 48 horas.

CREATE TABLE cancellation_settings (
    id               INTEGER PRIMARY KEY CHECK (id = 1),
    min_hours_before INTEGER NOT NULL CHECK (min_hours_before BETWEEN 1 AND 168)
);

INSERT INTO cancellation_settings (id, min_hours_before) VALUES (1, 48);
