-- F11: prazo prometido gravado no pedido (RN 3), itens de preparo com a estação e o tempo da chegada
-- (RN 2 e RN 5) e alertas de atraso (RN 6). A hora de recebimento, o início e a conclusão real saem
-- do histórico de transições da V018.
alter table pedido add column prazo_prometido timestamptz;

create table item_preparo (
    id uuid primary key,
    pedido_id uuid not null,
    produto_id uuid not null,
    nome varchar(120) not null,
    quantidade integer not null,
    estacao_id uuid not null,
    nome_estacao varchar(40) not null,
    tempo_unitario_minutos integer not null,
    posicao integer not null default 0,
    pronto_em timestamptz,
    constraint fk_item_preparo_pedido foreign key (pedido_id) references pedido (id) on delete cascade,
    constraint fk_item_preparo_estacao foreign key (estacao_id) references estacao_preparo (id),
    constraint ck_item_preparo_quantidade check (quantidade > 0),
    constraint ck_item_preparo_tempo check (tempo_unitario_minutos > 0)
);

create index ix_item_preparo_pedido on item_preparo (pedido_id);
create index ix_item_preparo_pendente on item_preparo (estacao_id) where pronto_em is null;

-- Um único alerta por pedido: a constraint é a última linha de defesa contra o alerta duplicado.
create table alerta_atraso (
    id uuid primary key,
    pedido_id uuid not null,
    unidade_id uuid not null,
    registrado_em timestamptz not null,
    atraso_minutos integer not null,
    estacao_id uuid,
    nome_estacao varchar(40) not null default '',
    carga_minutos integer not null default 0,
    constraint uq_alerta_atraso_pedido unique (pedido_id),
    constraint fk_alerta_atraso_pedido foreign key (pedido_id) references pedido (id) on delete cascade,
    constraint ck_alerta_atraso_minutos check (atraso_minutos > 15)
);

create index ix_alerta_atraso_unidade on alerta_atraso (unidade_id, registrado_em desc);
