-- Seed de desenvolvimento para F7 RN 5 e RN 6: uma ordem de Pão enviada ao Mercado Central, ainda sem
-- recebimento, para a tela de ordens ter o que receber e a sugestão de compra mostrar a quantidade em
-- ordens abertas. Preço gravado = catálogo do V904 (0,45). Datas relativas à criação do banco. Idempotente.
insert into ordem_compra (id, unidade_id, fornecedor_id, estado, criada_em)
select '00000000-0000-0000-0000-000000000721'::uuid, '00000000-0000-0000-0000-000000000001'::uuid,
       f.id, 'ENVIADA', now() - interval '1 day'
from fornecedor f
where f.id = '00000000-0000-0000-0000-000000000702'
on conflict do nothing;

insert into item_ordem_compra (id, ordem_id, insumo_id, quantidade, preco_unitario, quantidade_recebida)
select '00000000-0000-0000-0000-000000000731'::uuid, o.id, i.id, 40, 0.45, 0
from ordem_compra o
join insumo i on i.unidade_id = o.unidade_id and i.nome = 'Pão'
where o.id = '00000000-0000-0000-0000-000000000721'
on conflict do nothing;

insert into ordem_compra_transicao (id, ordem_id, estado, em)
select v.id::uuid, o.id, v.estado, now() - v.ha
from (values
  ('00000000-0000-0000-0000-000000000741', 'RASCUNHO', interval '1 day'),
  ('00000000-0000-0000-0000-000000000742', 'ENVIADA',  interval '23 hours')
) as v (id, estado, ha)
join ordem_compra o on o.id = '00000000-0000-0000-0000-000000000721'
on conflict do nothing;
