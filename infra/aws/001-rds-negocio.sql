-- Primera instalacion en banco_cloud. No elimina datos.
-- Ejecutar con psql como banco_admin; ante objetos existentes se aborta todo.
\set ON_ERROR_STOP on
BEGIN;
DO $$ BEGIN
  IF current_database() <> 'banco_cloud' THEN
    RAISE EXCEPTION 'Conectar a banco_cloud antes de ejecutar este archivo';
  END IF;
END $$;
CREATE ROLE banco_usuarios LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE;
CREATE ROLE banco_beneficios LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE;
CREATE ROLE banco_inscripciones LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE;
CREATE SCHEMA usuarios;
CREATE SCHEMA beneficios;
CREATE SCHEMA inscripciones;
CREATE TABLE usuarios.usuarios_portal (
  usuario_sub varchar(255) PRIMARY KEY, version bigint NOT NULL,
  estado varchar(16) NOT NULL, fecha_registro timestamptz NOT NULL,
  fecha_cambio_estado timestamptz, modificado_por_sub varchar(255)
);
CREATE TABLE beneficios.categorias (
  id uuid PRIMARY KEY, nombre varchar(100) NOT NULL,
  CONSTRAINT uk_categoria_nombre UNIQUE(nombre)
);
CREATE TABLE beneficios.beneficios (
  id uuid PRIMARY KEY, version bigint NOT NULL, nombre varchar(150) NOT NULL,
  descripcion varchar(2000) NOT NULL, descuento numeric(5,2) NOT NULL,
  disponible boolean NOT NULL, categoria_id uuid REFERENCES beneficios.categorias(id)
);
CREATE TABLE inscripciones.inscripciones (
  id uuid PRIMARY KEY, usuario_sub varchar(255) NOT NULL,
  beneficio_id uuid NOT NULL, fecha_inscripcion timestamptz NOT NULL,
  CONSTRAINT uk_inscripcion_usuario_beneficio UNIQUE(usuario_sub,beneficio_id)
);
CREATE TABLE inscripciones.inscripcion_outbox (
  id uuid PRIMARY KEY, creado timestamptz NOT NULL, publicado timestamptz
);
CREATE INDEX ix_inscripcion_outbox_pendiente
  ON inscripciones.inscripcion_outbox (creado) WHERE publicado IS NULL;
CREATE TABLE inscripciones.comprobantes_inscripcion (
  inscripcion_id uuid PRIMARY KEY, folio varchar(255) NOT NULL UNIQUE,
  generado timestamptz NOT NULL
);
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
GRANT CONNECT ON DATABASE banco_cloud TO banco_usuarios, banco_beneficios, banco_inscripciones;
GRANT USAGE ON SCHEMA usuarios TO banco_usuarios;
GRANT USAGE ON SCHEMA beneficios TO banco_beneficios;
GRANT USAGE ON SCHEMA inscripciones TO banco_inscripciones;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA usuarios TO banco_usuarios;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA beneficios TO banco_beneficios;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA inscripciones TO banco_inscripciones;
ALTER ROLE banco_usuarios IN DATABASE banco_cloud SET search_path = usuarios;
ALTER ROLE banco_beneficios IN DATABASE banco_cloud SET search_path = beneficios;
ALTER ROLE banco_inscripciones IN DATABASE banco_cloud SET search_path = inscripciones;
COMMIT;
SELECT schemaname, tablename FROM pg_tables
WHERE schemaname IN ('usuarios','beneficios','inscripciones')
ORDER BY schemaname, tablename;
\echo 'Tablas creadas. Falta asignar passwords a los tres roles antes de iniciar servicios.'
