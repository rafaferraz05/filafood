# F9 — aplicação e persistência de planos recorrentes

> Documento histórico da etapa inicial. Para o estado atual, geração real, tela e testes integrados, consulte [F9 — integração](entregaf9-integracao.md). As pendências e a proposta de outbox abaixo descrevem aquela etapa, não a implementação atual.


## Implementação desta etapa

| Camada | Arquivos e responsabilidade |
| --- | --- |
| Domínio | `EstadoPersistidoDoPlano` e reconstituição em `PlanoRecorrente`, sem repetir comandos |
| Aplicação | `RecorrenciaServicoAplicacao`: cadastro, consulta/listagem por cliente, pausa, retomada, cancelamento, pulo, avaliação e retorno do pedido |
| Porta | `PlanosRecorrentesRepositorioAplicacao`: leitura por cliente, bloqueio para alteração, inserção/atualização |
| Infraestrutura | Entidades JPA de plano e ocorrência, coleções relacionais de dias/itens/preços, mapeador e adaptador |
| Banco | Migração Flyway `V007__recorrencia.sql`: cinco tabelas, chaves, referências e verificações |

As classes seguem os módulos existentes: domínio não conhece frameworks; aplicação depende de Spring
para serviços/transações e não conhece JPA; infraestrutura implementa a porta com ORM.
O mapeador atualiza ocorrências existentes sem apagar/recriar o histórico. O plano ainda não possui
edição de itens/agenda; esses dados são gravados no cadastro e preservados nas alterações de estado.

## Consistência pretendida

Todo comando de alteração do serviço abre uma transação e carrega o plano por ID e cliente com
`PESSIMISTIC_WRITE`. O lock da raiz é mantido até commit/rollback, e só então outra transação pode
decidir sobre a mesma ocorrência. `@Version` também existe na raiz, mas não substitui esse protocolo.
O adaptador recusa atualização sem lock pessimista na mesma transação.

No banco, `(plano_id, data)` é chave primária da ocorrência. `pedido_id` é único quando preenchido,
impedindo ligar o mesmo pedido a duas ocorrências. Há checks de estado, quantidades, preços e campos
que dependem do estado. A existência do pedido real não é garantida por FK: F4 ainda não foi integrada.

A intenção AUTORIZADA é persistida junto à decisão do plano e pode ser recuperada pela consulta.
Esta é a base para recuperação, mas ainda não existe agendador, publicador, outbox, consumo RabbitMQ
ou reconciliação automática. Persistir a intenção não comprova entrega da mensagem ou criação única
na F4. A integração continua exigindo idempotência pela chave composta e confirmação após commit.

O cadastro gera UUID no serviço; a repetição do comando de cadastro não é idempotente. A garantia
de repetição desta fatia é por ocorrência dentro de um plano já cadastrado.

## Identidade e entradas confiáveis

Consulta/listagem e alteração usam `cliente_id`. Plano inexistente e plano de outro cliente devolvem
a mesma mensagem: “plano não encontrado para o cliente”. Isso foi testado na camada de aplicação.
O chamador deve obter o cliente da sessão autenticada; o serviço não implementa autenticação e
não pode ser exposto aceitando livremente o ID enviado pelo navegador.

Preços vigentes e o ID do pedido retornado são entradas internas confiáveis. O serviço ainda não
consulta catálogo, não valida propriedade do endereço, não calcula frete, não chama F4 e não vincula
recompensa. A autorização na interface, o contexto de unidade e as permissões do agendador são pendentes.
O relógio padrão é UTC; as datas são convertidas pelo fuso do plano. Testes injetam relógio fixo.

## O que foi realmente verificado

- Classes de domínio, aplicação, ORM e testes compilaram com `javac --release 21` em JDK 25.0.4.1.
- **34 testes passaram:** 23 anteriores do domínio + 6 novos de aplicação + 5 novos do mapeador.
- Os testes de aplicação usam um dublê que guarda fotografias e devolve novas instâncias. Não simulam
  transações nem provam locks de banco. Os testes do mapeador são round-trips Java/JPA, sem conexão.
- Compilação local utilizou Spring 6.2.11, Jakarta Persistence 3.1.0 e bibliotecas de teste disponíveis
  em cache. O código de integração foi compilado com Hibernate 6.6.29.Final/PostgreSQL JDBC 42.7.7.
  **Não houve alteração das versões do projeto**, nem validação do build completo com Boot 4.1.2.
- A tentativa dos seis testes PostgreSQL falhou na abertura da conexão local com
  `java.net.SocketException: Permission denied: getsockopt`. Nenhum desses seis testes foi executado.
  Não há resultado aprovado da migração, do schema ORM ou da concorrência real no banco.
- A F8 incluída é a versão anterior, com seus 32 testes já aprovados naquela etapa; não foi alterada.
- Cucumber, Context Mapper, aplicação Spring completa, Vaadin e fluxos distribuídos continuam sem
  validação nesta entrega. O problema anterior de dependências Maven ausentes permanece.

## Executar os testes PostgreSQL no ambiente do aluno

Use um banco PostgreSQL de teste acessível. O usuário informado precisa de permissão para criar schema.
O teste cria um schema próprio `teste_f9_<uuid>` e o remove no final; não apaga schemas do projeto.
Não use uma credencial de produção. Exemplo de configuração (substitua os valores):

```powershell
$env:F9_TEST_JDBC_URL = "jdbc:postgresql://localhost:5433/filafood_teste"
$env:F9_TEST_DB_USER = "seu_usuario"
$env:F9_TEST_DB_PASSWORD = "sua_senha"
.\mvnw.cmd -pl infraestrutura -am -Pintegracao test "-Dtest=RecorrenciaPersistenciaIT" "-Dsurefire.failIfNoSpecifiedTests=false"
```

Sem `F9_TEST_JDBC_URL`, essa classe é ignorada por uma assumption; isso não conta como aprovação.
Ela aplica o SQL em schema novo, inicializa JPA com `hibernate.hbm2ddl.auto=validate` e testa:

1. Reabertura em outro EntityManager, replay sem recalcular preços e registro do pedido.
2. Isolamento de consulta/alteração por cliente.
3. Rollback sem autorização parcial.
4. Duas transações para a mesma ocorrência.
5. Cancelamento concorrente com avaliação.
6. Rejeição de chave de ocorrência duplicada pelo PostgreSQL.

O teste gerencia transações JPA explicitamente. Mesmo quando aprovado, não substitui smoke test do
proxy `@Transactional`, component scan e migrations Flyway na aplicação Spring completa.

Para testes normais do reactor: ` .\mvnw.cmd test ` após integrar os cinco arquivos compartilhados.

## Registro de IA

IA foi utlizado como um tutor para ajudar a estruturar o escope dessa funcionalidade e tirando dúvidas do processo, além de organizar esse arquivo de comilação do que foi realizado