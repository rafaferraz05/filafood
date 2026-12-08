-- Seed de dev da F10: zonas de entrega das unidades Centro e Pina, para que o pedido de entrega
-- dessas unidades tenha zona (F10 RN 2) e taxa estimada (F10 RN 4). A Boa Viagem já tem as suas no
-- V905. Os centros são os dos bairros, os mesmos que o envio usa como coordenada da região.
insert into zona_entrega (id, unidade_id, nome, centro_latitude, centro_longitude, raio_km, valor_base,
    raio_gratuito_km, valor_por_km_excedente, teto, valor_minimo_pedido, estado)
values
    ('00000000-0000-0000-0000-000000003201', '00000000-0000-0000-0000-000000000002', 'Centro',
     -8.0533, -34.8813, 5, 5.00, 2, 1.50, 10.00, 30.00, 'ATIVA'),
    ('00000000-0000-0000-0000-000000003202', '00000000-0000-0000-0000-000000000003', 'Pina',
     -8.0897, -34.8810, 4, 5.00, 2, 1.20, 12.00, 40.00, 'ATIVA'),
    ('00000000-0000-0000-0000-000000003203', '00000000-0000-0000-0000-000000000003', 'Boa Viagem',
     -8.1200, -34.9000, 6, 6.00, 3, 1.20, 12.00, 40.00, 'ATIVA')
on conflict do nothing;
