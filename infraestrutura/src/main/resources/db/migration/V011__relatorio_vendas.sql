-- F13 Painel de vendas e relatórios salvos (RN 5 a 7). O painel é calculado; só o relatório salvo é persistido.
CREATE TABLE relatorio_configuracao (
    unidade_id varchar(100) PRIMARY KEY,
    versao bigint NOT NULL DEFAULT 0,
    quantidade_ranking integer NOT NULL CHECK (quantidade_ranking BETWEEN 1 AND 50)
);
CREATE TABLE relatorio_vendas (
    id varchar(100) PRIMARY KEY,
    versao bigint NOT NULL DEFAULT 0,
    unidade_id varchar(100) NOT NULL,
    gestor_id varchar(100) NOT NULL,
    nome varchar(60) NOT NULL CHECK (char_length(nome) >= 3),
    periodo_inicio date NOT NULL,
    periodo_fim date NOT NULL,
    modalidade varchar(10) NOT NULL CHECK (modalidade IN ('ENTREGA','RETIRADA','TODAS')),
    pedidos integer NOT NULL CHECK (pedidos > 0),
    receita_liquida numeric NOT NULL CHECK (receita_liquida >= 0),
    ticket_medio numeric,
    itens integer NOT NULL CHECK (itens >= 0),
    descontos numeric NOT NULL CHECK (descontos >= 0),
    receita_bruta numeric NOT NULL CHECK (receita_bruta >= 0),
    salvo_em timestamptz NOT NULL,
    CHECK (periodo_fim >= periodo_inicio)
);
-- nome único por unidade, sem diferenciar maiúsculas
CREATE UNIQUE INDEX relatorio_vendas_nome_uk ON relatorio_vendas(unidade_id, lower(nome));
CREATE TABLE relatorio_vendas_item (
    relatorio_id varchar(100) NOT NULL REFERENCES relatorio_vendas(id) ON DELETE CASCADE,
    posicao integer NOT NULL CHECK (posicao > 0),
    produto_id varchar(100) NOT NULL,
    produto varchar(200) NOT NULL,
    quantidade integer NOT NULL CHECK (quantidade > 0),
    receita_bruta numeric NOT NULL CHECK (receita_bruta >= 0),
    participacao numeric NOT NULL CHECK (participacao >= 0),
    PRIMARY KEY(relatorio_id, posicao)
);
