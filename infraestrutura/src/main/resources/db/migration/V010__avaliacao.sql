-- F12 Avaliação do pedido (RN 1 a 6). Um pedido tem no máximo uma avaliação.
CREATE TABLE avaliacao (
    id varchar(100) PRIMARY KEY,
    versao bigint NOT NULL DEFAULT 0,
    pedido_id varchar(100) NOT NULL UNIQUE,
    cliente_id varchar(100) NOT NULL,
    unidade_id varchar(100) NOT NULL,
    nota integer NOT NULL CHECK (nota BETWEEN 1 AND 5),
    comentario varchar(500),
    registrada_em timestamptz NOT NULL
);
CREATE INDEX avaliacao_unidade_idx ON avaliacao(unidade_id);
CREATE TABLE avaliacao_produto (
    avaliacao_id varchar(100) NOT NULL REFERENCES avaliacao(id),
    produto_id varchar(100) NOT NULL,
    PRIMARY KEY(avaliacao_id, produto_id)
);
CREATE INDEX avaliacao_produto_idx ON avaliacao_produto(produto_id);
