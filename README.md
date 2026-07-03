# Sistema de Gestão Central para Smart Tool Cabinets
### LEIM-STC-SM-Projeto-18

O risco de Foreign Object Debris (FOD) na manutenção aeronáutica impõe a necessidade de um rastreio exato e determinístico do inventário de ferramentas. Este projeto propõe o desenvolvimento de um Sistema de Gestão Central para Smart Tool Cabinets. A topologia adotada concilia as exigências normativas do domínio aeronáutico com a resiliência, isolamento e escalabilidade intrínsecas aos sistemas distribuídos industriais.

O projeto está dividido em três componentes principais localizados na pasta `app/`:
- **Backend** (`app/BACKEND/toolmanager`): API REST em Java (Spring Boot 4) com PostgreSQL.
- **Frontend** (`app/FRONTEND/client`): Interface de gestão Web em React + Vite.
- **Simuladores** (`app/SIMULATOR`):
  - **Cabinet** (`app/SIMULATOR/CABINET/cabinet.pyw`): Aplicação Desktop em Python (Tkinter) que simula as ações físicas de um armário.
  - **Gate** (`app/SIMULATOR/GATE/gate.py`): Serviço em Python (Flask) que simula uma cancela de segurança com cache offline.

---

## Como Correr — Docker (Recomendado)

Não é necessário instalar bases de dados ou linguagens de programação no computador anfitrião.

**Pré-requisito:** [Docker Desktop](https://www.docker.com/products/docker-desktop/)

```bash
docker-compose up --build
```

O Docker instancia o PostgreSQL, compila o Backend via *multi-stage build* (Maven + JRE), e sobe todos os serviços. Quando o terminal mostrar que o *toolmanager* arrancou na porta `8080`, o sistema está pronto.

> O `docker-compose.yml` inclui os simuladores por isolamento estrito, mas como o Cabinet usa Tkinter (GUI nativa), **recomenda-se correr o Cabinet localmente** (ver secção abaixo).

---

## Credenciais de Acesso

O Backend cria automaticamente a conta de administrador na primeira inicialização. As credenciais não são repostas em arranques subsequentes.

| Utilizador | Palavra-passe | Papel |
|---|---|---|
| `carlos.melo@tap.pt` | `password123` | ADMIN |

As restantes contas de demonstração (inseridas via `app/seed_data.sql`) são inicializadas com a mesma palavra-passe `password123`.

| Utilizador | Papel |
|---|---|
| `ana.silva@tap.pt` | TECHNICIAN |
| `bruno.costa@tap.pt` | TECHNICIAN |
| `diana.ferreira@tap.pt` | TECHNICIAN |
| `carlos.mendes@tap.pt` | SUPERVISOR |

### Perfis e permissões

| Papel | Capacidades |
|---|---|
| **TECHNICIAN** | Leitura de ferramentas, armários, turnos, funcionários e alertas. Registo de eventos de armário (abertura/fecho). |
| **SUPERVISOR** | Tudo do Technician, mais criação/edição/eliminação de ferramentas, armários e turnos. Bloqueio/desbloqueio de armários e relatórios de clearance. |
| **ADMIN** | Controlo total, incluindo gestão de contas de funcionários. |

---

## Como Correr — Modo de Desenvolvimento

**Pré-requisitos:** Java JDK 17+, Node.js, Python 3.11+, PostgreSQL 13+ com pgAdmin.

### 1. Base de Dados (PostgreSQL)
1. Instale o PostgreSQL 13+ e o pgAdmin.
2. Crie uma base de dados vazia chamada `tool_management`.
3. Defina a password do utilizador `postgres` e configure-a em `app/BACKEND/toolmanager/env.properties` (`DB_PASSWORD=...`, ver `env.properties.example`). Nunca guarde a password real em ficheiros versionados.

### 2. Consola de Desenvolvimento (Recomendado)

Execute `STCDevConsole.pyw` na raiz do projeto:

```bash
python STCDevConsole.pyw
```

A consola centraliza o arranque e monitorização de todos os serviços numa única janela:

- **Base de Dados** — verifica a conectividade ao PostgreSQL na porta `5432`, tenta iniciar o serviço Windows automaticamente, e abre o pgAdmin se disponível.
- **Start All** — arranca o Backend, Frontend e Cabinet Simulator em simultâneo.
- **Stop All** — termina todos os serviços em execução.
- **Clean Vite Cache** — limpa a cache de build do Frontend.
- **Clear Cabinet Queue** — remove o registo de envios pendentes do Cabinet Simulator.

Os serviços também podem ser iniciados e parados individualmente. O Gate Simulator é iniciado manualmente quando necessário.

A Swagger UI fica disponível em `http://localhost:8080/swagger-ui/index.html` após o Backend arrancar.

### 3. Dados de Demonstração (Opcional)
Para popular a base de dados com armários, ferramentas, funcionários e turnos de exemplo, execute o script `app/seed_data.sql` no pgAdmin ou via `psql` contra a base de dados `tool_management`.

### 4. Instalação de Dependências (Primeira Execução)

Antes de usar a consola pela primeira vez, instale as dependências de cada serviço:

```bash
cd app/FRONTEND/client && npm install
cd app/SIMULATOR/CABINET && pip install requests flask
cd app/SIMULATOR/GATE && pip install flask
```