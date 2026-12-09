# F9 — domínio de refeições recorrentes

> Documento histórico da etapa inicial. Para o estado atual, geração real, tela e testes integrados, consulte [F9 — integração](entregaf9-integracao.md). As pendências e a proposta de outbox abaixo descrevem aquela etapa, não a implementação atual.


## O que esta entrega executa

O módulo `dominio-recorrencia` é Java puro e herda o `pai/pom.xml` existente. Não depende de
fidelidade, pedidos, JPA, Spring ou Vaadin. A construção de `PlanoRecorrente` representa a confirmação
do cliente; a revisão visual do formulário ainda deve acontecer antes, na aplicação.

| Regra | Implementado | Pendente |
| --- | --- | --- |
| RN 1 — cadastro | Identidade, cliente, nome, endereço por ID, itens positivos sem duplicação, agenda e limite monetário | Formulário, revisão e validação de propriedade do endereço/produtos ativos |
| RN 2 — agenda | Datas futuras, fuso e horários explícitos, histórico imutável | Consulta persistente restrita ao cliente autenticado e telas |
| RN 3 — controles | Pausar, retomar sem recuperar a pausa, cancelar preservando histórico | Persistência e autorização do usuário |
| RN 4 — pular | Uma data, antes do horário, sem afetar as demais; não pula ocorrência processada | Interface de confirmação e exibição do pedido existente |
| RN 5 — geração | Cálculo com preços unitários e quantidades, limite, decisão única por data, registro do ID devolvido pela F4 | Agendador, consulta real de preços, criação/envio idempotente na F4 e banco |
| RN 6 — pedido/recompensa | Estado do plano independente do estado do pedido | Cancelamento pela F4 e vínculo efetivo com a F8 |

Não há baixa de estoque: a F9 somente autoriza a criação do pedido. A baixa permanece no início do preparo.
Frete e recompensa não fazem parte do mapa de preços recebido; o total é apenas dos produtos pagos do plano.
O método não verifica o preço no catálogo: a aplicação deve fornecer preços vigentes confiáveis.


## Contrato necessário para a integração

1. Em transação, carregar plano com controle concorrente, consultar preços, avaliar e persistir
   a ocorrência, impondo unicidade `(plano_id, data)`. Salvar uma outbox na mesma transação.
2. Publicar/processar a intenção. A F4 deve usar a mesma chave composta como chave de idempotência
   e devolver sempre o mesmo pedido para reenvios. Payload inclui cliente, endereço, itens e preços
   aprovados. A política sobre mudanças de preço entre autorização e envio precisa ser alinhada.
3. Gravar o retorno por `registrarPedido`. Timeout mantém a autorização pendente. Na recuperação,
   consultar/repetir pela mesma chave em vez de inventar novo ID. Confirmar mensagem após commit.
4. A F4 decide unidade, envio/recusa e cancelamento. A aplicação liga recompensa da F8 quando elegível.

Esses quatro passos são o contrato recomendado; **não estão implementados por este pacote**.
A lista `autorizacoesPendentes()` permite identificar intenções na mesma instância, inclusive de
plano pausado/cancelado. Não é fila durável nem mecanismo de recuperação após reinício.

Os métodos `synchronized` impedem decisões concorrentes diferentes na mesma instância. Duas
instâncias ou processos exigem transações/locks e índices únicos no banco. Não usar os testes locais
como evidência de tolerância a falhas distribuídas. O contrato atual de mensagens em `parte2/`
carrega insumos/quantidades; não fornece automaticamente a integração F4/F8/F9 aqui descrita.

## Testes e execução

```powershell
.\mvnw.cmd -f dominio-recorrencia/pom.xml test
.\mvnw.cmd -f dominio-recorrencia/pom.xml test "-Dcucumber.filter.tags=@f9-rn5"
```

`PlanoRecorrenteTest` contém **23 testes JUnit**, aprovados via JUnit Platform 1.11.4/Jupiter 5.11.4,
com compilação `javac --release 21 -encoding UTF-8` em JDK Temurin 25.0.4.1. Cobrem agenda do protótipo,
validação, limite, repetição com preço diferente, pausa/retomada, pulo, preservação de histórico,
intenção pendente, relógio e duas avaliações concorrentes que produzem uma única intenção.

Há **7 cenários Cucumber novos**, com passos e suíte, mas a execução Cucumber ainda está pendente.
O Maven offline não resolveu os BOMs Boot/Vaadin herdados do pai; as bibliotecas Cucumber não estão
no cache. Nenhuma versão do grupo foi alterada para contornar isso. O projeto completo, banco,
Vaadin e cenários de integração não foram executados. CML ainda exige validação no Context Mapper.

Os cenários novos são um subconjunto de domínio, não substituem os 21 cenários de aceitação originais.
Os testes não criam pedido real, não verificam recuperação após queda e não medem ganho de paralelismo.


## Registro de uso de IA

IA foi utlizado como um tutor para ajudar a estruturar o escope dessa funcionalidade e tirando dúvidas do processo, além de organizar esse arquivo de comilação do que foi realizado