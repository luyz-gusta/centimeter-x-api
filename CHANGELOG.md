# Changelog

Todas as mudanças relevantes do `centimeter-x-api` são registradas aqui, no formato
[Keep a Changelog](https://keepachangelog.com/pt-BR/1.0.0/) e seguindo
[Versionamento Semântico](https://semver.org/lang/pt-BR/).

## [Não lançado]

### Decisões de arquitetura (conflitos contrato x prompt resolvidos)

- **IDs públicos em UUID.** O contrato mostra IDs numéricos nos exemplos, mas a própria
  seção de modelo de dados endossa UUID público e o prompt o exige. Adotado UUID em todas
  as entidades; a estrutura das respostas segue o contrato, apenas o valor do `id` é UUID.
- **Formato de erro do contrato.** Implementado `{timestamp, status, error, message, path,
  fieldErrors}` (em vez do RFC 7807 do projeto irmão), conforme exigido pelo contrato e pelo prompt.
- **Sem envelope de resposta.** Os recursos são retornados diretamente (sem wrapper
  `success/data`), como no contrato. Listagens usam o envelope de paginação
  `{content, page, size, totalElements, totalPages}`.
- **H2 como banco padrão.** DDL Flyway portável (sem `CREATE TYPE ... AS ENUM`; enums como
  VARCHAR; UUID e TIMESTAMP WITH TIME ZONE funcionam em H2 e PostgreSQL). Perfil `postgres`
  para nuvem. `ddl-auto=validate`.
- **Política de senha mínima de 8 caracteres.** O contrato cita "≥ 6" no nível de campo,
  mas a seção de Requisitos de Segurança (definição de pronto) exige "≥ 8" e rejeição de
  senhas comuns; adotado o requisito mais forte.

### Adicionado (Fase 0, Bootstrap)

- `pom.xml` com Spring Boot 3.3.5, Java 21, REST, Spring-WS (SOAP), JPA, H2, PostgreSQL,
  Flyway, Spring Security, jjwt 0.12.6, Bucket4j, springdoc-openapi, Actuator, spring-dotenv,
  datafaker, Lombok e o plugin `jaxb2-maven-plugin` para gerar as classes JAXB do XSD do SOAP.
- Classe principal `CentimeterXApiApplication` e perfis `application.properties` (H2),
  `application-postgres.properties` e `application-test.properties`.
- `WebMvcConfig` aplicando o prefixo `/api/v1` somente aos controllers REST (SOAP em `/ws`,
  Actuator em `/actuator` e Swagger em `/docs` ficam fora do prefixo).
- `CorsConfig` (origens restritas por configuração), `OpenApiConfig` (Swagger + Bearer JWT)
  e `SchedulingConfig`.
- Tratamento global de erros (`GlobalExceptionHandler` + `ApiError`) no formato do contrato,
  sem stack trace, e exceções de domínio (`ResourceNotFoundException`, `DuplicateResourceException`,
  `BusinessRuleException`, `InvalidCredentialsException`).
- Envelope de paginação `PageResponse`.
- Modelo de domínio completo (entidades JPA e enums): `User`, `RefreshToken`, `BaseStation`,
  `Rover`, `CorrectionSession`, `Occurrence`, `GnssProduct`, `AuditLog`, com `StringListConverter`
  para as constelações.
- Migrações Flyway `V1__init.sql` (schema base, índices e FKs) e `V2__seed.sql` (catálogo de
  estações IGS reais: BRAZ, CHPI, POVE, BRFT, UFPR, NAUS com coordenadas reais).
- Contrato SOAP `centimeter.xsd` (GetBaseStation, ListBaseStations, ComputeCorrection).
- `logback-spring.xml` (console em dev; JSON com masking no perfil `json`), `.env.example`, `.gitignore`.

### Adicionado (Fase 1, Auth e RBAC)

- `JwtService` (access token curto + geração/hash SHA-256 de refresh token) com validação no
  boot do `JWT_SECRET` (mínimo 64 caracteres), `JwtProperties`, `JwtAuthenticationFilter`,
  `CustomUserDetailsService` e `SecurityUtils`.
- `SecurityConfig` com autenticação stateless JWT, RBAC via `@EnableMethodSecurity`, BCrypt
  cost 12, headers de segurança (nosniff, frame-deny, referrer, HSTS), endpoints públicos só
  para auth/docs/health/SOAP, e respostas 401/403 no formato do contrato
  (`JsonAuthenticationEntryPoint`, `JsonAccessDeniedHandler`).
- `RateLimitFilter` (Bucket4j) com limite agressivo nas rotas de autenticação e limite global
  nas demais; resposta 429 no formato do contrato.
- `CorrelationIdFilter` (correlationId no MDC e header `X-Correlation-Id`) e `InputSanitizer`.
- `PasswordPolicy` (mínimo 8 caracteres, rejeição de senhas comuns).
- Auditoria: `AuditLog`, `AuditLogRepository` e `AuditService` (eventos críticos, best-effort,
  sem PII/segredos).
- Rotas de autenticação: `POST /auth/register` (201), `POST /auth/login` (200),
  `POST /auth/refresh` (200, rotaciona o refresh), `POST /auth/logout` (204) e `GET /me` (200),
  com `AuthService`, `AuthController`/`AuthControllerSpecs`, `MeController`/`MeControllerSpecs`
  e DTOs validados.

### Adicionado (Fase 2, Domínio)

- `BaseStation` (catálogo público): `GET /base-stations` (com `?lat=&lon=` ordenando por
  proximidade via Haversine) e `GET /base-stations/{id}` (com `lastProductUpdate`).
- `Rover` com CRUD completo e ownership anti-IDOR: `GET/POST/PUT/DELETE /rovers` e
  `GET /rovers/{id}`; recurso de outro usuário retorna 404. Busca por nome e paginação.
- `GeoUtils` (Haversine), `BaseStationService`, `RoverService` e DTOs por feature.
- `DataSeeder` idempotente (contas demo USER/ADMIN, rovers, sessões e ocorrências).

### Adicionado (Fases 3 e 5, Correção GNSS, SOAP e integração NASA)

- POO (quatro pilares) no pacote `infra/correction`: interface `CorrectionStrategy`
  (abstração), `AbstractCorrectionStrategy` (herança, modelo de acurácia comum),
  estratégias concretas por fonte (`IgsFinal`, `IgsRapid`, `IgsUltra`, `Broadcast`) e
  `CorrectionStrategyResolver` (polimorfismo, sem `if` por tipo). `CorrectionContext`/
  `CorrectionResult` imutáveis (encapsulamento).
- `CorrectionService` compartilhado por REST e SOAP (reutilização SOA): cálculo
  determinístico e explicável da acurácia em função da fonte, distância (baseline),
  satélites e atividade geomagnética. Persiste `CorrectionSession`.
- REST: `POST /rovers/{id}/sessions` (posição opcional), `GET /sessions` (filtros roverId/
  from/to, paginado) e `GET /sessions/{id}`.
- SOAP contract-first (Spring-WS): `SoapWebServiceConfig` (MessageDispatcherServlet em `/ws`,
  WSDL em `/ws/centimeter.wsdl`) e `CentimeterEndpoint` com `GetBaseStation`,
  `ListBaseStations` (consulta) e `ComputeCorrection` (processamento), delegando aos mesmos
  serviços REST. Classes JAXB geradas do `centimeter.xsd`.
- Integração externa NASA: `NasaSpaceWeatherClient` (DONKI/GST) com timeout, cache (TTL) e
  fallback gracioso para atividade nominal; o índice Kp influencia a acurácia e a contagem
  de satélites. `SpaceWeather` imutável.
- Ingestor GNSS (`GnssIngestor`, `@Scheduled` + execução no startup) populando `GnssProduct`
  apenas para estações online; a rota de sessão responde 409 quando não há produto.

### Adicionado (Fase 4, Ocorrências e Dashboard)

- `POST /occurrences` (multipart) com upload seguro: validação de **magic bytes** (JPEG/PNG),
  limite de 5 MB, sanitização da descrição e armazenamento em disco (`FileStorageService`) com
  proteção contra path traversal; o banco guarda só a URL.
- `GET /occurrences` (filtros roverId/tipo, paginado) e `GET /occurrences/{id}/photo` (serve a foto
  com `Content-Disposition: attachment`).
- `GET /dashboard` com o resumo do usuário. `ImageMagicByteValidator`, `InvalidUploadException` (400).

### Adicionado (Fase 6, Cybersecurity)

- `AdminController` (papel ADMIN via `@PreAuthorize`): `POST /admin/base-stations` e
  `POST /admin/gnss/ingest` (ingestor via `ObjectProvider`); usuário comum recebe 403.
- Consolidação dos controles: anti-IDOR, rate limit, política de senha, headers de segurança,
  CORS restrito, auditoria de eventos críticos e logs JSON com masking e `correlationId`.

### Adicionado (Fase 7, Diferenciais)

- `Dockerfile` multi-stage (JRE 21, usuário não-root, healthcheck), `docker-compose.yml`
  (perfis H2 e postgres) e `.dockerignore`.
- Testes automatizados (23): `CorrectionStrategyTest` (POO), `ApiFlowTest` (auth, RBAC, anti-IDOR,
  validações, 409, upload com magic bytes) e `SoapEndpointTest` (consulta + processamento via
  `MockWebServiceClient`).

### Adicionado (Fase 8, Documentação)

- `README.md` completo (visão, ODS, stack, execução, POO, segurança, equipe), `docs/arquitetura.md`
  (Mermaid C4/camadas/sequência + decisões), `docs/api-rest.md`, `docs/api-soap.md`,
  `docs/banco-de-dados/` (descrição, modelagem, dicionário, schema.sql), `docs/threat-model.md`
  (STRIDE + OWASP + LGPD/ISO 27001), `docs/plano-implementacao.md` e `docs/deploy.md`.

### Corrigido

- URL do H2 padrão: removido `AUTO_SERVER=TRUE` (incompatível com `DB_CLOSE_ON_EXIT=FALSE` no H2 2.2).
- Charset UTF-8 explícito nas respostas JSON escritas manualmente pelos filtros/handlers de
  segurança (entry point 401, access denied 403 e rate limit 429), evitando acentuação corrompida.
- Swagger UI e OpenAPI movidos para sob o prefixo `/api/v1` (`/api/v1/docs` e
  `/api/v1/v3/api-docs`), alinhando o caminho real ao documentado e ao pedido no enunciado;
  endpoints públicos do Swagger ajustados no `SecurityConfig`.
