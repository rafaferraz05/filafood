-- F7 RN 5 e RN 6: ordem de compra, itens, transições de estado e recebimentos. O item referencia o
-- insumo do estoque por id; o preço unitário é o do catálogo no momento da criação e não muda depois.
-- O recebimento é só inserido (não pode ser alterado nem excluído) e cada um gera uma entrada por
-- compra na movimentação do insumo (F1 RN 3), na mesma transação.
create table ordem_compra (
    id uuid primary key,
    unidade_id uuid not null,
    fornecedor_id uuid not null,
    estado varchar(30) not null,
    criada_em timestamptz not null,
    constraint fk_ordem_compra_fornecedor foreign key (fornecedor_id) references fornecedor (id),
    constraint ck_ordem_compra_estado check (estado in
        ('RASCUNHO', 'ENVIADA', 'RECEBIDA_PARCIALMENTE', 'RECEBIDA', 'CANCELADA'))
);

create index ix_ordem_compra_unidade on ordem_compra (unidade_id, criada_em desc);
create index ix_ordem_compra_fornecedor_estado on ordem_compra (fornecedor_id, estado);

create table item_ordem_compra (
    id uuid primary key,
    ordem_id uuid not null,
    insumo_id uuid not null,
    quantidade numeric(12,3) not null,
    preco_unitario numeric(12,2) not null,
    quantidade_recebida numeric(12,3) not null default 0,
    constraint fk_item_ordem_compra_ordem foreign key (ordem_id) references ordem_compra (id) on delete cascade,
    constraint fk_item_ordem_compra_insumo foreign key (insumo_id) references insumo (id),
    constraint uk_item_ordem_compra_insumo unique (ordem_id, insumo_id),
    constraint ck_item_ordem_compra_quantidade check (quantidade > 0),
    constraint ck_item_ordem_compra_preco check (preco_unitario > 0),
    constraint ck_item_ordem_compra_recebida check (quantidade_recebida >= 0 and quantidade_recebida <= quantidade)
);

create table ordem_compra_transicao (
    id uuid primary key,
    ordem_id uuid not null,
    estado varchar(30) not null,
    em timestamptz not null,
    constraint fk_ordem_compra_transicao_ordem foreign key (ordem_id) references ordem_compra (id) on delete cascade
);

create index ix_ordem_compra_transicao_ordem on ordem_compra_transicao (ordem_id, em);

create table recebimento_ordem_compra (
    id uuid primary key,
    ordem_id uuid not null,
    item_id uuid not null,
    insumo_id uuid not null,
    quantidade numeric(12,3) not null,
    custo_unitario numeric(12,2) not null,
    registrado_em timestamptz not null,
    constraint fk_recebimento_ordem_compra_ordem foreign key (ordem_id) references ordem_compra (id),
    constraint fk_recebimento_ordem_compra_item foreign key (item_id) references item_ordem_compra (id),
    constraint fk_recebimento_ordem_compra_insumo foreign key (insumo_id) references insumo (id),
    constraint ck_recebimento_ordem_compra_quantidade check (quantidade > 0),
    constraint ck_recebimento_ordem_compra_custo check (custo_unitario > 0)
);

create index ix_recebimento_ordem_compra_ordem on recebimento_ordem_compra (ordem_id, registrado_em);
