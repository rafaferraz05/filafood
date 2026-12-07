-- Demonstração F4: duas unidades atendem Boa Viagem, com IDs de produto e estoque próprios.
insert into unidade (id, nome, regiao, telefone, ativa, recebendo_pedidos, motivo_pausa)
values ('00000000-0000-0000-0000-000000000003', 'Boa Viagem Sul', 'Boa Viagem', '', true, true, '')
on conflict (id) do nothing;

insert into produto (id, unidade_id, nome, preco, estado, categoria, descricao)
values ('00000000-0000-0000-0000-000000000311', '00000000-0000-0000-0000-000000000003',
        'Hambúrguer Clássico', 27.90, 'ATIVO', 'Hambúrgueres', 'Pão artesanal, carne 150g, queijo e tomate')
on conflict do nothing;

insert into ficha_tecnica (id, unidade_id, produto_id)
select '00000000-0000-0000-0000-000000000411', unidade_id, id
from produto
where unidade_id = '00000000-0000-0000-0000-000000000003' and nome = 'Hambúrguer Clássico'
on conflict (unidade_id, produto_id) do nothing;

insert into insumo (id, unidade_id, nome, unidade_de_medida, estoque_minimo, prazo_de_entrega_em_dias, estado)
select gen_random_uuid(), '00000000-0000-0000-0000-000000000003', nome, unidade_de_medida,
       estoque_minimo, prazo_de_entrega_em_dias, 'ATIVO'
from insumo
where unidade_id = '00000000-0000-0000-0000-000000000001' and nome in ('Pão', 'Carne', 'Queijo', 'Tomate')
on conflict (unidade_id, nome) do nothing;

insert into movimentacao_estoque (id, insumo_id, tipo, motivo, quantidade, custo_unitario, origem, data_hora)
select gen_random_uuid(), i.id, 'ENTRADA', 'COMPRA', 30.000, 0.50, '', now()
from insumo i
where i.unidade_id = '00000000-0000-0000-0000-000000000003' and i.nome in ('Pão', 'Carne', 'Queijo', 'Tomate')
  and not exists (select 1 from movimentacao_estoque m where m.insumo_id = i.id);

insert into item_ficha_tecnica (id, ficha_id, insumo_id, quantidade)
select gen_random_uuid(), f.id, i.id, v.quantidade
from (values ('Pão', 1.000), ('Carne', 0.150), ('Queijo', 0.030), ('Tomate', 0.020)) v(nome, quantidade)
join insumo i on i.unidade_id = '00000000-0000-0000-0000-000000000003' and i.nome = v.nome
join ficha_tecnica f on f.unidade_id = i.unidade_id
join produto p on p.id = f.produto_id and p.nome = 'Hambúrguer Clássico'
on conflict (ficha_id, insumo_id) do nothing;
