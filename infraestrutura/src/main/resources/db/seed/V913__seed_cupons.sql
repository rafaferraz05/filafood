-- Seed de dev da F10: os cupons dos protótipos (docs/prototipos/cupom/cupons.html). As datas são
-- relativas ao dia em que o banco é criado, para que FILA10 e BEMVINDO estejam vigentes na
-- demonstração, VERAO25 apareça expirado e PRIMAVERA desativado. Idempotente pelo código.
insert into cupom (id, codigo, tipo, valor, inicio, fim, valor_minimo, limite_total, limite_por_cliente,
                   desconto_maximo, somente_primeiro_pedido, estado)
values
    ('00000000-0000-0000-0000-000000003001', 'BEMVINDO', 'PERCENTUAL', 10.00, current_date - 30,
     current_date + 60, 30.00, 500, 1, 15.00, true, 'ATIVO'),
    ('00000000-0000-0000-0000-000000003002', 'FILA10', 'VALOR_FIXO', 10.00, current_date - 7,
     current_date + 23, 39.00, 200, 1, null, false, 'ATIVO'),
    ('00000000-0000-0000-0000-000000003003', 'CENTRO15', 'PERCENTUAL', 15.00, current_date - 5,
     current_date + 25, 50.00, 100, 2, null, false, 'ATIVO'),
    ('00000000-0000-0000-0000-000000003004', 'VERAO25', 'PERCENTUAL', 25.00, current_date - 120,
     current_date - 30, 60.00, 200, 1, 20.00, false, 'ATIVO'),
    ('00000000-0000-0000-0000-000000003005', 'PRIMAVERA', 'VALOR_FIXO', 5.00, current_date - 20,
     current_date + 70, 25.00, 100, 3, null, false, 'DESATIVADO')
on conflict (codigo) do nothing;

insert into cupom_unidade (cupom_id, unidade_id)
select c.id, v.unidade_id::uuid
from (values
        ('BEMVINDO', '00000000-0000-0000-0000-000000000001'),
        ('BEMVINDO', '00000000-0000-0000-0000-000000000002'),
        ('FILA10', '00000000-0000-0000-0000-000000000001'),
        ('CENTRO15', '00000000-0000-0000-0000-000000000002'),
        ('VERAO25', '00000000-0000-0000-0000-000000000001'),
        ('VERAO25', '00000000-0000-0000-0000-000000000002'),
        ('PRIMAVERA', '00000000-0000-0000-0000-000000000001')
     ) as v(codigo, unidade_id)
join cupom c on c.codigo = v.codigo
on conflict do nothing;
