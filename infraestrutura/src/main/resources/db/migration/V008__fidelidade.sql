CREATE TABLE fidelidade_recompensa (
    id varchar(100) PRIMARY KEY,
    versao bigint NOT NULL DEFAULT 0,
    nome varchar(200) NOT NULL,
    produto_id varchar(100) NOT NULL,
    quantidade integer NOT NULL CHECK (quantidade > 0),
    custo_pontos bigint NOT NULL CHECK (custo_pontos > 0),
    estado varchar(20) NOT NULL CHECK (estado IN ('ATIVA','INATIVA','EXCLUIDA'))
);
CREATE TABLE fidelidade_conta (
    cliente_id varchar(100) PRIMARY KEY,
    versao bigint NOT NULL DEFAULT 0,
    saldo bigint NOT NULL CHECK (saldo >= 0)
);
CREATE TABLE fidelidade_credito (
    cliente_id varchar(100) NOT NULL REFERENCES fidelidade_conta(cliente_id),
    pedido_id varchar(100) NOT NULL UNIQUE,
    valor_produtos numeric NOT NULL CHECK (valor_produtos >= 0),
    PRIMARY KEY(cliente_id, pedido_id)
);
CREATE TABLE fidelidade_resgate (
    cliente_id varchar(100) NOT NULL REFERENCES fidelidade_conta(cliente_id),
    resgate_id varchar(100) NOT NULL,
    recompensa_id varchar(100) NOT NULL REFERENCES fidelidade_recompensa(id),
    nome varchar(200) NOT NULL,
    produto_id varchar(100) NOT NULL,
    quantidade integer NOT NULL CHECK (quantidade > 0),
    custo_pontos bigint NOT NULL CHECK (custo_pontos > 0),
    estado varchar(20) NOT NULL CHECK (estado IN ('PENDENTE','VINCULADO','ENTREGUE','CANCELADO')),
    confirmado_em timestamptz NOT NULL,
    pedido_atual varchar(100) UNIQUE,
    PRIMARY KEY(cliente_id, resgate_id),
    CHECK ((estado IN ('VINCULADO','ENTREGUE')) = (pedido_atual IS NOT NULL))
);
CREATE TABLE fidelidade_vinculo (
    cliente_id varchar(100) NOT NULL REFERENCES fidelidade_conta(cliente_id),
    pedido_id varchar(100) NOT NULL UNIQUE,
    resgate_id varchar(100) NOT NULL,
    PRIMARY KEY(cliente_id, pedido_id),
    -- Coleções ORM podem ser gravadas em ordens diferentes, conferir a referência no COMMIT.
    FOREIGN KEY(cliente_id, resgate_id) REFERENCES fidelidade_resgate(cliente_id, resgate_id) DEFERRABLE INITIALLY DEFERRED
);
CREATE TABLE fidelidade_movimentacao (
    cliente_id varchar(100) NOT NULL REFERENCES fidelidade_conta(cliente_id),
    sequencia integer NOT NULL CHECK (sequencia >= 0),
    tipo varchar(30) NOT NULL CHECK (tipo IN ('CREDITO_POR_ENTREGA','DEBITO_POR_RESGATE','DEVOLUCAO_DO_RESGATE')),
    origem varchar(100) NOT NULL,
    pontos bigint NOT NULL CHECK (pontos >= 0),
    data_hora timestamptz NOT NULL,
    PRIMARY KEY(cliente_id, sequencia),
    UNIQUE(cliente_id, tipo, origem)
);
