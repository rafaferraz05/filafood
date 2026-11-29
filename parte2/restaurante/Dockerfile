# syntax=docker/dockerfile:1
ARG SERVICO=restaurante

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
ENV CLASSE_PRINCIPAL=br.edu.cesar.filafood.parte2.restaurante.Restaurante
RUN useradd --system --uid 10001 --no-create-home filafood
WORKDIR /app
COPY --from=build /src/${SERVICO}/target/dependency/ lib/
USER filafood
ENTRYPOINT ["sh", "-c", "exec java -XX:MaxRAMPercentage=75 -cp '/app/lib/*' \"$CLASSE_PRINCIPAL\""]
