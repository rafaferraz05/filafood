-- Seed de dev da F10 e da F11 para os pedidos de demonstração anteriores a elas (V902 e V906):
-- ganham a transição do estado atual (F10 RN 5) e, se ainda estão enviados, os itens de preparo pela
-- configuração atual e um prazo prometido de 30 minutos a partir da criação (F11 RN 3).
insert into pedido_transicao (id, pedido_id, estado, em, motivo)
select gen_random_uuid(), p.id, p.estado, p.criado_em, coalesce(p.motivo_recusa, '')
from pedido p
where p.estado <> 'RASCUNHO'
  and not exists (select 1 from pedido_transicao t where t.pedido_id = p.id);

insert into item_preparo (id, pedido_id, produto_id, nome, quantidade, estacao_id, nome_estacao,
                          tempo_unitario_minutos, posicao)
select gen_random_uuid(), p.id, i.produto_id, pr.nome, i.quantidade, e.id, e.nome, c.tempo_minutos,
       row_number() over (partition by p.id order by pr.nome) - 1
from pedido p
join item_pedido i on i.pedido_id = p.id
join produto pr on pr.id = i.produto_id
join configuracao_preparo c on c.unidade_id = p.unidade_id and c.produto_id = i.produto_id
join estacao_preparo e on e.id = c.estacao_id
where p.estado = 'ENVIADO' and p.prazo_prometido is null
  and not exists (select 1 from item_preparo ip where ip.pedido_id = p.id);

update pedido p
set prazo_prometido = p.criado_em + interval '30 minutes'
where p.estado = 'ENVIADO' and p.prazo_prometido is null
  and exists (select 1 from item_preparo ip where ip.pedido_id = p.id);
