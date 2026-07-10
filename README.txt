======================================================
SISTEMA DE GESTAO CENTRAL PARA SMART TOOL CABINETS
LEIM-STC-SM-Projeto-18
======================================================

O risco de Foreign Object Debris (FOD) na manutencao aeronautica impoe a
necessidade de um rastreio exato e deterministico do inventario de
ferramentas. Este projeto propoe o desenvolvimento de um Sistema de Gestao
Central para Smart Tool Cabinets. A topologia adotada concilia as exigencias
normativas do dominio aeronautico com a resiliencia, isolamento e
escalabilidade intrinsecas aos sistemas distribuidos industriais.

O projeto esta dividido em tres componentes principais, localizados na
pasta app/:

  - Backend (app/BACKEND/toolmanager): API REST em Java (Spring Boot 4)
    com PostgreSQL.
  - Frontend (app/FRONTEND/client): Interface de gestao Web em React + Vite.
  - Simuladores (app/SIMULATOR):
      - Cabinet (app/SIMULATOR/CABINET/cabinet.pyw): Aplicacao Desktop em
        Python (Tkinter) que simula as acoes fisicas de um armario.
      - Gate (app/SIMULATOR/GATE/gate.py): Servico em Python (Flask) que
        simula uma cancela de seguranca com cache offline.

------------------------------------------------------
COMO CORRER
------------------------------------------------------

Pre-requisitos: Java JDK 17+, Node.js, Python 3.11+, PostgreSQL 13+ com
pgAdmin.

1. Base de Dados (PostgreSQL)
   1. Instale o PostgreSQL 13+ e o pgAdmin.
   2. Crie uma base de dados vazia chamada tool_management.
   3. Defina a password do utilizador postgres e configure-a em
      app/BACKEND/toolmanager/env.properties (DB_PASSWORD=..., ver
      env.properties.example). Nunca guarde a password real em ficheiros
      versionados.

2. Consola de Desenvolvimento (Recomendado)

   Execute STCDevConsole.pyw na raiz do projeto:

       python STCDevConsole.pyw

   A consola centraliza o arranque e monitorizacao de todos os servicos
   numa unica janela:

     - Base de Dados: verifica a conectividade ao PostgreSQL na porta
       5432, tenta iniciar o servico Windows automaticamente, e abre o
       pgAdmin se disponivel.
     - Start All: arranca o Backend, Frontend, Cabinet Simulator e Gate
       Simulator em simultaneo.
     - Stop All: termina todos os servicos em execucao.
     - Clean Vite Cache: limpa a cache de build do Frontend.
     - Clear Cabinet Queue: remove o registo de envios pendentes do
       Cabinet Simulator.

   Os servicos tambem podem ser iniciados e parados individualmente.

   A Swagger UI fica disponivel em
   http://localhost:8080/swagger-ui/index.html apos o Backend arrancar.

3. Dados de Demonstracao (Opcional)

   Para popular a base de dados com armarios, ferramentas, funcionarios e
   turnos de exemplo, execute o script app/seed_data.sql no pgAdmin ou via
   psql contra a base de dados tool_management.

4. Instalacao de Dependencias (Primeira Execucao)

   Antes de usar a consola pela primeira vez, instale as dependencias de
   cada servico:

       cd app/FRONTEND/client && npm install
       cd app/SIMULATOR/CABINET && pip install requests flask
       cd app/SIMULATOR/GATE && pip install flask

------------------------------------------------------
TESTES
------------------------------------------------------

O Backend tem uma suite de 86 testes automatizados (JUnit, base H2 em
memoria), incluindo testes de arquitetura (CQRS, concorrencia, projecao
resiliente, seguranca) e testes caixa-preta por caso de uso (UC01-UC07).
Para correr:

    cd app/BACKEND/toolmanager
    mvn test

------------------------------------------------------
CREDENCIAIS DE ACESSO
------------------------------------------------------

O Backend cria automaticamente a conta de administrador na primeira
inicializacao. As credenciais nao sao repostas em arranques subsequentes.

    Utilizador               Palavra-passe    Papel
    carlos.melo@tap.pt       password123      ADMIN

As restantes contas de demonstracao (inseridas via app/seed_data.sql) sao
inicializadas com a mesma palavra-passe password123.

    Utilizador                   Papel
    ana.silva@tap.pt             TECHNICIAN
    bruno.costa@tap.pt           TECHNICIAN
    diana.ferreira@tap.pt        TECHNICIAN
    carlos.mendes@tap.pt         SUPERVISOR

Perfis e permissoes:

    TECHNICIAN - Leitura de ferramentas, armarios, turnos, funcionarios e
    alertas. Registo de eventos de armario (abertura/fecho).

    SUPERVISOR - Tudo do Technician, mais criacao/edicao/eliminacao de
    ferramentas, armarios e turnos. Bloqueio/desbloqueio de armarios e
    relatorios de clearance.

    ADMIN - Controlo total, incluindo gestao de contas de funcionarios.
