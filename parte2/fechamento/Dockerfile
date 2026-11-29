# syntax=docker/dockerfile:1
#
# Job de fechamento (frente D): CPU-bound, sem dependências. O contexto é a própria pasta:
#
#   docker build -t filafood-fechamento parte2/fechamento
#   docker run --rm --cpus=8 filafood-fechamento
#
# O número de núcleos que o job enxerga é o que o container recebe (--cpus ou o limite do
# Docker Desktop); anote-o junto com o resultado do benchmark.

# ---- 1. build: só o javac ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY Fechamento.java .
RUN javac -d /out Fechamento.java

# ---- 2. runtime: só o JRE e as classes ----
FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 --no-create-home filafood
WORKDIR /app
COPY --from=build /out/ classes/
USER filafood
# 2 milhões de pedidos em memória: deixa a JVM usar até 75% da memória do container.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-cp", "/app/classes", "Fechamento"]
