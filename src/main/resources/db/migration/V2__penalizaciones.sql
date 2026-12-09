-- Penalización por palabras clave incorrectas.
-- errores: errores seguidos desde la última pista desbloqueada o la última penalización.
-- penalizado_hasta: si es futuro, el jugador no puede escribir palabras clave.
-- penalizaciones: cuántas veces ha sido penalizado en total.
ALTER TABLE jugador ADD COLUMN errores INTEGER DEFAULT 0 NOT NULL;
ALTER TABLE jugador ADD COLUMN penalizado_hasta TIMESTAMP WITH TIME ZONE;
ALTER TABLE jugador ADD COLUMN penalizaciones INTEGER DEFAULT 0 NOT NULL;

CREATE INDEX ix_jugador_penalizado_hasta ON jugador (penalizado_hasta);
