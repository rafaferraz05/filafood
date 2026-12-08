-- F10: cupons da rede (RN 1), unidades onde cada um vale e usos ligados ao pedido (RN 3 e RN 6).
-- A unidade e o pedido são de outros contextos: guarda-se o id, sem FK (padrões, seção 6).
create table cupom (
    id uuid primary key,
    codigo varchar(30) not null,
    tipo varchar(20) not null,
    valor numeric(12,2) not null,
    inicio date not null,
    fim date not null,
    valor_minimo numeric(12,2) not null,
    limite_total integer not null,
    limite_por_cliente integer not null,
    desconto_maximo numeric(12,2),
    somente_primeiro_pedido boolean not null default false,
    estado varchar(20) not null,
    versao bigint not null default 0,
    criado_em timestamptz not null default now(),
    atualizado_em timestamptz not null default now(),
    constraint uq_cupom_codigo unique (codigo),
    constraint ck_cupom_tipo check (tipo in ('PERCENTUAL', 'VALOR_FIXO')),
    constraint ck_cupom_valor check (valor > 0),
    constraint ck_cupom_percentual check (tipo <> 'PERCENTUAL' or valor between 1 and 100),
    constraint ck_cupom_validade check (fim >= inicio),
    constraint ck_cupom_valor_minimo check (valor_minimo >= 0),
    constraint ck_cupom_limites check (limite_total > 0 and limite_por_cliente > 0),
    constraint ck_cupom_desconto_maximo check (desconto_maximo is null or desconto_maximo > 0),
    constraint ck_cupom_estado check (estado in ('ATIVO', 'DESATIVADO'))
);

create table cupom_unidade (
    cupom_id uuid not null,
    unidade_id uuid not null,
    constraint pk_cupom_unidade primary key (cupom_id, unidade_id),
    constraint fk_cupom_unidade foreign key (cupom_id) references cupom (id) on delete cascade
);

-- Um pedido tem no máximo um uso; o uso conta nos limites enquanto liberado_em for nulo.
create table uso_cupom (
    id uuid primary key,
    cupom_id uuid not null,
    pedido_id uuid not null,
    cliente_id uuid not null,
    registrado_em timestamptz not null,
    liberado_em timestamptz,
    constraint uq_uso_cupom_pedido unique (pedido_id),
    constraint fk_uso_cupom foreign key (cupom_id) references cupom (id),
    constraint ck_uso_cupom_liberacao check (liberado_em is null or liberado_em >= registrado_em)
);

create index ix_uso_cupom_ativo on uso_cupom (cupom_id, cliente_id) where liberado_em is null;
