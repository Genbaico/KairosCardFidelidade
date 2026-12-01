# Roteiro de testes — Kairós

Os testes estão em duas partes:

1. **Automático** (`testes/teste-ponta-a-ponta.sh`): testa a API, as regras de negócio, as permissões e o banco de dados, e confere se todos os arquivos do front estão sendo servidos.
2. **Manual** (este documento): testa o que só dá para ver no navegador — telas, câmera, redirecionamentos e atualização automática.

Rode sempre o automático primeiro. Se ele passar, o back e o banco estão certos, e qualquer problema no manual é do front.

---

## 1. Teste automático

### Pré-requisitos
- Aplicação rodando (`http://localhost:8080`)
- `curl` e `python3` (já vêm no Linux)
- Opcional, para checar o banco: cliente `mysql` (`sudo apt install mysql-client`)

### Como rodar
Na raiz do projeto:

```bash
chmod +x testes/teste-ponta-a-ponta.sh   # só na primeira vez

# Básico (API + front estático)
ADMIN_SENHA='senha_do_admin' ./testes/teste-ponta-a-ponta.sh

# Completo (inclui banco, cartão completo e QR expirado — leva ~1 min a mais)
ADMIN_SENHA='senha_do_admin' DB_NAME=nome_do_banco DB_USER=usuario DB_PASS='senha' LENTO=1 ./testes/teste-ponta-a-ponta.sh
```

### O que ele confere
- **Front servido:** todas as páginas, CSS, JS e as duas bibliotecas respondem 200 (pega erro de maiúscula/minúscula no nome do arquivo)
- **Cadastro:** 201 no caso válido; 409 para e-mail ou CPF repetido; 400 para CPF, e-mail ou senha inválidos; resposta sem senha e sem CPF
- **Login e permissões:** 401 sem login e com senha errada; perfis CLIENTE e ADMIN corretos; cliente recebe 403 nas rotas de admin
- **Carimbo:** QR com UUID e validade de 60s; primeiro carimbo 200; mesmo QR 409; QR inexistente 404; token vazio 400; segundo carimbo no dia 409
- **Painel:** resumo com visitas do dia e o atendimento do cliente de teste com o e-mail do admin
- **Banco:** senha em hash BCrypt, CPF só com números, token marcado como usado, token recusado não queimado, visita ligada ao admin
- **Cartão completo:** com 9 carimbos, o 10º zera o cartão e soma 1 em `cartoes_completos`
- **QR expirado:** depois de 61s devolve 410
- **Logout:** depois de sair, `/me` volta a dar 401

Cada execução cria um cliente novo (e-mail e CPF aleatórios), então o script pode rodar várias vezes. As alterações feitas direto no banco afetam só esse cliente de teste.

---

## 2. Teste manual do front

Use **duas janelas**: uma normal (cliente) e uma **anônima** (admin), porque cada conta precisa do seu próprio cookie de sessão.

Antes de começar, se o cliente que você vai usar já carimbou hoje, libere:
```sql
DELETE FROM visita WHERE DATE(data) = CURDATE();
```

### 2.1 Cadastro (`/cadastro.html`)
- [ ] O CPF ganha máscara enquanto digita (`000.000.000-00`)
- [ ] Senhas diferentes mostram "As senhas não conferem" **sem** requisição na aba Network do F12
- [ ] CPF incompleto mostra erro sem ir ao servidor
- [ ] Cadastro válido leva direto ao dashboard, já logado
- [ ] E-mail já usado mostra "E-mail já cadastrado"
- [ ] CPF já usado mostra "CPF já cadastrado"

### 2.2 Login (`/login.html`)
- [ ] Senha errada mostra "E-mail ou senha inválidos"
- [ ] Botão "Mostrar" alterna a senha visível/oculta
- [ ] Cliente vai para `dashboardCliente.html`
- [ ] Admin vai para `dashboardAdmin.html`

### 2.3 Dashboard do cliente
- [ ] Mostra o primeiro nome, o código `KR-XXXX` e o nível corretos
- [ ] Os círculos preenchidos batem com o número de carimbos
- [ ] O histórico mostra data e hora reais (ou "Nenhuma visita ainda")
- [ ] O QR aparece e o contador "NOVO CÓDIGO EM" desce
- [ ] Perto de 5s, o QR muda sozinho (o desenho troca)
- [ ] Clicar no QR ou em "Mostrar meu QR" abre ele ampliado
- [ ] "Sair" volta para o login
- [ ] Depois de sair, abrir `dashboardCliente.html` direto manda para o login

### 2.4 Tela do caixa (admin)
- [ ] Ao abrir, os 4 números do resumo e a lista de atendimentos carregam
- [ ] "Ligar câmera" pede permissão e mostra o vídeo com a mira
- [ ] Apontar a câmera para o QR do cliente carimba sozinho
- [ ] O cartão de resultado mostra nome, código e carimbos, e aparece o aviso verde
- [ ] "Visitas hoje" sobe e o atendimento aparece no topo da lista com o e-mail do admin
- [ ] Colar o mesmo código no campo manual dá erro "já foi usado" (cartão fica vermelho)
- [ ] Um QR novo do mesmo cliente dá "já carimbou hoje"
- [ ] Abrir `dashboardAdmin.html` numa aba sem login manda para o login
- [ ] Logado como cliente, abrir `dashboardAdmin.html` também manda para o login

### 2.5 Integração cliente ↔ caixa (o teste principal)
- [ ] Com o dashboard do cliente aberto, o admin carimba
- [ ] Em até 5 segundos, o dashboard do cliente mostra o círculo novo com animação e o aviso "Visita carimbada"
- [ ] O QR do cliente é trocado logo em seguida (o antigo foi usado)
- [ ] No 10º carimbo (prepare com `UPDATE cliente SET carimbos=9 WHERE email='...'`), o cliente vê o diálogo do almoço grátis e o caixa vê "Entregue o almoço grátis"

### 2.6 Celular na mesma rede (ensaio da apresentação)
- [ ] Descobrir o IP do notebook: `hostname -I`
- [ ] No celular, abrir `http://IP:8080/login.html` e entrar como cliente
- [ ] Se não abrir, liberar a porta: `sudo ufw allow 8080`
- [ ] O caixa (notebook, em `localhost`) lê o QR da tela do celular pela webcam
- [ ] O celular atualiza sozinho depois do carimbo