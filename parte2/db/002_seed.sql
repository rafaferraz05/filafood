-- Estoque inicial da Parte 2, aplicado depois do schema na primeira subida do volume.
-- Mesmos insumos do seed de dev do monolito. A demo de consistência ajusta o saldo que precisar
-- (ex.: Pao = 10) antes de disparar os pedidos.
INSERT INTO estoque (insumo, saldo) VALUES
    ('Pao',    100),
    ('Carne',  100),
    ('Queijo', 100),
    ('Tomate', 100);
