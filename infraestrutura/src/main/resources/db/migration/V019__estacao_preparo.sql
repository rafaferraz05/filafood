-- F11: estações de preparo da unidade (RN 1) e configuração de preparo do produto (RN 2). O produto
-- é do cardápio (F6): guarda-se o id, sem FK.
create table estacao_preparo (
    id uuid primary key,
    unidade_id uuid not null,
    nome varchar(40) not null,
    capacidade integer not null,
    estado varchar(20) not null,
    versao bigint not null default 0,
    criado_em timestamptz not null default now(),
    atualizado_em timestamptz not null default now(),
    constraint ck_estacao_preparo_nome check (btrim(nome) <> ''),
    constraint ck_estacao_preparo_capacidade check (capacidade > 0),
    constraint ck_estacao_preparo_estado check (estado in ('ATIVA', 'INATIVA'))
);

create unique index uq_estacao_preparo_nome on estacao_preparo (unidade_id, lower(nome));

-- Uma única estação por produto e unidade: a chave é a própria dupla.
create table configuracao_preparo (
    unidade_id uuid not null,
    produto_id uuid not null,
    estacao_id uuid not null,
    tempo_minutos integer not null,
    atualizado_em timestamptz not null default now(),
    constraint pk_configuracao_preparo primary key (unidade_id, produto_id),
    constraint fk_configuracao_preparo_estacao foreign key (estacao_id) references estacao_preparo (id),
    constraint ck_configuracao_preparo_tempo check (tempo_minutos > 0)
);
