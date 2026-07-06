# Guia de Deployment Seguro — STCSM

Complementa o [SECURITY.md](doc/cibersecurity/SECURITY.md). Cobre TLS/HTTPS e gestão de segredos para
um deployment real (para lá do protótipo com simuladores).

## 1. Gestão de segredos

Em desenvolvimento, `docker-compose up` funciona sem configuração (usa defaults
embutidos). Em produção, **nunca** usar os defaults:

1. Copiar `.env.example` para `.env` (já está no `.gitignore`).
2. Gerar segredos fortes e distintos por ambiente:
   ```bash
   openssl rand -hex 64   # JWT_SECRET
   openssl rand -hex 64   # HMAC_SECRET
   ```
3. Definir `SPRING_PROFILES_ACTIVE=prod` no `.env`. Com o perfil `prod`, se algum
   segredo (JWT/HMAC/Jasypt) ainda for o default, o **arranque falha** (fail-fast em
   `SecuritySecretsChecker`).
4. O `docker-compose.yml` lê estes valores de `${VAR}`; o mesmo `HMAC_SECRET` é
   partilhado com o `gate` e o `cabinet` para as assinaturas baterem certo.

Para maior robustez, usar **Docker secrets** (Swarm) ou um gestor externo (Vault,
AWS Secrets Manager) em vez do ficheiro `.env`.

## 2. TLS/HTTPS (terminação no reverse-proxy)

A abordagem recomendada é **terminar o TLS num reverse-proxy** (nginx/Traefik/Caddy)
à frente do backend e do frontend, em vez de configurar TLS na JVM. Vantagens:
renovação de certificados (Let's Encrypt) e HTTP/2 fora da aplicação.

- O backend já está **proxy-aware** (`server.forward-headers-strategy=framework`):
  respeita o cabeçalho `X-Forwarded-Proto` do proxy, pelo que HSTS e a deteção de
  esquema HTTPS funcionam corretamente atrás do proxy.
- Exemplo de configuração em [app/BACKEND/toolmanager/deploy/nginx.conf.example](app/BACKEND/toolmanager/deploy/nginx.conf.example).

### Atributos do cookie do JWT
São configuráveis por ambiente:

| Cenário | `COOKIE_SECURE` | `COOKIE_SAME_SITE` |
|---|---|---|
| Dev (localhost) | `true` | `Lax` |
| Prod, frontend e API no **mesmo domínio** (recomendado) | `true` | `Lax` |
| Prod, frontend e API em **domínios diferentes** | `true` | `None` |

`SameSite=None` **exige** `Secure` e, portanto, HTTPS. Servir frontend e API sob o
mesmo domínio (ex. `app.exemplo.pt` e `app.exemplo.pt/api`) permite `Lax`, que é mais
seguro. Definir `ALLOWED_ORIGINS` para a(s) origem(ns) reais do frontend.

## 3. Checklist de produção

- [ ] `.env` preenchido com segredos fortes; `SPRING_PROFILES_ACTIVE=prod`.
- [ ] TLS ativo no reverse-proxy; todo o tráfego HTTP redirecionado para HTTPS.
- [ ] `ALLOWED_ORIGINS` e atributos do cookie ajustados ao domínio real.
- [ ] Portas da BD (5432) e dos simuladores (5000/5001) **não** expostas publicamente.
- [ ] Segredo HMAC próprio por armário aprovisionado (ver SECURITY.md §2).
- [ ] `mvn org.owasp:dependency-check-maven:check` sem CVEs críticos.
- [ ] Backups regulares da BD + verificação de integridade no arranque a passar.
