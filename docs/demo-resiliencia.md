# Demonstração de resiliência (retry + circuit breaker + timeout + fallback)

## O que foi implementado

| Onde | Timeout por tentativa | Retry | Circuit breaker | Com o serviço fora |
|---|---|---|---|---|
| `pedidos-service → frete-service` (criar pedido) | 1,5 s | 3 tentativas, 200 ms, só `UNAVAILABLE`/`DEADLINE_EXCEEDED` | janela 10, abre com ≥50% de falhas, 10 s aberto | **fallback**: grava o pedido com cotação estimada (R$ 20 + R$ 5/kg, 10 dias úteis) |
| `api-gateway → frete-service` (cotação) | 2 s | 3 tentativas (leitura) | circuito `frete` | `503` em `problem+json` |
| `api-gateway → pedidos-service` | 6 s | leituras: `UNAVAILABLE`/`DEADLINE_EXCEEDED`; escritas: só `UNAVAILABLE` (evita pedido duplicado) | circuito `pedidos` | `503` em `problem+json` |

Erros de validação (`INVALID_ARGUMENT`) não são repetidos nem contam no circuito.
Parâmetros em `application.properties` (`resiliencia.*`), sobrescrevíveis por variável de ambiente
(`RESILIENCIA_RETRY_TENTATIVAS`, `RESILIENCIA_CB_JANELA`, `RESILIENCIA_FALLBACK=false` etc.).

## Roteiro local (ensaiado)

```bash
mvn -q -DskipTests package
java -jar frete-service/target/frete-service.jar
java -jar usuarios-service/target/usuarios-service.jar --spring.profiles.active=local
java -jar pedidos-service/target/pedidos-service.jar  --spring.profiles.active=local
JWT_SEGREDO=um-segredo-bem-grande-com-ao-menos-48-bytes java -jar api-gateway/target/api-gateway.jar
```

1. Login e criar um pedido: `201`, frete calculado pelo frete-service (ex.: 17940 centavos, 4 dias).
2. **Derrubar o frete-service** (Ctrl+C no terminal dele).
3. Criar pedidos de novo. No log do **pedidos-service** aparecem, nesta ordem:
   ```
   [RETRY frete] tentativa 1 falhou (UNAVAILABLE), repetindo em 200ms
   [RETRY frete] tentativa 2 falhou (UNAVAILABLE), repetindo em 200ms
   [FALLBACK] frete-service indisponivel apos as tentativas (UNAVAILABLE), usando cotacao estimada
   [CIRCUIT BREAKER frete] State transition from CLOSED to OPEN
   [FALLBACK] circuito do frete ABERTO, usando cotacao estimada
   ```
   A API continua respondendo `201` (frete estimado: 3500 centavos, 10 dias) e, com o circuito
   aberto, em ~10 ms, sem esperar o frete.
4. Cotar (`POST /api/v1/cotacoes`): o gateway repete 3 vezes, abre o circuito `frete` e passa a
   responder `503` imediato: *"Servico temporariamente indisponivel (circuito aberto)"*.
5. **Religar o frete-service.** Após 10 s o circuito vai para `HALF_OPEN`, as chamadas de teste
   passam e o pedido volta a sair com a cotação real.

## Roteiro na nuvem (Cloud Run)

```bash
# simula a queda do frete para o pedidos-service
gcloud run services update pedidos-service --region=us-central1 --update-env-vars FRETE_ALVO=invalido:443
# ... criar pedidos e mostrar os logs do pedidos-service no Cloud Logging ...
# reverte
gcloud run services update pedidos-service --region=us-central1 --update-env-vars FRETE_ALVO=<HOST_FRETE>:443
```
