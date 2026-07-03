import { useTranslation } from "react-i18next";
import { GREEN, IconTool, IconCheck, IconUser, IconWarning, IconGrid, IconClock } from "../Shared";

// Mapeamento dos campos reais do backend para o que o Dashboard precisa
function toolStatus(t) {
  if (t.currentStatus === "IN_CABINET") return "available";
  if (t.currentStatus === "IN_USE")     return "out";
  return "maintenance"; // MISSING
}

export default function Dashboard({ tools, cabinets }) {
  const { t, i18n } = useTranslation();
  const total = tools.length;
  const avail = tools.filter(t => t.currentStatus === "IN_CABINET").length;
  const inUse = tools.filter(t => t.currentStatus === "IN_USE").length;
  const maint = tools.filter(t => t.currentStatus === "MISSING").length;

  return (
    <>
      {/* ── Cards de estatísticas ── */}
      <div style={{display:"grid",gridTemplateColumns:"repeat(auto-fit,minmax(180px,1fr))",gap:16,marginBottom:28}}>
        {[
          { icon:<IconTool/>,    bg:"#edfada", val:total, lbl: t("dashboard.total_tools")       },
          { icon:<IconCheck/>,   bg:"#edfada", val:avail, lbl: t("dashboard.available_tools") },
          { icon:<IconUser/>,    bg:"#fff4eb", val:inUse, lbl: t("dashboard.in_use_tools")      },
          { icon:<IconWarning/>, bg:"#fdeaea", val:maint, lbl: t("dashboard.missing_tools")     },
        ].map((s, i) => (
          <div key={i} className="scard" style={{background:"white",borderRadius:14,boxShadow:"0 2px 8px rgba(0,0,0,.07)",padding:22,display:"flex",alignItems:"center",gap:16,transition:"box-shadow .15s,transform .15s"}}>
            <div style={{width:48,height:48,borderRadius:12,background:s.bg,display:"flex",alignItems:"center",justifyContent:"center",flexShrink:0}}>
              {s.icon}
            </div>
            <div>
              <div style={{fontSize:30,fontWeight:900,lineHeight:1}}>{s.val}</div>
              <div style={{fontSize:10,color:"#999",fontWeight:700,marginTop:4,textTransform:"uppercase",letterSpacing:.6}}>{s.lbl}</div>
            </div>
          </div>
        ))}
      </div>

      {/* ── Estado dos armários + ferramentas em uso ── */}
      <div style={{display:"grid",gridTemplateColumns:"repeat(auto-fit,minmax(320px,1fr))",gap:20}}>

        <div className="card" style={{background:"white",borderRadius:14,boxShadow:"0 2px 8px rgba(0,0,0,.07)",padding:24}}>
          <div style={{fontSize:14,fontWeight:800,marginBottom:18,display:"flex",alignItems:"center",gap:8}}>
            <IconGrid/>{t("dashboard.cabinet_status")}
          </div>
          {cabinets.length === 0 && (
            <p style={{fontSize:13,color:"#ccc",fontWeight:600}}>{t("dashboard.no_cabinets")}</p>
          )}
          {cabinets.map(c => {
            const cabinetTools = tools.filter(t => {
              // sem alocação no frontend — mostramos total de ferramentas IN_CABINET ou IN_USE
              return true; // placeholder; a contagem real vem do backend via getCabinetTools
            });
            const online = c.networkStatus === "ONLINE";
            return (
              <div key={c.id} style={{display:"flex",alignItems:"center",padding:"12px 0",borderBottom:"1px solid #E8E8E8"}}>
                <div style={{width:36,height:36,borderRadius:8,fontSize:12,fontWeight:900,display:"flex",alignItems:"center",justifyContent:"center",marginRight:12,flexShrink:0,background:online?"#edfada":"#fdeaea",color:online?"#3a8a0e":"#b81b1b"}}>
                  {c.id}
                </div>
                <div style={{flex:1}}>
                  <div style={{fontSize:14,fontWeight:700}}>{t("dashboard.cabinet_label")} {c.id}</div>
                  <div style={{fontSize:12,color:"#aaa",marginTop:2,fontWeight:500}}>{c.location}</div>
                </div>
                <div style={{fontSize:11,fontWeight:800,minWidth:72,textAlign:"right",color:online?"#3a8a0e":"#b81b1b"}}>
                  {online ? "Online" : "Offline"}
                </div>
              </div>
            );
          })}
        </div>

        <div className="card" style={{background:"white",borderRadius:14,boxShadow:"0 2px 8px rgba(0,0,0,.07)",padding:24}}>
          <div style={{fontSize:14,fontWeight:800,marginBottom:18,display:"flex",alignItems:"center",gap:8}}>
            <IconClock/>{t("dashboard.tools_in_use")}
          </div>
          {tools.filter(t => t.currentStatus === "IN_USE").length === 0
            ? <p style={{fontSize:13,color:"#ccc",fontWeight:600}}>{t("dashboard.no_tools_in_use")}</p>
            : tools.filter(t => t.currentStatus === "IN_USE").map(tool => (
              <div key={tool.id} style={{padding:"10px 0",borderBottom:"1px solid #E8E8E8"}}>
                <div style={{fontSize:13,fontWeight:700}}>{tool.description}</div>
                <div style={{fontSize:12,color:"#aaa",marginTop:2,fontWeight:500}}>
                  ID: {tool.id} · {t("dashboard.last_updated")}{tool.lastUpdated ? new Date(tool.lastUpdated).toLocaleString(i18n.language === "pt" ? "pt-PT" : "en-US") : "—"}
                </div>
              </div>
            ))
          }
        </div>

      </div>
    </>
  );
}