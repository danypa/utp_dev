-- Ejecutar como script completo sobre la base existente (Alt+X en DBeaver).
USE magistra;

DROP PROCEDURE IF EXISTS magistra_aplicar_04_administracion;
DELIMITER $$
CREATE PROCEDURE magistra_aplicar_04_administracion()
BEGIN
    IF EXISTS (SELECT 1 FROM usuarios WHERE LOWER(TRIM(correo)) = 'admin') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El identificador admin ya pertenece a una cuenta. Revise su correo antes de migrar.';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'usuarios' AND column_name = 'rol') THEN
        ALTER TABLE usuarios ADD COLUMN rol ENUM('POSTULANTE','ADMIN') NOT NULL DEFAULT 'POSTULANTE';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'usuarios' AND column_name = 'nombre_usuario') THEN
        ALTER TABLE usuarios ADD COLUMN nombre_usuario VARCHAR(80) NULL;
    END IF;
    IF EXISTS (SELECT 1 FROM usuarios WHERE nombre_usuario = 'admin' AND rol <> 'ADMIN') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El usuario admin ya pertenece a otro rol.';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics
                   WHERE table_schema = DATABASE() AND table_name = 'usuarios' AND index_name = 'uq_usuario_alias') THEN
        ALTER TABLE usuarios ADD UNIQUE KEY uq_usuario_alias (nombre_usuario);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'usuarios' AND column_name = 'clave_inicial') THEN
        ALTER TABLE usuarios ADD COLUMN clave_inicial BOOLEAN NOT NULL DEFAULT FALSE;
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
               AND table_name = 'usuarios' AND column_name = 'correo' AND is_nullable = 'NO') THEN
        ALTER TABLE usuarios MODIFY correo VARCHAR(150) NULL;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.table_constraints
                   WHERE constraint_schema = DATABASE() AND table_name = 'usuarios' AND constraint_name = 'ck_usuario_acceso') THEN
        ALTER TABLE usuarios ADD CONSTRAINT ck_usuario_acceso CHECK (
            (correo IS NOT NULL OR (rol = 'ADMIN' AND nombre_usuario IS NOT NULL))
            AND (correo IS NULL OR LOWER(TRIM(correo)) <> 'admin')
        );
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'preguntas' AND column_name = 'id_reemplazo') THEN
        ALTER TABLE preguntas ADD COLUMN id_reemplazo INT NULL;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.table_constraints
                   WHERE constraint_schema = DATABASE() AND table_name = 'preguntas' AND constraint_name = 'fk_pregunta_reemplazo') THEN
        ALTER TABLE preguntas ADD CONSTRAINT fk_pregunta_reemplazo FOREIGN KEY (id_reemplazo) REFERENCES preguntas(id_pregunta);
    END IF;

    INSERT INTO usuarios(nombres, apellidos, nombre_usuario, password_hash, rol, clave_inicial, estado)
    SELECT 'Administrador', 'MAGISTRA', 'admin', '120000:9SAd/zcbV2ed8/imYBJ89w==:4rUDEudphy60kx93perdKwtdXIKKaf+7VOufWCPJdYw=', 'ADMIN', TRUE, TRUE
    WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE nombre_usuario = 'admin');
END$$
DELIMITER ;

CALL magistra_aplicar_04_administracion();
DROP PROCEDURE magistra_aplicar_04_administracion;
