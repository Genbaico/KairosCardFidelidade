#!/usr/bin/env bash
# =====================================================================
#  Kairós — teste ponta a ponta (front estático + API + banco)
#
#  Uso (com a aplicação rodando):
#    ./testes/teste-ponta-a-ponta.sh
#
#  Variáveis opcionais:
#    BASE=http://localhost:8080      endereço da aplicação
#    ADMIN_EMAIL / ADMIN_SENHA       credenciais do admin (ADMIN_SENHA é obrigatória)
#    DB_NAME / DB_USER / DB_PASS     ativam as checagens no MySQL
#    DB_HOST=localhost
#    LENTO=1                         inclui o teste de QR expirado (espera 61s)
#    COL_CARTOES=cartoes_completos   nome da coluna de cartões completos, se for outro
#
#  Exemplo completo:
#    ADMIN_SENHA='senha_do_admin' DB_NAME=kairos DB_USER=usuario DB_PASS='senha' LENTO=1 ./testes/teste-ponta-a-ponta.sh
#
#  O script cria um cliente NOVO a cada execução (e-mail e CPF aleatórios),
#  então pode rodar quantas vezes quiser. As alterações diretas no banco
#  (teste do cartão completo) afetam só esse cliente de teste.
# =====================================================================

set -u

BASE="${BASE:-http://localhost:8080}"
ADMIN_EMAIL="${ADMIN_EMAIL:-admin@kairos.com}"
ADMIN_SENHA="${ADMIN_SENHA:-}"
DB_HOST="${DB_HOST:-localhost}"
DB_NAME="${DB_NAME:-}"
DB_USER="${DB_USER:-}"
DB_PASS="${DB_PASS:-}"
LENTO="${LENTO:-0}"
COL_CARTOES="${COL_CARTOES:-cartao_completo}"   # nome da coluna de cartões completos na tabela cliente

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
COOKIE_CLIENTE="$TMP/cliente.txt"
COOKIE_ADMIN="$TMP/admin.txt"
BODY="$TMP/body.json"

PASSOU=0
FALHOU=0

# ---------------- utilitários ----------------

verde()    { printf '\033[32m%s\033[0m\n' "$1"; }
vermelho() { printf '\033[31m%s\033[0m\n' "$1"; }
titulo()   { printf '\n\033[1;33m== %s ==\033[0m\n' "$1"; }

# confere "esperado" == "obtido"
checar() {
  local descricao="$1" esperado="$2" obtido="$3"
  if [ "$esperado" == "$obtido" ]; then
    verde "  ✓ $descricao"
    PASSOU=$((PASSOU + 1))
  else
    vermelho "  ✗ $descricao (esperado: $esperado | obtido: $obtido)"
    FALHOU=$((FALHOU + 1))
  fi
}

# faz a requisição, salva o corpo em $BODY e devolve só o status HTTP
# uso: http METODO URL [cookie_para_ler] [cookie_para_salvar] [json]
http() {
  local metodo="$1" url="$2" ler="${3:-}" salvar="${4:-}" json="${5:-}"
  local args=(-s -o "$BODY" -w '%{http_code}' -X "$metodo" "$BASE$url")
  [ -n "$ler" ]    && args+=(-b "$ler")
  [ -n "$salvar" ] && args+=(-c "$salvar")
  [ -n "$json" ]   && args+=(-H 'Content-Type: application/json' -d "$json")
  curl "${args[@]}"
}

# lê um campo do último JSON recebido. Ex.: campo "d['token']"
campo() {
  python3 -c "import json; d=json.load(open('$BODY')); print($1)" 2>/dev/null
}

# executa SQL e devolve o resultado (só se as variáveis do banco foram passadas)
sql() {
  MYSQL_PWD="$DB_PASS" mysql -h "$DB_HOST" -u "$DB_USER" -N -B "$DB_NAME" -e "$1"
}

TEM_BANCO=0
if [ -n "$DB_NAME" ] && [ -n "$DB_USER" ] && command -v mysql >/dev/null 2>&1; then
  TEM_BANCO=1
fi

# ---------------- dados do cliente de teste ----------------

SUFIXO="$(date +%s)$RANDOM"
EMAIL="teste${SUFIXO}@kairos.test"
SENHA="senha123"
CPF="$(printf '%011d' $(( (RANDOM * 32768 + RANDOM) % 100000000000 )))"
NOME="Cliente Teste $SUFIXO"

echo "Base: $BASE"
echo "Cliente de teste: $EMAIL (CPF $CPF)"
[ "$TEM_BANCO" == "1" ] && echo "Checagens no banco: ATIVADAS ($DB_NAME)" \
                        || echo "Checagens no banco: desativadas (passe DB_NAME e DB_USER para ativar)"

if [ -z "$ADMIN_SENHA" ]; then
  echo "Informe a senha do admin: ADMIN_SENHA='...' ./testes/teste-ponta-a-ponta.sh"
  exit 1
fi

# Para logo se a aplicação nem está no ar
if [ "$(curl -s -o /dev/null -w '%{http_code}' "$BASE/login.html")" == "000" ]; then
  vermelho "Não consegui conectar em $BASE. A aplicação está rodando?"
  exit 1
fi

# =====================================================================
titulo "1. Servidor e arquivos do front"
# =====================================================================

for arquivo in /login.html /cadastro.html /dashboardCliente.html /dashboardAdmin.html \
               /css/styles.css /css/public.css /css/admin.css \
               /js/login.js /js/cadastro.js /js/script.js /js/admin.js \
               /js/qrcode.js /js/jsQR.js; do
  status="$(curl -s -o /dev/null -w '%{http_code}' "$BASE$arquivo")"
  checar "GET $arquivo" "200" "$status"
done

if [ "$FALHOU" -gt 0 ]; then
  vermelho "  Algum arquivo do front não foi encontrado. Confira nomes (maiúsculas/minúsculas) e se a aplicação está rodando."
fi

# =====================================================================
titulo "2. Cadastro"
# =====================================================================

status="$(http POST /api/auth/cadastro '' '' \
  "{\"nome\":\"$NOME\",\"cpf\":\"$CPF\",\"email\":\"$EMAIL\",\"senha\":\"$SENHA\"}")"
checar "cadastro válido devolve 201" "201" "$status"
checar "resposta traz codCliente no formato KR-XXXX" "True" "$(campo "d['codCliente'].startswith('KR-') and len(d['codCliente'])==7")"
checar "resposta começa com 0 carimbos" "0" "$(campo "d['carimbos']")"
checar "resposta NÃO expõe senha" "False" "$(campo "'senha' in d")"
checar "resposta NÃO expõe CPF" "False" "$(campo "'cpf' in d")"

status="$(http POST /api/auth/cadastro '' '' \
  "{\"nome\":\"Outro\",\"cpf\":\"$CPF\",\"email\":\"outro$EMAIL\",\"senha\":\"$SENHA\"}")"
checar "CPF repetido devolve 409" "409" "$status"

status="$(http POST /api/auth/cadastro '' '' \
  "{\"nome\":\"Outro\",\"cpf\":\"98765432100\",\"email\":\"$EMAIL\",\"senha\":\"$SENHA\"}")"
checar "e-mail repetido devolve 409" "409" "$status"

status="$(http POST /api/auth/cadastro '' '' \
  "{\"nome\":\"Outro\",\"cpf\":\"123\",\"email\":\"x$EMAIL\",\"senha\":\"$SENHA\"}")"
checar "CPF com formato inválido devolve 400" "400" "$status"

status="$(http POST /api/auth/cadastro '' '' \
  "{\"nome\":\"Outro\",\"cpf\":\"11122233344\",\"email\":\"nao-e-email\",\"senha\":\"$SENHA\"}")"
checar "e-mail inválido devolve 400" "400" "$status"

status="$(http POST /api/auth/cadastro '' '' \
  "{\"nome\":\"Outro\",\"cpf\":\"11122233355\",\"email\":\"y$EMAIL\",\"senha\":\"123\"}")"
checar "senha curta devolve 400" "400" "$status"

# =====================================================================
titulo "3. Login e permissões"
# =====================================================================

status="$(http GET /api/clientes/me)"
checar "sem login, /api/clientes/me devolve 401" "401" "$status"

status="$(http POST /api/auth/login '' '' "{\"email\":\"$EMAIL\",\"senha\":\"errada\"}")"
checar "senha errada devolve 401" "401" "$status"

status="$(http POST /api/auth/login '' "$COOKIE_CLIENTE" "{\"email\":\"$EMAIL\",\"senha\":\"$SENHA\"}")"
checar "login do cliente devolve 200" "200" "$status"
checar "perfil do cliente é CLIENTE" "CLIENTE" "$(campo "d['perfil']")"

status="$(http POST /api/auth/login '' "$COOKIE_ADMIN" "{\"email\":\"$ADMIN_EMAIL\",\"senha\":\"$ADMIN_SENHA\"}")"
checar "login do admin devolve 200" "200" "$status"
checar "perfil do admin é ADMIN" "ADMIN" "$(campo "d['perfil']")"

status="$(http GET /api/admin/resumo "$COOKIE_CLIENTE")"
checar "cliente NÃO acessa /api/admin/resumo (403)" "403" "$status"

status="$(http POST /api/admin/carimbos "$COOKIE_CLIENTE" '' '{"token":"qualquer"}')"
checar "cliente NÃO consegue carimbar (403)" "403" "$status"

# =====================================================================
titulo "4. Minha conta e histórico"
# =====================================================================

status="$(http GET /api/clientes/me "$COOKIE_CLIENTE")"
checar "GET /api/clientes/me devolve 200" "200" "$status"
checar "e-mail confere" "$EMAIL" "$(campo "d['email']")"
checar "nível inicial é 1" "1" "$(campo "d['nivel']")"

status="$(http GET /api/clientes/me/historico "$COOKIE_CLIENTE")"
checar "histórico devolve 200" "200" "$status"
checar "histórico começa vazio" "0" "$(campo "len(d)")"

# =====================================================================
titulo "5. QR e carimbo"
# =====================================================================

status="$(http POST /api/clientes/me/qr "$COOKIE_CLIENTE")"
checar "cliente gera QR (200)" "200" "$status"
TOKEN1="$(campo "d['token']")"
checar "token tem formato UUID (36 caracteres)" "36" "${#TOKEN1}"
checar "validade é 60 segundos" "60" "$(campo "d['validadeSegundos']")"

status="$(http POST /api/admin/carimbos "$COOKIE_ADMIN" '' "{\"token\":\"$TOKEN1\"}")"
checar "admin carimba com token válido (200)" "200" "$status"
checar "cliente passa a ter 1 carimbo" "1" "$(campo "d['carimbos']")"
checar "não completou cartão" "False" "$(campo "d['completouCartao']")"

status="$(http POST /api/admin/carimbos "$COOKIE_ADMIN" '' "{\"token\":\"$TOKEN1\"}")"
checar "mesmo token de novo devolve 409 (já usado)" "409" "$status"

status="$(http POST /api/admin/carimbos "$COOKIE_ADMIN" '' '{"token":"00000000-0000-0000-0000-000000000000"}')"
checar "token inexistente devolve 404" "404" "$status"

status="$(http POST /api/admin/carimbos "$COOKIE_ADMIN" '' '{"token":""}')"
checar "token vazio devolve 400" "400" "$status"

http POST /api/clientes/me/qr "$COOKIE_CLIENTE" >/dev/null
TOKEN2="$(campo "d['token']")"
status="$(http POST /api/admin/carimbos "$COOKIE_ADMIN" '' "{\"token\":\"$TOKEN2\"}")"
checar "segundo carimbo no mesmo dia devolve 409" "409" "$status"

status="$(http GET /api/clientes/me "$COOKIE_CLIENTE")"
checar "/me mostra 1 carimbo" "1" "$(campo "d['carimbos']")"
checar "/me mostra 10 pontos" "10" "$(campo "d['pontos']")"

http GET /api/clientes/me/historico "$COOKIE_CLIENTE" >/dev/null
checar "histórico tem 1 visita" "1" "$(campo "len(d)")"

# =====================================================================
titulo "6. Painel do admin"
# =====================================================================

status="$(http GET /api/admin/resumo "$COOKIE_ADMIN")"
checar "resumo devolve 200" "200" "$status"
checar "visitasHoje >= 1" "True" "$(campo "d['visitasHoje'] >= 1")"
checar "totalClientes >= 1" "True" "$(campo "d['totalClientes'] >= 1")"
checar "visita do cliente de teste está nos últimos atendimentos" "True" \
  "$(campo "any(v['nomeCliente'] == '$NOME' for v in d['ultimasVisitas'])")"
checar "atendimento registra o admin que carimbou" "True" \
  "$(campo "any(v['adminEmail'] == '$ADMIN_EMAIL' for v in d['ultimasVisitas'] if v['nomeCliente'] == '$NOME')")"

# =====================================================================
titulo "7. Banco de dados"
# =====================================================================

if [ "$TEM_BANCO" == "1" ]; then
  checar "cliente existe na tabela cliente" "1" \
    "$(sql "SELECT COUNT(*) FROM cliente WHERE email='$EMAIL'")"
  checar "senha está guardada como hash BCrypt (\$2a\$...)" "1" \
    "$(sql "SELECT senha LIKE '\$2a\$%' FROM cliente WHERE email='$EMAIL'")"
  checar "CPF guardado só com números" "$CPF" \
    "$(sql "SELECT cpf FROM cliente WHERE email='$EMAIL'")"
  checar "primeiro token está marcado como usado" "1" \
    "$(sql "SELECT usado+0 FROM token_qr WHERE token='$TOKEN1'")"
  checar "segundo token (recusado) continua NÃO usado" "0" \
    "$(sql "SELECT usado+0 FROM token_qr WHERE token='$TOKEN2'")"
  checar "visita gravada com o admin que carimbou" "$ADMIN_EMAIL" \
    "$(sql "SELECT a.email FROM visita v JOIN admin a ON a.id=v.admin_id
            JOIN cliente c ON c.id=v.cliente_id WHERE c.email='$EMAIL' LIMIT 1")"
else
  echo "  (pulado: passe DB_NAME e DB_USER, e tenha o cliente mysql instalado)"
fi

# =====================================================================
titulo "8. Cartão completo (10º carimbo)"
# =====================================================================

if [ "$TEM_BANCO" == "1" ]; then
  # Prepara SÓ o cliente de teste: 9 carimbos e sem visita hoje
  sql "UPDATE cliente SET carimbos=9 WHERE email='$EMAIL'"
  sql "DELETE v FROM visita v JOIN cliente c ON c.id=v.cliente_id WHERE c.email='$EMAIL'"

  http POST /api/clientes/me/qr "$COOKIE_CLIENTE" >/dev/null
  TOKEN3="$(campo "d['token']")"
  status="$(http POST /api/admin/carimbos "$COOKIE_ADMIN" '' "{\"token\":\"$TOKEN3\"}")"
  checar "10º carimbo devolve 200" "200" "$status"
  checar "completouCartao = true" "True" "$(campo "d['completouCartao']")"
  checar "carimbos voltam para 0" "0" "$(campo "d['carimbos']")"
  checar "cartoesCompletos = 1" "1" "$(campo "d['cartoesCompletos']")"
  checar "banco confirma $COL_CARTOES = 1" "1" \
    "$(sql "SELECT $COL_CARTOES FROM cliente WHERE email='$EMAIL'")"
else
  echo "  (pulado: precisa do banco para preparar o cliente com 9 carimbos)"
fi

# =====================================================================
titulo "9. QR expirado"
# =====================================================================

if [ "$LENTO" == "1" ]; then
  if [ "$TEM_BANCO" == "1" ]; then
    sql "DELETE v FROM visita v JOIN cliente c ON c.id=v.cliente_id WHERE c.email='$EMAIL'"
  fi
  http POST /api/clientes/me/qr "$COOKIE_CLIENTE" >/dev/null
  TOKEN4="$(campo "d['token']")"
  echo "  aguardando 61 segundos para o QR expirar..."
  sleep 61
  status="$(http POST /api/admin/carimbos "$COOKIE_ADMIN" '' "{\"token\":\"$TOKEN4\"}")"
  checar "QR com mais de 60s devolve 410" "410" "$status"
else
  echo "  (pulado: rode com LENTO=1 para incluir, leva 1 minuto)"
fi

# =====================================================================
titulo "10. Logout"
# =====================================================================

status="$(http POST /api/auth/logout "$COOKIE_CLIENTE" "$COOKIE_CLIENTE")"
checar "logout devolve 200" "200" "$status"
status="$(http GET /api/clientes/me "$COOKIE_CLIENTE")"
checar "depois do logout, /me devolve 401" "401" "$status"

# =====================================================================
titulo "Resultado"
# =====================================================================

TOTAL=$((PASSOU + FALHOU))
if [ "$FALHOU" -eq 0 ]; then
  verde "Todos os $TOTAL testes passaram."
  exit 0
else
  vermelho "$FALHOU de $TOTAL testes falharam."
  exit 1
fi