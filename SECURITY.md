# Modelo de Segurança — STCSM (Smart Tool Cabinet Management)

Este documento descreve os controlos de segurança implementados no sistema e os
procedimentos operacionais associados, com destaque para a **integridade da base
de dados** e a **rastreabilidade forense**, requisitos centrais para uma oficina
de manutenção de sistemas críticos.

## 1. Autenticação e autorização

- **JWT stateless** emitido no login, transportado num **cookie `HttpOnly`,
  `Secure`, `SameSite`** (não acessível a JavaScript → mitiga roubo de token via XSS).
  O filtro aceita também `Authorization: Bearer` como alternativa para
  scripts/simuladores.
- **Revogação de tokens**: cada JWT tem um `jti` único; o logout revoga o token
  numa denylist persistida (`revoked_token`), verificada em todos os filtros
  (HTTP e WebSocket). Entradas expiradas são purgadas automaticamente a cada hora.
- **RBAC** com três perfis (`TECHNICIAN`, `SUPERVISOR`, `ADMIN`) aplicado via
  `@PreAuthorize` ao nível de método/controlador.
- **BCrypt** (work factor 12) para hashing de passwords.
- Contas criadas via API recebem **password temporária aleatória** (`SecureRandom`,
  20 caracteres), devolvida uma única vez no header `X-Temporary-Password`.
- Definição manual de password sujeita a **política mínima** (≥ 12 caracteres,
  pelo menos uma letra e um dígito).
- **Rate limiting** no login por IP **e** por username (Bucket4j), com registo das
  falhas no audit log.

## 2. Comunicação armário/gate ↔ backend (HMAC)

- Todos os pedidos de hardware são assinados com **HMAC-SHA256** sobre
  `timestamp + nonce + body`, com proteção **anti-replay** (nonce de uso único com
  cache de 5 min + janela temporal de ±5 min).
- **Segredo por dispositivo**: cada `Cabinet` pode ter o seu `hmacSecret` próprio
  (gerado no aprovisionamento). O filtro tenta o segredo do dispositivo e só recorre
  ao segredo global partilhado como fallback — elimina o ponto único de falha.
- O `gate` usa um segredo dedicado (`GATE_HMAC_SECRET`), desacoplado do dos armários.

## 3. Cabeçalhos e transporte

- CSP, HSTS, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`,
  `Referrer-Policy: strict-origin-when-cross-origin`.
- **CORS** e origens WebSocket configuráveis por ambiente
  (`stcsm.security.allowed-origins`), sem valores hardcoded fora de dev.

## 4. Gestão de segredos

- Em desenvolvimento existem defaults para facilitar o arranque
  (`docker-compose up` sem configuração). No arranque, se os segredos JWT/HMAC/Jasypt
  ainda forem os defaults, é emitido um **aviso** visível; com o profile `prod` ativo
  o arranque **falha** (fail-fast).
- `env.properties` está no `.gitignore` e **nunca** foi commitado; usar
  `env.properties.example` como modelo. Passwords sensíveis são cifradas com **Jasypt**.
- Gerar segredos por ambiente: `openssl rand -hex 64` para `JWT_SECRET` e `HMAC_SECRET`.

## 5. Integridade da base de dados (tamper-evidence)

O sistema é **event-sourced**: o `domain_event` (event store) é a fonte de verdade;
as restantes tabelas são projeções reconstruíveis. A integridade é garantida por dois
mecanismos complementares:

### 5.1. Hash-chain do event store com snapshots assinados
`DatabaseIntegrityService` calcula um **hash SHA-256 encadeado** sobre todos os
eventos por ordem de inserção (cada passo inclui o hash anterior, estilo blockchain).
Na verificação é gravado um **snapshot** (`integrity_snapshot`) com a contagem de
eventos, id do último evento, hash e timestamp — **assinado com RSA-2048
(SHA256withRSA)**. A chave privada vive fora da base de dados
(`integrity-keys.properties`, excluído do git, ou injetada por configuração), pelo
que um atacante com acesso de escrita à BD **não consegue** reescrever eventos e
regenerar um snapshot válido: a assinatura do snapshot é verificada antes de o
snapshot ser usado como referência. Chave pública consultável em
`GET /admin/integrity/public-key`.

### 5.2. Audit log tamper-evident
Cada entrada de `security_audit_log` guarda `previousHash` e `entryHash`
(`entryHash = SHA256(previousHash + campos da entrada)`). Qualquer **alteração ou
remoção** de uma linha quebra a cadeia e é detetável, sem depender de snapshot externo.

### 5.3. Verificação no arranque (cenário "a BD voltou")
No arranque da aplicação (`ApplicationRunner`), o sistema:
1. Recalcula o hash-chain dos eventos que existiam no último snapshot e compara —
   deteta alteração/remoção/injeção de eventos enquanto a BD esteve indisponível.
2. Percorre e valida toda a cadeia do audit log.

Se qualquer verificação falhar, é registado `SECURITY_FAILURE` no audit log e um
erro nos logs da aplicação. Um novo snapshot é gravado a cobrir o estado atual.

### 5.4. Âncoras WORM externas (write-once / append-only)
Os mecanismos 5.1 e 5.2 protegem contra um atacante com acesso de **leitura**. Um
atacante com acesso de **escrita** à BD poderia, em teoria, reescrever o histórico
e regenerar um snapshot baseline novo. Para fechar essa lacuna, o sistema exporta
periodicamente **âncoras assinadas** para um ficheiro **append-only** fora da BD
(`WormAuditService`, idealmente em armazenamento WORM/imutável). Cada âncora:
- regista a cabeça da cadeia de auditoria e do último snapshot de integridade;
- é **assinada com RSA-2048** (a mesma chave privada offline dos snapshots), pelo
  que não pode ser forjada sem a chave;
- **encadeia-se** ao hash da âncora anterior, tornando detetável qualquer truncagem
  ou edição do próprio ficheiro.

Na verificação, a última âncora é **cruzada com a BD ao vivo**: se a base tiver sido
revertida para antes, ou reescrita em/abaixo de um ponto ancorado, o hash de
auditoria deixa de coincidir e a adulteração é revelada — mesmo que o atacante
controle totalmente a BD. Uma âncora é gravada após cada verificação de integridade
(arranque e `POST /admin/integrity/verify`).

### 5.5. Endpoints (ADMIN)
- `POST /admin/integrity/verify` — verificação completa (event store + audit log) e nova âncora WORM.
- `GET  /admin/integrity/audit-log` — validação da cadeia de auditoria.
- `GET  /admin/integrity/status` — último snapshot registado.
- `GET  /admin/integrity/worm` — verificação do log WORM (assinaturas + cadeia + cross-check com a BD).
- `GET  /admin/integrity/public-key` — chave pública para validação externa das assinaturas.

## 6. Procedimento pós-recuperação da BD

1. Antes de reabrir o sistema aos utilizadores, arrancar o backend e verificar nos
   logs a mensagem **`Startup integrity verification passed`**.
2. Em caso de falha (`STARTUP INTEGRITY VERIFICATION FAILED`):
   - **Não confiar nos dados**; colocar o sistema em modo de leitura/manutenção.
   - Consultar `POST /admin/integrity/verify` para localizar o ponto de divergência
     (evento/entrada de auditoria afetada).
   - Restaurar a partir de um backup íntegro anterior ao incidente e reconstruir as
     projeções (`POST /admin/projections/rebuild`).
   - Preservar o `security_audit_log` para análise forense.

## 7. Dependências e testes

- **OWASP Dependency-Check** configurado no `pom.xml`
  (`mvn org.owasp:dependency-check-maven:check`, falha em CVSS ≥ 8).
- Testes de segurança automatizados: JWT, HMAC, validação de DTOs, `HashUtil`, a
  **cadeia de auditoria** (deteção de alteração e remoção de entradas) e as
  **âncoras WORM** (assinatura, cadeia, deteção de rewrite/rollback da BD).
- Os testes de integração usam uma base **H2 em memória** isolada
  (`@ActiveProfiles("test")`), nunca a PostgreSQL de produção.

## 8. Mapeamento a modelos de indústria

| Controlo implementado | Referência |
| --- | --- |
| JWT em cookie `HttpOnly`/`Secure`; RBAC; sessão *stateless* | OWASP ASVS V3 (Sessão), V4 (Acesso); OWASP Top-10 A01 |
| BCrypt(12); política de password; password temporária | OWASP ASVS V2.4; NIST SP 800-63B |
| Rate limiting no login (por IP e por username) | OWASP ASVS V2.2; Top-10 A07 |
| HMAC-SHA256 + nonce anti-replay + janela temporal | OWASP ASVS V9 (Comunicação); Top-10 A08 |
| CSP, HSTS, X-Frame-Options, nosniff, Referrer-Policy | OWASP ASVS V14.4; Top-10 A05 |
| Event sourcing + audit log hash-chained + snapshots RSA | ISO 27001 A.12.4; NIST SP 800-92; Top-10 A08 |
| **Âncoras WORM externas assinadas (§5.4)** | ISO 27001 A.12.4.2 (proteção da informação de log); NIST SP 800-92; SOC 2 CC7 |
| Gestão de segredos fora do código; fail-fast em `prod` | OWASP ASVS V6; Top-10 A05 |
| OWASP Dependency-Check no build | Top-10 A06 (componentes vulneráveis) |

## 9. Melhorias futuras (fora do âmbito atual)

- MFA (TOTP) para perfis ADMIN — NIST SP 800-63B AAL2 / OWASP ASVS V2.8.
- Rotação automática de segredos com múltiplas chaves ativas (key IDs).
- Proteção da chave privada de assinatura com HSM/KMS em produção.
- Réplica das âncoras WORM para armazenamento externo verdadeiramente imutável
  (object-lock/S3 WORM) e exportação periódica agendada.
