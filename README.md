# Kairós — Cartão Fidelidade Digital

Sistema de cartão fidelidade para o restaurante **Kairós**, substituindo o cartão de papel por um cartão digital. A cada visita o cliente recebe um carimbo; com **10 carimbos** ganha um **almoço grátis**.

O cliente apresenta um **QR Code dinâmico** no celular, e o caixa lê esse código pela câmera para registrar a visita. O QR muda a cada minuto e só vale uma vez, o que impede fraudes como mandar um print para um amigo.

Projeto final da disciplina de Programação Avançada — Centro Universitário FACAMP.

---

## Funcionalidades

**Cliente**
- Cadastro com nome, CPF, e-mail e senha
- Login e logout
- Dashboard com carimbos, nível, pontos e histórico de visitas
- QR Code de uso único, renovado automaticamente a cada minuto
- Atualização automática do cartão logo depois do carimbo no caixa

**Caixa (admin)**
- Leitura do QR pela câmera do navegador (ou colando o código manualmente)
- Resultado imediato do carimbo, com aviso de cartão completo
- Resumo gerencial: total de clientes, visitas do dia, visitas totais e cartões completos
- Auditoria: últimos atendimentos com o cliente, a data e o admin que carimbou

---

## Regras de negócio e anti-fraude

Todas as regras são aplicadas no servidor. O front nunca é tratado como confiável.

- **QR gerado pelo servidor:** contém apenas um UUID aleatório, sem dados do cliente. Não dá para adivinhar nem montar um código válido.
- **Validade de 60 segundos:** um print enviado a outra pessoa chega expirado.
- **Uso único:** depois de carimbado, o mesmo QR é recusado.
- **Um carimbo por dia** por cliente: mesmo que tudo falhe, o prejuízo máximo é de um carimbo por dia.
- **Concorrência:** `@Version` (optimistic locking) no cliente e no token impede que dois caixas carimbem o mesmo QR ao mesmo tempo.
- **Atomicidade:** queimar o token, registrar a visita e atualizar o cartão acontecem numa única transação (`@Transactional`) — ou tudo é gravado, ou nada.
- **Cartão completo:** no 10º carimbo os carimbos voltam a 0 e `cartoesCompletos` aumenta em 1.

Ordem de validação no carimbo:
1. O token existe? Senão, **404**
2. Já foi usado? Se sim, **409**
3. Expirou? Se sim, **410**
4. O cliente já recebeu carimbo hoje? Se sim, **409**

---

## Tecnologias

**Back-end**
- Java 21
- Spring Boot (Web, Data JPA, Security, Validation, DevTools)
- Hibernate / JPA
- MySQL
- Maven

**Front-end**
- HTML, CSS e JavaScript puros, servidos pela própria aplicação (`src/main/resources/static`)
- Comunicação com a API via `fetch`

**Bibliotecas de terceiros (front-end)**
- **qrcode-generator** v1.4.4 — gera o QR Code no dashboard do cliente. Autor: Kazuhiko Arase. Licença MIT. https://github.com/kazuhikoarase/qrcode-generator
- **jsQR** v1.4.0 — lê o QR Code a partir da câmera na tela do caixa. Autor: Cosmo Wolfe e colaboradores. Licença Apache 2.0 (texto em `static/js/jsQR-LICENSE.txt`). https://github.com/cozmo/jsQR

Os dois arquivos foram copiados sem alterações dos pacotes oficiais do npm.

---

## Arquitetura

Monólito modular em camadas, no pacote `br.com.kairoscartaofidelidade`:

- `model` — entidades JPA (tabelas do banco)
- `repository` — acesso ao banco (Spring Data JPA)
- `dto` — objetos de entrada e saída da API (records)
- `services` — regras de negócio
- `controller` — endpoints REST
- `config` — segurança, admin inicial e tratamento de erros

Fluxo de uma requisição: **Controller** (HTTP) → **Service** (regras) → **Repository** (banco). O controller nunca acessa o repository diretamente, e as entidades nunca são devolvidas direto ao front: sempre passam por um DTO.

### Modelo de dados

- **Cliente** — id (UUID), codCliente (`KR-XXXX`), nome, cpf, email, senha (hash), carimbos, cartoesCompletos, versao
- **Admin** — id (UUID), email, senha (hash)
- **Visita** — id, data, cliente, admin
- **TokenQr** — id, token (UUID), cliente, expiraEm, usado, versao

Relações:
- 1 Cliente tem N Visitas
- 1 Admin registra N Visitas (auditoria)
- 1 Cliente tem N TokensQr

Pontos e nível **não são guardados**: são calculados a partir de `carimbos` e `cartoesCompletos` (1 carimbo = 10 pontos, cartão completo = 50 pontos, um nível a cada 1000 pontos).

### Segurança
- Spring Security com login por **sessão** (cookie `JSESSIONID`)
- Senhas guardadas com **BCrypt**
- Perfis `CLIENTE` e `ADMIN`; Cliente e Admin ficam em tabelas separadas, unificadas no login por um `UserDetailsService` próprio
- Rotas `/api/admin/**` só para ADMIN; `/api/clientes/**` só para CLIENTE
- O mesmo e-mail não pode existir nas duas tabelas
- Dados digitados pelo usuário são inseridos na tela com `textContent` (proteção contra XSS)

---

## Como rodar

### Pré-requisitos
- Java 21
- MySQL rodando
- Maven (ou o `mvnw` incluído no projeto) ou o Eclipse

### 1. Criar o banco
```sql
CREATE DATABASE nome_do_banco;
```

### 2. Configurar

As senhas **não ficam no código**. O `application.properties` (versionado) tem só as configurações gerais e importa um arquivo `segredos.properties`, que fica na raiz do projeto e **não vai para o Git** (está no `.gitignore`).

Copie o modelo e preencha com os seus dados:
```bash
cp segredos.properties.example segredos.properties
```

`segredos.properties`:
```properties
spring.datasource.username=seu_usuario
spring.datasource.password=sua_senha_do_banco
kairos.admin.email=admin@kairos.com
kairos.admin.senha=uma_senha_forte
```

Sem esse arquivo a aplicação não sobe: as credenciais do banco e do admin são obrigatórias.

As tabelas são criadas automaticamente pelo Hibernate na primeira execução.

### 3. Rodar
- **Eclipse:** botão direito na classe principal (`...Application.java`) → *Run As* → *Java Application*
- **Terminal:** `./mvnw spring-boot:run`

### 4. Acessar
- Site: http://localhost:8080
- Cadastro: http://localhost:8080/cadastro.html
- Login: http://localhost:8080/login.html

### Admin
Ao subir, a aplicação garante que existe um admin com o e-mail e a senha definidos em `segredos.properties`. Para trocar a senha do admin, basta alterar `kairos.admin.senha` e reiniciar: o hash no banco é atualizado automaticamente.

### Usando a câmera
Os navegadores só liberam a câmera em **https** ou **localhost**. Por isso a tela do caixa deve ser aberta no computador que roda a aplicação (`http://localhost:8080`). O cliente pode usar o celular na mesma rede, acessando `http://IP-DO-COMPUTADOR:8080` — ele só exibe o QR, sem precisar de câmera.

---

## API

**Autenticação (públicas)**
- `POST /api/auth/cadastro` — cria cliente. Corpo: `{nome, cpf, email, senha}`. Responde 201
- `POST /api/auth/login` — corpo: `{email, senha}`. Responde `{email, perfil}` e cria a sessão
- `POST /api/auth/logout` — encerra a sessão

**Cliente (perfil CLIENTE)**
- `GET /api/clientes/me` — dados do cartão do cliente logado
- `GET /api/clientes/me/historico` — últimas 20 visitas
- `POST /api/clientes/me/qr` — gera um QR novo. Responde `{token, expiraEm, validadeSegundos}`

**Admin (perfil ADMIN)**
- `POST /api/admin/carimbos` — corpo: `{token}`. Valida e registra a visita
- `GET /api/admin/resumo` — números gerais e últimos 10 atendimentos

**Códigos de resposta usados**
- 200 / 201 — sucesso
- 400 — dados inválidos
- 401 — não está logado ou login inválido
- 403 — logado, mas sem permissão
- 404 — QR inexistente
- 409 — conflito (e-mail/CPF repetido, QR já usado, já carimbou hoje, operação simultânea)
- 410 — QR expirado

---

## Testes

Veja o roteiro completo em [`TESTES.md`](TESTES.md).

Teste automático (API + banco + arquivos do front), com a aplicação rodando:
```bash
ADMIN_SENHA='senha_do_admin' ./testes/teste-ponta-a-ponta.sh

# completo, com checagens no banco e QR expirado
ADMIN_SENHA='senha_do_admin' DB_NAME=nome_do_banco DB_USER=usuario DB_PASS='senha' LENTO=1 ./testes/teste-ponta-a-ponta.sh
```

---

## Decisões e limitações conhecidas

- **CSRF desabilitado** por simplicidade, já que a API é consumida apenas pelo próprio front, no mesmo domínio. Em produção, seria habilitado com token CSRF ou cookies `SameSite`.
- **CPF:** validamos só o formato (11 dígitos), não os dígitos verificadores.
- **Tokens de QR** ficam guardados no banco (permitem auditoria e sobrevivem a reinícios); em produção, uma rotina periódica apagaria os expirados.
- **Monólito modular** em vez de microsserviços, pelo escopo e prazo do projeto.
- O app mobile com NFC (Kotlin Multiplatform) foi avaliado e deixado fora do escopo.

---

## Autores

| Nome | GitHub |
|---|---|
| Henrique Radi | [@Genbaico](https://github.com/Genbaico) | 
| Rafael Rodrigues | [@RafaelRodrigues1003](https://github.com/RafaelRodrigues1003) |