-- Esquema inicial do usuarios-service (banco db_usuarios).
CREATE TABLE usuarios (
    id         UUID PRIMARY KEY,
    email      VARCHAR(255) NOT NULL,
    senha_hash VARCHAR(255) NOT NULL,
    nome       VARCHAR(255) NOT NULL,
    role       VARCHAR(255) NOT NULL,
    criado_em  TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE UNIQUE INDEX ux_usuarios_email ON usuarios (email);
