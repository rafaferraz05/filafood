-- Schema da Parte 2 (FCCPD). Executado pelo Postgres na primeira subida do volume
-- (montado em /docker-entrypoint-initdb.d). O Postgres é a fonte única da verdade do estoque.

-- Saldo por insumo. A baixa é um UPDATE condicional (saldo >= quantidade) feito por
-- br.edu.cesar.filafood.parte2.persistencia.BaixaDeEstoque.
CREATE TABLE estoque (
    insumo VARCHAR(60) PRIMARY KEY,
    saldo  INTEGER     NOT NULL
);
