# Deploy em nuvem

A aplicação é stateless e empacotada como um JAR executável (e imagem Docker), o que permite deploy
em qualquer plataforma de containers ou App Service. Recomenda-se o perfil `postgres` em produção.

## Variáveis de ambiente (produção)

| Variável | Descrição |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `postgres` |
| `DATABASE_URL` | JDBC do PostgreSQL gerenciado |
| `DATABASE_USER` / `DATABASE_PASSWORD` | Credenciais do banco |
| `JWT_SECRET` | Segredo aleatório com **≥ 64 caracteres** (obrigatório) |
| `CORS_ORIGINS` | Origens permitidas (sem `*`) |
| `NASA_API_KEY` | Chave da NASA (ou `DEMO_KEY`) |
| `SEED_ENABLED` | `false` em produção |

> A aplicação **não sobe** se `JWT_SECRET` for vazio ou tiver menos de 64 caracteres.

## Render (Docker)

1. Crie um banco **PostgreSQL** no Render e copie a Internal Database URL (formato JDBC).
2. Crie um **Web Service** a partir do repositório, runtime **Docker** (usa o `Dockerfile`).
3. Defina as variáveis de ambiente acima (Render fornece HTTPS automaticamente no domínio
   `*.onrender.com`, então a HSTS já é aplicada).
4. Health check path: `/actuator/health`. Porta: `8080`.

## Azure App Service (container)

1. `az acr build` ou push da imagem (`docker build -t <registry>/centimeter-x-api .`) para um
   Azure Container Registry.
2. Crie um **App Service for Containers** (Linux) apontando para a imagem.
3. Configure as variáveis de ambiente (App Settings) e um **Azure Database for PostgreSQL**.
4. O App Service expõe HTTPS por padrão no domínio `*.azurewebsites.net`.

## HTTPS e segredos

- TLS/HSTS são terminados pela plataforma (Render/Azure) ou por um API Gateway à frente.
- Segredos somente em variáveis de ambiente / secret manager da plataforma, nunca no repositório.
- Recomenda-se rotacionar `JWT_SECRET` periodicamente (invalida todos os access tokens vigentes).
