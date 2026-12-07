create table unidade (
    id uuid primary key,
    nome text not null check (btrim(nome) <> ''),
    regiao text not null check (btrim(regiao) <> ''),
    telefone varchar(11) not null check (telefone = '' or telefone ~ '^[0-9]{10,11}$'),
    ativa boolean not null,
    recebendo_pedidos boolean not null,
    motivo_pausa varchar(200) not null,
    constraint ck_unidade_recebimento check (
        (not ativa and not recebendo_pedidos and motivo_pausa = '') or
        (ativa and recebendo_pedidos and motivo_pausa = '') or
        (ativa and not recebendo_pedidos and btrim(motivo_pausa) <> '')
    )
);
