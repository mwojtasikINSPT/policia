-- Migración no destructiva de habilitaciones profesionales de Rol.
-- Conserva las columnas existentes hasta completar y aprobar el refactor.

CREATE TABLE IF NOT EXISTS rol_habilitacion (
    rol_id BIGINT NOT NULL,
    habilitacion VARCHAR(32) NOT NULL,
    PRIMARY KEY (rol_id, habilitacion),
    CONSTRAINT fk_rol_habilitacion_rol
        FOREIGN KEY (rol_id) REFERENCES rol(id)
);

INSERT IGNORE INTO rol_habilitacion (rol_id, habilitacion)
SELECT id, 'DEFENSA'
FROM rol
WHERE habilitado_para_defensa = true;

INSERT IGNORE INTO rol_habilitacion (rol_id, habilitacion)
SELECT id, 'VIGILANCIA'
FROM rol
WHERE habilitado_para_vigilancia = true;
