# API REST, Centimeter-X

Base: `http://localhost:8080/api/v1`. JSON em todas as rotas (exceto o upload de foto, que é
`multipart/form-data`). Autenticação por `Authorization: Bearer <accessToken>` (exceto `/auth/*`).
O contrato completo e autoritativo está em
[`../docs/contrato-api-centimeter.md`](../../docs/contrato-api-centimeter.md); a documentação viva
está no Swagger UI em `/api/v1/docs`.

Erros seguem o formato padrão:

```json
{
  "timestamp": "2026-05-26T14:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "tamanho deve ser entre 2 e 120",
  "path": "/api/v1/auth/register",
  "fieldErrors": { "name": "tamanho deve ser entre 2 e 120" }
}
```

Listagens são paginadas (`?page=&size=&sort=`) com envelope:

```json
{ "content": [ ... ], "page": 0, "size": 20, "totalElements": 134, "totalPages": 7 }
```

## Autenticação

### POST /auth/register → 201

```json
{ "name": "Maria Silva", "email": "maria@fazenda.com", "password": "Fazenda@2026" }
```
Resposta:
```json
{ "id": "16300e04-ba38-409f-8f05-9cd5a9f90dd8", "name": "Maria Silva", "email": "maria@fazenda.com" }
```
Erros: `409` e-mail já cadastrado, `400` validação.

### POST /auth/login → 200

```json
{ "email": "maria@fazenda.com", "password": "Fazenda@2026" }
```
Resposta:
```json
{
  "accessToken": "eyJhbGciOi...",
  "refreshToken": "5dBRC4xWaLpg...",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": { "id": "16300e04-...", "name": "Maria Silva", "email": "maria@fazenda.com" }
}
```

### POST /auth/refresh → 200

```json
{ "refreshToken": "5dBRC4xWaLpg..." }
```
Retorna um novo par (o refresh anterior é revogado pela rotação). Reusar o antigo → `401`.

### POST /auth/logout → 204

```json
{ "refreshToken": "5dBRC4xWaLpg..." }
```

### GET /me → 200

```json
{ "id": "16300e04-...", "name": "Maria Silva", "email": "maria@fazenda.com" }
```

## Rovers (CRUD, anti-IDOR)

### GET /rovers → 200 (paginado, `?search=`)

Cada item: `id, name, type, status, baseStationId, lastAccuracyCm, lastSessionAt`.

### POST /rovers → 201

```json
{ "name": "Drone Mapper 02", "type": "DRONE", "baseStationId": "a0000000-...-00b1" }
```
Resposta (igual a `GET /rovers/{id}`):
```json
{
  "id": "21d356d6-...",
  "name": "Drone Mapper 02",
  "type": "DRONE",
  "status": "IDLE",
  "baseStation": { "id": "a0000000-...-00b1", "code": "BRAZ", "name": "Brasília IGS Station",
                   "latitude": -15.9475, "longitude": -47.8779, "distanceKm": 12.4 },
  "lastAccuracyCm": 1.8,
  "createdAt": "2026-05-26T10:00:00Z"
}
```
`type`: `AGRICULTURAL | DRONE | AUTONOMOUS_VEHICLE | SURVEY`. `status`: `ACTIVE | IDLE | OFFLINE`.

### GET/PUT/DELETE /rovers/{id}

Detalhe (200), atualização (200) e remoção (204). Recurso de outro usuário → **404** (anti-IDOR).

## Estações-base

- `GET /base-stations` → lista (`?lat=&lon=` ordena por proximidade).
- `GET /base-stations/{id}` → detalhe + `lastProductUpdate`.

## Sessões de correção

### POST /rovers/{id}/sessions → 201

Corpo opcional (posição aproximada):
```json
{ "latitude": -15.95, "longitude": -47.88 }
```
Resposta:
```json
{
  "id": "3ccbb618-...",
  "roverId": "2317501b-...",
  "baseStationId": "a0000000-...-00b1",
  "baseStationCode": "BRAZ",
  "constellation": "GPS+GALILEO",
  "fixStatus": "FIX",
  "horizontalAccuracyCm": 1.8,
  "verticalAccuracyCm": 3.2,
  "satellitesUsed": 14,
  "correctionSource": "IGS_RAPID",
  "startedAt": "2026-05-26T14:03:11Z"
}
```
`fixStatus`: `FIX (cm) | FLOAT (dm) | SINGLE (m)`. `correctionSource`:
`IGS_FINAL | IGS_RAPID | IGS_ULTRA | BROADCAST`. **409** se a estação ainda não tiver produto GNSS.

- `GET /sessions` → histórico (`?roverId=&from=&to=`, paginado).
- `GET /sessions/{id}` → status de uma sessão (útil em polling).

## Ocorrências (GPS + câmera)

### POST /occurrences → 201 (multipart/form-data)

- parte `data` (application/json):
```json
{ "roverId": "2317501b-...", "type": "SIGNAL_LOSS", "description": "Perda de fix",
  "latitude": -15.9512, "longitude": -47.8801 }
```
- parte `photo`: imagem JPEG/PNG, máx 5 MB (validada por magic bytes).

Exemplo com cURL:
```bash
curl -X POST http://localhost:8080/api/v1/occurrences \
  -H "Authorization: Bearer $TOKEN" \
  -F 'data={"roverId":"...","type":"SIGNAL_LOSS","description":"teste","latitude":-15.9,"longitude":-47.9};type=application/json' \
  -F 'photo=@foto.png;type=image/png'
```
Resposta inclui `photoUrl` (`/occurrences/{id}/photo`). `type`:
`SIGNAL_LOSS | DRIFT | OBSTRUCTION | OTHER`.

- `GET /occurrences` → histórico (`?roverId=&type=`, paginado).
- `GET /occurrences/{id}/photo` → serve a foto com `Content-Disposition: attachment`.

## Dashboard

### GET /dashboard → 200

```json
{
  "activeRovers": 3, "totalRovers": 5, "onlineBaseStations": 2,
  "lastAccuracyCm": 1.8, "lastSessionAt": "2026-05-26T13:40:00Z", "recentOccurrences": 1
}
```

## Administração (papel ADMIN)

- `POST /admin/base-stations` → cadastra estação (201). Usuário comum → **403**.
- `POST /admin/gnss/ingest` → dispara a ingestão de produtos GNSS sob demanda.

## Códigos de status

`200/201/204` sucesso; `400` validação; `401` sem token/credenciais inválidas; `403` sem permissão;
`404` não encontrado/de outro usuário; `409` conflito (e-mail duplicado, produto GNSS indisponível);
`429` rate limit; `500` erro interno.
