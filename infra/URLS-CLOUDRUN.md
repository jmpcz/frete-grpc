# URLs do backend gerenciado (Parte 2)

Projeto `sd-2026-jm` · região `us-central1`. Preencher com a saída de
`gcloud run services list --region=us-central1` após rodar `infra/deploy-cloudrun.sh`.

| Serviço          | Protocolo        | URL HTTPS |
|------------------|------------------|-----------|
| api-gateway      | REST (HTTP/1.1)  | https://api-gateway-ze7k26p6lq-uc.a.run.app |
| frete-service    | gRPC (HTTP/2)    | https://frete-service-ze7k26p6lq-uc.a.run.app |
| pedidos-service  | gRPC (HTTP/2)    | https://pedidos-service-ze7k26p6lq-uc.a.run.app |
| usuarios-service | gRPC (HTTP/2)    | https://usuarios-service-ze7k26p6lq-uc.a.run.app |

Banco: Cloud SQL `sd-postgres-jm` (PostgreSQL 16), bancos `db_pedidos` e `db_usuarios`.
Segredos no Secret Manager: `JWT_SEGREDO`, `DB_PASSWORD`.
VM clássica `instance-sd-server-jm`: desligada (status `TERMINATED`).

## Como reproduzir

```bash
gcloud auth login
DB_SENHA='<senha_forte>' JWT='<segredo_48+bytes>' ./infra/deploy-cloudrun.sh
GW=<url do api-gateway> ./infra/smoke-cloud.sh
```

Redeploy após a Parte 3 (resiliência): rodar `./infra/deploy-cloudrun.sh` de novo
(segredos e banco já existentes são reutilizados). Use `PULAR_VM=1` se a VM já estiver parada.
