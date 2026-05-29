# Arquitetura, Centimeter-X

Documento de arquitetura da solução SOA. Contém o diagrama de containers (estilo C4 nível 2), as
camadas internas com REST e SOAP convergindo no mesmo serviço, o fluxo do cálculo de sessão com a
NASA e as principais decisões de arquitetura. É também o **Diagrama de Arquitetura SOA** pedido no
briefing.

## 1. Princípios SOA aplicados

| Princípio | Como aparece no projeto |
|---|---|
| **Baixo acoplamento** | `Controller` (REST) e `Endpoint` (SOAP) são bordas finas que apenas convertem dados e delegam à camada `service`. A entidade JPA nunca vaza para a borda. |
| **Reutilização de serviços** | `CorrectionService` é consumido por REST (`POST /rovers/{id}/sessions`) e por SOAP (`ComputeCorrection`). `BaseStationService` serve REST e SOAP. |
| **Interoperabilidade** | O mesmo domínio é exposto em REST/JSON e SOAP/XML; integra-se a um serviço externo (NASA) sobre HTTP. |
| **Contratos de serviço** | OpenAPI (Swagger) para REST e WSDL/XSD para SOAP (contract-first). |
| **Integração entre sistemas** | REST↔SOAP convergem no service; consumo externo da NASA DONKI. |
| **Separação de responsabilidades** | Camadas `controllers`/`soap` → `service` → `repositories` → entidades; `infra` isola segurança, correção (POO), storage, integração externa e auditoria. |

## 2. Visão de containers (C4 nível 2)

```mermaid
flowchart TB
    subgraph Clientes
        APP["App de campo / Mobile<br/>(operador)"]
        SOAPUI["SoapUI / sistema parceiro<br/>(SOAP)"]
        SWAGGER["Swagger UI<br/>(/api/v1/docs)"]
    end

    subgraph CentimeterX["Centimeter-X API (Spring Boot)"]
        REST["API REST<br/>/api/v1/*"]
        SOAP["Web Service SOAP<br/>/ws (WSDL)"]
        SVC["Camada de Serviços<br/>(regra de negócio compartilhada)"]
        ING["Ingestor GNSS<br/>@Scheduled (worker)"]
        REST --> SVC
        SOAP --> SVC
        ING --> SVC
    end

    DB[("Banco de dados<br/>H2 (dev) / PostgreSQL (nuvem)<br/>Flyway")]
    NASA["NASA DONKI<br/>(clima espacial, externo)"]
    STORAGE[("Object storage<br/>fotos de ocorrências")]

    APP -->|JSON + JWT| REST
    SWAGGER --> REST
    SOAPUI -->|SOAP/XML| SOAP
    SVC --> DB
    SVC -->|RestClient, timeout + fallback| NASA
    SVC --> STORAGE
    ING --> DB
```

## 3. Camadas internas (REST e SOAP convergindo no service)

```mermaid
flowchart LR
    subgraph Borda
        C["controllers/*<br/>(REST, @RestController)"]
        E["soap/endpoints/*<br/>(SOAP, @Endpoint)"]
    end

    subgraph Servico["service/"]
        AUTH["AuthService"]
        ROVER["RoverService"]
        BS["BaseStationService"]
        CORR["CorrectionService"]
        OCC["OccurrenceService"]
        DASH["DashboardService"]
    end

    subgraph Infra["infra/"]
        SEC["security<br/>(JWT, RBAC, rate limit, sanitizer)"]
        STRAT["correction<br/>(estratégias POO)"]
        EXT["external<br/>(NasaSpaceWeatherClient)"]
        STO["storage<br/>(arquivos + magic bytes)"]
        AUD["audit (AuditService)"]
    end

    REPO["repositories/* (Spring Data JPA)"]
    ENT["domain/entities/* (JPA)"]

    C --> AUTH & ROVER & BS & CORR & OCC & DASH
    E --> BS & CORR
    CORR --> STRAT & EXT
    OCC --> STO
    AUTH & ROVER & BS & CORR & OCC & DASH --> REPO
    AUTH & ROVER & CORR & OCC --> AUD
    REPO --> ENT
    C -.protegido por.- SEC
```

O `CorrectionService` é o ponto de convergência: tanto o controller REST quanto o endpoint SOAP o
invocam, garantindo uma única implementação da regra de cálculo.

## 4. Fluxo crítico: cálculo de uma sessão de correção

```mermaid
sequenceDiagram
    autonumber
    participant Cli as Cliente (REST ou SOAP)
    participant Svc as CorrectionService
    participant Prod as GnssProductRepository
    participant Nasa as NasaSpaceWeatherClient
    participant Strat as CorrectionStrategyResolver
    participant DB as CorrectionSessionRepository

    Cli->>Svc: computar correção (roverId, lat?, lon?)
    Svc->>Prod: produto GNSS mais recente da estação
    alt sem produto para a estação
        Prod-->>Svc: vazio
        Svc-->>Cli: 409 Conflict (aguardar ingestão)
    else produto disponível
        Prod-->>Svc: produto (fonte = IGS_RAPID/FINAL/ULTRA/BROADCAST)
        Svc->>Nasa: clima espacial atual (Kp)
        Nasa-->>Svc: SpaceWeather (NASA_DONKI ou NOMINAL_FALLBACK)
        Svc->>Strat: resolve(fonte)
        Strat-->>Svc: estratégia polimórfica
        Svc->>Svc: calcula acurácia (fonte, distância, satélites, Kp)
        Svc->>DB: persiste CorrectionSession
        Svc-->>Cli: 201 com fixStatus, acurácia, fonte, satélites
    end
```

O ingestor (`GnssIngestor`, `@Scheduled` + execução no startup) popula `GnssProduct` por estação
**fora do caminho de request**, desacoplando a chegada de produtos do cálculo da sessão.

## 5. Como um API Gateway entraria

Em produção, um **API Gateway** (ex.: Spring Cloud Gateway, Kong, AWS API Gateway) ficaria à frente
da aplicação para centralizar TLS/HSTS, rate limiting distribuído, roteamento `/api/v1/**` → REST e
`/ws/**` → SOAP, validação de token e observabilidade. Como a API é **stateless** (sem estado em
memória, tokens autocontidos), ela escala horizontalmente atrás de um load balancer; o ingestor
roda como worker separado. O rate limit atual (Bucket4j em memória) seria promovido a um store
distribuído (Redis) no gateway.

## 6. Decisões de arquitetura

| Decisão | Escolha | Motivo |
|---|---|---|
| IDs públicos | UUID | Não expõe volume/ordem de criação; endossado pelo contrato. |
| Formato de erro | `{timestamp,status,error,message,path,fieldErrors}` | Conformidade com o contrato da API. |
| Envelope de resposta | Recursos diretos; paginação `{content,page,size,totalElements,totalPages}` | Fidelidade ao contrato. |
| Banco padrão | H2 em arquivo, Flyway portável | Sobe sem dependências externas; `postgres` para nuvem. |
| Enums no banco | VARCHAR + Bean enum | DDL portável entre H2 e PostgreSQL (sem `CREATE TYPE`). |
| Estratégias de correção | Strategy + resolver | Polimorfismo por fonte sem `if` por tipo; extensível. |
| NASA | RestClient com timeout, cache e fallback | Integração externa resiliente (não derruba o cálculo). |
| Reuso REST/SOAP | Mesmo `CorrectionService` | Princípio SOA de reutilização; evita lógica duplicada. |
| Autorização | Filtro por dono (anti-IDOR) + `@PreAuthorize` | Recurso de terceiro retorna 404; admin via RBAC. |
| Ingestor | `@Scheduled` desacoplado | Mantém o request path leve e o sistema escalável. |
