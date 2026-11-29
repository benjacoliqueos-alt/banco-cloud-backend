-- Solo para un volumen NUEVO. No ejecutar como migracion sobre datos existentes.
CREATE DATABASE keycloak;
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
SET search_path TO inscripciones;
\i /opt/comprobantes.sql
