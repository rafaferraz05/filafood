insert into funcionario (id, unidade_id, nome, funcao, telefone, ativo)
values
    ('00000000-0000-0000-0000-000000000401', '00000000-0000-0000-0000-000000000001', 'Ana', 'atendente', '', true),
    ('00000000-0000-0000-0000-000000000402', '00000000-0000-0000-0000-000000000001', 'Bruno', 'cozinheiro', '81988880000', true),
    ('00000000-0000-0000-0000-000000000403', '00000000-0000-0000-0000-000000000002', 'Carla', 'gestor', '', true)
on conflict (id) do nothing;
