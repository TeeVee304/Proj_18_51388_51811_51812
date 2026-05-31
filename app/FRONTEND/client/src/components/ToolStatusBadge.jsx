import React from 'react';

const STATUS_MAP = {
  IN_CABINET: { bg: "#edfada", color: "#3a8a0e", label: "Disponível" },
  IN_USE:     { bg: "#fff4eb", color: "#c85a00", label: "Em Uso" },
  MISSING:    { bg: "#fdeaea", color: "#b81b1b", label: "Desaparecida" },
};

export const ToolStatusBadge = ({ status }) => {
  const s = STATUS_MAP[status] ?? { bg: "#eee", color: "#999", label: status ?? "?" };
  return (
    <span style={{ fontSize: 11, fontWeight: 800, padding: "3px 10px",
                   borderRadius: 999, background: s.bg, color: s.color, whiteSpace: "nowrap" }}>
      {s.label}
    </span>
  );
};

export default ToolStatusBadge;
