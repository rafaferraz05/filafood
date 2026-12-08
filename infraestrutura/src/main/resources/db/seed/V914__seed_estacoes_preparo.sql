-- Seed de dev da F11: as estações dos protótipos (docs/prototipos/preparo/estacoes.html) na Boa
-- Viagem e as três estações básicas nas outras unidades do seed, para que os pedidos da F4 continuem
-- podendo ser enviados. Idempotente pelo id.
insert into estacao_preparo (id, unidade_id, nome, capacidade, estado)
values
    ('00000000-0000-0000-0000-000000003101', '00000000-0000-0000-0000-000000000001', 'Chapa', 4, 'ATIVA'),
    ('00000000-0000-0000-0000-000000003102', '00000000-0000-0000-0000-000000000001', 'Fritadeira', 2, 'ATIVA'),
    ('00000000-0000-0000-0000-000000003103', '00000000-0000-0000-0000-000000000001', 'Montagem', 2, 'ATIVA'),
    ('00000000-0000-0000-0000-000000003104', '00000000-0000-0000-0000-000000000001', 'Sucos', 2, 'ATIVA'),
    ('00000000-0000-0000-0000-000000003105', '00000000-0000-0000-0000-000000000001', 'Forno', 1, 'INATIVA'),
    ('00000000-0000-0000-0000-000000003111', '00000000-0000-0000-0000-000000000002', 'Chapa', 3, 'ATIVA'),
    ('00000000-0000-0000-0000-000000003112', '00000000-0000-0000-0000-000000000002', 'Fritadeira', 2, 'ATIVA'),
    ('00000000-0000-0000-0000-000000003113', '00000000-0000-0000-0000-000000000002', 'Montagem', 2, 'ATIVA'),
    ('00000000-0000-0000-0000-000000003121', '00000000-0000-0000-0000-000000000003', 'Chapa', 3, 'ATIVA'),
    ('00000000-0000-0000-0000-000000003122', '00000000-0000-0000-0000-000000000003', 'Fritadeira', 2, 'ATIVA'),
    ('00000000-0000-0000-0000-000000003123', '00000000-0000-0000-0000-000000000003', 'Montagem', 2, 'ATIVA')
on conflict (id) do nothing;

-- Configuração dos produtos do seed: hambúrgueres na Chapa, acompanhamentos na Fritadeira e o resto
-- na Montagem. A Batata Rústica fica sem configuração de propósito, como no protótipo: sem ficha
-- técnica e sem configuração, ela não pode ser vendida.
insert into configuracao_preparo (unidade_id, produto_id, estacao_id, tempo_minutos)
select p.unidade_id, p.id, e.id,
       case
           when p.nome ilike '%duplo%' then 10
           when p.categoria = 'Hambúrgueres' or p.nome ilike 'hambúrguer%' then 8
           when p.categoria = 'Acompanhamentos' then 6
           else 4
       end
from produto p
join estacao_preparo e on e.unidade_id = p.unidade_id and e.nome = case
        when p.categoria = 'Hambúrgueres' or p.nome ilike 'hambúrguer%' then 'Chapa'
        when p.categoria = 'Acompanhamentos' then 'Fritadeira'
        else 'Montagem'
    end
where p.nome <> 'Batata Rústica'
on conflict (unidade_id, produto_id) do nothing;
