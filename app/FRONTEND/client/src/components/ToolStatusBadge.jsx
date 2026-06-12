import React from 'react';
import { useTranslation } from 'react-i18next';

const STATUS_MAP = {
  IN_CABINET: { bg: "#edfada", color: "#3a8a0e", key: "badge.available" },
  IN_USE:     { bg: "#fff4eb", color: "#c85a00", key: "badge.out" },
  MISSING:    { bg: "#fdeaea", color: "#b81b1b", key: "badge.maintenance" },
};

export const ToolStatusBadge = ({ status }) => {
  const { t } = useTranslation();
  const s = STATUS_MAP[status];
  const label = s ? t(s.key) : (status ?? "?");
  const bg = s?.bg ?? "#eee";
  const color = s?.color ?? "#999";

  return (
    <span style={{ fontSize: 11, fontWeight: 800, padding: "3px 10px",
                   borderRadius: 999, background: bg, color: color, whiteSpace: "nowrap" }}>
      {label}
    </span>
  );
};

export default ToolStatusBadge;
