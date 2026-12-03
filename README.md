# frete-grpc — FreteJá

![CI](https://github.com/jmpcz/frete-grpc/actions/workflows/ci.yml/badge.svg)
![Java](https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4-6DB33F?logo=springboot&logoColor=white)
![gRPC](https://img.shields.io/badge/gRPC-Protobuf-244c5a?logo=grpc&logoColor=white)
![React](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)

Sistema distribuído de **cotação e envio de encomendas**. Um frontend web conversa com um **API Gateway** (REST/JSON + JWT), que autentica, valida e traduz as requisições para **gRPC/Protobuf**, orquestrando microsserviços internos que persistem em **PostgreSQL**.

Projeto da disciplina de **Sistemas Distribuídos** (UFG).

---

## Arquitetura

```mermaid
flowchart TB
  FE["Frontend — React (navegador)"]
  GW["API Gateway — Spring Boot (REST :8080)"]
  FR["frete-service — gRPC :50051"]
  PE["pedidos-service — gRPC :50052"]
  US["usuarios-service — gRPC :50053"]
  DBP[("PostgreSQL — db_pedidos")]
  DBU[("PostgreSQL — db_usuarios")]

  FE -->|"REST/JSON + JWT (HTTPS)"| GW
  GW -->|gRPC| US
  GW -->|gRPC| FR
  GW -->|gRPC| PE
  PE -->|"gRPC (cotar)"| FR
  PE -->|JDBC| DBP
  US -->|JDBC| DBU
```

- O frontend fala **exclusivamente** com o gateway — nunca direto com os serviços gRPC.
- O gateway faz **autenticação (JWT)**, **validação do JSON** e **tradução JSON → Protobuf**.
- Ao criar um pedido, o **pedidos-service chama o frete-service por gRPC** (comunicação entre microsserviços).
- Cada serviço com estado é dono do seu banco; o acesso aos dados de outro serviço é sempre via gRPC.

### Módulos

| Módulo | Responsabilidade |
|---|---|
| `frete-contract` | Contratos `.proto` (`frete`, `pedidos`, `usuarios`), stubs gRPC e utilitários |
| `frete-service` | Cálculo da cotação de frete (regra de negócio, sem banco) |
| `pedidos-service` | Persistência de pedidos (Spring Data JPA + PostgreSQL); cota o frete via gRPC |
| `usuarios-service` | Autenticação e cadastro (BCrypt, perfis), persistência em PostgreSQL |
| `api-gateway` | Porta de entrada REST: JWT, validação, tradução JSON↔gRPC, orquestração |
| `frontend` | Aplicação web (React + Vite + Tailwind + shadcn/ui) |
| `checkout-service` | Cliente gRPC de linha de comando (demonstração) |
| `infra` | Scripts de provisionamento e firewall |

## API (API Gateway)

Base: `/api/v1` · Autenticação: `Authorization: Bearer <token>`

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| `POST` | `/api/v1/auth/login` | público | Autentica e devolve um **JWT** |
| `POST` | `/api/v1/auth/register` | ADMIN | Cadastra um novo usuário |
| `POST` | `/api/v1/cotacoes` | autenticado | Calcula o frete (composição) **sem salvar** |
| `POST` | `/api/v1/pedidos` | autenticado | Cria um pedido (cota o frete + grava) → **201** |
| `GET` | `/api/v1/pedidos` | autenticado | Lista pedidos (`?status=&page=&size=`) |
| `GET` | `/api/v1/pedidos/resumo` | autenticado | Totais agregados (painel) |
| `PATCH` | `/api/v1/pedidos/{id}/status` | ADMIN | Altera o status do pedido |
| `GET` | `/health` · `/actuator/health` | público | Verificação de saúde |
| `GET` | `/swagger-ui.html` | público | Documentação OpenAPI |

**Status HTTP:** `201/200` sucesso · `400` dados inválidos · `401` sem token válido · `403` sem permissão · `404` inexistente. Erros seguem o formato `application/problem+json` (RFC 7807).

### Ciclo de vida do pedido

```mermaid
stateDiagram-v2
  [*] --> CRIADO
  CRIADO --> ENVIADO
  ENVIADO --> ENTREGUE
  CRIADO --> CANCELADO
  ENVIADO --> CANCELADO
```

### Regras do frete

- **Peso cubado:** `(C × L × A) / 6000`; taxa-se o maior entre peso real e cubado.
- **Região:** mapa de prefixo de CEP → região e matriz entre regiões.
- **Modalidade:** `ECONOMICO` (×1,0), `EXPRESSO` (×1,8), `MESMO_DIA` (×3,0, apenas entregas locais).
- **Seguro:** 1% do valor declarado.

A resposta traz a composição linha a linha, tornando cada parcela auditável.

## Segurança e resiliência

- **JWT** emitido pelo gateway (segredo por variável de ambiente); senhas com **BCrypt**.
- **Perfis** `ADMIN` / `USER` com autorização por rota.
- **Rate limiting** no login e **CORS** restrito por configuração.
- **Deadlines** nas chamadas gRPC e **health checks** (HTTP no gateway, protocolo gRPC nos serviços).
- **Correlação de requisições:** um `X-Request-Id` é gerado no gateway e propagado via metadata gRPC até os serviços.

## Como rodar localmente

Pré-requisitos: **Java 17**, **Maven** e **Node 20+** (frontend).

### Backend

```bash
mvn clean verify          # compila, gera stubs e roda os testes

# cada serviço em um terminal (perfil local = H2 em memória)
java -jar frete-service/target/frete-service.jar
java -jar usuarios-service/target/usuarios-service.jar --spring.profiles.active=local
java -jar pedidos-service/target/pedidos-service.jar  --spring.profiles.active=local
JWT_SEGREDO=um-segredo-bem-grande-com-ao-menos-48-bytes java -jar api-gateway/target/api-gateway.jar
```

Usuário inicial (seed): **`admin@frete.local` / `admin123`**.

### Frontend

```bash
cd frontend
npm install
npm run dev               # http://localhost:5173
```

Configure o endereço do gateway em `VITE_GATEWAY_URL` (veja `frontend/.env.example`) ou pelo campo **Gateway** na tela de login.

### Variáveis de ambiente

Veja [`.env.example`](.env.example). Principais: `JWT_SEGREDO`, `CORS_ORIGINS`, `FRETE_ALVO`, `PEDIDOS_ALVO`, `USUARIOS_ALVO` (gateway); `DB_URL`, `DB_USER`, `DB_PASSWORD` (serviços com banco).

## Tecnologias

Java 17 · Spring Boot 3.4 · Spring Data JPA · gRPC + Protocol Buffers · PostgreSQL · Flyway · JWT (jjwt) · BCrypt · springdoc/OpenAPI · React 19 · Vite · TypeScript · Tailwind CSS · shadcn/ui · Testcontainers · GitHub Actions.

## Autores

- João Marcelo Picazo — [@jmpcz](https://github.com/jmpcz)
- Yuri Salatiel — [@salatieeel](https://github.com/salatieeel)
- João Vitor Lemos Bonfim — [@Jvlemosb](https://github.com/Jvlemosb)
