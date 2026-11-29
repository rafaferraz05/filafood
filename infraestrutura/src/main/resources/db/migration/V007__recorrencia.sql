CREATE TABLE recorrencia_plano (
    id varchar(100) PRIMARY KEY,
    versao bigint NOT NULL DEFAULT 0,
    cliente_id varchar(100) NOT NULL,
    nome varchar(200) NOT NULL,
    endereco_id varchar(100) NOT NULL,
    inicio date NOT NULL,
    geracao time NOT NULL,
    janela_inicio time NOT NULL,
    janela_fim time NOT NULL,
    fuso varchar(100) NOT NULL,
    limite_produtos numeric(19,2) NOT NULL CHECK (limite_produtos > 0),
    estado varchar(20) NOT NULL CHECK (estado IN ('ATIVO','PAUSADO','CANCELADO')),
    confirmado_em timestamptz NOT NULL,
    autorizadas_depois_de timestamptz NOT NULL,
    ultima_alteracao timestamptz NOT NULL,
    CHECK (geracao < janela_inicio AND janela_inicio < janela_fim),
    CHECK (confirmado_em <= autorizadas_depois_de AND autorizadas_depois_de <= ultima_alteracao)
);
CREATE INDEX recorrencia_plano_cliente ON recorrencia_plano(cliente_id);
CREATE TABLE recorrencia_item (
    plano_id varchar(100) NOT NULL REFERENCES recorrencia_plano(id),
    produto_id varchar(100) NOT NULL,
    quantidade integer NOT NULL CHECK (quantidade > 0),
    PRIMARY KEY(plano_id, produto_id)
);
CREATE TABLE recorrencia_dia (
    plano_id varchar(100) NOT NULL REFERENCES recorrencia_plano(id),
    dia varchar(10) NOT NULL CHECK (dia IN ('MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY','SUNDAY')),
    PRIMARY KEY(plano_id, dia)
);
CREATE TABLE recorrencia_ocorrencia (
    plano_id varchar(100) NOT NULL REFERENCES recorrencia_plano(id),
    data date NOT NULL,
    estado varchar(30) NOT NULL CHECK (estado IN ('PULADA','NAO_GERADA','AUTORIZADA','PEDIDO_REGISTRADO')),
    registrada_em timestamptz NOT NULL,
    total_produtos numeric(19,2) NOT NULL CHECK (total_produtos >= 0),
    motivo varchar(300),
    pedido_id varchar(100),
    PRIMARY KEY(plano_id, data),
    UNIQUE(pedido_id),
    CHECK ((estado = 'PEDIDO_REGISTRADO') = (pedido_id IS NOT NULL)),
    CHECK ((estado = 'NAO_GERADA') = (motivo IS NOT NULL)),
    CHECK (estado <> 'PULADA' OR total_produtos = 0)
);
CREATE INDEX recorrencia_pendente ON recorrencia_ocorrencia(plano_id, data) WHERE estado = 'AUTORIZADA';
CREATE TABLE recorrencia_preco (
    plano_id varchar(100) NOT NULL,
    data date NOT NULL,
    produto_id varchar(100) NOT NULL,
    preco_unitario numeric(19,2) NOT NULL CHECK (preco_unitario >= 0),
    PRIMARY KEY(plano_id, data, produto_id),
    FOREIGN KEY(plano_id, data) REFERENCES recorrencia_ocorrencia(plano_id, data),
    FOREIGN KEY(plano_id, produto_id) REFERENCES recorrencia_item(plano_id, produto_id)
);
