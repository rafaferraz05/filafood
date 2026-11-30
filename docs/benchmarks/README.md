# Benchmark de fechamento de pedidos

## Ambiente

- Processador: Intel Core i5-10210U @ 1.60 GHz (notebook, até 4,2 GHz em turbo)
- Núcleos físicos: 4
- Processadores lógicos: 8 (hyper-threading)
- Memória RAM: aproximadamente 8 GB
- Sistema operacional: Windows
- Java: JDK 21
- Heap máximo da JVM: 2 GB

## Metodologia

Foram utilizados 2 milhões de pedidos simulados, gerados com seed fixa (42), garantindo a reprodução dos dados.

Foram realizadas três execuções de aquecimento da JVM e cinco repetições por configuração. O tempo médio foi medido utilizando `System.nanoTime()`, sem incluir a geração dos pedidos.

A implementação paralela (`parte2/fechamento/Fechamento.java`, método `paralelo`) utiliza `ForkJoinPool` com `parallelStream().collect(...)`: cada subtarefa acumula num `HashMap` local e os mapas são combinados ao final. O programa confere, em toda repetição, que o resultado paralelo é igual ao sequencial.

## Resultados

O speedup é mostrado contra duas bases. A coluna **contra 1 thread** compara o mesmo código paralelo com mais e menos threads e é a medida justa do ganho do paralelismo; a coluna **contra o sequencial** usa o laço simples como referência. A eficiência é o speedup contra 1 thread dividido pelo número de threads.

| Configuração | Tempo médio | Speedup contra o sequencial | Speedup contra 1 thread | Eficiência |
|---|---:|---:|---:|---:|
| Sequencial | 442,55 ms | 1,00x | 0,79x | — |
| 1 thread | 351,08 ms | 1,26x | 1,00x | 100% |
| 2 threads | 219,47 ms | 2,02x | 1,60x | 80% |
| 4 threads | 177,61 ms | 2,49x | 1,98x | 49% |
| 8 threads | 129,72 ms | 3,41x | 2,71x | 34% |
| 16 threads | 132,03 ms | 3,35x | 2,66x | 17% |

Os números brutos estão em [`fechamento.csv`](fechamento.csv).

## Análise

### Por que o paralelismo ganhou

A tarefa é "embaraçosamente paralela": cada pedido é explodido nas fichas técnicas sem depender de nenhum outro pedido. O `parallelStream` divide a lista em pedaços, cada pedaço soma o consumo num `HashMap` próprio e só no fim os mapas são somados. Não há estado compartilhado, `synchronized` nem `ConcurrentHashMap` no caminho quente, então as threads não disputam lock. O único trecho serial é o merge final, que soma os mapas das subtarefas; cada mapa é pequeno, porque só tem uma chave por ingrediente. Por isso o ganho aparece já com 2 threads (1,60x contra 1 thread).

### Por que parou de crescer em 8 threads

- **8 é o número de processadores lógicos da máquina.** Com 16 threads há o dobro de threads para os mesmos 8 processadores. Elas passam a se revezar e o custo de escalonar e dividir mais tarefas consome o ganho: 16 threads foram ligeiramente mais lentas que 8 (2,66x contra 2,71x).
- **De 4 para 8 o ganho é só de hyper-threading.** A máquina tem 4 núcleos físicos; as threads 5 a 8 dividem esses mesmos núcleos. Por isso de 4 para 8 threads o tempo cai só 1,37x, e não 2x.
- **Mesmo até 4 threads o ganho não é linear** (1,98x com 4 threads, eficiência de 49%). Pela lei de Amdahl, esse resultado equivale a cerca de 30% do tempo se comportando como se fosse serial. As causas prováveis, que não foram medidas com profiler:
  - o laço percorre 2 milhões de objetos espalhados na memória, e a largura de banda da memória é compartilhada por todos os núcleos;
  - o `merge` com `Long::sum` cria um `Long` novo a cada soma, gerando muito lixo para o coletor, que também disputa CPU;
  - num notebook, o turbo é mais alto com um núcleo ativo do que com todos, então cada thread fica um pouco mais lenta quando todas trabalham.

### Por que comparar também contra 1 thread

O `ForkJoinPool` com 1 thread foi mais rápido que o laço sequencial (1,26x), embora faça o mesmo trabalho sem paralelismo. Isso não é ganho de paralelismo: os dois caminhos são códigos diferentes, compilados de forma diferente pela JIT, e o sequencial é o primeiro medido depois do aquecimento. Numa máquina de 2 núcleos, a mesma comparação deu 0,97x, o que confirma que essa diferença depende do ambiente. Por isso o ganho atribuído ao paralelismo é o da coluna contra 1 thread: **2,71x com 8 threads**.

## Limitações

O benchmark utiliza dados simulados em memória e avalia exclusivamente o processamento de fechamento; ele não lê os pedidos do PostgreSQL. A diferença entre o laço sequencial e o `ForkJoinPool` com 1 thread não foi isolada. O benchmark dos consumidores RabbitMQ (throughput e latência com 1, 2 e 4 réplicas) está descrito no README da Parte 2.

## Gráfico de desempenho

![Benchmark de fechamento](fechamento.png)
