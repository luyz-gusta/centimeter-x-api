# Modelagem de dados

## Modelo conceitual

Entidades de negócio:

- **Usuário** (`User`): operador (USER) ou gestor (ADMIN) da plataforma.
- **RefreshToken**: token de renovação de sessão, persistido como hash.
- **Estação-base** (`BaseStation`): estação GNSS de referência da rede IGS.
- **Produto GNSS** (`GnssProduct`): produto SP3/CLK ingerido por estação.
- **Rover**: equipamento de campo que recebe correção.
- **Sessão de correção** (`CorrectionSession`): resultado de um cálculo de correção.
- **Ocorrência** (`Occurrence`): registro de campo com foto e GPS.
- **Log de auditoria** (`AuditLog`): trilha de eventos críticos.

## Relacionamentos (cardinalidades)

| Origem | Cardinalidade | Destino |
|---|---|---|
| User | 1 : N | Rover |
| User | 1 : N | RefreshToken |
| BaseStation | 1 : N | Rover |
| BaseStation | 1 : N | GnssProduct |
| BaseStation | 1 : N | CorrectionSession |
| Rover | 1 : N | CorrectionSession |
| Rover | 1 : N | Occurrence |

## Diagrama ER (Mermaid)

```mermaid
erDiagram
    USERS ||--o{ ROVERS : possui
    USERS ||--o{ REFRESH_TOKENS : emite
    BASE_STATIONS ||--o{ ROVERS : referencia
    BASE_STATIONS ||--o{ GNSS_PRODUCTS : recebe
    BASE_STATIONS ||--o{ CORRECTION_SESSIONS : usada_em
    ROVERS ||--o{ CORRECTION_SESSIONS : gera
    ROVERS ||--o{ OCCURRENCES : registra

    USERS {
        uuid id PK
        varchar name
        varchar email UK
        varchar password_hash
        varchar role
        boolean active
        timestamptz created_at
    }
    REFRESH_TOKENS {
        uuid id PK
        uuid user_id FK
        varchar token_hash
        timestamptz expires_at
        timestamptz revoked_at
        timestamptz created_at
    }
    BASE_STATIONS {
        uuid id PK
        varchar code UK
        varchar name
        double latitude
        double longitude
        boolean online
        varchar constellations
        timestamptz last_product_update
    }
    GNSS_PRODUCTS {
        uuid id PK
        uuid base_station_id FK
        varchar source
        timestamptz epoch
        varchar storage_ref
        timestamptz ingested_at
    }
    ROVERS {
        uuid id PK
        uuid user_id FK
        varchar name
        varchar type
        varchar status
        uuid base_station_id FK
        timestamptz created_at
    }
    CORRECTION_SESSIONS {
        uuid id PK
        uuid rover_id FK
        uuid base_station_id FK
        varchar constellation
        varchar fix_status
        double horizontal_accuracy_cm
        double vertical_accuracy_cm
        int satellites_used
        varchar correction_source
        double distance_km
        double geomagnetic_kp
        varchar space_weather_source
        varchar risk_level
        timestamptz started_at
    }
    OCCURRENCES {
        uuid id PK
        uuid rover_id FK
        varchar type
        varchar description
        double latitude
        double longitude
        varchar photo_url
        timestamptz created_at
    }
    AUDIT_LOGS {
        uuid id PK
        varchar action
        uuid actor_id
        varchar resource_type
        varchar resource_id
        varchar correlation_id
        timestamptz created_at
    }
```

## Enumerados (armazenados como VARCHAR)

| Enum | Valores |
|---|---|
| `user_role` | USER, ADMIN |
| `rover_type` | AGRICULTURAL, DRONE, AUTONOMOUS_VEHICLE, SURVEY |
| `rover_status` | ACTIVE, IDLE, OFFLINE |
| `fix_status` | FIX, FLOAT, SINGLE |
| `correction_source` | IGS_FINAL, IGS_RAPID, IGS_ULTRA, BROADCAST |
| `occurrence_type` | SIGNAL_LOSS, DRIFT, OBSTRUCTION, OTHER |
