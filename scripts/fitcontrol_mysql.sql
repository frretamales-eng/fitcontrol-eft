-- =====================================================================
-- FitControl - Base de datos para XAMPP (MariaDB 10.4 / MySQL 8)
-- Crea la base de datos fitcontrol, sus tablas y los datos iniciales.
--
-- Cómo usarlo en XAMPP:
--   1. Abre el Panel de Control de XAMPP y enciende MySQL.
--   2. Abre http://localhost/phpmyadmin
--   3. Pestaña "Importar" -> archivo scripts/fitcontrol_mysql.sql -> Continuar.
--   (También sirve pegando el script completo en la pestaña "SQL".)
--
-- La aplicación se conecta con: localhost:3306, usuario root, clave vacía
-- (datos de ejemplo de XAMPP; se cambian en conexion/ConexionBD).
-- =====================================================================

DROP DATABASE IF EXISTS fitcontrol;
CREATE DATABASE fitcontrol CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci;
USE fitcontrol;

-- Catálogo de tipos
CREATE TABLE tipo_plan (
    id_tipo      INT          NOT NULL,
    descripcion  VARCHAR(30)  NOT NULL,
    CONSTRAINT pk_tipo_plan PRIMARY KEY (id_tipo),
    CONSTRAINT uq_tipo_plan_descripcion UNIQUE (descripcion)
);

-- Entidad relacionada
CREATE TABLE socio (
    rut              VARCHAR(10)  NOT NULL,
    nombre_completo  VARCHAR(60)  NOT NULL,
    correo           VARCHAR(100) NOT NULL,
    CONSTRAINT pk_socio PRIMARY KEY (rut)
);

-- Registros.
-- recargo_casillero y sede_acceso se usan solo para PlanPresencial;
-- cantidad_clases_vivo y plataforma se usan solo para PlanOnline.
CREATE TABLE plan (
    codigo                VARCHAR(7)    NOT NULL,
    id_tipo               INT           NOT NULL,
    nombre_plan           VARCHAR(60)   NOT NULL,
    meses_duracion        INT           NOT NULL,
    cuota_base            DECIMAL(10,2) NOT NULL,
    estado                VARCHAR(15)   NOT NULL,
    fecha_inicio          DATE          NULL,
    recargo_casillero     DECIMAL(10,2) NULL,
    sede_acceso           VARCHAR(10)   NULL,
    cantidad_clases_vivo  INT           NULL,
    plataforma            VARCHAR(10)   NULL,
    rut_socio             VARCHAR(10)   NOT NULL,
    CONSTRAINT pk_plan PRIMARY KEY (codigo),
    CONSTRAINT fk_plan_tipo FOREIGN KEY (id_tipo) REFERENCES tipo_plan (id_tipo),
    CONSTRAINT fk_plan_socio FOREIGN KEY (rut_socio) REFERENCES socio (rut),
    CONSTRAINT ck_plan_codigo CHECK (codigo REGEXP '^PLN-[0-9]{3}$'),
    CONSTRAINT ck_plan_meses_duracion CHECK (meses_duracion BETWEEN 1 AND 24),
    CONSTRAINT ck_plan_cuota_base CHECK (cuota_base > 0),
    CONSTRAINT ck_plan_estado CHECK (estado IN ('Registrado', 'Activo', 'Suspendido', 'Vencido')),
    CONSTRAINT ck_plan_recargo_casillero CHECK (recargo_casillero BETWEEN 0 AND 50000),
    CONSTRAINT ck_plan_cantidad_clases CHECK (cantidad_clases_vivo BETWEEN 1 AND 60)
);

-- Datos iniciales: catálogo de tipos
INSERT INTO tipo_plan (id_tipo, descripcion) VALUES (1, 'PlanPresencial');
INSERT INTO tipo_plan (id_tipo, descripcion) VALUES (2, 'PlanOnline');

-- Datos iniciales: socios de prueba (RUT con dígito verificador válido)
INSERT INTO socio (rut, nombre_completo, correo) VALUES ('12345678-5', 'Ana Torres Silva', 'ana.torres@correo.cl');
INSERT INTO socio (rut, nombre_completo, correo) VALUES ('11111111-1', 'Luis Perez Diaz', 'luis.perez@correo.cl');
INSERT INTO socio (rut, nombre_completo, correo) VALUES ('22222222-2', 'Maria Soto Rojas', 'maria.soto@correo.cl');
