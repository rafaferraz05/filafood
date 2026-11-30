#!/usr/bin/env bash
# Frente B (critério 6): teste de falha com FALHAR_APOS_N, com evidência gravada no repositório.
#
# Cada réplica do restaurante, no 3º pedido que processar, faz o commit e morre ANTES do ack
# (Runtime.halt). O RabbitMQ devolve a mensagem sem ack à fila (redelivered=true), o Docker
# reinicia o container (restart: on-failure) e a reentrega vira DUPLICADO, sem baixar o estoque
# de novo. O script confere tudo e grava:
#
#   parte2/docs/teste-de-falha.md          relatório com o resultado e o trecho real do log
#   README.md (raiz)                       o mesmo trecho, entre os marcadores teste-de-falha
#
# Uso (Git Bash no Windows, Linux ou macOS), com o Docker ligado:
#
#   bash parte2/scripts/teste-de-falha.sh            # sobe o compose se precisar
#
# No fim as réplicas voltam para FALHAR_APOS_N=0. Variáveis opcionais: PEDIDOS (8),
# CENTRAL_PORTA_HOST (8088).

set -uo pipefail
cd "$(dirname "$0")/.." || exit 1        # parte2/
RAIZ="$(cd .. && pwd)"

PEDIDOS="${PEDIDOS:-8}"
API="http://localhost:${CENTRAL_PORTA_HOST:-8088}"
PREFIXO="falha-$(date +%H%M%S)-"
RELATORIO="docs/teste-de-falha.md"
README="$RAIZ/README.md"
TMP="$(mktemp -d 2>/dev/null || mktemp -d -t filafood)"

ERROS=0
titulo() { printf '\n\033[1;36m== %s\033[0m\n' "$1"; }
ok()     { printf '  \033[32m✔\033[0m %s\n' "$1"; VERIF+=("| $1 | ✔ |"); }
erro()   { printf '  \033[31m✘ %s\033[0m\n' "$1"; VERIF+=("| $1 | **✘** |"); ERROS=$((ERROS + 1)); }
sql()    { docker compose exec -T postgres psql -U filafood -d filafood -tA -c "$1" | tr -d '\r'; }
VERIF=()

voltar_ao_normal() {
  titulo "Voltando as réplicas para FALHAR_APOS_N=0"
  FALHAR_APOS_N=0 docker compose up -d --no-deps --force-recreate --wait restaurante > /dev/null 2>&1 \
    && echo "  réplicas recriadas sem falha simulada"
  [ -n "${TMP:-}" ] && [ -d "$TMP" ] && rm -r "$TMP"
}
trap voltar_ao_normal EXIT

# ---------------------------------------------------------------------------------------
titulo "1. Subindo com FALHAR_APOS_N=3 (cada réplica cai no 3º pedido que processar)"
docker compose up -d --build --wait postgres rabbitmq central > /dev/null || exit 1
FALHAR_APOS_N=3 docker compose up -d --no-deps --force-recreate restaurante > /dev/null || exit 1
for _ in $(seq 1 60); do
  [ "$(docker compose logs restaurante 2>/dev/null | grep -c 'Consumindo pedidos.centro')" -ge 2 ] && break
  sleep 1
done
ok "2 réplicas consumindo, com FALHAR_APOS_N=3"
INICIO_EPOCH="$(date +%s)"
INICIO_ISO="$(date '+%d/%m/%Y %H:%M:%S')"

# ---------------------------------------------------------------------------------------
titulo "2. $PEDIDOS pedidos de 1 Pao"
SALDO_ANTES="$(sql "SELECT saldo FROM estoque WHERE insumo = 'Pao'")"
for i in $(seq 1 "$PEDIDOS"); do
  curl -s -o /dev/null -X POST "$API/pedidos" -H 'Content-Type: application/json' \
       -d "{\"id\":\"${PREFIXO}$i\",\"cliente\":\"Teste de falha\",\"regiao\":\"centro\",\"itens\":[{\"insumo\":\"Pao\",\"quantidade\":1}]}"
done
echo "  enviados ${PREFIXO}1 a ${PREFIXO}$PEDIDOS; saldo de Pao antes: $SALDO_ANTES"

# ---------------------------------------------------------------------------------------
titulo "3. Esperando as quedas, os restarts e as reentregas"
for _ in $(seq 1 90); do
  PENDENTES="$(sql "SELECT count(*) FROM pedidos WHERE id LIKE '${PREFIXO}%' AND estado = 'ENVIADO'")"
  [ "$PENDENTES" = "0" ] && break
  sleep 1
done
sleep 5    # dá tempo da reentrega (DUPLICADO) aparecer depois do último commit
echo "  pendentes: $PENDENTES"

docker compose logs --no-color --timestamps --since "$INICIO_EPOCH" restaurante 2> /dev/null \
  | tr -d '\r' > "$TMP/logs"
# Ordena pelo horário (os logs de containers diferentes chegam intercalados fora de ordem).
awk -F' [|] ' '{print $2 "\t" $0}' "$TMP/logs" | sort | cut -f2- > "$TMP/ordenado"
QUEDAS="$(grep -c 'falha antes do ACK' "$TMP/ordenado")"
IDS_QUE_CAIRAM="$(grep 'falha antes do ACK' "$TMP/ordenado" | sed 's/.*pedido=\([^ ]*\) .*/\1/' | sort -u)"
# Trecho: tudo dos pedidos que caíram + as linhas de reinício dos containers.
PADRAO="Consumindo pedidos.centro"
for id in $IDS_QUE_CAIRAM; do PADRAO="$PADRAO|pedido=$id "; done
grep -E "$PADRAO" "$TMP/ordenado" > "$TMP/trecho"

REINICIOS="$(for c in $(docker compose ps -aq restaurante | tr -d '\r'); do docker inspect -f '{{.Name}} RestartCount={{.RestartCount}}' "$c"; done | tr -d '\r' | sed 's#^/##')"
SALDO_DEPOIS="$(sql "SELECT saldo FROM estoque WHERE insumo = 'Pao'")"
ESTADOS="$(sql "SELECT estado || ' ' || count(*) FROM pedidos WHERE id LIKE '${PREFIXO}%' GROUP BY estado ORDER BY estado" | paste -sd ',' - | tr -d '\r' | sed 's/,/, /g')"
PROCESSADAS="$(sql "SELECT count(*) FROM mensagem_processada WHERE pedido_id LIKE '${PREFIXO}%'")"

# ---------------------------------------------------------------------------------------
titulo "4. Verificações"
[ "$QUEDAS" -ge 1 ] && ok "$QUEDAS réplica(s) morreram depois do commit e antes do ack" || erro "nenhuma queda simulada apareceu no log"
grep -q 'redelivered=true' "$TMP/trecho" && ok "o RabbitMQ reentregou a mensagem sem ack (redelivered=true)" || erro "não apareceu redelivered=true"
grep -q 'resultado=DUPLICADO' "$TMP/trecho" && ok "a reentrega virou DUPLICADO e só recebeu ack" || erro "não apareceu resultado=DUPLICADO"
echo "$REINICIOS" | grep -q 'RestartCount=[1-9]' && ok "o Docker reiniciou o container sozinho (restart: on-failure)" || erro "nenhum container com RestartCount > 0"
[ "$ESTADOS" = "CONCLUIDO $PEDIDOS" ] && ok "os $PEDIDOS pedidos terminaram CONCLUIDO (nenhum perdido)" || erro "estados: $ESTADOS"
[ "$PROCESSADAS" = "$PEDIDOS" ] && ok "$PROCESSADAS linhas em mensagem_processada (uma por pedido)" || erro "mensagem_processada: $PROCESSADAS"
[ "$SALDO_DEPOIS" = "$((SALDO_ANTES - PEDIDOS))" ] && ok "saldo de Pao caiu exatamente $PEDIDOS ($SALDO_ANTES -> $SALDO_DEPOIS): nenhuma baixa dupla" || erro "saldo de Pao: $SALDO_ANTES -> $SALDO_DEPOIS (esperado -$PEDIDOS)"

echo
echo "  trecho do log:"
sed 's/^/    /' "$TMP/trecho"
echo "  $REINICIOS" | sed 's/^/  /'

# ---------------------------------------------------------------------------------------
titulo "5. Gravando a evidência"
{
  echo '```text'
  cat "$TMP/trecho"
  echo
  echo "$REINICIOS"
  echo '```'
} > "$TMP/bloco"

{
  echo "# Teste de falha: restaurante morre entre o commit e o ack"
  echo
  echo "Gerado por \`parte2/scripts/teste-de-falha.sh\` em $INICIO_ISO."
  echo
  echo "- Máquina: $(uname -srm 2>/dev/null); Docker $(docker version --format '{{.Server.Version}}' 2>/dev/null) com $(docker info --format '{{.NCPU}}' 2>/dev/null) CPUs"
  echo "- Commit testado: $(git -C "$RAIZ" log -1 --format='%h %s' 2>/dev/null)"
  echo "- Cenário: 2 réplicas com \`FALHAR_APOS_N=3\`, $PEDIDOS pedidos de 1 Pão na fila \`pedidos.centro\`"
  echo "- Resultado: $ESTADOS; saldo de Pão $SALDO_ANTES -> $SALDO_DEPOIS; $PROCESSADAS linhas em \`mensagem_processada\`"
  echo
  echo "| Verificação | Resultado |"
  echo "| --- | :-: |"
  printf '%s\n' "${VERIF[@]}"
  echo
  echo "Trecho real do log (\`docker compose logs --timestamps restaurante\`, ordenado pelo horário), com"
  echo "todas as linhas dos pedidos que estavam sendo processados quando a réplica caiu e as linhas de"
  echo "reinício (\`Consumindo pedidos.centro\`):"
  echo
  cat "$TMP/bloco"
} > "$RELATORIO"
echo "  $RELATORIO"

if [ -f "$README" ] && grep -q 'teste-de-falha:inicio' "$README"; then
  awk -v bloco="$TMP/bloco" '
    /teste-de-falha:inicio/ { print; while ((getline l < bloco) > 0) print l; pular = 1; next }
    /teste-de-falha:fim/    { pular = 0 }
    !pular                  { print }
  ' "$README" > "$TMP/README.md" && cp "$TMP/README.md" "$README"
  echo "  README.md (trecho entre os marcadores teste-de-falha atualizado)"
else
  echo "  README.md sem os marcadores teste-de-falha: cole o trecho de $RELATORIO à mão"
fi

titulo "Resumo"
if [ "$ERROS" -eq 0 ]; then
  printf '  \033[32mtudo certo\033[0m: %s quedas, reentregas como DUPLICADO, nenhum pedido perdido, nenhuma baixa dupla\n' "$QUEDAS"
else
  printf '  \033[31m%s verificação(ões) falharam\033[0m (o relatório foi gravado mesmo assim)\n' "$ERROS"
fi
[ "$ERROS" -eq 0 ]
