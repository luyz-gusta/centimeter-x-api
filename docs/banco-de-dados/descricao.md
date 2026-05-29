# Banco de dados, visão geral e decisões de design

## Visão geral

- **SGBD padrão:** H2 2.2 em arquivo (`./data/centimeterx`), para subir sem dependências externas.
- **SGBD alternativo:** PostgreSQL (perfil `postgres`) para deploy em nuvem.
- **Versionamento:** Flyway (`src/main/resources/db/migration`), com `V1__init.sql` (schema) e
  `V2__seed.sql` (catálogo de estações IGS). `spring.jpa.hibernate.ddl-auto=validate`: o Hibernate
  apenas valida que as entidades batem com o schema versionado.
- **Portabilidade:** o DDL é escrito para funcionar em H2 **e** PostgreSQL. Por isso os enums são
  colunas `VARCHAR` (sem `CREATE TYPE ... AS ENUM`, que é específico do PostgreSQL), e usam-se tipos
  comuns aos dois bancos (`UUID`, `TIMESTAMP WITH TIME ZONE`, `DOUBLE PRECISION`, `BOOLEAN`).
- **Identificadores:** chaves primárias em **UUID** (não expõem volume nem ordem de criação).
- **Datas:** `TIMESTAMP WITH TIME ZONE`, sempre em **UTC**.

## Domínios e tabelas

| Domínio | Tabelas |
|---|---|
| Identidade e acesso | `users`, `refresh_tokens` |
| Rede GNSS | `base_stations`, `gnss_products` |
| Equipamentos | `rovers` |
| Correção | `correction_sessions` |
| Campo (mobile) | `occurrences` |
| Observabilidade/segurança | `audit_logs` |

## Decisões de design

- **Segurança de credenciais:** `users.password_hash` guarda apenas o BCrypt (cost 12);
  `refresh_tokens.token_hash` guarda o **hash SHA-256** do refresh token (nunca o valor em claro),
  com `expires_at`/`revoked_at` para rotação e revogação.
- **Constelações como CSV:** `base_stations.constellations` é um `VARCHAR` com a lista separada por
  vírgula (convertida por um `AttributeConverter`), evitando uma tabela de junção e mantendo o DDL
  portável.
- **Produtos GNSS desacoplados:** `gnss_products` é populada por um ingestor `@Scheduled`; a sessão
  lê o produto mais recente da estação. Sem produto → a aplicação responde 409 (não persiste sessão).
- **Sessão explicável:** além dos campos do contrato, `correction_sessions` guarda
  `distance_km`, `geomagnetic_kp`, `space_weather_source` e `risk_level` para tornar o cálculo
  auditável e explicável (esses campos não são expostos nas respostas REST/SOAP).
- **Anti-IDOR no modelo:** `rovers.user_id`, `occurrences.rover_id` e `correction_sessions.rover_id`
  permitem filtrar todo acesso pelo dono. Índices nessas colunas suportam o padrão de consulta.
- **Auditoria sem PII:** `audit_logs` registra ação, ator, recurso, `correlation_id` e IP, sem
  senha, token ou dados pessoais sensíveis.

## Índices principais

| Índice | Tabela(s) | Justificativa |
|---|---|---|
| `uk_users_email` (único) | `users(email)` | Login e unicidade de e-mail. |
| `idx_refresh_token_hash` | `refresh_tokens(token_hash)` | Busca do refresh por hash. |
| `idx_base_station_code` (único) | `base_stations(code)` | Consulta por código IGS (REST e SOAP). |
| `idx_base_station_coords` | `base_stations(latitude, longitude)` | Ordenação por proximidade. |
| `idx_rover_user` | `rovers(user_id)` | Listagem e ownership anti-IDOR. |
| `idx_session_rover`, `idx_session_started_at` | `correction_sessions` | Histórico e última sessão. |
| `idx_occurrence_rover`, `idx_occurrence_created_at` | `occurrences` | Histórico de ocorrências. |
| `idx_gnss_product_station`, `idx_gnss_product_epoch` | `gnss_products` | Produto mais recente por estação. |
