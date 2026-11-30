-- Controle de concorrência da F1: versão otimista do insumo.
-- A baixa/devolução alteram o agregado Insumo; duas transações concorrentes não podem
-- sobrescrever o saldo uma da outra sem detectar o conflito.
alter table insumo add column versao bigint not null default 0;
