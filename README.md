# frete-grpc

Sistema de **cotação e envio de encomendas** com arquitetura distribuída: um frontend web conversa com um **API Gateway** (REST/JSON + JWT), que traduz as requisições para **gRPC/Protobuf** e orquestra dois microsserviços internos, com persistência em **PostgreSQL**.

Evolução do Trabalho 1 (cálculo de frete sobre gRPC) para o Trabalho 2 (camada de exposição web completa) da disciplina de Sistemas Distribuídos.

---

## Arquitetura

```
  Navegador (Frontend)
        │  REST/JSON + JWT  (HTTPS externo)
        ▼
  ┌──────────────────────────────┐
  │   API Gateway (Spring Boot)  │  autentica (JWT) · valida (JSON) · traduz JSON→Protobuf
  └──────────────────────────────┘
        │  gRPC/Protobuf (HTTP/2, rede interna)
        ├───────────────▶ frete-service   (gRPC :50051)  cálculo da cotação
        │
        └───────────────▶ pedidos-service (gRPC :50052)  persistência
                                   │ JDBC
                                   ▼
                             PostgreSQL
```

O frontend fala **exclusivamente** com o gateway — nunca direto com os microsserviços. Apenas o `pedidos-service` acessa o banco; o gateway nunca toca na porta 5432.

### Módulos (Maven multi-módulo)

| Módulo | Papel |
|---|---|
| `frete-contract` | Arquivos `.proto` (`frete.proto`, `pedidos.proto`), stubs gerados e utilitários gRPC |
| `frete-service` | Microsserviço gRPC de cotação (regra de negócio do frete) |
| `pedidos-service` | Microsserviço gRPC de pedidos (Spring Data JPA + PostgreSQL) |
| `api-gateway` | Gateway REST (Spring Web): JWT, validação, tradução JSON→gRPC, orquestração |
| `checkout-service` | Cliente gRPC de linha de comando do Trabalho 1 (demonstração) |
| `frontend` | Página única HTML/CSS/JS (sem build) |
| `infra` | Scripts de provisionamento GCP e regras de firewall |

## Endpoints REST (API Gateway)

| Método | Rota | Autenticação | Descrição |
|---|---|---|---|
| `POST` | `/auth/login` | pública | Valida usuário/senha e devolve um **JWT** |
| `GET`  | `/health` | pública | Verificação de saúde (`{"status":"UP"}`) |
| `POST` | `/cotacoes` | **Bearer** | Calcula o frete (composição + prazo) **sem salvar** |
| `POST` | `/pedidos` | **Bearer** | Cria um pedido (calcula o frete e grava) → **201** |
| `GET`  | `/pedidos` | **Bearer** | Lista os pedidos (aceita `?status=`) |
| `GET`  | `/pedidos/resumo` | **Bearer** | Totais para o painel (quantidade, total em frete, por status) |
| `PATCH`| `/pedidos/{id}/status` | **Bearer** | Altera o status do pedido |

**Status HTTP:** `200/201` em sucesso, `400` para payload inválido ou transição de status inválida, `401` sem token válido, `404` para pedido inexistente.

Credenciais padrão de demonstração: **`admin` / `admin123`** (configuráveis por variáveis de ambiente).

### Ciclo de vida do pedido

```
CRIADO ──▶ ENVIADO ──▶ ENTREGUE
   └──────────┴──▶ CANCELADO
```

### Regras do frete

- **Peso cubado:** `(C × L × A) / 6000`; taxa-se o maior entre peso real e cubado.
- **Região:** mapa de prefixo de CEP → região e matriz entre regiões.
- **Modalidade:** `ECONOMICO` (×1,0), `EXPRESSO` (×1,8), `MESMO_DIA` (×3,0, só para entregas locais).
- **Seguro:** 1% do valor declarado.
A resposta traz a composição linha a linha, tornando cada parcela auditável.

## Rastreamento distribuído

Cada requisição recebe um `X-Request-Id` no gateway, propagado via **metadata gRPC** para os dois serviços (aparece nos logs de ambos) e devolvido no cabeçalho da resposta — permitindo correlacionar uma jornada ponta a ponta.

## Como rodar localmente

Pré-requisitos: **Java 17** e **Maven** (e **Docker** para a opção com Compose).

### Opção A — Docker Compose (stack completa com PostgreSQL real)

```bash
docker compose up --build
```

Sobe banco, os dois microsserviços, o gateway e o frontend. Acesse **http://localhost:5500** (gateway em `http://localhost:8080`).

### Opção B — Manual (jars, banco H2 em memória)

```bash
mvn clean package            # compila, gera stubs e roda os testes

# três terminais:
java -jar frete-service/target/frete-service.jar
java -jar pedidos-service/target/pedidos-service.jar --spring.profiles.active=local
java -jar api-gateway/target/api-gateway.jar
```

Sirva o frontend (ex.: `cd frontend && python -m http.server 5500`) e abra **http://localhost:5500**. No campo *Gateway*, use `http://localhost:8080`.

Teste rápido via `curl`:

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"usuario":"admin","senha":"admin123"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')

curl -i -X POST http://localhost:8080/pedidos \
  -H "Content-Type: application/json" -H "Authorization: Bearer $TOKEN" \
  -d '{"item":"notebook","quantidade":2,"cepOrigem":"74000000","cepDestino":"01000000","modalidade":"EXPRESSO","pesoGramas":2200,"comprimentoCm":40,"larguraCm":30,"alturaCm":8,"valorDeclaradoCentavos":750000}'
```

## Como rodar no Google Cloud

Passo a passo comentado em [`infra/gcp-trabalho2.sh`](infra/gcp-trabalho2.sh). Em resumo: uma VM do Compute Engine roda os três containers (frete, pedidos, gateway) numa rede Docker, e o `pedidos-service` conecta a uma instância **Cloud SQL for PostgreSQL**. O gateway é exposto na porta 8080; o frontend aponta para o IP externo da VM.

Variáveis de ambiente usadas pelos serviços na nuvem:

| Variável | Serviço | Exemplo |
|---|---|---|
| `DB_URL` / `DB_USER` / `DB_PASSWORD` | pedidos-service | `jdbc:postgresql://IP_BANCO:5432/postgres?sslmode=require` |
| `FRETE_ALVO` / `PEDIDOS_ALVO` | api-gateway | `frete:50051` / `pedidos:50052` |
| `AUTH_USUARIO` / `AUTH_SENHA` / `JWT_SEGREDO` | api-gateway | credenciais e segredo do token |

## Autores

- João Marcelo Picazo — [@jmpcz](https://github.com/jmpcz)
- Yuri Salatiel — [@salatieeel](https://github.com/salatieeel)
- João Vitor Lemos Bonfim — [@Jvlemosb](https://github.com/Jvlemosb)
