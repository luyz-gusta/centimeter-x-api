# Threat Model e Cybersecurity, Centimeter-X

Este documento atende ao briefing de Cybersecurity (Análise de Riscos e Ameaças, Arquitetura de
Segurança, Governança e Compliance, Plano de Resiliência) e mapeia os controles implementados no
código, além do STRIDE e do OWASP Top 10.

## 1. Análise de Riscos e Ameaças

### 1.1 Identificação de ativos

| Ativo | Sensibilidade | Onde |
|---|---|---|
| Credenciais (senhas) | Crítico | `users.password_hash` (BCrypt) |
| Tokens de sessão (refresh) | Crítico | `refresh_tokens.token_hash` (SHA-256) |
| Dados de localização (lat/lon de rovers, sessões e ocorrências) | Alto (LGPD) | `correction_sessions`, `occurrences` |
| Fotos de ocorrências | Médio | Object storage (referência no banco) |
| Catálogo de estações e produtos GNSS | Médio | `base_stations`, `gnss_products` |
| Trilha de auditoria | Médio | `audit_logs` |
| Segredos (JWT, chave da NASA) | Crítico | Variáveis de ambiente (nunca no git) |

### 1.2 Modelo de ameaças (vetores plausíveis)

1. **Interceptação de dados** (credenciais/posições em trânsito): mitigado por HTTPS/HSTS em
   produção e por nunca trafegar a senha em respostas.
2. **Acesso indevido entre usuários (IDOR)**: mitigado filtrando todo recurso pelo dono (retorno
   404 para recurso de terceiro) e RBAC para rotas de admin.
3. **Força bruta / abuso de autenticação e indisponibilidade (DoS leve)**: mitigado por rate
   limiting (Bucket4j) em `/auth/*` e limite global, mensagens de login genéricas e BCrypt custoso.
4. **Upload malicioso** (XSS via arquivo, content-type forjado): mitigado por validação de magic
   bytes, limite de 5 MB e `Content-Disposition: attachment`.
5. **Injeção/XSS em texto livre**: mitigado por JPA (consultas parametrizadas) e sanitização de
   `description`.

## 2. Arquitetura de Segurança (controles)

### 2.1 Controles de acesso

- Autenticação stateless por **JWT** (access ~15 min) + **refresh** longo, rotacionado a cada uso e
  revogável (logout). Princípio do menor privilégio via papéis **USER/ADMIN** (`@PreAuthorize`).
- Anti-IDOR: toda consulta por `{id}` é filtrada pelo dono (`...AndOwner`).

### 2.2 Proteção de dados

- Em repouso: senha em BCrypt (cost 12); refresh token só como hash SHA-256. Segredos fora do banco.
- Em trânsito: HTTPS/HSTS em produção. Dados de localização tratados como dado pessoal (LGPD).
- Não vazamento: respostas de erro sem stack trace; logs com masking de senha/token/`Authorization`.

### 2.3 Segurança da infraestrutura

- CORS restrito por ambiente (lista de origens, sem `*` em produção).
- Headers: `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy`, HSTS.
- Validação de boot: a aplicação não sobe se `JWT_SECRET` tiver menos de 64 caracteres.
- Monitoramento: logs estruturados (JSON) com `correlationId` e trilha de auditoria; Actuator para
  health/metrics. Em produção, um API Gateway centralizaria TLS, WAF e rate limit distribuído (Zero
  Trust na borda).

## 3. Governança e Compliance

### 3.1 ISO 27001 (gestão de riscos e segurança da informação)

- Gestão de acessos (A.9): RBAC e menor privilégio.
- Criptografia (A.10): BCrypt e hashing de tokens.
- Registro e monitoramento (A.12): `audit_logs` e logs com correlação.
- Segurança no desenvolvimento (A.14): validação de entrada, testes automatizados, migrações
  versionadas, segredos fora do código.

### 3.2 Privacidade (LGPD)

A solução processa **dados de localização**, considerados dados pessoais quando associáveis a um
titular. Princípios aplicados: minimização (só lat/lon necessários à correção), finalidade
(correção GNSS e suporte de campo), segurança (controles acima), e rastreabilidade (auditoria sem
PII sensível). A senha e os tokens nunca são expostos nem logados.

## 4. Plano de Resposta a Incidentes

1. **Detecção:** alerta a partir de logs (picos de `LOGIN_FAILURE`, rate limit excedido, erros 5xx)
   e métricas do Actuator/Prometheus.
2. **Contenção:** revogar refresh tokens comprometidos (`revoked_at`), bloquear IPs no gateway,
   rotacionar `JWT_SECRET` (invalida todos os access tokens emitidos).
3. **Erradicação:** corrigir a causa raiz (patch/migração), invalidar credenciais afetadas, revisar
   permissões.
4. **Recuperação:** reimplantar a partir de imagem confiável, restaurar dados de backup do banco,
   validar saúde via `/actuator/health` e testes de fumaça.
5. **Lições aprendidas:** registrar o incidente, atualizar este modelo de ameaças e os controles.

## 5. STRIDE

| Categoria | Ameaça | Mitigação |
|---|---|---|
| **S**poofing | Fingir-se de outro usuário | JWT assinado + issuer; senhas BCrypt. |
| **T**ampering | Alterar dados/recursos de terceiros | Anti-IDOR por dono; validação de entrada; JPA parametrizado. |
| **R**epudiation | Negar uma ação | Auditoria (`audit_logs`) com ator, correlação e timestamp. |
| **I**nformation disclosure | Vazar dados/segredos | Sem stack trace; masking de logs; segredos em env; 404 anti-enumeração. |
| **D**enial of service | Exaustão do serviço | Rate limit (Bucket4j); limites de corpo/upload; stateless escalável. |
| **E**levation of privilege | Escalar para admin | RBAC (`@PreAuthorize`); papel no token validado pelo filtro. |

## 6. OWASP Top 10 (2021)

| Risco | Tratamento |
|---|---|
| A01 Broken Access Control | Anti-IDOR (404), RBAC, filtro JWT. |
| A02 Cryptographic Failures | BCrypt, hash de refresh, HTTPS/HSTS, segredos em env. |
| A03 Injection | JPA/consultas parametrizadas; sanitização de texto livre. |
| A04 Insecure Design | Camadas, contratos (OpenAPI/WSDL), validação de boot do segredo. |
| A05 Security Misconfiguration | CORS restrito, headers de segurança, H2 console desabilitado. |
| A06 Vulnerable Components | Dependências gerenciadas pelo Spring Boot BOM (versões fixas). |
| A07 Auth Failures | Rate limit, login genérico, refresh rotacionado e revogável. |
| A08 Software/Data Integrity | Build reprodutível, migrações versionadas, imagem Docker. |
| A09 Logging/Monitoring Failures | Logs JSON com correlação, auditoria, Actuator. |
| A10 SSRF | Integração externa com URL fixa (NASA), timeout e fallback. |
