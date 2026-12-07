create table unidade_regiao_adicional (
    unidade_id uuid not null references unidade(id),
    regiao text not null check (btrim(regiao) <> ''),
    primary key (unidade_id, regiao)
);
