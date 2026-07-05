# mTLS opcional — hardware ↔ backend

Autenticação **mútua** por TLS para os endpoints de hardware (`/cabinets/**`),
reforçando o HMAC com uma segunda camada: o cliente (armário/cancela) prova a sua
identidade com um certificado emitido por uma CA privada, e o nginx rejeita quem
não o apresente. Defesa em profundidade (OWASP ASVS V9; NIST SP 800-52).

> **Opt-in.** Está **desligado por defeito** para não quebrar o arranque em
> desenvolvimento. O HMAC continua a ser o controlo primário; ative o mTLS apenas
> quando tiver a PKI distribuída pelos dispositivos.

## 1. Gerar a CA e os certificados (dev)

```bash
./deploy/mtls/generate-mtls-certs.sh
```

Produz, em `deploy/mtls/` (git-ignorado):
- `ca.crt` / `ca.key` — Autoridade Certificadora privada.
- `client.crt` / `client.key` — certificado de cliente para os simuladores.

## 2. Ativar no nginx

Descomentar o bloco mTLS em [`deploy/nginx.conf.example`](../nginx.conf.example)
(`ssl_client_certificate`, `ssl_verify_client optional`, e o `if ($ssl_client_verify
!= SUCCESS)` em `location /cabinets/`).

## 3. Apresentar o certificado no simulador do armário

O `cabinet.py` faz chamadas de saída ao backend. Para apresentar o certificado de
cliente, o `requests` aceita o parâmetro `cert=`. Se ativar o mTLS, configure as
chamadas do simulador com o par certificado/chave (a `cancela` não faz chamadas de
saída ao backend, por isso não precisa de certificado de cliente):

```python
CLIENT_CERT = (os.getenv("STCSM_CLIENT_CERT"), os.getenv("STCSM_CLIENT_KEY"))
# ... requests.post(url, json=..., headers=..., cert=CLIENT_CERT if all(CLIENT_CERT) else None)
```

Sem estas variáveis, o simulador funciona normalmente (HMAC apenas) — o mTLS é
opcional e não altera o comportamento por defeito.

## 4. Produção
Emitir os certificados de cliente por dispositivo (um por armário/cancela),
distribuir de forma segura, e revogar via CRL/OCSP quando um dispositivo é
descomissionado. Guardar `ca.key` offline / num HSM.
