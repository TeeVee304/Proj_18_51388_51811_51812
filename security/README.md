# Verificação de segurança (DAST + procedimentos)

Procedimentos de teste dinâmico (DAST) e verificação manual, complementando os
controlos estáticos (SAST/SCA/secret-scan) do CI em `.github/workflows/security.yml`.

## DAST — OWASP ZAP baseline

O OWASP ZAP faz *scanning* dinâmico da aplicação **a correr** (o que o SAST não vê:
cabeçalhos em runtime, cookies, redireccionamentos, endpoints expostos).

1. Arrancar a stack (STCDevConsole → *Start stack*).
2. Correr:
   ```bash
   ./security/zap-baseline.sh http://localhost:8080
   ```
3. Abrir `security/reports/zap-report.html` e registar as descobertas + correções.

O baseline é **passivo** (não-destrutivo). Para um teste ativo completo, usar
`zap-full-scan.py` apenas contra um ambiente de teste dedicado, nunca produção.

## O que esperar (e já mitigado)
- **Cabeçalhos de segurança** — CSP, HSTS, X-Frame-Options, nosniff, Referrer-Policy
  são enviados pelo backend (`SecurityConfig`) e no edge (`deploy/nginx.conf.example`).
- **Cookies** — `HttpOnly`, `Secure`, `SameSite=Strict` no cookie de sessão.
- **CSRF** — header custom obrigatório em escritas por cookie (`CsrfHeaderFilter`).

## Checklist de release (segurança)
- [ ] CI verde (build+test, CodeQL, Dependency-Check, gitleaks).
- [ ] `POST /admin/integrity/verify` → `valid: true`; `GET /admin/integrity/worm` → íntegro.
- [ ] Arranque com `Startup integrity verification passed`.
- [ ] Segredos por ambiente (não defaults); `SPRING_PROFILES_ACTIVE=prod`.
- [ ] TLS ativo; `COOKIE_SECURE=true`.
- [ ] ZAP baseline sem *High/Medium* por rever.
