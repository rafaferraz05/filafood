CREATE TABLE IF NOT EXISTS mensagem_processada (
    pedido_id VARCHAR(40) PRIMARY KEY REFERENCES pedidos(id),
    processada_em TIMESTAMPTZ NOT NULL DEFAULT now()
);