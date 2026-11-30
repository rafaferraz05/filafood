# Teste de falha: restaurante morre entre o commit e o ack

Gerado por `parte2/scripts/teste-de-falha.sh` em 29/11/2026 22:47:22.

- Máquina: MINGW64_NT-10.0-26300 3.6.10-710e5275.x86_64 x86_64; Docker 29.9.3 com 12 CPUs
- Commit testado: 2917c80 test(parte2): teste de clone limpo e demo de consistência
- Cenário: 2 réplicas com `FALHAR_APOS_N=3`, 8 pedidos de 1 Pão na fila `pedidos.centro`
- Resultado: CONCLUIDO 8; saldo de Pão 100 -> 92; 8 linhas em `mensagem_processada`

| Verificação | Resultado |
| --- | :-: |
| 2 réplicas consumindo, com FALHAR_APOS_N=3 | ✔ |
| 2 réplica(s) morreram depois do commit e antes do ack | ✔ |
| o RabbitMQ reentregou a mensagem sem ack (redelivered=true) | ✔ |
| a reentrega virou DUPLICADO e só recebeu ack | ✔ |
| o Docker reiniciou o container sozinho (restart: on-failure) | ✔ |
| os 8 pedidos terminaram CONCLUIDO (nenhum perdido) | ✔ |
| 8 linhas em mensagem_processada (uma por pedido) | ✔ |
| saldo de Pao caiu exatamente 8 (100 -> 92): nenhuma baixa dupla | ✔ |

Trecho real do log (`docker compose logs --timestamps restaurante`, ordenado pelo horário), com
todas as linhas dos pedidos que estavam sendo processados quando a réplica caiu e as linhas de
reinício (`Consumindo pedidos.centro`):

```text
restaurante-1  | 2026-11-30T01:47:22.605195440Z [restaurante] Consumindo pedidos.centro
restaurante-2  | 2026-11-30T01:47:22.746332649Z [restaurante] Consumindo pedidos.centro
restaurante-1  | 2026-11-30T01:47:23.957241240Z [restaurante] pedido=falha-224650-5 redelivered=false
restaurante-1  | 2026-11-30T01:47:23.958506565Z [restaurante] pedido=falha-224650-5 ainda não visível; tentativaLocal=1/5 esperaMs=50
restaurante-1  | 2026-11-30T01:47:24.013242933Z [restaurante] pedido=falha-224650-5 commit concluído; falha antes do ACK
restaurante-2  | 2026-11-30T01:47:24.058662025Z [restaurante] pedido=falha-224650-6 redelivered=false
restaurante-2  | 2026-11-30T01:47:24.062699376Z [restaurante] pedido=falha-224650-6 commit concluído; falha antes do ACK
restaurante-1  | 2026-11-30T01:47:25.173316679Z [restaurante] Consumindo pedidos.centro
restaurante-1  | 2026-11-30T01:47:25.177042109Z [restaurante] pedido=falha-224650-5 redelivered=true
restaurante-2  | 2026-11-30T01:47:25.278499690Z [restaurante] Consumindo pedidos.centro
restaurante-2  | 2026-11-30T01:47:25.281407475Z [restaurante] pedido=falha-224650-6 redelivered=true
restaurante-1  | 2026-11-30T01:47:25.358776204Z [restaurante] pedido=falha-224650-5 resultado=DUPLICADO ACK enviado
restaurante-2  | 2026-11-30T01:47:25.437450196Z [restaurante] pedido=falha-224650-6 resultado=DUPLICADO ACK enviado

filafood-parte2-restaurante-1 RestartCount=1
filafood-parte2-restaurante-2 RestartCount=1
```
