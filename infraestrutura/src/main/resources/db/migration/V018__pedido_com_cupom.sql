-- F10: modalidade, valores e cupom do pedido (RN 2 e RN 4), preço do momento no item e histórico
-- de estados com data e hora (RN 5). O valor do pedido continua na coluna valor, que a F2 compara
-- com o mínimo da zona; agora ele é o subtotal menos o desconto.
alter table pedido
    add column modalidade varchar(20) not null default 'ENTREGA',
    add column subtotal numeric(12,2),
    add column desconto numeric(12,2),
    add column taxa_estimada numeric(12,2),
    add column total numeric(12,2),
    add column cupom_codigo varchar(30),
    add constraint ck_pedido_modalidade check (modalidade in ('ENTREGA', 'RETIRADA')),
    add constraint ck_pedido_valores check (
        (subtotal is null or subtotal >= 0) and (desconto is null or desconto >= 0)
        and (taxa_estimada is null or taxa_estimada >= 0) and (total is null or total >= 0)
    );

-- A retirada na unidade não tem endereço de entrega (F10 RN 2); o resto da regra da V015 continua.
alter table pedido drop constraint ck_pedido_dados_cliente;
alter table pedido add constraint ck_pedido_dados_cliente check (
    cliente_id is null or (
        nome_cliente is not null and btrim(nome_cliente) <> ''
        and regiao_entrega is not null and btrim(regiao_entrega) <> ''
        and (modalidade = 'RETIRADA' or (endereco is not null and btrim(endereco) <> ''))
        and estado <> 'RASCUNHO'
    )
);

alter table item_pedido
    add column preco_unitario numeric(12,2),
    add constraint ck_item_pedido_preco check (preco_unitario is null or preco_unitario >= 0);

-- Append-only: toda transição grava data e hora, e o motivo quando há recusa ou cancelamento.
create table pedido_transicao (
    id uuid primary key,
    pedido_id uuid not null,
    estado varchar(20) not null,
    em timestamptz not null,
    motivo text not null default '',
    constraint fk_pedido_transicao foreign key (pedido_id) references pedido (id) on delete cascade,
    constraint ck_pedido_transicao_estado check (estado in ('RASCUNHO', 'ENVIADO', 'EM_PREPARO',
                                                            'CONCLUIDO', 'RECUSADO', 'CANCELADO'))
);

create index ix_pedido_transicao on pedido_transicao (pedido_id, em);

-- Pedidos que já existiam ganham a transição do estado atual, na data de criação, para o histórico.
insert into pedido_transicao (id, pedido_id, estado, em, motivo)
select gen_random_uuid(), p.id, p.estado, p.criado_em, coalesce(p.motivo_recusa, '')
from pedido p
where p.estado <> 'RASCUNHO';
