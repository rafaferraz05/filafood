# Diário de uso da IA

Ferramentas: Parte 1, Chat GPT (SOL 5.6); Parte 2, Claude (Claude Opus 5.5) na frente E.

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

Esta parte registra como a IA foi usada como copiloto no Projeto - Parte 2. A equipe continua responsável por executar, estudar e explicar o código e a documentação. Na frente E (relatório, uso de IA e apresentação) foi usado o Claude (Claude Opus 5.5).

### 1. Organização da frente E

**Pedido feito à IA:** fazer as tarefas da frente E a partir do plano do dia e do repositório do projeto.

**Sugestão recebida:** ler o código de `parte2/` antes de escrever qualquer documento e, a partir dele, criar a seção Parte 2 no topo do README (instruções de execução e relatório), o diagrama em Mermaid, a ADR 0014, esta seção do diário, o roteiro da apresentação e o `parte2/scripts/demo.sh`.

**Decisão:** aceita.

**Justificativa:** o relatório precisa descrever o sistema que roda, não o que foi planejado de manhã; o plano do dia já tinha diferenças em relação ao código.

### 2. Conferência do plano contra o código

**Pedido feito à IA:** escrever o diagrama e o relatório com os mesmos nomes e o mesmo comportamento do compose e do código.

**Problemas encontrados:** o plano dizia que a central grava `RECEBIDO`, mas o código grava `ENVIADO`; o desenho do plano tinha um restaurante por região, mas cada réplica consome todas as filas; o plano mostrava o fechamento lendo o Postgres, mas o `Fechamento.java` gera os pedidos em memória com seed 42; e o `docs/arquitetura.md` dizia que não havia lock otimista, mas já existe `@Version` em cinco entidades.

**Correções aceitas:** a documentação segue o código em todos esses pontos, e a nota do `docs/arquitetura.md` foi corrigida.

### 3. Escolha do broker (ADR 0014)

**Pedido feito à IA:** registrar a troca da ADR 0005 pela mensageria na Parte 2 e justificar por que RabbitMQ e não Kafka.

**Sugestão recebida:** a Parte 2 precisa de fila de trabalho: réplicas disputando a mesma fila, ack por mensagem depois do commit, reentrega automática, retry com TTL e DLQ, e o painel para mostrar a fila crescendo. O RabbitMQ faz isso nativamente; no Kafka o paralelismo depende do número de partições, o commit é de offset, retry e DLQ precisam ser montados à mão e o volume da Parte 2 não justifica.

**Decisão:** aceita. A ADR 0014 substitui a 0005 só em `parte2/`; o monolito continua com a 0005.

**Justificativa:** a ADR 0005 rejeitou mensageria porque, no monolito, não havia requisito para ela; a Parte 2 traz esse requisito.

### 4. Diagrama e relatório

**Pedido feito à IA:** montar o diagrama com os nomes de container do compose e o relatório pedido na entrega (onde está o trecho paralelo, benchmark, consistência e teste de falha).

**Sugestão recebida:** diagrama em Mermaid com os serviços e containers do projeto `filafood-parte2`, as filas principais, de retry e de DLQ, e uma tabela de por que cada serviço é separado; relatório com o fluxo de um pedido tirado do código.

**Decisão:** aceita.

**Justificativa:** o GitHub desenha o Mermaid direto no README, e os nomes batem com o que aparece no `docker compose ps` durante a demonstração.

### 5. Atualização depois de mudança no código

**Pedido feito à IA:** conferir se a frente E tinha entrado no `main`.

**Problema encontrado:** depois do merge, um commit da equipe criou o endpoint `POST /pedidos/{id}/cancelar`, e o README ainda dizia que a API não tinha cancelamento.

**Correção aceita:** o README passou a descrever o endpoint e suas respostas (`200`, `404` e `409`).

### 6. Divergências repassadas à equipe

A IA apontou pontos que não eram da frente E e não os alterou: o comentário de `ServicoDePedidos` diz que a mensagem órfã é descartada, mas o consumidor a manda para o retry e depois para a DLQ; o `parte2/docs/consistencia.md` diz que, com o Postgres fora do ar, as mensagens esperam no broker, mas no código elas vão para a DLQ depois de 3 tentativas (registrado na ADR 0014); e não existe configuração de consumidor lento, então a demonstração da fila crescendo para os restaurantes com `docker compose stop` e os religa com `start`.

### 7. Decisões rejeitadas ou adiadas

- **Log inventado do teste de falha:** rejeitado. A IA não conseguiu subir o sistema no ambiente dela, então o README traz a sequência de linhas que o código imprime, marcada com `TODO` até ser trocada pelo log real do ensaio.
- **Entradas das outras frentes escritas pela IA:** rejeitadas, porque a IA não tem acesso ao que cada frente pediu e o diário só pode registrar uso real.
- **Explicação de por que o ganho do fechamento não é linear:** aceita como hipótese, marcada no README como não medida (acesso à memória e coleta de lixo).
- **Publicação direta no GitHub pela IA:** não foi possível. A IA entregou um patch, aplicado com `git am`, enviado em branch e mergeado por Pull Request.

### 8. Verificações realizadas

- sintaxe do diagrama Mermaid validada antes do envio;
- `demo.sh` conferido com `bash -n` e ShellCheck, sem executar o sistema;
- patch aplicado sem conflito sobre o `main`;
- merge conferido no `main` do GitHub;
- teste em clone limpo feito pela frente A: 33 verificações passaram e nenhuma falhou, no commit anterior ao merge da frente E.

### 9. Divisão das responsabilidades na frente E

**Maior autonomia da equipe:** leitura do plano, revisão do que foi gerado, aplicação e envio das mudanças, decisão de merge, ensaio e apresentação.

**Construção compartilhada:** conferência do plano contra o código e atualização do status de cada tarefa.

**Maior apoio da IA:** primeira versão do README da Parte 2, do diagrama, da ADR 0014, do roteiro e do `demo.sh`, e a identificação das divergências entre o plano, o código e a documentação.

### 10. Atualização depois das mudanças da equipe

**Pedido feito à IA:** conferir os novos commits do repositório.

**Problemas encontrados:** a equipe mudou o comportamento descrito no item 6. Erro de conexão com o banco passou a devolver a mensagem à fila sem contar tentativa, em vez de levá-la à DLQ; o restaurante passou a reconsultar o pedido ainda não visível até 5 vezes antes do retry; e foi criada a variável `ATRASO_PREPARO_MS` para simular consumidor lento. O log real do teste de falha também entrou no README, gerado pelo `parte2/scripts/teste-de-falha.sh`.

**Correções aceitas:** a ADR 0014, o README e o roteiro da apresentação passaram a descrever o comportamento novo.

### 11. Frentes A a D

Cada responsável acrescenta aqui, no mesmo formato acima (pedido feito à IA, sugestão recebida, decisão e justificativa), os usos de IA da própria frente. Uma frente que não usou IA registra isso em uma linha.

## Parte 2 (Felipe: F12, F13 e F14)

Esta seção registra o uso de IA nas funcionalidades de Felipe: avaliação do pedido (F12), painel de vendas e relatórios salvos (F13) e retirada com senha (F14).

### 1. Escolha e delimitação

**Pedido feito à IA:** transformar as três funcionalidades aprovadas com o professor em regras de negócio testáveis, reaproveitando o vocabulário e as fronteiras do projeto.

**Sugestão recebida:** seis regras para a avaliação, sete para o painel e cinco para a retirada.

**Decisão:** a curva ABC foi retirada por orientação do professor, e o ranking passou a mostrar a participação de cada produto. A retirada ganhou os botões Entregar produto e Remover produto. O pagamento foi recusado por estar fora do escopo.

### 2. Domínio e BDD

**Pedido feito à IA:** escrever os módulos de domínio puros e os cenários em português com as mensagens exatas.

**Sugestão recebida:** um módulo por funcionalidade, sem Spring, JPA ou Vaadin, com portas para ler o pedido e os funcionários.

**Decisão:** aceita. Felipe subiu cada módulo em um commit próprio. Os testes de Cucumber foram conferidos por um executor mínimo, pois as dependências do Maven não estavam disponíveis para a IA.

### 3. Integração com os colegas

**Pedido feito à IA:** ligar as telas às funcionalidades de Rafael, Gabriel e Abner sem alterar os domínios deles.

**Sugestão recebida:** emitir a senha no envio do pedido de retirada, marcar pronto no gancho de conclusão do preparo, mostrar a ação Avaliar em Meus pedidos e ler os pedidos concluídos por uma porta JPA.

**Decisão:** aceita. A modalidade já existia na F10, então nenhuma alteração foi feita no pedido.

### 4. O que a IA não pôde verificar

A IA não compilou as telas Vaadin, os adaptadores JPA nem a composição em `VaadinAplicacao`, e não escreveu testes de aplicação. Felipe deve rodar `mvnw test` e a aplicação e corrigir o que aparecer. A numeração F12 a F14 é provisória.

## Parte 2 (Rafael Ferraz Silva: F3, F4 e F5)

Usei o ChatGPT (Codex) para planejar, implementar e revisar as funcionalidades de Unidades (F3), Pedido do cliente (F4) e Funcionários (F5). Também pedi ajuda para escrever e executar testes e preparar o roteiro da demonstração.

| Pedido feito à IA | Sugestão recebida | Decisão e justificativa |
| --- | --- | --- |
| Organizar o cadastro de unidades e controlar o recebimento de pedidos. | Manter a pausa separada da edição do cadastro e permitir a exclusão com uma verificação da fila. | Mantive a pausa com motivo e a cobertura por região principal e bairros adicionais. A exclusão da unidade fica bloqueada com pedidos pendentes, e o histórico é preservado. |
| Restringir a gestão de funcionários à unidade do gestor. | Usar um Proxy de proteção para conferir a unidade a cada operação. | Aceitei o Proxy e pedi para liberar a exclusão de funcionários mesmo com pedidos pendentes, pois outros funcionários podem continuar o atendimento. |
| Montar e encaminhar o pedido do cliente à unidade que pode atendê-lo. | Sugerir a região pelo endereço ou CEP, manter um catálogo por rascunho e considerar a cobertura de outra unidade no envio. | Mantive uma unidade por rascunho e a possibilidade de encaminhar o pedido inteiro para uma unidade que atenda a região. Cheguei a testar uma alternativa por distância, mas pedi para desfazê-la e manter as regiões cadastradas. |

Com apoio da IA, foram executados testes de Maven e fluxos no Edge com PostgreSQL. As decisões sobre as regras e a explicação na apresentação ficaram sob minha responsabilidade.
