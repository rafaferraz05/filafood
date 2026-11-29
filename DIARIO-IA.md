# Diário de uso da IA

Ferramentas: Parte 1, Chat GPT (SOL 5.6); Parte 2, indicada em cada entrada.

## Parte 1

Esta parte registra como a IA foi usada como copiloto no Projeto - Parte 1. A equipe continua responsável por executar, estudar e explicar o código.

### 1. Organização da entrega

**Pedido feito à IA:** analisar a atividade e a rubrica e auxiliar na definição do que precisava ser construído.

**Sugestão recebida:** começar com um protótipo single-node em Java, depois acrescentar concorrência local e somente depois executar a comunicação gRPC.

**Decisão:** aceita.

**Justificativa:** mantém o primeiro protótipo pequeno, permite testar cada etapa e segue a evolução proposta na disciplina.

### 2. Escolha das tecnologias

**Pedido feito à IA:** verificar se Spring Boot era obrigatório e comparar o projeto com os materiais das duas disciplinas.

**Sugestão recebida:** usar Java 21 e Maven agora; deixar Spring Boot, banco de dados e interface web para a disciplina de Requisitos de Software.

**Decisão:** aceita.

**Justificativa:** Spring Boot não é necessário para demonstrar threads, filas e sincronização em um único computador. Maven será útil posteriormente para adicionar gRPC.

### 3. Configuração do ambiente

**Pedido feito à IA:** ajudar e corrigir os erros de configuração.

**Problemas encontrados:** projeto inicialmente configurado como Java 8, ausência de codificação explícita e erro do Eclipse ao localizar o esquema XML do Maven.

**Correções aceitas:** configurar Java 21, UTF-8 e usar o esquema Maven já disponível no catálogo local do Eclipse.

### 4. Divisão das responsabilidades

**Maior autonomia da equipe:** definição do problema, regras do FilaFood, fluxo desejado entre servidor central e unidades, fornecimento dos materiais e restrições, decisões finais, execução, validação, estudo e apresentação.

**Construção compartilhada:** responsabilidades das classes, identificação dos pontos de concorrência e do estoque compartilhado, escolha de `ExecutorService`, `LinkedBlockingQueue` e `synchronized`, organização do contrato `.proto` e documentação das decisões.

**Maior apoio da IA:** elaboração da primeira versão de parte das classes e da documentação; configuração do Java, Maven e Eclipse; detalhes de `Future`, `awaitTermination`, `volatile` e interrupção; revisão independente; tratamento de situações de encerramento.


### 5. Decisões rejeitadas ou adiadas

- **Spring Boot:** adiado porque não é necessário para demonstrar concorrência local e será mais adequado às etapas web da outra disciplina.
- **Banco de dados e interface web:** adiados porque a Parte 1 pede um protótipo single-node e o uso agora aumentaria a complexidade sem melhorar a demonstração de threads.
- **Execução completa do gRPC:** adiada; nesta etapa foi mantido apenas o contrato `.proto` já elaborado.
- **Semáforos e locks explícitos:** não usados nesta versão porque `BlockingQueue` e o monitor criado por `synchronized` resolvem os riscos identificados com menos complexidade.

### 6. Verificações realizadas

- compilação das classes com Java 21;
- execução de pedidos enviados por quatro threads de clientes;
- processamento por duas threads em cada restaurante;
- recusa de endereço não atendido;
- recusa quando o estoque é insuficiente;
- confirmação de que o estoque final não fica negativo;
- revisão independente solicitada com base nos slides e na rubrica.



### 7. Revisão independente

**Pedido feito ao revisor:** analisar o projeto sem presumir que o código estava correto, usando a rubrica e os slides como fontes principais e sem editar os arquivos.

**Problemas apontados:** erros de tarefas poderiam ficar escondidos nos `Future`; o recebimento poderia concorrer com o encerramento; uma interrupção poderia retirar estoque sem concluir o pedido; e faltavam riscos e detalhes do protocolo no README.

**Decisões aceitas:** guardar e verificar os `Future`, sincronizar recebimento e encerramento, devolver itens em caso de interrupção e ampliar a documentação.

**Decisão mantida:** continuar sem Spring Boot e sem executar gRPC nesta etapa, pois isso preserva o foco no protótipo single-node com concorrência local.

## Parte 2 (FCCPD)

Regras desta seção: só entram prompts **reais**, copiados do histórico da ferramenta usada, nunca
reescritos de memória. Cada entrada diz quem pediu, com qual ferramenta, o prompt literal, o que a IA
sugeriu e o que a equipe **aceitou, rejeitou ou corrigiu**, com o motivo. Uma frente que não usou IA
registra isso em uma linha; "não usamos" também é informação para a avaliação.

### Frente E — relatório, diagrama, ADR 0014 e roteiro (Eloi)

- **Ferramenta:** Claude (modelo Claude Opus 5.5), no app do Claude, em 29/11/2026.
- **Prompt literal** (com o PDF "FilaFood · FCCPD Parte 2: plano de hoje" anexado):
  > Fiquei encarregado de fazer as tarefas da frente E, faça para mim por favor,
  > https://github.com/rafaferraz05/filafood.git este e o github do projeto.
- **O que a IA fez:** leu o plano, clonou o repositório, leu o código de `parte2/` e escreveu a seção
  Parte 2 do README (instruções, diagrama Mermaid e relatório), a
  [ADR 0014](docs/adr/0014-mensageria-rabbitmq-na-parte2.md), esta seção do diário, o roteiro
  [`parte2/docs/apresentacao.md`](parte2/docs/apresentacao.md) e o `parte2/scripts/demo.sh`.
- **Correções que a IA fez no plano ao conferir o código** (o texto segue o código, não o plano):
  - O plano dizia que a central grava `RECEBIDO`; o código grava `ENVIADO` (`ServicoDePedidos`,
    `001_schema.sql`). A documentação usa `ENVIADO`.
  - O desenho do plano tinha um restaurante por região; no código cada réplica consome **todas** as
    filas de `REGIOES`. O diagrama mostra as duas réplicas ligadas às duas filas.
  - O plano desenhava o fechamento lendo o Postgres em lote; o `Fechamento.java` gera os pedidos em
    memória com seed 42 e não acessa rede nem banco. O diagrama não liga o fechamento a nada, e isso
    está nas limitações.
  - `docs/arquitetura.md` dizia que não havia lock otimista; há `@Version` em cinco entidades JPA. O
    texto foi corrigido.
  - O comentário de `ServicoDePedidos` diz que a mensagem órfã (confirm do broker seguido de falha
    no commit) é descartada por `iniciarPreparo`; o consumidor atual a trata como
    `PEDIDO_NAO_VISIVEL` e a manda para o retry e depois para a DLQ. README e ADR descrevem o
    comportamento atual; o comentário fica para o dono da frente A ajustar.
  - `parte2/docs/consistencia.md` diz que, com o Postgres fora do ar, as mensagens esperam no broker;
    no código elas vão para a DLQ depois de 3 tentativas. A ADR 0014 registra isso nas consequências.
- **O que a IA não fez ou deixou marcado:**
  - Não conseguiu subir o compose no ambiente dela: o acesso ao Docker Hub e ao Maven Central estava
    bloqueado. Por isso o trecho de log do teste de falha no README é a sequência de linhas que o
    código imprime, marcada com `TODO` para ser trocada pelo log real do ensaio.
  - Não escreveu entradas das outras frentes: não tem acesso aos prompts delas, e inventá-los
    contrariaria a regra desta seção. Deixou o modelo abaixo.
  - A explicação de que o ganho do fechamento não é linear por memória e coleta de lixo foi marcada
    no README como hipótese não medida.
- **Decisão:** _(Eloi: preencher depois de revisar o que foi gerado: o que aceitou, o que mudou e
  por quê.)_ A justificativa "por que não Kafka" da ADR 0014 foi redigida pela IA; quem for responder
  essa pergunta na apresentação precisa conseguir defendê-la com as próprias palavras.

### Frentes A a D (a preencher por cada responsável)

Copie o bloco abaixo para cada uso relevante de IA na frente. Os responsáveis vêm do plano do dia e
do histórico de commits; corrijam se estiver errado.

| Frente | Responsável | Entradas |
| --- | --- | --- |
| A: central e compose | Denys (teste em clone limpo: Felipe) | _a preencher_ |
| B: mensageria e tolerância a falhas | Rafael (commits da frente B) | _a preencher_ |
| C: consistência | Denys (script da demo: Felipe) | _a preencher_ |
| D: paralelismo e benchmark | Thiago | _a preencher_ |

```markdown
### Frente X — <assunto> (<nome>)

- **Ferramenta:** <ferramenta e modelo>, <data>.
- **Prompt literal:**
  > <copiado do histórico, sem reescrever>
- **Sugestão recebida:** <resumo do que a IA propôs>
- **Decisão:** aceita | rejeitada | corrigida.
- **Justificativa:** <por quê; se corrigida, o que estava errado e como foi percebido (teste, revisão, erro)>
```
