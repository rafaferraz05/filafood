-- Boa Viagem usa o mesmo identificador das referências de estoque, cardápio e entrega.
insert into unidade (id, nome, regiao, telefone, ativa, recebendo_pedidos, motivo_pausa)
values
    ('00000000-0000-0000-0000-000000000001', 'Boa Viagem', 'Boa Viagem', '81999991234', true, true, ''),
    ('00000000-0000-0000-0000-000000000002', 'Centro', 'Centro', '8133335678', true, true, '')
on conflict (id) do nothing;
