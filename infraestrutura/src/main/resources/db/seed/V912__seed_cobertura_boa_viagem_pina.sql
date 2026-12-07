-- Mantém o identificador, os produtos e os pedidos da unidade criada no V911.
update unidade
set nome = 'Pina', regiao = 'Pina'
where id = '00000000-0000-0000-0000-000000000003' and nome = 'Boa Viagem Sul' and regiao = 'Boa Viagem';

insert into unidade_regiao_adicional (unidade_id, regiao)
select u.id, vizinha.regiao
from unidade u
join unidade vizinha on (u.regiao = 'Boa Viagem' and vizinha.regiao = 'Pina')
                     or (u.regiao = 'Pina' and vizinha.regiao = 'Boa Viagem')
where u.id in ('00000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000003')
  and vizinha.id in ('00000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000003')
on conflict do nothing;
