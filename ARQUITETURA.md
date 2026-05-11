# Resumo da Arquitetura do Sistema - Smart Tool Cabinets

Este documento fornece uma visão geral técnica e arquitetural do sistema de gestão central para armários inteligentes de ferramentas.

## 1. Visão Geral
O sistema foi concebido para resolver o problema de **Foreign Object Debris (FOD)** na manutenção aeronáutica, garantindo um rastreio determinístico e em tempo real de ferramentas. A arquitetura foca em **resiliência**, **escalabilidade** e **isolamento**, seguindo princípios de sistemas distribuídos industriais.

## 2. Topologia do Sistema
O sistema adota uma arquitetura multi-camadas (N-Tier) distribuída, composta por três componentes principais que comunicam via protocolos padrão (HTTP/REST):

```mermaid
graph TD
    subgraph "Nuvem / Servidor Central"
        B[Backend - Spring Boot API]
        DB[(PostgreSQL)]
        F[Frontend - React Dashboard]
    end

    subgraph "Borda (Edge) / Oficina"
        S1[Simulador de Armário 1]
        S2[Simulador de Armário 2]
    end

    F -- REST/JSON --> B
    S1 -- REST/JSON --> B
    S2 -- REST/JSON --> B
    B -- JPA/JDBC --> DB
```

---

## 3. Componentes Principais

### 3.1. Backend (Central Management)
*   **Tecnologia:** Java 17+, Spring Boot.
*   **Arquitetura Interna:** Implementa o padrão **CQRS (Command Query Responsibility Segregation)** e elementos de **Event Sourcing** para auditoria completa de movimentos.
*   **Camadas:**
    *   **Controllers:** Exposição de endpoints REST.
    *   **Services:** Lógica de negócio e coordenação.
    *   **CQRS (Commands/Events):** Desacoplamento entre operações de escrita (ex: retirar ferramenta) e leitura.
    *   **Repositories:** Abstração de dados via Spring Data JPA.
*   **Base de Dados:** PostgreSQL para persistência relacional e histórica.

### 3.2. Frontend (Management Dashboard)
*   **Tecnologia:** React 19, Vite.
*   **Funcionalidades:** Monitorização em tempo real do estado dos armários, gestão de inventário e visualização de alertas.
*   **Comunicação:** Cliente Axios para interação assíncrona com a API central.

### 3.3. Simulador (Edge Device Emulator)
*   **Tecnologia:** Python 3.11, Tkinter (GUI).
*   **Função:** Simula o comportamento físico de um armário real (sensores, trincos, leitores RFID).
*   **Resiliência:** Implementa o mecanismo **Store-and-Forward**. Se a ligação ao Backend for perdida, as transações são guardadas localmente (`local_queue.json`) e sincronizadas automaticamente quando a rede é restabelecida.

---

## 4. Stack Tecnológica

| Camada | Tecnologia | Papel |
| :--- | :--- | :--- |
| **Linguagem Backend** | Java | Lógica robusta e tipagem forte |
| **Framework Backend** | Spring Boot | Infraestrutura REST e Injeção de Dependências |
| **Base de Dados** | PostgreSQL | Armazenamento persistente e transacional |
| **Linguagem Frontend** | JavaScript (React) | Interface de utilizador reativa |
| **Linguagem Borda** | Python | Simulação de hardware e lógica de borda |
| **Orquestração** | Docker & Docker Compose | Contentorização e facilidade de deploy |

---

## 5. Padrões e Decisões de Design
1.  **RESTful API:** Comunicação padronizada entre todos os componentes.
2.  **CQRS:** Separação clara entre comandos que alteram o estado (Retirar/Devolver) e consultas de estado (Inventário).
3.  **Contentorização:** Todo o ambiente (DB + API + Simulator) pode ser levantado com um único comando `docker-compose up`, garantindo que o sistema corre de forma idêntica em qualquer máquina.
4.  **Desacoplamento Temporal:** O simulador não depende de ligação constante para operar, garantindo que o trabalho na oficina não para se a rede falhar.
