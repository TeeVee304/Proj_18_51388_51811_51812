# Proteção de Dados e Privacidade (RGPD / GDPR)

Este documento descreve as políticas, mecanismos arquiteturais e decisões de design implementadas no sistema **STCSM (Smart Tool Cabinet & Security Management)** para garantir a conformidade com o Regulamento Geral sobre a Proteção de Dados (RGPD).

O sistema gere informações sensíveis relativas aos técnicos de manutenção, aos seus acessos a cacifos inteligentes e aos registos de auditoria de segurança (Audit Log). 

---

## 1. Registo de Atividades de Tratamento (ROPA)

De acordo com o Artigo 30.º do RGPD, mapeamos os tratamentos de dados pessoais realizados pelo sistema:

| Categoria de Dados | Onde são guardados | Finalidade do Tratamento | Base Legal (Art. 6.º) |
| :--- | :--- | :--- | :--- |
| **Identificação Pessoal** (Nome, Apelido, Username/Email) | Tabela `employee` | Gestão de acessos à plataforma e cacifos; identificação visual no frontend. | **Execução de Contrato** e **Obrigação Legal** (Rastreabilidade na Aviação). |
| **Credenciais** (Password) | Tabela `employee` | Autenticação no sistema. | **Interesse Legítimo** (Segurança do sistema). |
| **Comportamento e IP** (Quem fez o quê, de onde, a que horas) | Tabela `security_audit_log` | Auditoria de segurança, deteção de anomalias (Intrusion Detection), auditoria forense. | **Interesse Legítimo** e **Obrigação Legal** (Normas EASA / Segurança Aérea). |

> **Nota sobre Dados Biométricos:**
> Versões preliminares do modelo contemplavam a utilização de biometria. Numa ótica de *Privacy by Design* e Minimização de Dados (Art. 5.º), essas tabelas foram removidas da arquitetura final, não ocorrendo processamento de dados de Categoria Especial (Art. 9.º).

---

## 2. Privacy by Design e Segurança (Art. 25.º e Art. 32.º)

Para proteger os dados pessoais contra acesso não autorizado, fugas de dados ou ameaças internas (Insiders), o sistema adota as seguintes medidas criptográficas avançadas:

### 2.1. Cifra de Palavras-Passe (Irreversível)
As passwords dos utilizadores nunca são guardadas. É utilizada a função de derivação de chaves **BCrypt** com *salt* dinâmico. O sistema valida credenciais mas tem um esquema "Zero-Knowledge" sobre as passwords reais.

### 2.2. Encriptação PII Transparente em Repouso (AES-GCM)
Dados de Identificação Pessoal (Nomes e Emails na tabela `employee`) e os dados de auditoria (Ator e Detalhes na tabela `security_audit_log`) estão **cifrados em repouso**. 
A aplicação Java utiliza o conversor `PiiAttributeConverter` que cifra e decifra automaticamente os dados no trânsito para a Base de Dados, utilizando **AES-GCM (Advanced Encryption Standard - Galois/Counter Mode)**.
* **Benefício:** Se um atacante extrair um backup físico da base de dados, todos os nomes e identidades aparecerão como lixo criptográfico codificado em Base64, sendo impossíveis de ler sem a `PII_ENCRYPTION_KEY` guardada em segurança nos servidores de aplicação.

---

## 3. O Direito ao Apagamento vs. Imutabilidade (Crypto-Shredding)

O RGPD concede o **"Direito ao Esquecimento"** (Art. 17.º), exigindo que dados pessoais possam ser apagados quando o trabalhador sai da empresa. No entanto, sistemas de aviação e o mecanismo de *WORM Audit Log* exigem **Rastreabilidade Imutável** (não se pode apagar ou alterar uma entrada sem quebrar a hash-chain e disparar o alarme de segurança `TAMPERING DETECTED`).

### Como resolvemos esta tensão arquitetural?
A implementação no STCSM prepara o terreno para a técnica de **Crypto-shredding (Destruição Criptográfica)**:
1. Uma vez que o nome do utilizador (`actor` e `details`) no log de segurança está cifrado com AES-GCM, o texto na base de dados é apenas um "ciphertext" ininteligível.
2. Para "apagar" o utilizador mantendo o log de auditoria intacto, o sistema elimina apenas a correlação física do trabalhador.
3. Como o *Audit Log* apenas guarda referências opacas, a cadeia criptográfica SHA-256 mantém-se perfeitamente válida e contínua, mas a identidade por trás daquela chave desaparece matematicamente para sempre.
4. Na tabela `employee`, aplicamos *Soft-Delete* (`deleted_at`) e encriptamos o registo inativo, anonimizando-o totalmente do ponto de vista do DBA.

---

## 4. Retenção de Dados e Limitação das Finalidades

* **Minimização:** O sistema recolhe apenas o Nome e Email do funcionário, delegando informações secundárias (moradas, NIFs, telefones) para o sistema central de Recursos Humanos (ERP externo).
* **Retenção:** Os *logs de auditoria de segurança* são mantidos pelo período imposto pelas normas de segurança da aviação (tipicamente 5 a 10 anos) no Event Store, pseudonimizados quando a conta é encerrada.
