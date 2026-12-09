# F9 — planos recorrentes com pedidos reais

## Fluxo disponível

O cliente abre **Meus planos** (`/meus-planos`), informa nome, endereço, região, produtos da mesma unidade, quantidades, dias, início, horário de geração, janela da refeição e limite dos produtos. A revisão mostra a primeira geração futura antes da confirmação. Revisar não grava plano, pedido ou estoque. Confirmar grava o plano e os dados de entrega.

O cliente da F9 vem de `SessaoDoCliente.id()`, a mesma identidade usada nos pedidos e na fidelidade. O navegador não fornece um cliente arbitrário. Isso mantém o modelo de demonstração do projeto: a identidade dura a sessão Vaadin, não há login persistente entre navegadores ou após perder a sessão. O endereço é uma fotografia informada pelo cliente, não uma integração com cadastro de endereços inexistente.

A tela lista apenas os planos do cliente, próximas gerações, histórico, motivo de limite excedido e links para os pedidos reais. Permite pausar, retomar, pular uma data, cancelar o plano e escolher um resgate pendente para o próximo pedido gerado. Pausar/cancelar plano preserva pedidos anteriores. Cancelar um pedido em **Meus pedidos** não cancela o plano nem gera substituto para aquela ocorrência.

## Componentes e transação

| Arquivo | Responsabilidade |
|---|---|
| `PlanosRecorrentesRota` | Formulário, revisão, controles, histórico e cliente da sessão |
| `AgendadorDePlanos` | Consulta em lotes de 100, execução periódica, isolamento de falha entre planos |
| `PedidosRecorrentesServicoAplicacao` | Valida cadastro, bloqueia plano, verifica agenda, cria pedido e registra ocorrência atomicamente |
| `EntregaDoPlano` / `AgendamentoDePlanos` | Dados confirmados e porta de persistência sem JPA na aplicação |
| `AgendamentoDePlanosJpaAdapter` | SQL para dados de entrega, seleção do resgate e diagnóstico da última tentativa |
| `PedidoClienteServicoAplicacao.enviarRecorrente` | Usa seleção real de unidade, produtos equivalentes, preços, regras F10/F11 e recompensa F8 |
| `V022__recorrencia_pedidos_reais.sql` | Nova tabela de configuração; preserva as migrações antigas |

Cada plano é processado em uma transação própria. A raiz é bloqueada com `PESSIMISTIC_WRITE`; outra instância ou processo espera o commit/rollback. A chave `(plano_id,data)` continua única. Se a ocorrência já existe, ela é devolvida sem novo envio, mesmo se o pedido foi depois cancelado/recusado. O banco conserva também a unicidade de `pedido_id` entre ocorrências.

A F4 informa os preços efetivos dos produtos na unidade finalmente selecionada. A decisão F9 é tomada antes de gravar o pedido. Acima do limite, só se grava `NAO_GERADA`, com preços e motivo. Dentro do limite, pedido, itens, fila da cozinha, eventual recompensa e ocorrência `PEDIDO_REGISTRADO` pertencem à mesma transação. Uma falha após o envio desfaz todos esses efeitos. Não há intervalo de commit entre autorização e criação do pedido neste fluxo novo.

Por F4 e F9 compartilharem o mesmo PostgreSQL e a mesma aplicação, esta integração usa transação local; não precisa de outbox para esse trecho. Isso substitui a proposta de contrato remoto descrita nos relatórios antigos. Não representa uma nova integração RabbitMQ: `parte2/` permanece um executável separado.

## Regras e limites explícitos

- Geração automática a cada 30 segundos, enquanto a aplicação Java está ligada. `filafood.recorrencia.intervalo-ms` muda o intervalo; `filafood.recorrencia.ativa=false` desliga o agendador.
- Processa somente a data corrente no fuso do plano, depois do horário. Uma interrupção recupera o horário perdido no mesmo dia; não recupera dias anteriores. Retomar não recupera ocorrências anteriores à retomada.
- A janela da refeição é preferência exibida, não uma garantia logística. O prazo efetivo é calculado pela F11.
- Limite inclui produtos pagos, sem frete e sem recompensa gratuita. Sem cupom automático.
- A recompensa é escolhida explicitamente para um único pedido. A F8 verifica proprietário, estado e elegibilidade na geração. Após vínculo, a escolha é limpa. Se já foi usada/cancelada ou deixou de ser elegível, o envio é desfeito; o cliente deve limpar ou trocar a escolha. Escolher a mesma recompensa em dois planos não concede dois brindes: a F8 serializa o vínculo; um dos envios pode ser recusado.
- Unidade indisponível sem recompensa: a F4 pode registrar pedido `RECUSADO`, que fica ligado à ocorrência; o plano continua ativo.
- Produto indisponível, falta de preparo ou falha técnica: rollback; diagnóstico na tela e nos logs; nova tentativa no próximo ciclo no mesmo dia. O erro técnico detalhado fica no log, não é exibido ao cliente.
- Baixa de estoque acontece no início do preparo, nunca na simples geração da recorrência.
- Planos antigos sem fotografia de entrega não entram no agendador. A tela orienta cancelá-los e cadastrar novos. Não se inventam endereços nem se materializam autorizações legadas com preço antigo. O novo fluxo não deixa `AUTORIZADA` isolada após commit.
- Não há edição de itens/agenda após confirmação. Para mudar a composição, cancele o plano e crie outro. Histórico permanece.

## Demonstração manual

1. Execute a aplicação com o mesmo PostgreSQL/configuração que já funcionava para a F8. Flyway aplica V022; não apague banco ou volumes.
2. Entre como cliente, abra **Meus planos → Novo plano**. Use região **Boa Viagem**, unidade **Boa Viagem**, produto **Hambúrguer Clássico**, quantidade 1 e limite R$ 50.
3. Marque o dia atual; início hoje; geração dois ou três minutos no futuro; janela início e fim posteriores à geração, ainda no mesmo dia. Próximo da meia-noite, programe o dia seguinte.
4. Revise e confirme. Antes do horário, nenhum pedido é criado. Depois do horário, aguarde até um ciclo e clique **Atualizar**.
5. Abra **Ver pedido**: deve ser o pedido real do mesmo cliente, com itens, valores e estado. Ele também aparece em **Meus pedidos** e na fila da cozinha. Atualize novamente: o ID permanece o mesmo.
6. Teste outro plano com limite R$ 1: deve mostrar `NAO_GERADA` e motivo, sem pedido. Teste pausa, retomada e pulo antes do horário.
7. Para recompensa, faça um resgate em **Minha fidelidade**, selecione-o no plano e salve antes da geração. Confira o item gratuito no pedido e o vínculo na fidelidade.

## Testes

`F9PedidosReaisIT` usa contexto Spring real, serviços reais e schema PostgreSQL exclusivo, criado/removido pelo teste. `F9_TEST_JDBC_URL`, `F9_TEST_DB_USER`, `F9_TEST_DB_PASSWORD` apontam para um banco de teste. `RecorrenciaPersistenciaIT` verifica o adaptador existente. `AgendadorDePlanosTest` verifica que uma falha não impede os demais planos. O pacote inclui script de teste em PostgreSQL Docker temporário e o log da validação executada.

```powershell
.\mvnw.cmd test
.\mvnw.cmd -pl apresentacao-vaadin -am test "-Dtest=F9PedidosReaisIT,RecorrenciaPersistenciaIT,AgendadorDePlanosTest" "-Dsurefire.failIfNoSpecifiedTests=false"
```

O primeiro comando não inclui os testes `*IT`. O segundo exige as variáveis F9 e deve apresentar testes executados, não ignorados. O workflow separado `f9-integracao.yml` provisiona PostgreSQL no CI e executa esses testes. A execução remota do workflow só ocorrerá depois que a equipe publicar os arquivos.

As provas automatizadas cobrem geração real, replay, concorrência, rollback após envio, limite, pausa/retomada, pulo, datas, separação de clientes, recusa sem unidade, cancelamento independente e recompensa. A demonstração visual em navegador deve ser feita pela equipe; não foi substituída por um teste de compilação.
