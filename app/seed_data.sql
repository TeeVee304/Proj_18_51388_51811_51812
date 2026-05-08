-- ============================================================
-- STCSM — Script de dados de teste para demonstração completa
-- Corre no pgAdmin Query Tool na base de dados tool_management
-- ============================================================

-- Limpar dados existentes (ordem inversa de dependências)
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
-- ── COLABORADORES ────────────────────────────────────────────
-- Passwords em BCrypt (admin123 / supervisor123)
INSERT INTO collaborator (id, first_name, last_name, role, suspended, username, password) VALUES
  ('ADM01', 'System', 'Admin',    'ADMIN',      false, 'admin',      '$2a$10$8.UnVuG9HHgffUDAlk8qfOuVGkqRzgVymGe07xd00DMxs.TVuHOn2'),
  ('S001',  'Carlos', 'Melo',     'SUPERVISOR', false, 'supervisor', '$2a$10$8.UnVuG9HHgffUDAlk8qfOuVGkqRzgVymGe07xd00DMxs.TVuHOn2'),
  ('T001',  'Ana',    'Silva',    'TECHNICIAN', false, 'ana.silva',  NULL),
  ('T002',  'Bruno',  'Costa',    'TECHNICIAN', false, 'bruno.costa', NULL),
  ('T003',  'Diana',  'Ferreira', 'TECHNICIAN', false, 'diana.f',    NULL);

-- ── FERRAMENTAS ──────────────────────────────────────────────
-- Armário A1 (6 ferramentas)
INSERT INTO tool (id, description, current_status, last_updated) VALUES
  ('TOOL-A1-01', 'Chave de Roquete 3/8',    'IN_CABINET', NOW()),
  ('TOOL-A1-02', 'Torquímetro 20-100 Nm',   'IN_CABINET', NOW()),
  ('TOOL-A1-03', 'Multímetro Digital',       'IN_CABINET', NOW()),
  ('TOOL-A1-04', 'Chave de Fendas PH2',      'IN_CABINET', NOW()),
  ('TOOL-A1-05', 'Alicate Universal',         'IN_CABINET', NOW()),
  ('TOOL-A1-06', 'Lanterna LED',              'IN_CABINET', NOW());

-- Armário A2 (4 ferramentas)
INSERT INTO tool (id, description, current_status, last_updated) VALUES
  ('TOOL-A2-01', 'Berbequim Elétrico',        'IN_CABINET', NOW()),
  ('TOOL-A2-02', 'Nível de Bolha',            'IN_CABINET', NOW()),
  ('TOOL-A2-03', 'Fita Métrica 5m',           'IN_CABINET', NOW()),
  ('TOOL-A2-04', 'Espelho de Inspecção',       'IN_CABINET', NOW());

-- Armário B1 (4 ferramentas)
INSERT INTO tool (id, description, current_status, last_updated) VALUES
  ('TOOL-B1-01', 'Alicate de Corte',          'IN_CABINET', NOW()),
  ('TOOL-B1-02', 'Chave Estrela T40',          'IN_CABINET', NOW()),
  ('TOOL-B1-03', 'Osciloscópio Portátil',      'IN_CABINET', NOW()),
  ('TOOL-B1-04', 'Medidor de Espessura',       'IN_CABINET', NOW());

-- Armário B2 (4 ferramentas)
INSERT INTO tool (id, description, current_status, last_updated) VALUES
  ('TOOL-B2-01', 'Chave de Caixa 13mm',       'IN_CABINET', NOW()),
  ('TOOL-B2-02', 'Chave de Caixa 17mm',       'IN_CABINET', NOW()),
  ('TOOL-B2-03', 'Roquete 1/2',               'IN_CABINET', NOW()),
  ('TOOL-B2-04', 'Chave Allen Set',            'IN_CABINET', NOW());

-- ── ALOCAÇÕES (liga ferramentas aos armários) ─────────────────
-- A1
INSERT INTO allocation (tool_id, cabinet_id, entry_date) VALUES
  ('TOOL-A1-01', 'A1', NOW()),
  ('TOOL-A1-02', 'A1', NOW()),
  ('TOOL-A1-03', 'A1', NOW()),
  ('TOOL-A1-04', 'A1', NOW()),
  ('TOOL-A1-05', 'A1', NOW()),
  ('TOOL-A1-06', 'A1', NOW());

-- A2
INSERT INTO allocation (tool_id, cabinet_id, entry_date) VALUES
  ('TOOL-A2-01', 'A2', NOW()),
  ('TOOL-A2-02', 'A2', NOW()),
  ('TOOL-A2-03', 'A2', NOW()),
  ('TOOL-A2-04', 'A2', NOW());

-- B1
INSERT INTO allocation (tool_id, cabinet_id, entry_date) VALUES
  ('TOOL-B1-01', 'B1', NOW()),
  ('TOOL-B1-02', 'B1', NOW()),
  ('TOOL-B1-03', 'B1', NOW()),
  ('TOOL-B1-04', 'B1', NOW());

-- B2
INSERT INTO allocation (tool_id, cabinet_id, entry_date) VALUES
  ('TOOL-B2-01', 'B2', NOW()),
  ('TOOL-B2-02', 'B2', NOW()),
  ('TOOL-B2-03', 'B2', NOW()),
  ('TOOL-B2-04', 'B2', NOW());

-- ── VERIFICAÇÃO ──────────────────────────────────────────────
SELECT 'Cabinets' as tabela, COUNT(*) as total FROM cabinet
UNION ALL
SELECT 'Collaborators', COUNT(*) FROM collaborator
UNION ALL
SELECT 'Tools', COUNT(*) FROM tool
UNION ALL
SELECT 'Allocations', COUNT(*) FROM allocation;
