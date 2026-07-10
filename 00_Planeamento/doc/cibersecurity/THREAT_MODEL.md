# Modelo de Ameaças — STCSM (STRIDE)

Modelo de ameaças do *Smart Tool Cabinet Management System*, seguindo a metodologia
**STRIDE** (Microsoft) sobre um **Data Flow Diagram (DFD)**. Complementa o
[SECURITY.md](SECURITY.md) (controlos implementados) com a análise de *porquê* cada
controlo existe. Contexto: oficina de manutenção aeronáutica — a integridade e a
rastreabilidade do inventário de ferramentas são críticas para a segurança (FOD).

## 1. Ativos e atores

| Ativo | Porque importa |
|---|---|
| Registo de posse de ferramentas (loans) | Uma ferramenta esquecida numa aeronave (FOD) é um risco de segurança de voo |
| Event store + audit log | Fonte de verdade e prova forense; adulteração destrói a rastreabilidade |
| Credenciais e segredos (JWT, HMAC, chave RSA) | Comprometem autenticação e a evidência anti-adulteração |
| Autorização de saída (cancela) | Impede a saída de um técnico com ferramentas por devolver |

Atores: **Técnico**, **Supervisor**, **Admin** (utilizadores); **Armário** e **Cancela**
(hardware/simuladores); **Atacante externo** e **insider malicioso**.

## 2. Data Flow Diagram

```mermaid
flowchart LR
  subgraph Browser["SPA (React)"]
    U[Utilizador]
  end
  subgraph Edge["nginx TLS"]
  end
  subgraph Backend["Spring Boot API"]
    API[Controllers + Security filters]
    CQRS[(Event store / Projeções)]
    AUD[(Audit log + Snapshots RSA)]
  end
  subgraph HW["Hardware / Simuladores"]
    CAB[Armário]
    GATE[Cancela]
  end
  DB[(PostgreSQL)]
  WORM[[WORM anchor log]]

  U -- HTTPS + cookie JWT --> Edge --> API
  CAB -- HTTP + HMAC --> API
  API -- webhook HMAC --> GATE
  GATE -- scan RFID --> GATE
  API --> CQRS --> DB
  API --> AUD --> DB
  AUD --> WORM
```

**Trust boundaries:** (1) Browser↔Edge, (2) Edge↔Backend, (3) Hardware↔Backend,
(4) Backend↔BD, (5) Backend↔WORM externo.

## 3. Análise STRIDE por elemento

### 3.1 Fluxo Utilizador → API (autenticação/sessão)
| STRIDE | Ameaça | Mitigação (no projeto) |
|---|---|---|
| **S**poofing | Roubo de sessão / login por força bruta | JWT assinado; rate limiting por IP+username (`AuthController`); BCrypt(12); HIBP breach check (`PasswordBreachService`) |
| **T**ampering | Alterar pedidos / CSRF | TLS; `SameSite=Strict` + header CSRF (`CsrfHeaderFilter`); validação de DTOs |
| **R**epudiation | Negar ter feito uma ação | Audit log encadeado por hash (`AuditService`) |
| **I**nformation disclosure | Roubo de token via XSS; leak de erros | Cookie `HttpOnly`+`Secure`; CSP; `/auth` não expõe stack traces (prod) |
| **D**enial of service | Flood de login/endpoints | Rate limiting (login, `/cabinets`, `/admin` via `RateLimitFilter`) |
| **E**levation of privilege | Técnico a agir como Admin | RBAC `@PreAuthorize`; 403 correto (`GlobalExceptionHandler`); técnico só abre armário em turno ativo |

### 3.2 Fluxo Hardware (Armário/Cancela) → API
| STRIDE | Ameaça | Mitigação |
|---|---|---|
| **S**poofing | Dispositivo falso a injetar eventos | HMAC-SHA256 por dispositivo + fallback (`HmacSecurityFilter`) |
| **T**ampering / **R**eplay | Reenvio de um evento capturado | `timestamp+nonce` assinados; nonce de uso único + janela ±5 min |
| **I**nformation disclosure | Interceção do tráfego | TLS; **mTLS opcional** para os endpoints de hardware (`app/BACKEND/toolmanager/deploy/mtls`) |
| **D**oS | Flood de heartbeats/eventos | Rate limiting por IP em `/cabinets` |
| **E**oP | Endpoint de hardware a chamar API privilegiada | HMAC concede apenas `ROLE_TECHNICIAN`; não dá acesso admin |

### 3.3 Integridade de dados (Backend ↔ BD ↔ WORM)
| STRIDE | Ameaça | Mitigação |
|---|---|---|
| **T**ampering | Insider reescreve eventos/loans na BD | Event store hash-chained; snapshots **assinados RSA-2048**; audit log tamper-evident |
| **R**epudiation | Reescrever histórico + regenerar baseline | **Âncoras WORM externas assinadas** (`WormAuditService`): não regeneráveis sem a chave privada offline; cross-check com a BD deteta rollback/rewrite |
| **I**nformation disclosure | Leak da BD (passwords) | Passwords só em hash BCrypt; segredos fora da BD; Jasypt para propriedades sensíveis |
| **E**oP | Escrita direta na BD | Verificação de integridade no arranque; chave privada fora da BD (gitignored/KMS) |

## 4. Riscos residuais aceites (âmbito académico)
- **MFA/2FA** não implementada (fora de âmbito por decisão) — mitigado parcialmente por rate limiting + política de password + HIBP.
- **mTLS** e **HSM/KMS** disponíveis como *opt-in*/documentados, não ativos por defeito em dev.
- CSP mantém `style-src 'unsafe-inline'` porque a UI usa *inline styles* do React; mitigado por `object-src 'none'`, `base-uri`, `form-action`, `frame-ancestors`.
- Password da BD de dev (`STCSM26`) permanece em *commits* antigos do histórico — recomenda-se rotação do valor real (o histórico não é reescrito por ser dev local).

## 5. Mapeamento a frameworks
STRIDE ↔ **OWASP Top-10** (A01 Broken Access Control, A02 Cryptographic Failures,
A05 Security Misconfiguration, A07 Identification & Authentication, A08 Data Integrity),
**OWASP ASVS L2**, **ISO/IEC 27001 A.9/A.10/A.12.4**, **NIST SP 800-63B / 800-92 / 800-57**.
Ver a tabela de cobertura em [SECURITY.md §8](SECURITY.md).
