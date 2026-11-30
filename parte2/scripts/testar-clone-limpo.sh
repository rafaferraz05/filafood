#!/usr/bin/env bash
# Tarefa A5 (FCCPD Parte 2): testa o "git clone limpo + docker compose up" numa máquina
# que não é a de quem escreveu o compose. Não usa nada da sua cópia local do repositório:
# clona de novo numa pasta temporária, sem .env, sobe tudo e faz um pedido de ponta a ponta.
#
# Uso (Linux, macOS ou Git Bash no Windows, com o Docker Desktop aberto):
#
#   bash parte2/scripts/testar-clone-limpo.sh                 # testa a main do GitHub
#   bash parte2/scripts/testar-clone-limpo.sh --com-fechamento # também roda o job da frente D
#   bash parte2/scripts/testar-clone-limpo.sh --manter         # não derruba no fim (para a demo)
#
# Variáveis opcionais: REPO (URL), BRANCH (padrão main), CENTRAL_PORTA_HOST (8088),
# RABBITMQ_PAINEL_PORTA_HOST (15672).
#
# Saída: um resumo PASSOU/FALHOU no terminal e a pasta evidencias-clone-limpo-<data>/ (na
# pasta de onde você rodou) com o relatório em Markdown, os logs dos containers e as versões.

set -uo pipefail

REPO="${REPO:-https://github.com/rafaferraz05/filafood.git}"
BRANCH="${BRANCH:-main}"
PORTA_CENTRAL="${CENTRAL_PORTA_HOST:-8088}"
PORTA_PAINEL="${RABBITMQ_PAINEL_PORTA_HOST:-15672}"
COM_FECHAMENTO=0
MANTER=0
for arg in "$@"; do
  case "$arg" in
    --com-fechamento) COM_FECHAMENTO=1 ;;
    --manter) MANTER=1 ;;
    -h|--help) sed -n '2,17p' "$0"; exit 0 ;;
    *) echo "Opção desconhecida: $arg" >&2; exit 2 ;;
  esac
done

CARIMBO="$(date +%Y%m%d-%H%M%S)"
EVID="$(pwd)/evidencias-clone-limpo-$CARIMBO"
mkdir -p "$EVID"
RELATORIO="$EVID/relatorio.md"
TMP="$(mktemp -d 2>/dev/null || mktemp -d -t filafood)"
CLONE="$TMP/filafood"
API="http://localhost:$PORTA_CENTRAL"
PAINEL="http://localhost:$PORTA_PAINEL"
PEDIDO="a5-$CARIMBO"

PASSOU=0
FALHOU=0
LINHAS=()

ok()    { PASSOU=$((PASSOU + 1)); LINHAS+=("| $1 | PASSOU | ${2:-} |"); printf '  \033[32mPASSOU\033[0m %s %s\n' "$1" "${2:+($2)}"; }
falha() { FALHOU=$((FALHOU + 1)); LINHAS+=("| $1 | **FALHOU** | ${2:-} |"); printf '  \033[31mFALHOU\033[0m %s %s\n' "$1" "${2:+($2)}"; }
etapa() { printf '\n\033[1m== %s\033[0m\n' "$1"; }

# Corpo e status HTTP numa chamada só: define as variáveis STATUS e CORPO.
http() {
  local metodo="$1" url="$2" dados="${3:-}" saida
  if [ -n "$dados" ]; then
    saida="$(curl -s -o - -w $'\n%{http_code}' -X "$metodo" "$url" -H 'Content-Type: application/json' -d "$dados")"
  else
    saida="$(curl -s -o - -w $'\n%{http_code}' -X "$metodo" "$url")"
  fi
  STATUS="${saida##*$'\n'}"
  CORPO="${saida%$'\n'*}"
}

compose() { (cd "$CLONE/parte2" && docker compose "$@"); }

saldo() {
  compose exec -T postgres psql -U filafood -d filafood -tAc \
    "SELECT saldo FROM estoque WHERE insumo = '$1'" 2>/dev/null | tr -d '[:space:]'
}

finalizar() {
  if [ -d "$CLONE/parte2" ]; then
    compose ps -a > "$EVID/compose-ps.txt" 2>&1
    compose logs --no-color --timestamps > "$EVID/compose-logs.txt" 2>&1
    if [ "$MANTER" -eq 0 ]; then
      etapa "Derrubando (docker compose down -v)"
      compose down -v --remove-orphans > "$EVID/compose-down.txt" 2>&1 \
        && echo "  containers e volumes removidos"
    else
      echo
      echo "  --manter: tudo continua de pé em $CLONE/parte2"
      echo "  para derrubar depois: (cd \"$CLONE/parte2\" && docker compose down -v)"
    fi
  fi

  {
    echo "# Teste A5: git clone limpo + docker compose up"
    echo
    echo "- Data: $(date '+%d/%m/%Y %H:%M:%S %Z')"
    echo "- Repositório: $REPO (branch $BRANCH, commit ${COMMIT:-?})"
    echo "- Máquina: $(uname -srm 2>/dev/null)"
    echo "- CPU/memória vistas pelo Docker: ${DOCKER_CPU:-?} CPUs, ${DOCKER_MEM:-?}"
    echo "- Docker: ${DOCKER_VERSAO:-?} · Compose: ${COMPOSE_VERSAO:-?} · Git: $(git --version 2>/dev/null | awk '{print $3}')"
    echo "- Tempo do \`docker compose up -d --build --wait\`: ${TEMPO_UP:-?} s"
    echo
    echo "| Verificação | Resultado | Detalhe |"
    echo "| :-- | :-- | :-- |"
    printf '%s\n' "${LINHAS[@]}"
    echo
    echo "**Total: $PASSOU passaram, $FALHOU falharam.**"
    echo
    echo "Arquivos nesta pasta: compose-ps.txt, compose-logs.txt, compose-up.txt e, com"
    echo "--com-fechamento, fechamento.txt."
  } > "$RELATORIO"

  etapa "Resumo"
  echo "  $PASSOU passaram, $FALHOU falharam"
  echo "  relatório: $RELATORIO"
  [ "$MANTER" -eq 0 ] && rm -rf "$TMP"
  [ "$FALHOU" -eq 0 ]
}
trap 'finalizar; exit $?' EXIT

# ---------------------------------------------------------------------------------------
etapa "1. Pré-requisitos"
for cmd in git docker curl; do
  if command -v "$cmd" > /dev/null; then ok "comando $cmd instalado"; else falha "comando $cmd instalado" "instale e rode de novo"; exit 1; fi
done
if docker info > /dev/null 2>&1; then
  ok "Docker rodando"
  DOCKER_VERSAO="$(docker version --format '{{.Server.Version}}' 2>/dev/null)"
  DOCKER_CPU="$(docker info --format '{{.NCPU}}' 2>/dev/null)"
  DOCKER_MEM="$(docker info --format '{{.MemTotal}}' 2>/dev/null | awk '{printf "%.1f GiB", $1/1024/1024/1024}')"
else
  falha "Docker rodando" "abra o Docker Desktop"; exit 1
fi
if COMPOSE_VERSAO="$(docker compose version --short 2>/dev/null)"; then
  ok "docker compose v2" "$COMPOSE_VERSAO"
else
  falha "docker compose v2" "precisa do plugin 'docker compose' (não o docker-compose antigo)"; exit 1
fi
for porta in "$PORTA_CENTRAL" "$PORTA_PAINEL"; do
  if curl -s -o /dev/null --max-time 2 "http://localhost:$porta"; then
    falha "porta $porta livre" "algo já responde nela; derrube ou use CENTRAL_PORTA_HOST/RABBITMQ_PAINEL_PORTA_HOST"
    exit 1
  else
    ok "porta $porta livre"
  fi
done

# ---------------------------------------------------------------------------------------
etapa "2. Clone limpo"
if git clone -q --depth 1 --branch "$BRANCH" "$REPO" "$CLONE"; then
  COMMIT="$(git -C "$CLONE" log -1 --format='%h %s')"
  ok "git clone" "$COMMIT"
else
  falha "git clone" "$REPO ($BRANCH)"; exit 1
fi
if [ -e "$CLONE/parte2/.env" ]; then
  falha "sem .env no clone" "parte2/.env foi versionado"
else
  ok "sem .env no clone" "o compose tem que funcionar só com os valores padrão"
fi
if (cd "$CLONE/parte2" && docker compose config -q 2> "$EVID/compose-config.txt"); then
  ok "docker compose config"
else
  falha "docker compose config" "ver compose-config.txt"; exit 1
fi

# ---------------------------------------------------------------------------------------
etapa "3. docker compose up -d --build --wait (a primeira vez baixa imagens e dependências, demora)"
INICIO=$(date +%s)
if compose up -d --build --wait --wait-timeout 600 > "$EVID/compose-up.txt" 2>&1; then
  TEMPO_UP=$(( $(date +%s) - INICIO ))
  ok "compose up com healthchecks" "${TEMPO_UP}s"
else
  TEMPO_UP=$(( $(date +%s) - INICIO ))
  falha "compose up com healthchecks" "ver compose-up.txt e compose-logs.txt"
  tail -20 "$EVID/compose-up.txt"
  exit 1
fi

for servico in postgres rabbitmq central; do
  if compose ps --status running --services | grep -qx "$servico"; then ok "$servico rodando"; else falha "$servico rodando"; fi
done
REPLICAS="$(compose ps --status running -q restaurante | wc -l | tr -d ' ')"
if [ "$REPLICAS" = "2" ]; then ok "2 réplicas de restaurante rodando"; else falha "2 réplicas de restaurante rodando" "encontradas: $REPLICAS"; fi

# ---------------------------------------------------------------------------------------
etapa "4. Pedido de ponta a ponta"
http GET "$API/saude"
if [ "$STATUS" = "200" ]; then ok "GET /saude" "$CORPO"; else falha "GET /saude" "HTTP $STATUS $CORPO"; fi

SALDO_ANTES="$(saldo Pao)"
http POST "$API/pedidos" "{\"id\":\"$PEDIDO\",\"cliente\":\"Felipe\",\"regiao\":\"centro\",\"itens\":[{\"insumo\":\"Pao\",\"quantidade\":2}]}"
if [ "$STATUS" = "202" ]; then ok "POST /pedidos aceito (202)" "$CORPO"; else falha "POST /pedidos aceito (202)" "HTTP $STATUS $CORPO"; fi

ESTADO=""
for _ in $(seq 1 30); do
  http GET "$API/pedidos/$PEDIDO"
  ESTADO="$(printf '%s' "$CORPO" | sed -n 's/.*"estado":"\([A-Z_]*\)".*/\1/p')"
  [ "$ESTADO" = "CONCLUIDO" ] || [ "$ESTADO" = "RECUSADO" ] && break
  sleep 1
done
if [ "$ESTADO" = "CONCLUIDO" ]; then ok "restaurante processou o pedido" "estado CONCLUIDO"; else falha "restaurante processou o pedido" "estado: ${ESTADO:-nenhum} depois de 30 s"; fi

SALDO_DEPOIS="$(saldo Pao)"
if [ -n "$SALDO_ANTES" ] && [ "$SALDO_DEPOIS" = "$((SALDO_ANTES - 2))" ]; then
  ok "baixa de estoque no Postgres" "Pao $SALDO_ANTES -> $SALDO_DEPOIS"
else
  falha "baixa de estoque no Postgres" "Pao antes=${SALDO_ANTES:-?} depois=${SALDO_DEPOIS:-?} (esperado -2)"
fi

http POST "$API/pedidos" "{\"id\":\"$PEDIDO\",\"cliente\":\"Felipe\",\"regiao\":\"centro\",\"itens\":[{\"insumo\":\"Pao\",\"quantidade\":2}]}"
sleep 2
if [ "$STATUS" = "200" ] && [ "$(saldo Pao)" = "$SALDO_DEPOIS" ]; then
  ok "pedido duplicado não baixa de novo" "HTTP 200, saldo continua $SALDO_DEPOIS"
else
  falha "pedido duplicado não baixa de novo" "HTTP $STATUS, saldo $(saldo Pao)"
fi

http POST "$API/pedidos" '{"id":"","cliente":"Felipe","regiao":"centro","itens":[]}'
if [ "$STATUS" = "400" ]; then ok "pedido inválido rejeitado (400)"; else falha "pedido inválido rejeitado (400)" "HTTP $STATUS"; fi

http POST "$API/pedidos" "{\"id\":\"$PEDIDO-x\",\"cliente\":\"Felipe\",\"regiao\":\"marte\",\"itens\":[{\"insumo\":\"Pao\",\"quantidade\":1}]}"
if [ "$STATUS" = "422" ]; then ok "região não atendida (422)"; else falha "região não atendida (422)" "HTTP $STATUS"; fi

http POST "$API/pedidos" "{\"id\":\"$PEDIDO-bv\",\"cliente\":\"Felipe\",\"regiao\":\"Boa Viagem\",\"itens\":[{\"insumo\":\"Queijo\",\"quantidade\":1}]}"
if [ "$STATUS" = "202" ] && printf '%s' "$CORPO" | grep -q 'pedidos.boaviagem'; then
  ok "roteamento para pedidos.boaviagem" "$CORPO"
else
  falha "roteamento para pedidos.boaviagem" "HTTP $STATUS $CORPO"
fi

# ---------------------------------------------------------------------------------------
etapa "5. RabbitMQ"
http GET "$PAINEL/"
if [ "$STATUS" = "200" ]; then ok "painel em $PAINEL"; else falha "painel em $PAINEL" "HTTP $STATUS"; fi
FILAS="$(curl -s -u filafood:filafood "$PAINEL/api/queues?columns=name,durable" 2>/dev/null)"
for fila in pedidos.centro pedidos.centro.retry pedidos.centro.dlq pedidos.boaviagem pedidos.boaviagem.retry pedidos.boaviagem.dlq; do
  if printf '%s' "$FILAS" | grep -q "\"name\":\"$fila\""; then ok "fila $fila declarada"; else falha "fila $fila declarada"; fi
done
if printf '%s' "$FILAS" | grep -q '"durable":false'; then falha "todas as filas duráveis"; else ok "todas as filas duráveis"; fi
CONSUMIDORES="$(curl -s -u filafood:filafood "$PAINEL/api/queues/%2F/pedidos.centro" 2>/dev/null | sed -n 's/.*"consumers":\([0-9]*\).*/\1/p')"
if [ "${CONSUMIDORES:-0}" -ge 2 ]; then ok "pedidos.centro com 2 consumidores" "$CONSUMIDORES"; else falha "pedidos.centro com 2 consumidores" "${CONSUMIDORES:-?}"; fi

# ---------------------------------------------------------------------------------------
if [ "$COM_FECHAMENTO" -eq 1 ]; then
  etapa "6. Job de fechamento (frente D, CPU-bound; pode levar alguns minutos)"
  if compose run --rm --build fechamento > "$EVID/fechamento.txt" 2>&1; then
    ok "docker compose run --rm fechamento" "saída em fechamento.txt"
  else
    falha "docker compose run --rm fechamento" "ver fechamento.txt"
  fi
fi
