# Dicionário de dados

Tipos lógicos; em H2/PostgreSQL: `uuid` = UUID, `timestamptz` = TIMESTAMP WITH TIME ZONE,
`double` = DOUBLE PRECISION. Todas as datas em UTC.

## users

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| id | uuid | não | PK. |
| name | varchar(120) | não | Nome do usuário. |
| email | varchar(180) | não | E-mail (único, índice `uk_users_email`). |
| password_hash | varchar(100) | não | Hash BCrypt (cost 12). Nunca exposto. |
| role | varchar(20) | não | USER ou ADMIN. |
| active | boolean | não | Conta ativa. |
| created_at | timestamptz | não | Criação. |

## refresh_tokens

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| id | uuid | não | PK. |
| user_id | uuid | não | FK → users.id. |
| token_hash | varchar(64) | não | SHA-256 do refresh token (índice). |
| expires_at | timestamptz | não | Expiração. |
| revoked_at | timestamptz | sim | Revogação (rotação/logout). |
| created_at | timestamptz | não | Criação. |

## base_stations

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| id | uuid | não | PK. |
| code | varchar(16) | não | Código IGS (único). |
| name | varchar(160) | não | Nome. |
| latitude | double | não | Latitude (graus, WGS84). |
| longitude | double | não | Longitude (graus, WGS84). |
| online | boolean | não | Estação operacional. |
| constellations | varchar(200) | não | Constelações suportadas (CSV). |
| last_product_update | timestamptz | sim | Última ingestão de produto GNSS. |

## rovers

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| id | uuid | não | PK. |
| user_id | uuid | não | FK → users.id (dono, índice). |
| name | varchar(120) | não | Nome do equipamento. |
| type | varchar(30) | não | AGRICULTURAL/DRONE/AUTONOMOUS_VEHICLE/SURVEY. |
| status | varchar(20) | não | ACTIVE/IDLE/OFFLINE. |
| base_station_id | uuid | não | FK → base_stations.id. |
| created_at | timestamptz | não | Criação. |

## correction_sessions

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| id | uuid | não | PK. |
| rover_id | uuid | não | FK → rovers.id (índice). |
| base_station_id | uuid | não | FK → base_stations.id. |
| constellation | varchar(60) | não | Constelações combinadas (ex.: GPS+GALILEO). |
| fix_status | varchar(10) | não | FIX/FLOAT/SINGLE. |
| horizontal_accuracy_cm | double | não | Acurácia horizontal (cm). |
| vertical_accuracy_cm | double | não | Acurácia vertical (cm). |
| satellites_used | int | não | Satélites usados. |
| correction_source | varchar(20) | não | IGS_FINAL/IGS_RAPID/IGS_ULTRA/BROADCAST. |
| rover_latitude | double | sim | Latitude informada do rover. |
| rover_longitude | double | sim | Longitude informada do rover. |
| distance_km | double | sim | Distância rover↔estação (baseline). |
| geomagnetic_kp | double | sim | Índice Kp usado (NASA). |
| space_weather_source | varchar(30) | sim | NASA_DONKI ou NOMINAL_FALLBACK. |
| risk_level | varchar(10) | sim | LOW/MODERATE/HIGH (heurística). |
| started_at | timestamptz | não | Início da sessão (índice). |

## occurrences

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| id | uuid | não | PK. |
| rover_id | uuid | não | FK → rovers.id (índice). |
| type | varchar(20) | não | SIGNAL_LOSS/DRIFT/OBSTRUCTION/OTHER. |
| description | varchar(500) | sim | Texto livre (sanitizado). |
| latitude | double | não | Latitude do registro. |
| longitude | double | não | Longitude do registro. |
| storage_ref | varchar(300) | sim | Nome do arquivo no storage (interno). |
| photo_url | varchar(300) | sim | URL relativa para servir a foto. |
| photo_content_type | varchar(50) | sim | image/jpeg ou image/png. |
| created_at | timestamptz | não | Criação (índice). |

## gnss_products

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| id | uuid | não | PK. |
| base_station_id | uuid | não | FK → base_stations.id (índice). |
| source | varchar(20) | não | Fonte do produto (IGS_*/BROADCAST). |
| epoch | timestamptz | não | Época de referência (índice). |
| storage_ref | varchar(200) | não | Referência simbólica do produto. |
| ingested_at | timestamptz | não | Momento da ingestão. |

## audit_logs

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| id | uuid | não | PK. |
| action | varchar(60) | não | Ação (LOGIN_SUCCESS, ROVER_CREATED, SESSION_COMPUTED, ...). |
| actor_id | uuid | sim | Usuário que executou (índice). |
| resource_type | varchar(40) | sim | Tipo do recurso. |
| resource_id | varchar(80) | sim | Id do recurso. |
| detail | varchar(500) | sim | Detalhe não sensível. |
| correlation_id | varchar(40) | sim | Correlação com os logs. |
| ip | varchar(60) | sim | IP de origem. |
| created_at | timestamptz | não | Momento do evento (índice). |
