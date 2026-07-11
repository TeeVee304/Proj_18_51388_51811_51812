======================================================
SISTEMA DE GESTAO CENTRAL PARA SMART TOOL CABINETS
LEIM-STC-SM-Projeto-18
======================================================

O risco de Foreign Object Debris (FOD) na manutenção aeronáutica impõe a 
necessidade de um rastreio rigoroso do inventário de ferramentas. Este projeto
propõe o desenvolvimento de um Sistema de Gestao Central para Smart Tool Cabinets. 
A topologia adotada concilia as exigências normativas do domínio aeronautico com 
a resiliência, isolamento e escalabilidade intrínsecas aos sistemas distribuídos 
industriais.

O projeto está dividido em 3 componentes principais, localizados na diretoria
03_Implementacao/app/:

  - Backend (BACKEND/toolmanager): API REST em Java (Spring Boot 4) com PostgreSQL.
  - Frontend (FRONTEND/client): Interface de gestão Web em React + Vite.
  - Simuladores (SIMULATOR):
      - Cabinet (SIMULATOR/CABINET/cabinet.pyw): Aplicação Desktop em
        Python (Tkinter) que simula as ações físicas de um armário.
      - Gate (SIMULATOR/GATE/gate.py): Serviço em Python (Flask) que
        simula uma cancela de segurança com cache offline.

> COMO CORRER 

Pré-requisitos: Java JDK 17+, Node.js, Python 3.11+, PostgreSQL 13+ com pgAdmin.

1. Base de Dados (PostgreSQL)
   1. Instale o PostgreSQL 13+ e o pgAdmin.
   2. Crie uma base de dados vazia chamada 'tool_management'.
   3. Defina a password do utilizador 'postgres' e configure-a em
      BACKEND/toolmanager/env.properties (DB_PASSWORD=..., ver
      env.properties.example). 
      Nunca guarde a password real em ficheiros versionados.

2. Consola de Desenvolvimento (Recomendado)

   Execute STCDevConsole.pyw em 03_Implementacao:

       python STCDevConsole.pyw

   A consola centraliza o arranque e monitorização de todos os serviços
   numa única janela:

     - "Start All": arranca o Backend, Frontend, Cabinet Simulator e Gate
       Simulator em simultâneo.
     - "Stop All": termina todos os servicos ativos.
     - "Clean Vite Cache": limpa a cache de build do Frontend.
     - "Clear Cabinet Queue": remove o registo de envios pendentes do
       Cabinet Simulator.
     - "PT"/"EN": Troca a linguagem da interface entre português e inglês.

   Os serviços também podem ser iniciados e parados individualmente.

   A Swagger UI fica disponível em
   http://localhost:8080/swagger-ui/index.html após o Backend arrancar.

3. Dados de Demonstração (Opcional)

   Para popular a base de dados com armários, ferramentas, funcionários e
   turnos de exemplo, execute o script app/seed_data.sql no pgAdmin ou via
   psql contra a base de dados 'tool_management'.

4. Instalação de Dependências (Primeira Execução)

   Antes de utilizar a consola pela primeira vez, instale as dependências 
   de cada serviço:

       cd app/FRONTEND/client && npm install
       cd app/SIMULATOR/CABINET && pip install requests flask
       cd app/SIMULATOR/GATE && pip install flask

> TESTES

O Backend tem uma suite de 86 testes automatizados (JUnit, base H2 em
memória), incluindo testes de arquitetura (CQRS, concorrência, projeção,
segurança) e testes por caso de utilização (UC01-UC07). Para correr:

    cd app/BACKEND/toolmanager
    mvn test

> CREDENCIAIS DE ACESSO

O Backend cria automaticamente a conta de administrador na primeira
inicialização. As credenciais não são repostas em arranques subsequentes.

    Utilizador               Palavra-passe    Papel
    carlos.melo@tap.pt       password123      ADMIN

As restantes contas de demonstração (inseridas via app/seed_data.sql) são
inicializadas com a mesma palavra-passe ('password123').

    Utilizador                   Papel
    ana.silva@tap.pt             TECHNICIAN
    bruno.costa@tap.pt           TECHNICIAN
    diana.ferreira@tap.pt        TECHNICIAN
    carlos.mendes@tap.pt         SUPERVISOR

Perfis e permissões:

    TECHNICIAN - Leitura de ferramentas, armários, turnos, funcionários e
    alertas. Registo de eventos de armário (abertura/fecho).

    SUPERVISOR - Permissões do TECHNICIAN + criação/alteração/eliminação de
    ferramentas, armários e turnos. Bloqueio/desbloqueio de armários e
    relatários de clearance.

    ADMIN - Controlo total, incluindo gestão de contas de funcionários.
