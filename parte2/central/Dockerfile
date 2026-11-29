# syntax=docker/dockerfile:1
#
# Central de pedidos da Parte 2. O contexto de build é a pasta parte2/, porque a central
# depende dos módulos irmãos (persistencia, mensageria):
#
#   docker build -f central/Dockerfile -t filafood-central .        (dentro de parte2/)
#
# Para outro serviço Java (ex.: restaurante), copie este arquivo e troque SERVICO e
# CLASSE_PRINCIPAL; o resto é igual.

ARG SERVICO=central

# ---- 1. build: compila com Maven e junta as dependências de runtime em target/dependency ----
FROM maven:3.9-eclipse-temurin-21 AS build
ARG SERVICO
WORKDIR /src
COPY . .
# O cache do .m2 (BuildKit) evita baixar as dependências a cada build.
RUN --mount=type=cache,target=/root/.m2 \
    mvn -q -B -pl ${SERVICO} -am -DskipTests package dependency:copy-dependencies -DincludeScope=runtime \
    && cp ${SERVICO}/target/${SERVICO}-*.jar ${SERVICO}/target/dependency/

# ---- 2. runtime: só o JRE, os jars e um usuário sem privilégio ----
FROM eclipse-temurin:21-jre
ARG SERVICO
ENV CLASSE_PRINCIPAL=br.edu.cesar.filafood.parte2.central.Central \
    CENTRAL_PORTA=8080
# curl só para o HEALTHCHECK.
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 10001 --no-create-home filafood
WORKDIR /app
COPY --from=build /src/${SERVICO}/target/dependency/ lib/
USER filafood
EXPOSE 8080
HEALTHCHECK --interval=5s --timeout=3s --start-period=30s --retries=10 \
    CMD curl -fsS "http://localhost:${CENTRAL_PORTA}/saude" || exit 1
# exec: o java vira o PID 1 e recebe o SIGTERM do docker stop (o shutdown hook fecha as conexões).
ENTRYPOINT ["sh", "-c", "exec java -XX:MaxRAMPercentage=75 -cp '/app/lib/*' \"$CLASSE_PRINCIPAL\""]
