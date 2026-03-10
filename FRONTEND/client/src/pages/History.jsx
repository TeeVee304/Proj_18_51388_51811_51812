import { useState } from "react";
import { GREEN, ORANGE } from "../Shared";

// ── Dados de exemplo — futuramente virão do backend via GET /api/events ────────
const INITIAL_EVENTS = [
  { id:1,  type:"checkout", tool:"Chave de Caixa 17mm", cabinet:"A1", slot:2, user:"J. Santos",   timestamp:"2026-03-10T14:32:00" },
  { id:2,  type:"checkout", tool:"Roquete 3/8",         cabinet:"A2", slot:1, user:"M. Costa",    timestamp:"2026-03-10T13:15:00" },
  { id:3,  type:"checkout", tool:"Espelho de Inspecção",cabinet:"B2", slot:2, user:"P. Ferreira", timestamp:"2026-03-10T11:50:00" },
  { id:4,  type:"return",   tool:"Alicate de Corte",    cabinet:"B1", slot:1, user:"J. Santos",   timestamp:"2026-03-10T10:20:00" },
  { id:5,  type:"unlock",   tool:null,                  cabinet:"B1", slot:null, user:"M. Costa", timestamp:"2026-03-10T09:45:00" },
  { id:6,  type:"return",   tool:"Chave de Torque",     cabinet:"A2", slot:2, user:"P. Ferreira", timestamp:"2026-03-09T17:30:00" },
  { id:7,  type:"checkout", tool:"Lanterna LED",        cabinet:"A2", slot:3, user:"J. Santos",   timestamp:"2026-03-09T16:10:00" },
  { id:8,  type:"return",   tool:"Lanterna LED",        cabinet:"A2", slot:3, user:"J. Santos",   timestamp:"2026-03-09T15:05:00" },
  { id:9,  type:"maintenance", tool:"Alicate de Corte", cabinet:"B1", slot:1, user:"M. Costa",   timestamp:"2026-03-09T14:00:00" },
  { id:10, type:"unlock",   tool:null,                  cabinet:"A1", slot:null, user:"P. Ferreira", timestamp:"2026-03-09T09:00:00" },
  { id:11, type:"checkout", tool:"Chave Estrela T40",   cabinet:"B2", slot:1, user:"M. Costa",   timestamp:"2026-03-08T16:45:00" },
  { id:12, type:"return",   tool:"Chave Estrela T40",   cabinet:"B2", slot:1, user:"M. Costa",   timestamp:"2026-03-08T14:20:00" },
];

const EVENT_CONFIG = {
  checkout:    { label:"Levantamento", bg:"#fff4eb", color:"#c85a00", dot:"#F97316" },
  return:      { label:"Devolução",    bg:"#edfada", color:"#3a8a0e", dot:GREEN     },
  unlock:      { label:"Abertura",     bg:"#fdeaea", color:"#b81b1b", dot:"#E53535" },
  maintenance: { label:"Manutenção",   bg:"#f0f4ff", color:"#3b5bdb", dot:"#4c6ef5" },
};

const IconHistory = () => (
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" width="14" height="14" style={{display:"block"}}>
    <path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/>
    <path d="M3 3v5h5"/>
    <path d="M12 7v5l4 2"/>
  </svg>
);

const IconFilter = () => (
  <svg viewBox="0 0 24 24" fill="none" stroke="#666" strokeWidth="1.8" width="15" height="15" style={{display:"block"}}>
    <polygon points="22 3 2 3 10 12.46 10 19 14 21 14 12.46 22 3"/>
  </svg>
);

const IconUser = () => (
  <svg viewBox="0 0 24 24" fill="none" stroke="#aaa" strokeWidth="1.8" width="13" height="13" style={{display:"block"}}>
    <circle cx="12" cy="8" r="4"/><path d="M4 20c0-4 3.6-7 8-7s8 3 8 7"/>
  </svg>
);

const IconCabinet = () => (
  <svg viewBox="0 0 24 24" fill="none" stroke="#aaa" strokeWidth="1.8" width="13" height="13" style={{display:"block"}}>
    <rect x="3" y="4" width="18" height="18" rx="2"/><path d="M3 9h18M9 4v5M15 4v5"/>
  </svg>
);

function formatDate(ts) {
  const d = new Date(ts);
  const today = new Date();
  const yesterday = new Date(); yesterday.setDate(today.getDate() - 1);
  const isToday = d.toDateString() === today.toDateString();
  const isYest  = d.toDateString() === yesterday.toDateString();
  const time = d.toLocaleTimeString("pt-PT", { hour:"2-digit", minute:"2-digit" });
  if (isToday)    return `Hoje, ${time}`;
  if (isYest)     return `Ontem, ${time}`;
  return d.toLocaleDateString("pt-PT", { day:"2-digit", month:"2-digit", year:"numeric" }) + `, ${time}`;
}

// Agrupa eventos por data (dia)
function groupByDay(events) {
  const groups = {};
  events.forEach(e => {
    const day = new Date(e.timestamp).toDateString();
    if (!groups[day]) groups[day] = [];
    groups[day].push(e);
  });
  return Object.entries(groups).map(([day, evts]) => ({ day, evts }));
}

function dayLabel(dayStr) {
  const d = new Date(dayStr);
  const today = new Date();
  const yesterday = new Date(); yesterday.setDate(today.getDate() - 1);
  if (d.toDateString() === today.toDateString())     return "Hoje";
  if (d.toDateString() === yesterday.toDateString()) return "Ontem";
  return d.toLocaleDateString("pt-PT", { weekday:"long", day:"numeric", month:"long" });
}

export default function History() {
  const [filter, setFilter] = useState("all");   // all | checkout | return | unlock | maintenance
  const [search, setSearch] = useState("");

  const filtered = INITIAL_EVENTS
    .filter(e => filter === "all" || e.type === filter)
    .filter(e => {
      const q = search.toLowerCase();
      return !q
        || e.user?.toLowerCase().includes(q)
        || e.tool?.toLowerCase().includes(q)
        || e.cabinet?.toLowerCase().includes(q);
    });

  const grouped = groupByDay(filtered);

  const counts = {
    all:         INITIAL_EVENTS.length,
    checkout:    INITIAL_EVENTS.filter(e => e.type === "checkout").length,
    return:      INITIAL_EVENTS.filter(e => e.type === "return").length,
    unlock:      INITIAL_EVENTS.filter(e => e.type === "unlock").length,
    maintenance: INITIAL_EVENTS.filter(e => e.type === "maintenance").length,
  };

  return (
    <>
      {/* ── Cabeçalho ── */}
      <div style={{display:"flex",justifyContent:"space-between",alignItems:"flex-start",marginBottom:24,flexWrap:"wrap",gap:12}}>
        <div>
          <h2 style={{fontSize:22,fontWeight:900}}>Histórico de Operações</h2>
          <p style={{fontSize:13,color:"#aaa",marginTop:3,fontWeight:500}}>
            Registo completo de levantamentos, devoluções e eventos nos armários
          </p>
        </div>
        <div style={{fontSize:12,fontWeight:700,color:"#aaa"}}>
          <strong style={{color:GREEN,fontSize:16}}>{filtered.length}</strong> eventos
        </div>
      </div>

      {/* ── Filtros por tipo ── */}
      <div style={{display:"flex",gap:8,marginBottom:20,flexWrap:"wrap",alignItems:"center"}}>
        <div style={{display:"flex",alignItems:"center",gap:6,marginRight:4,color:"#888"}}>
          <IconFilter/><span style={{fontSize:12,fontWeight:700,textTransform:"uppercase",letterSpacing:.5}}>Filtro</span>
        </div>
        {[
          { key:"all",         label:"Todos",       count: counts.all         },
          { key:"checkout",    label:"Levantamentos",count: counts.checkout    },
          { key:"return",      label:"Devoluções",   count: counts.return      },
          { key:"unlock",      label:"Aberturas",    count: counts.unlock      },
          { key:"maintenance", label:"Manutenção",   count: counts.maintenance },
        ].map(f => (
          <button
            key={f.key}
            onClick={() => setFilter(f.key)}
            style={{
              background: filter === f.key ? GREEN : "white",
              color:      filter === f.key ? "white" : "#555",
              border:     filter === f.key ? "none" : "1.5px solid #E8E8E8",
              borderRadius: 999,
              padding: "6px 14px",
              fontSize: 12,
              fontWeight: 700,
              cursor: "pointer",
              display: "flex",
              alignItems: "center",
              gap: 6,
              fontFamily: "inherit",
            }}
          >
            {f.label}
            <span style={{
              background: filter === f.key ? "rgba(255,255,255,.25)" : "#f0f0f0",
              color:      filter === f.key ? "white" : "#888",
              borderRadius: 999,
              padding: "1px 7px",
              fontSize: 11,
              fontWeight: 800,
            }}>{f.count}</span>
          </button>
        ))}

        {/* Pesquisa */}
        <div style={{marginLeft:"auto",display:"flex",alignItems:"center",gap:8,background:"white",border:"1.5px solid #E8E8E8",borderRadius:999,padding:"6px 16px",minWidth:200}}>
          <svg viewBox="0 0 24 24" fill="none" stroke="#bbb" strokeWidth="2" width="14" height="14"><circle cx="11" cy="11" r="7"/><line x1="16.5" y1="16.5" x2="22" y2="22"/></svg>
          <input
            value={search}
            onChange={e => setSearch(e.target.value)}
            placeholder="Técnico, ferramenta, armário..."
            style={{border:"none",outline:"none",fontSize:13,fontWeight:600,color:"#1A1A1A",background:"none",width:"100%",fontFamily:"inherit"}}
          />
        </div>
      </div>

      {/* ── Lista agrupada por dia ── */}
      {grouped.length === 0
        ? (
          <div style={{background:"white",borderRadius:14,padding:48,textAlign:"center",boxShadow:"0 2px 8px rgba(0,0,0,.07)"}}>
            <div style={{fontSize:32,marginBottom:10,color:"#ddd"}}>🔍</div>
            <div style={{fontSize:15,fontWeight:800,color:"#ccc"}}>Sem resultados</div>
            <div style={{fontSize:13,color:"#ddd",marginTop:4}}>Tenta outro filtro ou pesquisa</div>
          </div>
        )
        : grouped.map(({ day, evts }) => (
          <div key={day} style={{marginBottom:28}}>
            {/* Separador de dia */}
            <div style={{display:"flex",alignItems:"center",gap:10,marginBottom:12}}>
              <span style={{fontSize:11,fontWeight:800,color:"#aaa",textTransform:"uppercase",letterSpacing:.8,whiteSpace:"nowrap"}}>
                {dayLabel(day)}
              </span>
              <div style={{flex:1,height:1,background:"#E8E8E8"}}/>
              <span style={{fontSize:11,fontWeight:700,color:"#ccc",whiteSpace:"nowrap"}}>{evts.length} eventos</span>
            </div>

            {/* Eventos do dia */}
            <div style={{background:"white",borderRadius:14,boxShadow:"0 2px 8px rgba(0,0,0,.07)",overflow:"hidden"}}>
              {evts.map((e, i) => {
                const cfg = EVENT_CONFIG[e.type] || EVENT_CONFIG.checkout;
                return (
                  <div key={e.id} style={{
                    display:"flex", alignItems:"center", gap:16,
                    padding:"14px 20px",
                    borderBottom: i < evts.length - 1 ? "1px solid #f5f5f5" : "none",
                  }}>
                    {/* Dot colorido */}
                    <div style={{width:10,height:10,borderRadius:"50%",background:cfg.dot,flexShrink:0}}/>

                    {/* Badge tipo */}
                    <span style={{
                      fontSize:11,fontWeight:800,padding:"3px 10px",borderRadius:999,
                      background:cfg.bg,color:cfg.color,whiteSpace:"nowrap",flexShrink:0,
                      minWidth:96,textAlign:"center",
                    }}>{cfg.label}</span>

                    {/* Ferramenta / armário */}
                    <div style={{flex:1,minWidth:0}}>
                      <div style={{fontSize:14,fontWeight:700,color:"#1A1A1A",whiteSpace:"nowrap",overflow:"hidden",textOverflow:"ellipsis"}}>
                        {e.tool || `Armário ${e.cabinet}`}
                      </div>
                      <div style={{display:"flex",alignItems:"center",gap:12,marginTop:3,flexWrap:"wrap"}}>
                        <span style={{display:"flex",alignItems:"center",gap:4,fontSize:12,color:"#aaa",fontWeight:600}}>
                          <IconCabinet/>Armário {e.cabinet}{e.slot ? ` · Slot ${e.slot}` : ""}
                        </span>
                        <span style={{display:"flex",alignItems:"center",gap:4,fontSize:12,color:"#aaa",fontWeight:600}}>
                          <IconUser/>{e.user}
                        </span>
                      </div>
                    </div>

                    {/* Timestamp */}
                    <div style={{fontSize:12,fontWeight:700,color:"#bbb",whiteSpace:"nowrap",flexShrink:0}}>
                      {formatDate(e.timestamp)}
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        ))
      }

      {/* ── Nota sobre backend ── */}
      <div style={{marginTop:8,padding:"12px 18px",background:"#f8f8f8",borderRadius:10,border:"1px dashed #ddd",fontSize:12,color:"#aaa",fontWeight:600}}>
        💡 Dados de exemplo — quando o backend estiver ligado, estes eventos virão de <code style={{fontFamily:"monospace",background:"#eee",padding:"1px 5px",borderRadius:4}}>GET /api/events</code>
      </div>
    </>
  );
}