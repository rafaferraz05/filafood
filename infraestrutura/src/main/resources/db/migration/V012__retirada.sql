-- F14 Retirada do pedido com senha (RN 1 a 5). Senha 1..999, única por unidade e dia.
CREATE TABLE retirada (
    id varchar(100) PRIMARY KEY,
    versao bigint NOT NULL DEFAULT 0,
    pedido_id varchar(100) NOT NULL UNIQUE,
    unidade_id varchar(100) NOT NULL,
    dia date NOT NULL,
    senha integer NOT NULL CHECK (senha BETWEEN 1 AND 999),
    estado varchar(20) NOT NULL CHECK (estado IN ('AGUARDANDO_PREPARO','AGUARDANDO_RETIRADA','ENTREGUE','REMOVIDA')),
    concluido_em timestamptz,
    retirado_em timestamptz,
    removida_em timestamptz,
    funcionario_id varchar(100),
    UNIQUE(unidade_id, dia, senha),
    CHECK ((estado = 'AGUARDANDO_PREPARO') = (concluido_em IS NULL)),
    CHECK ((estado IN ('ENTREGUE','REMOVIDA')) = (funcionario_id IS NOT NULL))
);
CREATE INDEX retirada_fila_idx ON retirada(unidade_id, estado);
