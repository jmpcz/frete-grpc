-- Esquema inicial do pedidos-service (banco db_pedidos).
CREATE TABLE pedidos (
    id                   UUID PRIMARY KEY,
    item                 VARCHAR(255) NOT NULL,
    quantidade           INTEGER      NOT NULL,
    cep_origem           VARCHAR(255) NOT NULL,
    cep_destino          VARCHAR(255) NOT NULL,
    modalidade           VARCHAR(255) NOT NULL,
    valor_frete_centavos BIGINT       NOT NULL,
    prazo_dias_uteis     INTEGER      NOT NULL,
    status               VARCHAR(255) NOT NULL,
    criado_em            TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_pedidos_status    ON pedidos (status);
CREATE INDEX idx_pedidos_criado_em ON pedidos (criado_em DESC);
