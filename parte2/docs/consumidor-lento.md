# Consumidor lento: ATRASO_PREPARO_MS

Variavel opcional do restaurante, padrao 0 (sem atraso), intervalo aceito 0 a 60000 ms.
O Compose repassa a variavel para ambas as replicas. Valor invalido falha na inicializacao.

A espera ocorre depois de decodificar a mensagem e antes de abrir a transacao de
processamento. Simula lentidao do consumidor; nao e tempo real de cozinha nem benchmark
CPU. Durante a espera o pedido continua ENVIADO e a mensagem fica sem ACK (unacknowledged).
Nao ha conexao JDBC nem bloqueio de linha retido pela espera artificial. O prefetch 1
por canal limita as entregas em voo; cada replica tem um canal por regiao.

Aplica uma pausa por entrega, inclusive reentregas e pedidos ja encerrados, mas nao por
tentativa local de visibilidade. Ao interromper a pausa, preserva a interrupcao e faz
NACK com requeue, sem aumentar tentativa. O ACK continua apos o commit.

Logs: atrasoPreparoMs=5000 inicio e atrasoPreparoMs=5000 fim, associados ao pedido.
O intervalo real pode ser maior que o solicitado devido ao escalonamento.
