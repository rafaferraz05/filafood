# Requeue por indisponibilidade do banco

Quando o processamento falha por conexao JDBC, o restaurante espera 250 ms e envia basicNack(tag, false, true). Nao publica outra mensagem, nao confirma a original e nao altera o header tentativa. A mensagem permanece disponivel para reentrega na fila original. O prefetch continua 1 por canal.

Reconhece SQLState classe 08, PostgreSQL 57P01/57P02/57P03 e tipos JDBC de conexao/recuperacao (incluindo timeout de aquisicao do Hikari). Percorre causas e nextException com protecao contra ciclos. Outros erros SQL continuam no retry/DLQ. A espera local de visibilidade (5 x 50 ms) permanece independente.

Se a pausa for interrompida, preserva a interrupcao e ainda tenta NACK. Se o proprio canal falhar, a excecao propaga; a entrega sem ACK depende da recuperacao/fechamento da conexao RabbitMQ para ser reentregue. Em commit de resultado incerto, a tabela mensagem_processada e a transacao existente protegem contra nova baixa de estoque.

Limites: trata falha durante consumo; nao altera inicializacao do Hikari. Requeue nao corrige credenciais ou configuracao. As filas principais deste projeto sao classic; se forem migradas para quorum, revisar delivery-limit do broker, que e independente do header tentativa.

## Validacao
Testes de callback verificam quatro falhas consecutivas sem publicacao/ACK nem aumento de tentativa, recuperacao posterior, timeout do pool, erro SQL comum e interrupcao. Classificador testa estados, tipos, causas e ciclos. A demo real derrubando o PostgreSQL ainda deve ser executada; nao foi realizada pelo assistente.

