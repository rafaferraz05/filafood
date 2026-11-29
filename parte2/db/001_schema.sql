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
