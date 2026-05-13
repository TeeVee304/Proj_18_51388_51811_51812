-- ============================================================
-- STCSM — Script completo: Schema + Dados de teste
-- Corre no pgAdmin Query Tool na base de dados tool_management
-- ============================================================

-- ── SCHEMA: AUDIT LOG ────────────────────────────────────────
CREATE TABLE IF NOT EXISTS audit_log (
                                         id         SERIAL PRIMARY KEY,
                                         timestamp  TIMESTAMP    NOT NULL DEFAULT NOW(),
    actor      VARCHAR(100) NOT NULL,
    action     VARCHAR(100) NOT NULL,
    resource   VARCHAR(255),
    status     VARCHAR(50),
    details    TEXT,
    ip_address VARCHAR(50)
    );

CREATE INDEX IF NOT EXISTS idx_audit_timestamp ON audit_log(timestamp);
CREATE INDEX IF NOT EXISTS idx_audit_actor     ON audit_log(actor);

COMMENT ON TABLE audit_log IS 'Registo centralizado de eventos de segurança e operações críticas.';

-- ── LIMPAR DADOS (ordem inversa de dependências) ─────────────
DELETE FROM loan;
DELETE FROM allocation;
DELETE FROM tool;
DELETE FROM collaborator;
DELETE FROM cabinet;

-- ── ARMÁRIOS ─────────────────────────────────────────────────
INSERT INTO cabinet (id, location, mac_address, capacity, network_status, ip_address) VALUES
                                                                                          ('A1', 'Hangar 1 — Zona Norte', 'AA:BB:CC:DD:EE:01', 10, 'ONLINE', '127.0.0.1'),
                                                                                          ('A2', 'Hangar 1 — Zona Sul',   'AA:BB:CC:DD:EE:02', 10, 'ONLINE', NULL),
                                                                                          ('B1', 'Hangar 2 — Estruturas', 'AA:BB:CC:DD:EE:03',  8, 'ONLINE', NULL),
                                                                                          ('B2', 'Hangar 2 — Motores',    'AA:BB:CC:DD:EE:04',  8, 'ONLINE', NULL);

-- ── COLABORADORES ────────────────────────────────────────────
-- password BCrypt de 'admin123': $2a$10$8.UnVuG9HHgffUDAlk8qfOuVGkqRzgVymGe07xd00DMxs.TVuHOn2
-- Constraint aceita apenas: TECHNICIAN, SUPERVISOR
INSERT INTO collaborator (id, first_name, last_name, role, suspended, username, password) VALUES
                                                                                              ('ADM01', 'System', 'Admin',    'SUPERVISOR', false, 'admin',       '$2a$10$8.UnVuG9HHgffUDAlk8qfOuVGkqRzgVymGe07xd00DMxs.TVuHOn2'),
                                                                                              ('S001',  'Carlos', 'Melo',     'SUPERVISOR', false, 'supervisor',  '$2a$10$8.UnVuG9HHgffUDAlk8qfOuVGkqRzgVymGe07xd00DMxs.TVuHOn2'),
                                                                                              ('T001',  'Ana',    'Silva',    'TECHNICIAN', false, 'ana.silva',   NULL),
                                                                                              ('T002',  'Bruno',  'Costa',    'TECHNICIAN', false, 'bruno.costa', NULL),
                                                                                              ('T003',  'Diana',  'Ferreira', 'TECHNICIAN', false, 'diana.f',     NULL);

-- ── FERRAMENTAS ──────────────────────────────────────────────
INSERT INTO tool (id, description, current_status, last_updated) VALUES
                                                                     -- A1 (6)
                                                                     ('TOOL-A1-01', 'Chave de Roquete 3/8',  'IN_CABINET', NOW()),
                                                                     ('TOOL-A1-02', 'Torquímetro 20-100 Nm', 'IN_CABINET', NOW()),
                                                                     ('TOOL-A1-03', 'Multímetro Digital',     'IN_CABINET', NOW()),
                                                                     ('TOOL-A1-04', 'Chave de Fendas PH2',    'IN_CABINET', NOW()),
                                                                     ('TOOL-A1-05', 'Alicate Universal',      'IN_CABINET', NOW()),
                                                                     ('TOOL-A1-06', 'Lanterna LED',           'IN_CABINET', NOW()),
                                                                     -- A2 (4)
                                                                     ('TOOL-A2-01', 'Berbequim Elétrico',     'IN_CABINET', NOW()),
                                                                     ('TOOL-A2-02', 'Nível de Bolha',         'IN_CABINET', NOW()),
                                                                     ('TOOL-A2-03', 'Fita Métrica 5m',        'IN_CABINET', NOW()),
                                                                     ('TOOL-A2-04', 'Espelho de Inspecção',   'IN_CABINET', NOW()),
                                                                     -- B1 (4)
                                                                     ('TOOL-B1-01', 'Alicate de Corte',       'IN_CABINET', NOW()),
                                                                     ('TOOL-B1-02', 'Chave Estrela T40',      'IN_CABINET', NOW()),
                                                                     ('TOOL-B1-03', 'Osciloscópio Portátil',  'IN_CABINET', NOW()),
                                                                     ('TOOL-B1-04', 'Medidor de Espessura',   'IN_CABINET', NOW()),
                                                                     -- B2 (4)
                                                                     ('TOOL-B2-01', 'Chave de Caixa 13mm',   'IN_CABINET', NOW()),
                                                                     ('TOOL-B2-02', 'Chave de Caixa 17mm',   'IN_CABINET', NOW()),
                                                                     ('TOOL-B2-03', 'Roquete 1/2',           'IN_CABINET', NOW()),
                                                                     ('TOOL-B2-04', 'Chave Allen Set',        'IN_CABINET', NOW());

-- ── ALOCAÇÕES ────────────────────────────────────────────────
INSERT INTO allocation (tool_id, cabinet_id, entry_date) VALUES
                                                             ('TOOL-A1-01', 'A1', NOW()), ('TOOL-A1-02', 'A1', NOW()),
                                                             ('TOOL-A1-03', 'A1', NOW()), ('TOOL-A1-04', 'A1', NOW()),
                                                             ('TOOL-A1-05', 'A1', NOW()), ('TOOL-A1-06', 'A1', NOW()),
                                                             ('TOOL-A2-01', 'A2', NOW()), ('TOOL-A2-02', 'A2', NOW()),
                                                             ('TOOL-A2-03', 'A2', NOW()), ('TOOL-A2-04', 'A2', NOW()),
                                                             ('TOOL-B1-01', 'B1', NOW()), ('TOOL-B1-02', 'B1', NOW()),
                                                             ('TOOL-B1-03', 'B1', NOW()), ('TOOL-B1-04', 'B1', NOW()),
                                                             ('TOOL-B2-01', 'B2', NOW()), ('TOOL-B2-02', 'B2', NOW()),
                                                             ('TOOL-B2-03', 'B2', NOW()), ('TOOL-B2-04', 'B2', NOW());

-- ── VERIFICAÇÃO ──────────────────────────────────────────────
SELECT 'Cabinets'      AS tabela, COUNT(*) AS total FROM cabinet
UNION ALL
SELECT 'Collaborators',            COUNT(*)          FROM collaborator
UNION ALL
SELECT 'Tools',                    COUNT(*)          FROM tool
UNION ALL
SELECT 'Allocations',              COUNT(*)          FROM allocation;

SELECT * FROM audit_log ORDER BY timestamp DESC LIMIT 20;