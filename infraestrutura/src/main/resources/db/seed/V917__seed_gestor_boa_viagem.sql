-- Gestora de Boa Viagem para a demonstração do painel de vendas (F13): a F13 só atende o gestor ativo
-- da unidade, e o seed da F5 só tinha um gestor, na unidade Centro.
insert into funcionario (id, unidade_id, nome, funcao, telefone, ativo)
values
    ('00000000-0000-0000-0000-000000000404', '00000000-0000-0000-0000-000000000001', 'Marina', 'gestor', '', true)
on conflict (id) do nothing;
