-- Dados de entrega dos pedidos de demonstração do preparo.
-- Sem valor/endereço a conclusão do preparo não consegue entrar na fila de despacho da F2.
update pedido
set valor = case when valor = 0 then 25.00 else valor end,
    endereco_latitude = coalesce(endereco_latitude, -8.0533),
    endereco_longitude = coalesce(endereco_longitude, -34.8813),
    endereco = coalesce(endereco, 'Rua do Cliente, 10 · Centro')
where id in (
    '00000000-0000-0000-0000-000000000501',
    '00000000-0000-0000-0000-000000001336',
    '00000000-0000-0000-0000-000000001335'
);
