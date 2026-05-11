# LEIM-STC-SM-Projeto-18

POSTGRE + pgAdmin DOWNLOAD
https://www.enterprisedb.com/downloads/postgres-postgresql-downloads
versao 18.3 | Download não precisa de passos complexos, so dar next.
Quando estiverem a instalar aquilo vai pedir password, metem STCSM26.
Dentro do pgAdmin vai passar a existir um server, dentro de Databases vai haver um postgres,
clicar botao direito em Databases, e criar uma nova database chamada tool_management.

Node.js
https://nodejs.org/en/download
versao 24.14.0 (LTS) | No download eu dei check á box de automaticamente dar download a necessary wathever.

Requests
para o simulador em python vai ser preciso a lib requests wtv

-----------

Na pasta client: Com a pasta aberta no file explorer, botao direito e abrir terminal, fazer os comandos:
Set-ExecutionPolicy -Scope CurrentUser -ExecutionPolicy RemoteSigned      (para ficar em admin)
npm install 
npm run dev      (para correr o server)


.\mvnw.cmd spring-boot:run

cd app/BACKEND/toolmanager
./mvnw spring-boot:run