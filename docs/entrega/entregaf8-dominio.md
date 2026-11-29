# F8 — domínio e ciclo do resgate de fidelidade


## O que foi implementado

O módulo `dominio-fidelidade` contém Java puro, sem Spring, JPA ou Vaadin. Segue o pai Maven e o padrão de suíte Cucumber dos demais módulos.

| Regra | Implementação | Comprovação |
| --- | --- | --- |
| F8 RN 1 — catálogo | Recompensa e OfertaDaRecompensa: cadastro, edição, desativação, reativação e exclusão lógica | RecompensaTest e cenários @f8-rn1 |
| F8 RN 2 — pontos | ContaDeFidelidade: crédito único por pedido, saldo e extrato | ContaDeFidelidadeTest e @f8-rn2 |
| F8 RN 3 — resgates | Débito junto à criação; cancelamento com devolução única; cópia da oferta confirmada | ContaDeFidelidadeTest e @f8-rn3 |

As validações devolvem a primeira regra violada. A coleta de vários erros por campo pertence à futura apresentação; não está implementada aqui. A consulta das coleções devolve fotografias imutáveis. O catálogo é modelado por suas ofertas; a busca/listagem persistente ainda depende do repositório futuro.

## Política de pontos adotada nesta entrega

Após a proposta na conversa e a instrução de continuar, adotou-se 1 ponto por real inteiro efetivamente pago em produtos, após descontos, sem taxa e sem itens gratuitos. R$ 39,90 gera 39 pontos; R$ 35,50 gera 35; R$ 0,99 gera zero. A fração não se acumula entre pedidos.

Essa política substitui a pendência de centavos/base de descontos para esta fatia. Continua sujeita à revisão do responsável e não representa aprovação do professor. O método recebe o valor líquido já calculado pela integração com pedidos: não calcula descontos, não consulta o estado da entrega e não deve ser exposto diretamente ao cliente. A camada de aplicação deverá validar a confirmação e o cliente proprietário da conta.

## Idempotência e concorrência

- Mesmo pedido e mesmo valor (independentemente da escala decimal) retornam sem repetir crédito. Mesmo pedido com outro valor é recusado; não há correção financeira automática.
- O identificador do resgate é a chave de repetição. Uma repetição retorna o resgate existente, inclusive após cancelamento ou edição da oferta. Novo resgate exige novo identificador.
- Cancelamento repetido não devolve pontos novamente. Oferta excluída não apaga resgates anteriores.
- Saldo, resgates e extrato pertencem ao agregado ContaDeFidelidade. Métodos sincronizados protegem uma mesma instância em memória; não protegem processos ou instâncias distintas carregadas do banco.
- Não publicar esta fatia como prova de consistência distribuída. JPA deverá acrescentar transação, lock/versão e unicidade por cliente/pedido e cliente/resgate; o broker deverá acrescentar reprocessamento seguro.

## Modelo CML

O arquivo raiz `filafood.cml` recebe o contexto Fidelidade, mantendo os contextos anteriores. Modela catálogo, conta, crédito, cancelamento e o ciclo PENDENTE/VINCULADO/ENTREGUE do resgate. O tipo Resgate do Java é uma fotografia imutável; sua identidade e suas mudanças são administradas pela conta. O CML representa a entidade conceitual correspondente.

O modelo foi elaborado seguindo a estrutura existente, mas não foi validado pelo parser/extensão Context Mapper neste ambiente. O ContextMap estratégico completo e F9 permanecem pendentes. Os estados não representam integração executada.

## Execução no projeto completo

Na raiz do projeto, com o Maven wrapper e acesso às dependências:

```powershell
.\mvnw.cmd -f dominio-fidelidade/pom.xml test
```

Somente os cenários de resgate:

```powershell
.\mvnw.cmd -f dominio-fidelidade/pom.xml test "-Dcucumber.filter.tags=@f8-rn3"
```

Depois de registrar o módulo no POM raiz, ` .\mvnw.cmd test ` também o inclui. Relatório Cucumber esperado: `dominio-fidelidade/target/cucumber-report.html`.

## Validação efetivamente realizada

- Compilação das classes de domínio e dos testes JUnit com `javac --release 21 -encoding UTF-8`, em JDK Temurin 25.0.4.1.
- Execução via JUnit Platform 1.11.4 / Jupiter 5.11.4 disponíveis localmente: **32 testes encontrados, 32 executados, 32 aprovados**.
- Inclui disputa por saldo entre dois resgates, dois créditos concorrentes do mesmo pedido, dois cancelamentos, preservação de oferta e falha sem gravação parcial.
- Suíte Cucumber entregue com steps e configuração, mas **não executada neste ambiente**. Não há relatório Cucumber aprovado para anexar.
- Wrapper não iniciou por impossibilidade de instalar a distribuição no cache; Maven instalado em modo offline também não resolveu os BOMs Vaadin/Boot do pai. O ambiente não resolveu DNS para baixar dependências Cucumber. Não foram alteradas as versões do projeto para contornar isso.
- Não foi executada a suíte inteira do repositório, pois somente os arquivos necessários a esta fatia foram materializados para a revisão local.

Os cenários automatizáveis novos são um subconjunto de domínio e não substituem os 44 cenários de interface/integração em `docs/prototipos/aceitacao/fidelidade.feature`. A tag @f8-exclusao-historico comprova aqui apenas preservação do resgate e saldo; a consulta real de elegibilidade continua pendente. A nova feature @f8-vinculo-dominio contém cinco casos de ciclo de resgate, sem reivindicar a integração de @f8-entrega.


## Registro de uso de IA desta etapa

IA foi utlizado como um tutor para ajudar a estruturar o escope dessa funcionalidade e tirando dúvidas do processo, além de organizar esse arquivo de comilação do que foi realizado


## Atualização após mudanças do repositório — 29/11/2026

A base agora contém `parte2/{central,mensageria,persistencia,restaurante}` com POM independente da raiz.
O módulo F8 continua no reactor DDD da raiz; não foi incluído automaticamente nos serviços da Parte 2.
O contrato `MensagemDoPedido` transporta id, cliente, região e insumos/quantidades. Não contém preços
de produtos pagos nem confirmação de entrega. Não se deve creditar pontos ao receber essa mensagem
ou ao concluir o preparo. A futura integração precisa de identidade estável do cliente, valor líquido
de produtos pagos e evento de entrega confirmado, com identificador para deduplicação.

### Novas regras implementadas e testadas

- Vínculo somente de resgate pendente a pedido do mesmo cliente; indisponibilidade mantém pendente.
- Vínculo repetido não debita novamente. Outro pedido não pode usar simultaneamente o mesmo resgate.
- Um pedido recebe no máximo um resgate. O histórico permanece após a liberação: o mesmo pedido
  encerrado não pode reaproveitar o resgate por replay, nem receber outro. Essa política pressupõe
  IDs de pedido estáveis; reabertura de pedidos não está contemplada.
- Cancelamento do pedido, falha definitiva e retirada do item por falta de estoque liberam o resgate,
  sem devolver pontos. Só cancelar o próprio resgate PENDENTE devolve os pontos.
- Falha temporária não chama liberação: mantém vínculo enquanto a entrega tenta novamente.
- Confirmação de entrega conclui uma vez. Evento antigo de pedido já liberado não altera novo vínculo.

`VinculoDoResgateTest` acrescenta 10 testes aos 22 anteriores, incluindo disputa entre pedidos.
A feature `vinculo-do-resgate.feature` acrescenta cinco casos Cucumber, ainda sem execução neste ambiente.

### Limites e contrato da camada de aplicação

Os booleanos `pedidoElegivel` e `produtoDisponivel` são fatos consultados pela aplicação, nunca dados
confiados ao navegador. O domínio não consulta estoque, não decide qual resgate pendente escolher e
não baixa insumos. RN 5 (composição paga/gratuita e baixa atômica) continua pendente.
Ao persistir, saldo, resgate, histórico de vínculos e extrato precisam ser gravados atomicamente,
com controle concorrente e restrições de unicidade. A sincronização atual vale só para uma instância.
Entrega de produtos pagos e conclusão da recompensa são operações distintas neste módulo; a futura
aplicação deve coordená-las na mesma transação. Não há garantia de recuperação após reinício nesta fatia.

