-- Corrige a distância dos pedidos de preparo: o V907 usou exatamente o centro da zona,
-- resultando em 0,0 km. Aqui cada pedido recebe um ponto dentro do Centro, a uma distância
-- coerente com o endereço textual.
update pedido
set endereco_latitude = -8.0575,
    endereco_longitude = -34.8790,
    endereco = 'Rua do Cliente, 10 · Centro'
where id = '00000000-0000-0000-0000-000000000501';

update pedido
set endereco_latitude = -8.0490,
    endereco_longitude = -34.8850,
    endereco = 'Rua do Cliente, 22 · Centro'
where id = '00000000-0000-0000-0000-000000001336';

update pedido
set endereco_latitude = -8.0600,
    endereco_longitude = -34.8770,
    endereco = 'Rua do Cliente, 35 · Centro'
where id = '00000000-0000-0000-0000-000000001335';

-- Entregas já criadas antes desta correção (ex.: #1337 em rota) mantêm a taxa gravada;
-- só a distância exibida é corrigida para o novo ponto do endereço.
update entrega
set distancia_km = case pedido_id
    when '00000000-0000-0000-0000-000000000501' then 0.5
    when '00000000-0000-0000-0000-000000001336' then 0.8
    when '00000000-0000-0000-0000-000000001335' then 1.2
    else distancia_km
end
where pedido_id in (
    '00000000-0000-0000-0000-000000000501',
    '00000000-0000-0000-0000-000000001336',
    '00000000-0000-0000-0000-000000001335'
)
and distancia_km = 0;
