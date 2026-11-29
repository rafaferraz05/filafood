#!/usr/bin/env bash
# Demonstração da Parte 2 (FCCPD), na ordem do roteiro de parte2/docs/apresentacao.md.
#
#   ./scripts/demo.sh preparar     # pull, build e sobe tudo do zero (rode 15 min antes)
#   ./scripts/demo.sh 2            # pedido de ponta a ponta
#   ./scripts/demo.sh 3            # restaurantes parados, fila crescendo, fila esvaziando
#   ./scripts/demo.sh 4            # restaurante morre entre o commit e o ack e volta sozinho
#   ./scripts/demo.sh 5            # conflito de estoque: 50 pedidos para saldo 10, mais um duplicado
#   ./scripts/demo.sh 6            # job de fechamento (paralelismo)
#   ./scripts/demo.sh tudo         # 2 a 6 em sequência, com pausa entre os passos
#
# Rode de dentro de parte2/ ou de qualquer lugar (o script entra na pasta). No Windows, use o
# Git Bash ou o WSL. Precisa de docker com compose v2 e curl.

set -euo pipefail
cd "$(dirname "$0")/.."

URL="http://localhost:${CENTRAL_PORTA_HOST:-8088}"
PAINEL="http://localhost:${RABBITMQ_PAINEL_PORTA_HOST:-15672}"
RODADA="$(date +%H%M%S)"   # prefixo dos ids, para cada execução não colidir com a anterior

titulo() { printf '\n\033[1;36m== %s ==\033[0m\n' "$*"; }
pausa()  { read -r -p $'\n[Enter para continuar] ' _ || true; }
sql()    { docker compose exec -T postgres psql -U filafood -d filafood -tA -c "$1"; }
sqlv()   { docker compose exec -T postgres psql -U filafood -d filafood -c "$1"; }

# post <id> <regiao> <insumo> <quantidade>: imprime só o código HTTP.
post() {
  curl -s -o /dev/null -w '%{http_code}' -X POST "$URL/pedidos" \
       -H 'Content-Type: application/json' \
       -d "{\"id\":\"$1\",\"cliente\":\"Demo\",\"regiao\":\"$2\",\"itens\":[{\"insumo\":\"$3\",\"quantidade\":$4}]}"
}
export -f post
export URL

filas() {
  docker compose exec -T rabbitmq rabbitmqctl -q list_queues --no-table-headers \
      name messages_ready messages_unacknowledged | sort
}

# Espera até não sobrar pedido do prefixo em ENVIADO (ou estourar o prazo).
esperar_desfecho() {
  local prefixo="$1" prazo="${2:-60}"
  for _ in $(seq 1 "$prazo"); do
    local pendentes
    pendentes="$(sql "SELECT count(*) FROM pedidos WHERE id LIKE '${prefixo}%' AND estado = 'ENVIADO'")"
    [ "$pendentes" = "0" ] && return 0
    sleep 1
  done
  echo "Ainda há pedidos $prefixo* em ENVIADO depois de ${prazo}s."
}

esperar_consumidores() {   # espera N réplicas registrarem o consumo
  for _ in $(seq 1 60); do
    [ "$(docker compose logs restaurante 2>/dev/null | grep -c 'Consumindo pedidos.centro')" -ge "$1" ] && return 0
    sleep 1
  done
}

preparar() {
  titulo "Preparar: pull, build e subida do zero"
  docker compose down -v --remove-orphans
  docker compose pull postgres rabbitmq
  docker compose build
  FALHAR_APOS_N=0 docker compose up -d --wait
  docker compose ps
  echo "Painel do RabbitMQ: $PAINEL (filafood / filafood)"
}

passo2() {
  titulo "2. Pedido de ponta a ponta"
  local id="ponta-$RODADA"
  echo "POST /pedidos $id -> HTTP $(post "$id" centro Pao 1) (202 = aceito e na fila)"
  curl -s "$URL/pedidos/$id"; echo "   <- logo depois da resposta"
  esperar_desfecho "$id" 20
  curl -s "$URL/pedidos/$id"; echo "   <- depois que um restaurante processou"
  docker compose logs --no-log-prefix restaurante | grep "pedido=$id" || true
  echo "Mesmo id de novo -> HTTP $(post "$id" centro Pao 1) (200 = duplicado, nada publicado)"
}

passo3() {
  titulo "3. Restaurantes parados: a central continua aceitando e a fila cresce"
  local prefixo="fila-$RODADA-" total=300
  sql "UPDATE estoque SET saldo = saldo + $total WHERE insumo = 'Tomate'" >/dev/null
  docker compose stop restaurante
  echo "Enviando $total pedidos com os restaurantes parados..."
  seq 1 "$total" | xargs -P 16 -I{} bash -c "post ${prefixo}{} centro Tomate 1 >/dev/null"
  filas
  echo "Abra $PAINEL -> Queues: pedidos.centro com $total mensagens prontas."
  pausa
  titulo "3. Restaurantes de volta: a fila esvazia sem perder pedido"
  docker compose start restaurante
  esperar_desfecho "$prefixo" 120
  filas
  sqlv "SELECT estado, count(*) FROM pedidos WHERE id LIKE '${prefixo}%' GROUP BY estado"
}

passo4() {
  titulo "4. Restaurante morre depois do commit e antes do ack"
  local prefixo="falha-$RODADA-" antes
  antes="$(sql "SELECT saldo FROM estoque WHERE insumo = 'Pao'")"
  echo "Recriando as 2 réplicas com FALHAR_APOS_N=3 (cada uma cai no 3º pedido que processar)"
  FALHAR_APOS_N=3 docker compose up -d --no-deps --force-recreate restaurante
  esperar_consumidores 2   # containers novos: o log começa vazio
  for i in $(seq 1 8); do post "${prefixo}$i" centro Pao 1 >/dev/null; done
  esperar_desfecho "$prefixo" 60
  sleep 3
  docker compose logs restaurante | grep -E "${prefixo}.*(falha antes do ACK|redelivered=true|DUPLICADO)" || true
  docker compose ps restaurante
  sqlv "SELECT estado, count(*) FROM pedidos WHERE id LIKE '${prefixo}%' GROUP BY estado"
  echo "Saldo de Pao: antes $antes, depois $(sql "SELECT saldo FROM estoque WHERE insumo = 'Pao'") (8 pedidos de 1 pão: cai 8, não mais)"
  pausa
  echo "Voltando as réplicas para FALHAR_APOS_N=0"
  FALHAR_APOS_N=0 docker compose up -d --no-deps --force-recreate restaurante
}

passo5() {
  # Se a frente C versionar o script próprio da demo, ele tem precedência.
  if [ -x scripts/demo-consistencia.sh ]; then
    scripts/demo-consistencia.sh
    return
  fi
  titulo "5. Conflito de estoque: saldo 10, 50 pedidos simultâneos em 2 réplicas"
  local prefixo="cons-$RODADA-"
  sql "UPDATE estoque SET saldo = 10 WHERE insumo = 'Queijo'" >/dev/null
  seq 1 50 | xargs -P 25 -I{} bash -c "post ${prefixo}{} centro Queijo 1 >/dev/null"
  echo "Pedido duplicado (${prefixo}1 de novo) -> HTTP $(post "${prefixo}1" centro Queijo 1)"
  esperar_desfecho "$prefixo" 60
  sqlv "SELECT estado, count(*) FROM pedidos WHERE id LIKE '${prefixo}%' GROUP BY estado"
  sqlv "SELECT insumo, saldo FROM estoque WHERE insumo = 'Queijo'"
  echo "Esperado: CONCLUIDO 10, RECUSADO 40 e saldo 0. O duplicado não vira um 51º pedido."
  sql "UPDATE estoque SET saldo = 100 WHERE insumo = 'Queijo'" >/dev/null
}

passo6() {
  titulo "6. Fechamento: sequencial contra ForkJoinPool com 1, 2, 4, 8 e 16 threads"
  echo "Núcleos que o Docker entrega: $(docker info --format '{{.NCPU}}')"
  docker compose run --rm fechamento
  echo "Resultados da máquina de referência: docs/benchmarks/README.md e fechamento.png"
}

case "${1:-}" in
  preparar) preparar ;;
  2) passo2 ;;
  3) passo3 ;;
  4) passo4 ;;
  5) passo5 ;;
  6) passo6 ;;
  tudo) passo2; pausa; passo3; pausa; passo4; pausa; passo5; pausa; passo6 ;;
  *) sed -n '2,12p' "$0"; exit 1 ;;
esac
