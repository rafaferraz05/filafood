-- Dados de entrega confirmados na F9. Planos legados não recebem endereços inventados.
CREATE TABLE recorrencia_entrega (
    plano_id varchar(100) PRIMARY KEY REFERENCES recorrencia_plano(id),
    nome_cliente varchar(200) NOT NULL,
    endereco varchar(255) NOT NULL,
    regiao varchar(100) NOT NULL,
    ultimo_erro varchar(500),
    tentativa_em timestamptz,
    resgate_id varchar(100)
);
