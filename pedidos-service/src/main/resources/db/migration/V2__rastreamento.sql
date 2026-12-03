-- Rastreamento: codigo, destinatario, previsao de entrega e historico de eventos.
ALTER TABLE pedidos ADD COLUMN codigo_rastreio  VARCHAR(255) NOT NULL DEFAULT '';
ALTER TABLE pedidos ADD COLUMN destinatario     VARCHAR(255) NOT NULL DEFAULT '';
ALTER TABLE pedidos ADD COLUMN previsao_entrega DATE         NOT NULL DEFAULT CURRENT_DATE;

CREATE TABLE pedido_eventos (
    id        UUID PRIMARY KEY,
    pedido_id UUID NOT NULL REFERENCES pedidos (id),
    status    VARCHAR(255) NOT NULL,
    em        TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_pedido_eventos_pedido ON pedido_eventos (pedido_id);
