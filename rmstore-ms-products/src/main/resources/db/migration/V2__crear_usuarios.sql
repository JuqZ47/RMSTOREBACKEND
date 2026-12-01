CREATE TABLE usuarios (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  run VARCHAR(9),
  nombre VARCHAR(50) NOT NULL,
  apellidos VARCHAR(100) NOT NULL,
  email VARCHAR(100) NOT NULL,
  contrasena_hash VARCHAR(100) NOT NULL,
  rol VARCHAR(16) NOT NULL,
  region VARCHAR(100) NOT NULL,
  comuna VARCHAR(100) NOT NULL,
  direccion VARCHAR(300) NOT NULL,
  version BIGINT NOT NULL,
  CONSTRAINT uq_usuarios_run UNIQUE (run),
  CONSTRAINT uq_usuarios_email UNIQUE (email),
  CONSTRAINT chk_usuarios_rol CHECK (rol IN ('ADMIN', 'VENDEDOR', 'CLIENTE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
