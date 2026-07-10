import { useState, useEffect } from "react";
import { useTranslation } from "react-i18next";
import { GREEN } from "../Shared";
import { getLoans } from "../api";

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
const IconTool = () => (
  <svg viewBox="0 0 24 24" fill="none" stroke="#aaa" strokeWidth="1.8" width="13" height="13" style={{display:"block"}}>
    <path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"/>
  </svg>
);

function formatDate(ts, t, lng) {
  if (!ts) return "—";
  const d = new Date(ts);
  const today = new Date();
  const yesterday = new Date(); yesterday.setDate(today.getDate() - 1);
  const time = d.toLocaleTimeString(lng === "pt" ? "pt-PT" : "en-US", { hour:"2-digit", minute:"2-digit" });
  if (d.toDateString() === today.toDateString())     return `${t("history.today")}, ${time}`;
  if (d.toDateString() === yesterday.toDateString()) return `${t("history.yesterday")}, ${time}`;
  return d.toLocaleDateString(lng === "pt" ? "pt-PT" : "en-US", { day:"2-digit", month:"2-digit", year:"numeric" }) + `, ${time}`;
}

function groupByDay(loans) {
  const groups = {};
  loans.forEach(l => {
    const day = new Date(l.id.withdrawalDate).toDateString();
    if (!groups[day]) groups[day] = [];
    groups[day].push(l);
  });
  return Object.entries(groups)
    .sort((a, b) => new Date(b[0]) - new Date(a[0]))
    .map(([day, items]) => ({ day, items }));
}

function dayLabel(dayStr, t, lng) {
  const d = new Date(dayStr);
  const today = new Date();
  const yesterday = new Date(); yesterday.setDate(today.getDate() - 1);
  if (d.toDateString() === today.toDateString())     return t("history.today");
  if (d.toDateString() === yesterday.toDateString()) return t("history.yesterday");
  return d.toLocaleDateString(lng === "pt" ? "pt-PT" : "en-US", { weekday:"long", day:"numeric", month:"long" });
}

export default function History() {
  const { t, i18n } = useTranslation();
  const [loans,   setLoans]   = useState([]);
  const [filter,  setFilter]  = useState("all");   /** all | open | returned */
  const [search,  setSearch]  = useState("");
  const [loading, setLoading] = useState(true);
  const [error,   setError]   = useState(null);

  useEffect(() => {
    /**
     * No need to setLoading(true) here: `loading` already starts as `true`
     * (see useState above) and this effect only ever runs once on mount, so
     * setting it again here just triggers an extra, avoidable render.
     */
    getLoans()
      .then(setLoans)
      .catch(e => setError(e.message))
      .finally(() => setLoading(false));
  }, []);

  const filtered = loans
    .filter(l => {
      if (filter === "open")     return !l.returnDate;
      if (filter === "returned") return !!l.returnDate;
      return true;
    })
    .filter(l => {
      const q = search.toLowerCase();
      if (!q) return true;
      const name = `${l.employee?.firstName || ""} ${l.employee?.lastName || ""}`.toLowerCase();
      const desc = (l.tool?.description || "").toLowerCase();
      const id   = (l.tool?.id || "").toLowerCase();
      return name.includes(q) || desc.includes(q) || id.includes(q);
    });

  const openCount     = loans.filter(l => !l.returnDate).length;
  const returnedCount = loans.filter(l => !!l.returnDate).length;
  const grouped = groupByDay(filtered);

  if (loading) return (
    <div style={{textAlign:"center",padding:64,color:"#aaa",fontSize:15,fontWeight:700}}>
      {t("history.loading")}
    </div>
  );

  if (error) return (
    <div style={{background:"#fdeaea",borderRadius:14,padding:32,textAlign:"center",color:"#b81b1b",fontWeight:700}}>
      {t("history.error", { error })}
    </div>
  );

  return (
    <>
      <div style={{display:"flex",justifyContent:"space-between",alignItems:"flex-start",marginBottom:24,flexWrap:"wrap",gap:12}}>
        <div>
          <h2 style={{fontSize:22,fontWeight:900}}>{t("history.title")}</h2>
          <p style={{fontSize:13,color:"#aaa",marginTop:3,fontWeight:500}}>
            {t("history.subtitle")}
          </p>
        </div>
        <div style={{fontSize:12,fontWeight:700,color:"#aaa"}}>
          <strong style={{color:GREEN,fontSize:16}}>{filtered.length}</strong> {t("history.records")}
        </div>
      </div>

      {/* Filtros */}
      <div style={{display:"flex",gap:8,marginBottom:20,flexWrap:"wrap",alignItems:"center"}}>
        <div style={{display:"flex",alignItems:"center",gap:6,marginRight:4,color:"#888"}}>
          <IconFilter/><span style={{fontSize:12,fontWeight:700,textTransform:"uppercase",letterSpacing:.5}}>{t("history.filter")}</span>
        </div>
        {[
          { key:"all",      label: t("history.filter_all"),      count: loans.length    },
          { key:"open",     label: t("history.filter_in_progress"),   count: openCount       },
          { key:"returned", label: t("history.filter_returned"), count: returnedCount   },
        ].map(f => (
          <button key={f.key} onClick={() => setFilter(f.key)} style={{
            background: filter === f.key ? GREEN : "white",
            color:      filter === f.key ? "white" : "#555",
            border:     filter === f.key ? "none" : "1.5px solid #E8E8E8",
            borderRadius:999, padding:"6px 14px", fontSize:12, fontWeight:700,
            cursor:"pointer", display:"flex", alignItems:"center", gap:6, fontFamily:"inherit",
          }}>
            {f.label}
            <span style={{
              background: filter === f.key ? "rgba(255,255,255,.25)" : "#f0f0f0",
              color:      filter === f.key ? "white" : "#888",
              borderRadius:999, padding:"1px 7px", fontSize:11, fontWeight:800,
            }}>{f.count}</span>
          </button>
        ))}

        {/* Pesquisa */}
        <div style={{marginLeft:"auto",display:"flex",alignItems:"center",gap:8,background:"white",border:"1.5px solid #E8E8E8",borderRadius:999,padding:"6px 16px",minWidth:200}}>
          <svg viewBox="0 0 24 24" fill="none" stroke="#bbb" strokeWidth="2" width="14" height="14"><circle cx="11" cy="11" r="7"/><line x1="16.5" y1="16.5" x2="22" y2="22"/></svg>
          <input value={search} onChange={e => setSearch(e.target.value)}
            placeholder={t("history.search_placeholder")}
            style={{border:"none",outline:"none",fontSize:13,fontWeight:600,color:"#1A1A1A",background:"none",width:"100%",fontFamily:"inherit"}}
          />
        </div>
      </div>

      {/* Lista */}
      {grouped.length === 0 ? (
        <div style={{background:"white",borderRadius:14,padding:48,textAlign:"center",boxShadow:"0 2px 8px rgba(0,0,0,.07)"}}>
          <div style={{fontSize:32,marginBottom:10,color:"#ddd"}}>🔍</div>
          <div style={{fontSize:15,fontWeight:800,color:"#ccc"}}>{t("history.no_results")}</div>
        </div>
      ) : grouped.map(({ day, items }) => (
        <div key={day} style={{marginBottom:28}}>
          <div style={{display:"flex",alignItems:"center",gap:10,marginBottom:12}}>
            <span style={{fontSize:11,fontWeight:800,color:"#aaa",textTransform:"uppercase",letterSpacing:.8,whiteSpace:"nowrap"}}>{dayLabel(day, t, i18n.language)}</span>
            <div style={{flex:1,height:1,background:"#E8E8E8"}}/>
            <span style={{fontSize:11,fontWeight:700,color:"#ccc",whiteSpace:"nowrap"}}>{items.length} {t("history.loans")}</span>
          </div>

          <div style={{background:"white",borderRadius:14,boxShadow:"0 2px 8px rgba(0,0,0,.07)",overflow:"hidden"}}>
            {items.map((l, i) => {
              const returned = !!l.returnDate;
              const dot   = returned ? GREEN : "#F97316";
              const bg    = returned ? "#edfada" : "#fff4eb";
              const color = returned ? "#3a8a0e" : "#c85a00";
              const label = returned ? t("history.status_returned") : t("history.status_in_progress");
              return (
                <div key={i} style={{display:"flex",alignItems:"center",gap:16,padding:"14px 20px",borderBottom: i < items.length-1 ? "1px solid #f5f5f5" : "none"}}>
                  <div style={{width:10,height:10,borderRadius:"50%",background:dot,flexShrink:0}}/>
                  <span style={{fontSize:11,fontWeight:800,padding:"3px 10px",borderRadius:999,background:bg,color,whiteSpace:"nowrap",flexShrink:0,minWidth:84,textAlign:"center"}}>
                    {label}
                  </span>
                  <div style={{flex:1,minWidth:0}}>
                    <div style={{fontSize:14,fontWeight:700,color:"#1A1A1A",whiteSpace:"nowrap",overflow:"hidden",textOverflow:"ellipsis"}}>
                      {l.tool?.description || l.id?.toolId || "—"}
                    </div>
                    <div style={{display:"flex",alignItems:"center",gap:12,marginTop:3,flexWrap:"wrap"}}>
                      <span style={{display:"flex",alignItems:"center",gap:4,fontSize:12,color:"#aaa",fontWeight:600}}>
                        <IconUser/>
                        {l.employee
                          ? (`${l.employee.firstName || ""} ${l.employee.lastName || ""}`.trim() || l.id?.employeeId)
                          : l.id?.employeeId}
                        {(!l.employee || l.employee.deletedAt) && (
                          <span style={{marginLeft:6,fontSize:11,fontWeight:800,color:"#e06c75",background:"#fdeaea",borderRadius:6,padding:"1px 6px"}}>
                            {t("history.removed_tag")}
                          </span>
                        )}
                      </span>
                      <span style={{display:"flex",alignItems:"center",gap:4,fontSize:12,color:"#aaa",fontWeight:600}}>
                        <IconTool/>ID: {l.tool?.id || l.id?.toolId}
                      </span>
                      {returned && (
                        <span style={{fontSize:12,color:"#aaa",fontWeight:600}}>
                          {t("history.returned_at", { date: formatDate(l.returnDate, t, i18n.language) })}
                        </span>
                      )}
                    </div>
                  </div>
                  <div style={{fontSize:12,fontWeight:700,color:"#bbb",whiteSpace:"nowrap",flexShrink:0}}>
                    {formatDate(l.id?.withdrawalDate, t, i18n.language)}
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      ))}
    </>
  );
}