create table funcionario (
    id uuid primary key,
    unidade_id uuid not null references unidade(id),
    nome varchar(100) not null check (btrim(nome) <> ''),
    funcao varchar(20) not null check (funcao in ('gestor', 'atendente', 'cozinheiro')),
    telefone varchar(11) not null check (telefone = '' or telefone ~ '^[0-9]{10,11}$'),
    ativo boolean not null
);

create index ix_funcionario_unidade on funcionario (unidade_id);
