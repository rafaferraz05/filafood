#!/usr/bin/env bash
# Tarefa C4 (FCCPD Parte 2, critério 5): demo do conflito de estoque tratado.
#
#   saldo de Pao = 10  ->  50 pedidos simultâneos de 1 Pao, divididos entre as filas
#   pedidos.centro e pedidos.boaviagem, consumidos pelas 2 réplicas do restaurante
#   + 1 pedido duplicado pela API (mesmo id)  + 1 mensagem duplicada direto no broker
#
# Resultado esperado: exatamente 10 CONCLUIDO, 40 RECUSADO ("Estoque insuficiente."),
# saldo final 0 (nunca negativo), as duas réplicas trabalhando, e nenhum duplicado baixando
# estoque de novo. No fim, o CHECK (saldo >= 0) recusa um UPDATE sem condição.
#
# Uso, de dentro de parte2/ ou de qualquer lugar (Linux, macOS ou Git Bash no Windows):
#
#   docker compose up -d --build --wait          # se ainda não estiver de pé
#   bash scripts/demo-consistencia.sh
#   bash scripts/demo-consistencia.sh --subir    # faz o "up --wait" antes
#
# Variáveis opcionais: PEDIDOS (50), SALDO (10), CENTRAL_PORTA_HOST (8088),
# RABBITMQ_PAINEL_PORTA_HOST (15672), RABBITMQ_USUARIO/RABBITMQ_SENHA (filafood).
# Pode rodar várias vezes: cada execução usa ids novos (prefixo c4-<hora>).

set -uo pipefail
cd "$(dirname "$0")/.." || exit 1    # parte2/, onde está o docker-compose.yml

PEDIDOS="${PEDIDOS:-50}"
SALDO="${SALDO:-10}"
API="http://localhost:${CENTRAL_PORTA_HOST:-8088}"
PAINEL="http://localhost:${RABBITMQ_PAINEL_PORTA_HOST:-15672}"
USUARIO_MQ="${RABBITMQ_USUARIO:-filafood}"
SENHA_MQ="${RABBITMQ_SENHA:-filafood}"
PREFIXO="c4-$(date +%H%M%S)"
TMP="$(mktemp -d 2>/dev/null || mktemp -d -t filafood)"
trap 'rm -rf "$TMP"' EXIT

ERROS=0
titulo() { printf '\n\033[1;36m== %s\033[0m\n' "$1"; }
ok()     { printf '  \033[32m✔\033[0m %s\n' "$1"; }
erro()   { printf '  \033[31m✘ %s\033[0m\n' "$1"; ERROS=$((ERROS + 1)); }
sql()    { docker compose exec -T postgres psql -U filafood -d filafood -tA -F ' | ' -c "$1"; }
corpo()  { printf '{"id":"%s","cliente":"Cliente %s","regiao":"%s","itens":[{"insumo":"Pao","quantidade":1}]}' "$1" "$2" "$3"; }

if [ "${1:-}" = "--subir" ]; then
  titulo "Subindo o compose"
  docker compose up -d --build --wait || exit 1
fi

# ---------------------------------------------------------------------------------------
titulo "0. Ambiente"
if ! curl -fsS "$API/saude" > /dev/null; then
  echo "  A central não responde em $API/saude. Rode antes: docker compose up -d --build --wait"
  exit 1
fi
ok "central saudável em $API"
REPLICAS="$(docker compose ps --status running -q restaurante | wc -l | tr -d ' ')"
if [ "$REPLICAS" -ge 2 ]; then ok "$REPLICAS réplicas de restaurante rodando"; else erro "esperava 2 réplicas, há $REPLICAS (docker compose up -d --scale restaurante=2)"; fi

# ---------------------------------------------------------------------------------------
titulo "1. Estoque de Pao = $SALDO"
SALDO_ORIGINAL="$(sql "SELECT saldo FROM estoque WHERE insumo = 'Pao'")"
# Devolve o saldo de antes no fim (mesmo com erro), para não atrapalhar os outros passos do demo.sh.
trap 'sql "UPDATE estoque SET saldo = $SALDO_ORIGINAL WHERE insumo = '"'"'Pao'"'"'" > /dev/null 2>&1; rm -rf "$TMP"' EXIT
sql "UPDATE estoque SET saldo = $SALDO WHERE insumo = 'Pao'" > /dev/null
echo "  $(sql "SELECT insumo, saldo FROM estoque WHERE insumo = 'Pao'")"

# ---------------------------------------------------------------------------------------
titulo "2. $PEDIDOS pedidos simultâneos de 1 Pao (metade centro, metade boaviagem) + 1 duplicado"
DUP_API="$PREFIXO-$(seq -w 1 "$PEDIDOS" | sed -n 1p)"     # duplicado pela API
DUP_MQ="$PREFIXO-$(seq -w 1 "$PEDIDOS" | sed -n 2p)"      # duplicado no broker (fila centro)
INICIO=$(date +%s)
for i in $(seq -w 1 "$PEDIDOS"); do
  if [ $((10#$i % 2)) -eq 0 ]; then regiao=centro; else regiao=boaviagem; fi
  curl -s -o /dev/null -w '%{http_code}\n' -X POST "$API/pedidos" \
       -H 'Content-Type: application/json' -d "$(corpo "$PREFIXO-$i" "$i" "$regiao")" \
       > "$TMP/http-$i" &
done
# O duplicado vai junto, no meio da rajada: mesmo id do primeiro pedido.
curl -s -o /dev/null -w '%{http_code}\n' -X POST "$API/pedidos" \
     -H 'Content-Type: application/json' -d "$(corpo "$DUP_API" "dup" boaviagem)" \
     > "$TMP/http-dup" &
wait

# tr -d '\r': no Git Bash do Windows algumas ferramentas devolvem CRLF e embaralham a linha.
RESPOSTAS="$(cat "$TMP"/http-* | tr -d '\r' | sort | uniq -c | awk '{printf "%s%s x HTTP %s", s, $1, $2; s = ", "}')"
echo "  respostas: $RESPOSTAS"
# Entre o original e o duplicado, um recebe 202 e o outro 200 (a chave primária decide).
TOTAL_202="$(cat "$TMP"/http-* | tr -d '\r' | grep -c '^202$')"
TOTAL_200="$(cat "$TMP"/http-* | tr -d '\r' | grep -c '^200$')"
if [ "$TOTAL_202" = "$PEDIDOS" ] && [ "$TOTAL_200" = "1" ]; then
  ok "$PEDIDOS aceitos (202) e o duplicado respondido como duplicado (200)"
else
  erro "esperava $PEDIDOS respostas 202 e uma 200; veio 202=$TOTAL_202, 200=$TOTAL_200"
fi

# ---------------------------------------------------------------------------------------
titulo "3. Mensagem duplicada direto no broker (simula reentrega do RabbitMQ)"
PUBLICADO="$(curl -s -u "$USUARIO_MQ:$SENHA_MQ" -H 'Content-Type: application/json' \
  -X POST "$PAINEL/api/exchanges/%2F/amq.default/publish" \
  -d "{\"routing_key\":\"pedidos.centro\",\"payload_encoding\":\"string\",
       \"properties\":{\"delivery_mode\":2,\"content_type\":\"application/json\",\"message_id\":\"$DUP_MQ\"},
       \"payload\":$(corpo "$DUP_MQ" "dup" centro | sed 's/"/\\"/g; s/^/"/; s/$/"/')}")"
if printf '%s' "$PUBLICADO" | grep -q '"routed":true'; then
  ok "segunda cópia da mensagem $DUP_MQ publicada em pedidos.centro"
else
  erro "não consegui publicar pelo painel ($PAINEL): $PUBLICADO"
fi

# ---------------------------------------------------------------------------------------
titulo "4. Esperando os restaurantes processarem"
for _ in $(seq 1 60); do
  PENDENTES="$(sql "SELECT count(*) FROM pedidos WHERE id LIKE '$PREFIXO-%' AND estado IN ('ENVIADO','EM_PREPARO')")"
  [ "$PENDENTES" = "0" ] && break
  sleep 1
done
sleep 2   # dá tempo da mensagem duplicada ser consumida e aparecer no log
echo "  levou ~$(( $(date +%s) - INICIO )) s; pendentes: $PENDENTES"

# ---------------------------------------------------------------------------------------
titulo "5. Resultado no Postgres"
echo "  estado      | qtd | motivo"
sql "SELECT rpad(estado, 11), count(*), coalesce(motivo, '') FROM pedidos
     WHERE id LIKE '$PREFIXO-%' GROUP BY estado, motivo ORDER BY estado" | sed 's/^/  /'
CONCLUIDOS="$(sql "SELECT count(*) FROM pedidos WHERE id LIKE '$PREFIXO-%' AND estado = 'CONCLUIDO'")"
RECUSADOS="$(sql "SELECT count(*) FROM pedidos WHERE id LIKE '$PREFIXO-%' AND estado = 'RECUSADO'")"
SALDO_FINAL="$(sql "SELECT saldo FROM estoque WHERE insumo = 'Pao'")"
PROCESSADAS="$(sql "SELECT count(*) FROM mensagem_processada WHERE pedido_id LIKE '$PREFIXO-%'")"
TOTAL="$(sql "SELECT count(*) FROM pedidos WHERE id LIKE '$PREFIXO-%'")"
echo "  saldo final de Pao: $SALDO_FINAL"

[ "$TOTAL" = "$PEDIDOS" ] && ok "$TOTAL pedidos no banco (o duplicado não criou linha nova)" || erro "esperava $PEDIDOS pedidos no banco, há $TOTAL"
[ "$CONCLUIDOS" = "$SALDO" ] && ok "exatamente $SALDO CONCLUIDO" || erro "esperava $SALDO CONCLUIDO, há $CONCLUIDOS"
[ "$RECUSADOS" = "$((PEDIDOS - SALDO))" ] && ok "$RECUSADOS RECUSADO por estoque insuficiente" || erro "esperava $((PEDIDOS - SALDO)) RECUSADO, há $RECUSADOS"
[ "$SALDO_FINAL" = "0" ] && ok "saldo final 0: nenhuma venda além do estoque" || erro "saldo final $SALDO_FINAL (esperado 0)"
[ "$PROCESSADAS" = "$PEDIDOS" ] && ok "$PROCESSADAS linhas em mensagem_processada: cada pedido processado uma vez só" || erro "mensagem_processada tem $PROCESSADAS linhas (esperado $PEDIDOS)"

# ---------------------------------------------------------------------------------------
titulo "6. Quem processou o quê (logs das réplicas)"
docker compose logs --no-color restaurante 2> /dev/null > "$TMP/logs"
grep "pedido=$PREFIXO-" "$TMP/logs" | grep 'resultado=' \
  | awk -F'|' '{gsub(/ /, "", $1); split($2, r, "resultado="); split(r[2], s, " "); n[$1" "s[1]]++}
               END {for (k in n) printf "  %-28s %3d\n", k, n[k]}' | sort
QTD_REPLICAS="$(grep "pedido=$PREFIXO-" "$TMP/logs" | grep 'resultado=' | cut -d'|' -f1 | sort -u | wc -l | tr -d ' ')"
[ "$QTD_REPLICAS" -ge 2 ] && ok "as $QTD_REPLICAS réplicas consumiram pedidos ao mesmo tempo" || erro "só $QTD_REPLICAS réplica apareceu nos logs"
if grep "pedido=$DUP_MQ " "$TMP/logs" | grep -q 'resultado=DUPLICADO'; then
  ok "a cópia de $DUP_MQ foi reconhecida como DUPLICADO e só recebeu ACK:"
  grep "pedido=$DUP_MQ " "$TMP/logs" | sed 's/^/      /'
else
  erro "não achei resultado=DUPLICADO para $DUP_MQ nos logs"
fi

# ---------------------------------------------------------------------------------------
titulo "7. Última linha de defesa: o CHECK (saldo >= 0) no banco"
echo "  UPDATE estoque SET saldo = saldo - 1 WHERE insumo = 'Pao';   -- sem a condição saldo >= 1"
SAIDA="$(sql "UPDATE estoque SET saldo = saldo - 1 WHERE insumo = 'Pao'" 2>&1)"
echo "  $SAIDA" | head -2
printf '%s' "$SAIDA" | grep -q 'estoque_saldo_nao_negativo' \
  && ok "o banco recusou: nem um bug no Java deixa o saldo negativo" \
  || erro "o UPDATE não foi recusado pelo CHECK"

# ---------------------------------------------------------------------------------------
titulo "Resumo"
if [ "$ERROS" -eq 0 ]; then
  printf '  \033[32mtudo certo\033[0m: %s pedidos para saldo %s -> %s vendidos, %s recusados, saldo 0, duplicados ignorados\n' \
    "$PEDIDOS" "$SALDO" "$CONCLUIDOS" "$RECUSADOS"
else
  printf '  \033[31m%s verificação(ões) falharam\033[0m\n' "$ERROS"
fi
echo "  saldo de Pao devolvido para $SALDO_ORIGINAL (o valor de antes da demo)"
[ "$ERROS" -eq 0 ]
