alter table pedido
    alter column unidade_id drop not null,
    add column cliente_id uuid,
    add column nome_cliente text,
    add column regiao_entrega text,
    add column motivo_recusa text,
    add constraint ck_pedido_unidade_atribuida check (
        unidade_id is not null or (cliente_id is not null and estado = 'RECUSADO')
    ),
    add constraint ck_pedido_dados_cliente check (
        cliente_id is null or (
            nome_cliente is not null and btrim(nome_cliente) <> ''
            and regiao_entrega is not null and btrim(regiao_entrega) <> ''
            and endereco is not null and btrim(endereco) <> ''
            and estado <> 'RASCUNHO'
        )
    );

create index ix_pedido_cliente on pedido (cliente_id, criado_em desc) where cliente_id is not null;

alter table item_pedido
    add column nome_produto varchar(120),
    add column posicao integer check (posicao >= 0);
