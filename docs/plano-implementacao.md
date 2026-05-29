# Plano de implementação por fases

Cada fase é executável e verificável. Marcação do estado atual: todas concluídas.

| Fase | Escopo | Critério de aceite | Estado |
|---|---|---|---|
| 0. Bootstrap | `pom.xml`, app sobe, H2 + Flyway (V1/V2), Swagger, Actuator, `GlobalExceptionHandler`, `.env.example` | App sobe em H2; Swagger e `/actuator/health` acessíveis; migrações aplicadas; erros no formato do contrato | ✅ |
| 1. Auth e RBAC | `User`, `RefreshToken`, JWT (access + refresh rotativo), `SecurityConfig`, rate limit, papéis, validação do `JWT_SECRET` | register/login/refresh/logout funcionam; `/me` exige token; refresh antigo é invalidado; segredo fraco impede o boot | ✅ |
| 2. Domínio | `BaseStation`, `Rover` (CRUD anti-IDOR), seed das estações IGS | CRUD completo de rover; recurso de outro usuário retorna 404; estações listadas e ordenadas por proximidade | ✅ |
| 3. Correção (REST + SOAP + POO) | `CorrectionSession`, estratégias polimórficas, `POST /rovers/{id}/sessions`, Web Service SOAP contract-first | Sessão calculada e persistida; REST e SOAP compartilham o `CorrectionService`; WSDL acessível e válido | ✅ |
| 4. Ocorrências | `Occurrence`, upload multipart seguro (magic bytes), `GET /occurrences`, `GET /dashboard` | Upload aceita imagem válida e rejeita conteúdo forjado (400); foto servida com `attachment`; dashboard correto | ✅ |
| 5. Integração externa NASA | Cliente de clima espacial, influência na acurácia, ingestor `@Scheduled`, regra do 409 | Kp da NASA altera a acurácia; sem produto na estação retorna 409; fallback gracioso quando a NASA falha | ✅ |
| 6. Cybersecurity | Auditoria, sanitização, headers, CORS restrito, logs JSON com masking e `correlationId`, RBAC admin | Eventos críticos auditados; headers presentes; USER em rota de admin recebe 403 | ✅ |
| 7. Diferenciais | Docker e compose, testes REST e SOAP, observabilidade, deploy | `mvn test` verde (23 testes); imagem Docker sobe a app; Actuator expõe health/metrics | ✅ |
| 8. Documentação | Arquitetura (Mermaid), docs REST e SOAP, banco, threat model, plano, README, CHANGELOG | Documentação completa e consistente com o código | ✅ |

## Verificação rápida (smoke test)

```bash
export JWT_SECRET="$(openssl rand -base64 64 | tr -d '\n')"
mvn spring-boot:run &
# login
TOKEN=$(curl -s -X POST localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"operador@centimeterx.com","password":"Centimeter@2026"}' | jq -r .accessToken)
# rovers, sessão e dashboard
curl -s localhost:8080/api/v1/rovers -H "Authorization: Bearer $TOKEN" | jq .totalElements
curl -s localhost:8080/api/v1/dashboard -H "Authorization: Bearer $TOKEN" | jq .
# WSDL
curl -s localhost:8080/ws/centimeter.wsdl | head -5
```
