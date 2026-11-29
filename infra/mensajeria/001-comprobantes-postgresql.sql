-- Aplicar una sola vez al esquema de ms-inscripciones antes de desplegar con ddl-auto=validate.
-- No modifica las tablas existentes ni borra datos.
CREATE TABLE IF NOT EXISTS inscripcion_outbox (
    id uuid PRIMARY KEY,
    creado timestamptz NOT NULL,
    publicado timestamptz
);
CREATE INDEX IF NOT EXISTS ix_inscripcion_outbox_pendiente
    ON inscripcion_outbox (creado) WHERE publicado IS NULL;
CREATE TABLE IF NOT EXISTS comprobantes_inscripcion (
    inscripcion_id uuid PRIMARY KEY,
    folio varchar(255) NOT NULL UNIQUE,
    generado timestamptz NOT NULL
);
