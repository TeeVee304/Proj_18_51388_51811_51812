# Sistema de Gestão Central para Smart Tool Cabinets
### LEIM-STC-SM-Projeto-18

O risco de Foreign Object Debris (FOD) na manutenção aeronáutica impõe a necessidade de um rastreio exato e determinístico do inventário de ferramentas. Este projeto propõe o desenvolvimento de um Sistema de Gestão Central para Smart Tool Cabinets. topologia adotada concilia as exigências normativas do domínio aeronáutico com a resiliência, isolamento e escalabilidade intrínsecas aos sistemas distribuídos industriais.

O projeto está dividido em três componentes principais localizados na pasta `app/`:
- **Backend (`app/BACKEND/toolmanager`)**: API REST desenvolvida em Java (Spring Boot) e PostgreSQL.
- **Frontend (`app/FRONTEND/client`)**: Interface de gestão Web desenvolvida em React (Vite).
- **Simulators (`app/SIMULATOR`)**: Contém os simuladores:
  - **Cabinet Simulator (`app/SIMULATOR/CABINET/cabinet_simulator.py`)**: Aplicação Desktop em Python (Tkinter) que simula as ações físicas de um armário.
  - **Gate Simulator (`app/SIMULATOR/GATE/gate_simulator.py`)**: Serviço em Python (Flask) que simula as ações físicas de uma cancela de segurança com cache offline.

## Como Correr o Projeto em Modo Docker - Recomendado (!)

Graças à contentorização (Docker), não é necessário instalar bases de dados ou linguagens de programação no computador anfitrião.

**Pré-requisitos:**
1. Instalar o **[Docker Desktop](https://www.docker.com/products/docker-desktop/)**.

**Passos:**
1. Abrir um terminal na raiz do projeto (onde se encontra o ficheiro `docker-compose.yml`).
2. Com o Docker Desktop aberto, executar o comando para construir e gerir todos os serviços:
   ```bash
   docker-compose up --build
   ```
3. O Docker fará o download do PostgreSQL, compilará o Backend Java (Spring Boot) isoladamente através de *multi-stage build* (Maven + JRE), e preparará as imagens.
4. Quando o terminal mostrar que o *toolmanager* arrancou na porta `8080`, a API central e a base de dados estão ativas e interligadas.

*(Nota: O ficheiro `docker-compose.yml` inclui a imagem do simulator para cumprimento estrito do isolamento. No entanto, como o simulator utiliza uma interface gráfica de Windows (Tkinter), recomendamos correr apenas o Simulator localmente na sua máquina para que consiga visualizar e interagir com os botões.).*

---

## Credenciais de Acesso (Painel Administrativo)

Após iniciar o Backend e o Frontend, utilize as seguintes credenciais para entrar no sistema:

- **Utilizador:** `admin`
- **Palavra-passe:** `admin123`

---

## Como Correr o Projeto em Modo de Desenvolvimento

Se preferir não usar Docker ou necessitar de alterar e depurar código nativamente, siga os passos clássicos de arranque:

### 1. Base de Dados (PostgreSQL)
1. Instale o PostgreSQL (13 ou superior) e o pgAdmin.
2. Durante a instalação, defina a password do `postgres` como: `STCSM26` (ou altere no ficheiro `application.properties` do Spring Boot).
3. Crie uma base de dados vazia chamada `tool_management`.

### 2. Backend (API Spring Boot)
1. Instale o Java JDK 17+.
2. Abra o projeto contido em `app/BACKEND/toolmanager` numa IDE (IntelliJ, Eclipse) ou use o terminal. Certifique-se de abrir a pasta que contém o ficheiro `pom.xml`.
3. Corra a aplicação (`ToolmanagerApplication.java`). A API ficará disponível em `http://localhost:8080`.

### 3. Frontend (Painel React)
1. Instale o Node.js.
2. Navegue até à pasta `app/FRONTEND/client`.
3. Instale as dependências com `npm install` e inicie o servidor com `npm run dev`.
4. O terminal indicará o link (geralmente `http://localhost:5173/`).

### 4. Simuladores (Python)

#### Simulador do Armário (Cabinet)
1. Instale o Python 3.11+.
2. Abra um terminal na pasta `app/SIMULATOR/CABINET`.
3. Instale as bibliotecas necessárias:
   ```bash
   pip install requests flask
   ```
4. Execute o simulator:
   ```bash
   python cabinet_simulator.py
   ```
5. A interface gráfica (Tkinter) irá abrir. O simulator ligar-se-á automaticamente ao Backend (porta `8080`) e suportará modo *Store-and-Forward* se perder a ligação.

#### Simulador da Cancela (Gate)
1. Instale o Python 3.11+.
2. Abra um terminal na pasta `app/SIMULATOR/GATE`.
3. Instale as bibliotecas necessárias:
   ```bash
   pip install flask
   ```
4. Execute o simulator da cancela:
   ```bash
   python gate_simulator.py
   ```
5. O serviço iniciará na porta `5001`.

---

## Mecanismos de Segurança e Resiliência Industrial

### 1. Controlo de Acesso por Turnos (TBAC)
Para garantir a segurança física das ferramentas e limitar o acesso apenas ao pessoal devidamente escalado:
- **Validação de Horários**: A abertura de armários (`/unlock`) é validada contra a escala de turnos (`shift_schedule`). Os técnicos apenas conseguem aceder aos armários se a hora atual do servidor corresponder ao seu turno atribuído.
- **Janela de Tolerância**: É aplicada uma tolerância estrita de **15 minutos** (tanto antes do início como após o fim do turno) para permitir a preparação ou arrumação de ferramentas.
- **Auditoria de Segurança**: Qualquer tentativa de acesso fora do horário de turno gera uma exceção de acesso negado (`AccessDeniedException` / HTTP 403) e é imediatamente registada no log de auditoria com a classificação `SECURITY_VIOLATION`.

### 2. Resiliência da Cancela de Saída (Offline & Fail-Secure)
A cancela de saída (`gate_simulator`) opera com requisitos críticos de disponibilidade e segurança industrial (FOD):
- **Sincronização em RAM**: Em modo online, a cancela mantém um mapa em memória virtual com as ferramentas pendentes de cada técnico.
- **Cache Local Persistente**: A cancela persiste snapshots de cache em disco (`gate_cache.json`) com metadados de tempo após cada atualização recebida do Backend.
- **Operação Offline (Cache Válido)**: Em caso de falha de ligação com a API do Backend, a cancela continua a operar usando o cache local. Se o cache tiver menos de **8 horas (CACHE_TTL_HOURS)**, a saída é autorizada apenas para técnicos com 0 ferramentas pendentes.
- **Modo Fail-Secure (Bloqueio Total)**: Se a rede estiver indisponível e a idade do cache exceder o limite de 8 horas (ou se o cache não existir), o sistema entra em modo de segurança máxima (`FAIL_SECURE`). Neste estado, **todas as saídas são bloqueadas incondicionalmente** e um erro HTTP 503 é retornado, sendo exigida a intervenção do supervisor.
