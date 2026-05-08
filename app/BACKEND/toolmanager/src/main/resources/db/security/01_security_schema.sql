-- ============================================================
-- STCSM — Security & Audit Schema
-- ============================================================

-- Tabela de Logs de Auditoria
CREATE TABLE IF NOT EXISTS audit_log (
    id SERIAL PRIMARY KEY,
    timestamp TIMESTAMP NOT NULL DEFAULT NOW(),
    actor VARCHAR(100) NOT NULL,
    action VARCHAR(100) NOT NULL,
    resource VARCHAR(255),
    status VARCHAR(50),
    details TEXT,
    ip_address VARCHAR(50)
);

-- Índices para performance em consultas de auditoria
CREATE INDEX IF NOT EXISTS idx_audit_timestamp ON audit_log(timestamp);
CREATE INDEX IF NOT EXISTS idx_audit_actor ON audit_log(actor);

-- Comentários para documentação
COMMENT ON TABLE audit_log IS 'Registo centralizado de eventos de segurança e operações críticas.';
