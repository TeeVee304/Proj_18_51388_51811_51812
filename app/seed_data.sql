-- ============================================================
-- STCSM — Script de dados de teste para demonstração completa
-- Corre no pgAdmin Query Tool na base de dados tool_management
-- ============================================================

-- Limpar dados existentes (CASCADE trata das dependências automaticamente)
TRUNCATE shift_schedule, shift, loan, allocation, tool, employee, cabinet, security_audit_log
    RESTART IDENTITY CASCADE;

-- Garantir que o constraint de role inclui SUPERVISOR
ALTER TABLE employee DROP CONSTRAINT IF EXISTS employee_role_check;
ALTER TABLE employee ADD CONSTRAINT employee_role_check
    CHECK (role IN ('TECHNICIAN', 'SUPERVISOR', 'ADMIN'));

-- ── ARMÁRIOS ─────────────────────────────────────────────────
INSERT INTO cabinet (id, location, mac_address, capacity, network_status, ip_address, is_locked) VALUES
  ('A1', 'Hangar 1 — Zona Norte', 'AA:BB:CC:DD:EE:01', 10, 'ONLINE', '127.0.0.1', false),
  ('A2', 'Hangar 1 — Zona Sul',   'AA:BB:CC:DD:EE:02', 10, 'ONLINE', NULL, false),
  ('B1', 'Hangar 2 — Estruturas', 'AA:BB:CC:DD:EE:03',  8, 'ONLINE', NULL, false),
  ('B2', 'Hangar 2 — Motores',    'AA:BB:CC:DD:EE:04',  8, 'ONLINE', NULL, false);

-- ── EMPREGADOS (Técnicos e Administradores) ──────────────────
INSERT INTO employee (id, first_name, last_name, username, password, role, suspended) VALUES
  ('T001', 'Ana',    'Silva',    'ana.silva@tap.pt',      '$2b$10$xEwk6o4tKh2N/rdeSiMAvO97Z89KOF8krMUhByWt1c.3VIUM.3Yqi', 'TECHNICIAN', false),
  ('T002', 'Bruno',  'Costa',    'bruno.costa@tap.pt',    '$2b$10$xEwk6o4tKh2N/rdeSiMAvO97Z89KOF8krMUhByWt1c.3VIUM.3Yqi', 'TECHNICIAN', false),
  ('T003', 'Diana',  'Ferreira', 'diana.ferreira@tap.pt', '$2b$10$xEwk6o4tKh2N/rdeSiMAvO97Z89KOF8krMUhByWt1c.3VIUM.3Yqi', 'TECHNICIAN', false),
  ('S001', 'Carlos', 'Mendes',   'carlos.mendes@tap.pt',  '$2b$10$xEwk6o4tKh2N/rdeSiMAvO97Z89KOF8krMUhByWt1c.3VIUM.3Yqi', 'SUPERVISOR', false);

-- ── FERRAMENTAS ──────────────────────────────────────────────
-- Armário A1 (6 ferramentas)
INSERT INTO tool (id, description, status, last_updated) VALUES
  ('TOOL-A1-01', 'Chave de Roquete 3/8',    'IN_CABINET', NOW()),
  ('TOOL-A1-02', 'Torquímetro 20-100 Nm',   'IN_CABINET', NOW()),
  ('TOOL-A1-03', 'Multímetro Digital',       'IN_CABINET', NOW()),
  ('TOOL-A1-04', 'Chave de Fendas PH2',      'IN_CABINET', NOW()),
  ('TOOL-A1-05', 'Alicate Universal',         'IN_CABINET', NOW()),
  ('TOOL-A1-06', 'Lanterna LED',              'IN_CABINET', NOW());

-- Armário A2 (4 ferramentas)
INSERT INTO tool (id, description, status, last_updated) VALUES
  ('TOOL-A2-01', 'Berbequim Elétrico',        'IN_CABINET', NOW()),
  ('TOOL-A2-02', 'Nível de Bolha',            'IN_CABINET', NOW()),
  ('TOOL-A2-03', 'Fita Métrica 5m',           'IN_CABINET', NOW()),
  ('TOOL-A2-04', 'Espelho de Inspecção',       'IN_CABINET', NOW());

-- Armário B1 (4 ferramentas)
INSERT INTO tool (id, description, status, last_updated) VALUES
  ('TOOL-B1-01', 'Alicate de Corte',          'IN_CABINET', NOW()),
  ('TOOL-B1-02', 'Chave Estrela T40',          'IN_CABINET', NOW()),
  ('TOOL-B1-03', 'Osciloscópio Portátil',      'IN_CABINET', NOW()),
  ('TOOL-B1-04', 'Medidor de Espessura',       'IN_CABINET', NOW());

-- Armário B2 (4 ferramentas)
INSERT INTO tool (id, description, status, last_updated) VALUES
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
SELECT 'Employees', COUNT(*) FROM employee
UNION ALL
SELECT 'Tools', COUNT(*) FROM tool
UNION ALL
SELECT 'Allocations', COUNT(*) FROM allocation;

-- ── TURNOS E ESCALAS (Segurança TBAC) ─────────────────────────
-- Definir os 3 turnos principais
INSERT INTO shift (id, designation, start_time, end_time) VALUES
  (1, 'Manhã', '08:00', '16:00'),
  (2, 'Tarde', '16:00', '00:00'),
  (3, 'Noite', '00:00', '08:00');

-- O PostgreSQL exige definir a sequence manualmente se fizermos inserts explícitos com IDs.
SELECT setval('shift_id_seq', (SELECT MAX(id) FROM shift));

-- Atribuir escalas de demonstração para a data ATUAL
-- A Ana Silva (T001) vai ser alocada ao turno da manhã (1) e Noite (3) de Hoje para simular falhas se tentar abrir à tarde.
-- O Bruno Costa (T002) vai ser alocado à tarde (2) de Hoje.
INSERT INTO shift_schedule (employee_id, shift_id, assignment_date) VALUES
  ('T001', 1, CURRENT_DATE),
  ('T001', 3, CURRENT_DATE),
  ('T002', 2, CURRENT_DATE);
