# Benchmark de fechamento de pedidos

## Ambiente

- Processador: Intel Core i5-10210U @ 1.60 GHz
- Núcleos físicos: 4
- Processadores lógicos: 8
- Memória RAM: aproximadamente 8 GB
- Sistema operacional: Windows
- Java: JDK 21
- Heap máximo da JVM: 2 GB

## Metodologia

Foram utilizados 2 milhões de pedidos simulados, gerados com seed fixa (42), garantindo a reprodução dos dados.

Foram realizadas três execuções de aquecimento da JVM e cinco repetições por configuração. O tempo médio foi medido utilizando System.nanoTime(), sem incluir a geração dos pedidos.

A implementação paralela utiliza ForkJoinPool, com mapas locais e combinação dos resultados ao final.

## Resultados

| Configuração | Tempo médio | Speedup |
|---|---:|---:|
| Sequencial | 442,55 ms | 1,00x |
| 1 thread | 351,08 ms | 1,26x |
| 2 threads | 219,47 ms | 2,02x |
| 4 threads | 177,61 ms | 2,49x |
| 8 threads | 129,72 ms | 3,41x |
| 16 threads | 132,03 ms | 3,35x |

## Análise

O melhor desempenho foi obtido com 8 threads, alcançando um speedup de 3,41x.

Com 16 threads, houve uma pequena piora, possivelmente causada pela sobrecarga de gerenciamento das threads e pela limitação de processadores disponíveis.

Todas as configurações produziram resultados idênticos à versão sequencial.

A diferença entre a versão sequencial e a configuração de uma thread também pode sofrer influência das diferenças de implementação e das otimizações da JVM.

## Limitações

O benchmark utiliza dados simulados e avalia exclusivamente o processamento de fechamento. A integração com o PostgreSQL e o benchmark dos consumidores RabbitMQ ainda estão pendentes.

## Gráfico de desempenho

![Benchmark de fechamento](fechamento.png)