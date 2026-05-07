# Sistema de Gestão Central para Smart Tool Cabinets
### LEIM-STC-SM-Projeto-18

O risco de Foreign Object Debris (FOD) na manutenção aeronáutica impõe a necessidade de um rastreio exato e determinístico do inventário de ferramentas. Este projeto propõe o desenvolvimento de um Sistema de Gestão Central para Smart Tool Cabinets. topologia adotada concilia as exigências normativas do domínio aeronáutico com a resiliência, isolamento e escalabilidade intrínsecas aos sistemas distribuídos industriais.

O projeto está dividido em três componentes principais localizados na pasta `app/`:
- **Backend (`app/BACKEND/toolmanager`)**: API REST desenvolvida em Java (Spring Boot) e PostgreSQL.
- **Frontend (`app/FRONTEND/client`)**: Interface de gestão Web desenvolvida em React (Vite).
- **Simulador (`app/SIMULADOR/cabinet_simulator.py`)**: Aplicação Desktop em Python (Tkinter) que simula as ações físicas e um armário.

---

## Pré-requisitos e *Downloads*

Antes de iniciar, certifique-se de que tem o seguinte software instalado:

1. **PostgreSQL + pgAdmin** (Versão 18.3 recomendada)
   - [Página de Download](https://www.enterprisedb.com/downloads/postgres-postgresql-downloads)
   - *Nota:* A instalação não requer passos complexos, basta seguir o assistente ("Next").

2. **Node.js** (Versão 24.14.0 LTS recomendada)
   - [Página de Download](https://nodejs.org/en/download)
   - *Nota:* Durante a instalação, recomenda-se marcar a opção para descarregar automaticamente dependências necessárias.

3. **Python 3.x**
   - Necessário para correr o simulador do armário.

4. **Java JDK 17+** (Recomendado para correr o Backend em Spring Boot).

---

## Manual de Instruções

Siga os passos abaixo na ordem apresentada para arrancar com todo o ecossistema.

### 1. Base de Dados (PostgreSQL)
1. Durante a instalação do PostgreSQL, quando lhe for solicitada a *password* para o superuser (`postgres`), insira: `STCSM26`.
2. Após a instalação, abra o **pgAdmin**.
3. No painel lateral, expanda *Servers* -> *PostgreSQL*.
4. Clique com o botão direito em **Databases** -> *Create* -> *Database...*
5. Crie uma nova base de dados chamada exatamente: `tool_management`.

### 2. Backend (API Spring Boot)
1. Abra o projeto contido em `app/BACKEND/toolmanager` na sua IDE de preferência (ex: IntelliJ IDEA, Eclipse) ou utilize o terminal.
2. Certifique-se de que as dependências do Maven são descarregadas.
3. Corra a aplicação (`ToolmanagerApplication.java`). A API ficará disponível em `http://localhost:8080`.

### 3. Frontend (Painel React)
1. No explorador de ficheiros, navegue até à pasta `app/FRONTEND/client`.
2. Clique com o botão direito do rato e abra um terminal nessa pasta.
3. *(Apenas Windows)* Caso tenha problemas de permissões ao correr scripts, execute este comando numa janela de PowerShell como Administrador:
   ```powershell
   Set-ExecutionPolicy -Scope CurrentUser -ExecutionPolicy RemoteSigned
   ```
4. Instale as dependências do projeto com o comando:
   ```bash
   npm install
   ```
5. Inicie o servidor de desenvolvimento com:
   ```bash
   npm run dev
   ```
6. O terminal indicará o link (geralmente `http://localhost:5173/`) onde poderá aceder ao frontend.

### 4. Simulador do Armário (Python)
1. Abra um terminal na pasta `app/SIMULADOR`.
2. Instale a biblioteca `requests` necessária para a comunicação HTTP com a API:
   ```bash
   pip install requests
   ```
3. Execute o simulador:
   ```bash
   python cabinet_simulator.py
   ```
4. A interface gráfica do simulador irá abrir. Certifique-se de que o Backend (passo 2) está a correr para que o simulador consiga carregar os dados (Técnicos, Ferramentas e Armários) da base de dados e consiga enviar os eventos.
