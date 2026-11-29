-- Schema da Parte 2 (FCCPD). Executado pelo Postgres na primeira subida do volume
-- (montado em /docker-entrypoint-initdb.d). O Postgres é a fonte única da verdade do estoque.

-- Saldo por insumo. A baixa é um UPDATE condicional (saldo >= quantidade) feito por
-- br.edu.cesar.filafood.parte2.persistencia.BaixaDeEstoque.
-- O CHECK é a última linha de defesa: mesmo um UPDATE sem a condição (bug, script manual,
-- outro serviço) é rejeitado pelo banco com check_violation (SQLSTATE 23514) e a transação
-- inteira é desfeita. A invariante "saldo nunca negativo" não depende do código Java.
CREATE TABLE estoque (
    insumo VARCHAR(60) PRIMARY KEY,
    saldo  INTEGER     NOT NULL,
    CONSTRAINT estoque_saldo_nao_negativo CHECK (saldo >= 0)
);

-- Pedido com o estado do docs/dominio.md (o rascunho não chega ao servidor). A central grava
-- ENVIADO; cada transição é um UPDATE condicionado ao estado de origem, feito por
-- br.edu.cesar.filafood.parte2.persistencia.Pedidos. Cancelar e iniciar o preparo partem
-- ambos de ENVIADO: o lock da linha serializa os dois e só um encontra a condição verdadeira.
CREATE TABLE pedidos (
    id            VARCHAR(40)  PRIMARY KEY,
    regiao        VARCHAR(40)  NOT NULL,
    estado        VARCHAR(12)  NOT NULL DEFAULT 'ENVIADO',
    motivo        VARCHAR(200),
    criado_em     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pedidos_estado_valido
        CHECK (estado IN ('ENVIADO', 'EM_PREPARO', 'CONCLUIDO', 'RECUSADO', 'CANCELADO')),
    -- Recusa e cancelamento sempre registram o motivo (docs/dominio.md).
    CONSTRAINT pedidos_desfecho_com_motivo
        CHECK (estado NOT IN ('RECUSADO', 'CANCELADO') OR motivo IS NOT NULL)
);
