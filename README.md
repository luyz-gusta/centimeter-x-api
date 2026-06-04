# Centimeter-X API

Plataforma SOA que entrega **correção de posicionamento GNSS de precisão centimétrica** para
equipamentos de campo (tratores agrícolas, drones, veículos autônomos e topografia). O backend
recebe a posição aproximada de um _rover_ vinda do GPS comum, associa o rover a uma estação-base
GNSS (estações IGS reais), aplica uma correção usando produtos GNSS e dados de **clima espacial da
NASA**, e devolve a posição com acurácia em centímetros, além do status do _fix_. Também registra
ocorrências de campo (foto + GPS) e fornece um dashboard.

Projeto da **Global Solution FIAP 2026.1**, tema **Space Connect**, disciplina de SOA. A mesma regra
de negócio é exposta por **API REST** e **Web Service SOAP**, integrando-se ainda a um serviço
externo da NASA, exatamente como pede o briefing.

## Impacto social e ODS

A correção GNSS de precisão habilita agricultura de precisão (menos insumos, menos desperdício),
operação segura de máquinas autônomas e serviços urbanos. A solução se relaciona a:

- **ODS 2 – Fome Zero e Agricultura Sustentável:** dosagem precisa de insumos e plantio/colheita
  guiados reduzem desperdício e aumentam a produtividade.
- **ODS 4 – Cidades e Comunidades Sustentáveis:** posicionamento preciso para mobilidade autônoma,
  topografia e infraestrutura urbana.

(Numeração conforme a lista de ODS recomendada no briefing de SOA.)

## Sumário

- [Stack](#stack)
- [Como rodar](#como-rodar)
- [Contas de demonstração](#contas-de-demonstração)
- [API REST](#api-rest)
- [Web Service SOAP](#web-service-soap)
- [Integração entre serviços (SOA)](#integração-entre-serviços-soa)
- [Programação Orientada a Objetos (os 4 pilares)](#programação-orientada-a-objetos-os-4-pilares)
- [Segurança (Cybersecurity)](#segurança-cybersecurity)
- [Observabilidade](#observabilidade)
- [Documentação](#documentação)
- [Equipe](#equipe)

## Stack

| Item               | Tecnologia                                                   |
| ------------------ | ------------------------------------------------------------ |
| Linguagem          | Java 21                                                      |
| Framework          | Spring Boot 3.3.5 (sobre Tomcat)                             |
| REST               | spring-boot-starter-web + Bean Validation                    |
| SOAP               | Spring-WS (contract-first via XSD), wsdl4j, JAXB             |
| Persistência       | Spring Data JPA                                              |
| Banco padrão       | H2 (arquivo) · alternativo PostgreSQL (perfil `postgres`)    |
| Migrações          | Flyway (DDL portável H2/PostgreSQL)                          |
| Segurança          | Spring Security + JWT (jjwt 0.12.6) + BCrypt                 |
| Rate limit         | Bucket4j                                                     |
| Documentação       | springdoc-openapi (Swagger UI) + WSDL                        |
| Logs               | SLF4J + Logback (JSON com logstash-encoder no perfil `json`) |
| Seed               | net.datafaker                                                |
| Observabilidade    | Spring Boot Actuator                                         |
| Integração externa | NASA DONKI (clima espacial) via RestClient                   |
| Testes             | JUnit 5, MockMvc, spring-ws-test                             |

## Como rodar

Pré-requisitos: **JDK 21** e **Maven** (ou use o Docker abaixo).

### Perfil padrão (H2, sem dependências externas)

```bash
# Defina um segredo forte de JWT (>= 64 caracteres)
export JWT_SECRET="$(openssl rand -base64 64 | tr -d '\n')"
mvn spring-boot:run
```

A aplicação sobe em `http://localhost:8080`, cria o banco H2 em `./data`, aplica as migrações
Flyway, popula o seed de demonstração e roda a ingestão inicial de produtos GNSS.

- Swagger UI: `http://localhost:8080/api/v1/docs`
- OpenAPI JSON: `http://localhost:8080/api/v1/v3/api-docs`
- WSDL (SOAP): `http://localhost:8080/ws/centimeter.wsdl`
- Health: `http://localhost:8080/actuator/health`

### Perfil PostgreSQL

```bash
export SPRING_PROFILES_ACTIVE=postgres
export DATABASE_URL=jdbc:postgresql://localhost:5432/centimeterx
export DATABASE_USER=centimeterx
export DATABASE_PASSWORD=...
export JWT_SECRET="..."
mvn spring-boot:run
```

### Docker

```bash
# H2 (padrão)
JWT_SECRET="$(openssl rand -base64 64 | tr -d '\n')" docker compose up --build

# Com PostgreSQL
JWT_SECRET="..." docker compose --profile postgres up --build
```

### Testes

```bash
mvn test
```

Cobrem fluxo de autenticação, RBAC, ownership/anti-IDOR, validações, regra de 409 em sessão sem
produto GNSS, upload multipart com validação de magic bytes, e consumo do Web Service SOAP
(operações de consulta e de processamento).

## Contas de demonstração

Criadas pelo `DataSeeder` quando `app.seed.enabled=true` (padrão). A senha vem de
`app.seed.demo-password` (padrão `Centimeter@2026`, ajustável por variável de ambiente).

| Papel           | E-mail                     | Senha             |
| --------------- | -------------------------- | ----------------- |
| ADMIN           | `admin@centimeterx.com`    | `Centimeter@2026` |
| USER (operador) | `operador@centimeterx.com` | `Centimeter@2026` |

Exemplo de login:

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"operador@centimeterx.com","password":"Centimeter@2026"}'
```

## API REST

Prefixo `/api/v1`. CRUD completo de **Rover** (entidade principal) e mais 11 grupos de rotas. Detalhes,
exemplos de requisição/resposta e códigos em [`docs/api-rest.md`](docs/api-rest.md), no contrato
[`../docs/contrato-api-centimeter.md`](../docs/contrato-api-centimeter.md) e no Swagger UI.

| Método              | Rota                                         | Descrição                                   |
| ------------------- | -------------------------------------------- | ------------------------------------------- |
| POST                | `/auth/register`                             | Cria usuário                                |
| POST                | `/auth/login`                                | Autentica (access + refresh)                |
| POST                | `/auth/refresh`                              | Renova o access token (rotaciona o refresh) |
| POST                | `/auth/logout`                               | Revoga o refresh token                      |
| GET                 | `/me`                                        | Dados do usuário logado                     |
| GET/POST/PUT/DELETE | `/rovers`, `/rovers/{id}`                    | CRUD de rovers (anti-IDOR)                  |
| GET                 | `/base-stations`, `/base-stations/{id}`      | Catálogo de estações IGS                    |
| POST                | `/rovers/{id}/sessions`                      | Inicia sessão de correção                   |
| GET                 | `/sessions`, `/sessions/{id}`                | Histórico/status de sessões                 |
| POST                | `/occurrences`                               | Registra ocorrência (multipart: GPS + foto) |
| GET                 | `/occurrences`, `/occurrences/{id}/photo`    | Histórico e foto da ocorrência              |
| GET                 | `/dashboard`                                 | Resumo da tela inicial                      |
| POST                | `/admin/base-stations`, `/admin/gnss/ingest` | Operações de ADMIN                          |

## Web Service SOAP

Contract-first com Spring-WS, publicado em `/ws`, WSDL em `/ws/centimeter.wsdl`. Operações:

- `GetBaseStation` — consulta uma estação-base por código IGS.
- `ListBaseStations` — lista estações-base.
- `ComputeCorrection` — **processa e persiste** uma sessão de correção, compartilhando o mesmo
  `CorrectionService` da rota REST `POST /rovers/{id}/sessions`.

Exemplos de envelope e instruções de teste no SoapUI em [`docs/api-soap.md`](docs/api-soap.md).

## Integração entre serviços (SOA)

1. **REST ↔ SOAP (interna):** `POST /rovers/{id}/sessions` (REST) e `ComputeCorrection` (SOAP)
   convergem no **mesmo** `CorrectionService`. Uma sessão criada via SOAP é consultável via REST.
2. **Serviço externo (NASA):** ao computar uma sessão, o `NasaSpaceWeatherClient` consulta a API
   pública **NASA DONKI** (tempestades geomagnéticas, índice Kp) com timeout, cache e _fallback_
   gracioso. A atividade geomagnética influencia a acurácia simulada (mais atividade degrada).

Princípios SOA aplicados: baixo acoplamento (borda fina REST/SOAP delegando ao service),
reutilização de serviços, interoperabilidade (REST/JSON e SOAP/XML sobre o mesmo domínio),
contratos de serviço (OpenAPI e WSDL/XSD) e separação de responsabilidades por camada. Diagramas em
[`docs/arquitetura.md`](docs/arquitetura.md).

## Programação Orientada a Objetos (os 4 pilares)

Demonstrados no pacote `infra/correction`:

- **Abstração:** interface [`CorrectionStrategy`](src/main/java/com/fiap/centimeterx/infra/correction/CorrectionStrategy.java)
  define o cálculo da correção a partir de um `CorrectionContext`.
- **Herança:** [`AbstractCorrectionStrategy`](src/main/java/com/fiap/centimeterx/infra/correction/AbstractCorrectionStrategy.java)
  concentra o modelo de acurácia comum; as subclasses concretas
  (`IgsFinalCorrectionStrategy`, `IgsRapidCorrectionStrategy`, `IgsUltraCorrectionStrategy`,
  `BroadcastCorrectionStrategy`) só declaram o que muda por fonte.
- **Polimorfismo:** [`CorrectionStrategyResolver`](src/main/java/com/fiap/centimeterx/infra/correction/CorrectionStrategyResolver.java)
  escolhe a estratégia pela fonte do produto em tempo de execução, sem `if`/`switch` por tipo; o
  `BroadcastCorrectionStrategy` ainda sobrescreve o melhor _fix_ possível.
- **Encapsulamento:** entidades JPA com campos privados e acesso controlado; o `passwordHash` nunca
  é exposto; `CorrectionContext`/`CorrectionResult` são _records_ imutáveis.

## Segurança (Cybersecurity)

- **Autenticação:** JWT access curto (~15 min) + refresh longo (7 dias) rotacionado a cada uso e
  revogável (persistido só como hash SHA-256). Logout revoga o refresh.
- **Autorização / anti-IDOR:** toda rota com `{id}` filtra pelo dono; recurso de outro usuário
  retorna **404**. Rotas de ADMIN exigem o papel via `@PreAuthorize`.
- **Rate limiting:** Bucket4j (limite agressivo em `/auth/*`, global nas demais).
- **Senhas:** mínimo 8 caracteres, rejeição de senhas comuns, BCrypt cost 12.
- **Upload:** multipart, máx 5 MB, validação de **magic bytes** (não só extensão), servido com
  `Content-Disposition: attachment`.
- **Validação e sanitização:** Bean Validation em todos os DTOs; `description` sanitizada contra XSS.
- **Segredos:** só via variáveis de ambiente; a aplicação não sobe se `JWT_SECRET` < 64 caracteres.
- **Headers:** CORS restrito por ambiente, `X-Content-Type-Options`, `X-Frame-Options`,
  `Referrer-Policy`, HSTS.
- **Não vazar informação:** erros sem stack trace, login genérico, logs com masking de
  senha/token/`Authorization`.
- **Auditoria:** `audit_logs` e logs com `correlationId` para eventos críticos.

Modelo de ameaças (STRIDE), mapeamento OWASP Top 10 e os pilares do briefing de Cybersecurity em
[`docs/threat-model.md`](docs/threat-model.md).

## Observabilidade

- Actuator: `/actuator/health`, `/actuator/info`, `/actuator/metrics` (Micrometer).
- Logs estruturados em JSON (perfil `json`) com `correlationId`/`userId` no MDC e masking.
- Versionamento de API por prefixo `/api/v1`.

## Documentação

- [`docs/arquitetura.md`](docs/arquitetura.md) — diagramas Mermaid (C4 nível 2, camadas, fluxo de
  sessão com a NASA) e decisões de arquitetura.
- [`docs/api-rest.md`](docs/api-rest.md) — endpoints, exemplos de requisição/resposta.
- [`docs/api-soap.md`](docs/api-soap.md) — operações, XML, WSDL e envelopes.
- [`docs/banco-de-dados/`](docs/banco-de-dados/) — descrição, modelagem, dicionário e `schema.sql`.
- [`docs/threat-model.md`](docs/threat-model.md) — STRIDE + OWASP + governança (LGPD/ISO 27001).
- [`docs/plano-implementacao.md`](docs/plano-implementacao.md) — fases e critérios de aceite.
- [`CHANGELOG.md`](CHANGELOG.md) — histórico de mudanças.

## Equipe

| Nome                           | RM     |
| ------------------------------ | ------ |
| Rafael Duarte de Freitas       | 558644 |
| Rafael Gaspar Bragança Martins | 557228 |
| Luiz Gustavo da Silva          | 558358 |
| Pedro Almeida e Camacho        | 556831 |
| Renan Dias Utida               | 558540 |
