import { useTranslation } from "react-i18next";
import { GREEN } from "../Shared";

const ALERT_COLORS = {
  danger:  { bg:"#fdeaea", border:"#fca5a5", dot:"#E53535" },
  warning: { bg:"#fff9f0", border:"#fed7aa", dot:"#F97316" },
  info:    { bg:"#f0fbe6", border:"#c3e8a0", dot:"#6DC02E" },
};

export default function Alerts({ tools, cabinets }) {
  const { t } = useTranslation();

  const alerts = [
    // Armários OFFLINE
    ...cabinets
      .filter(c => c.networkStatus === "OFFLINE")
      .map(c => ({
        type: "danger",
        title: t("alerts.cabinet_offline", { id: c.id }),
        sub: t("alerts.no_heartbeat", { location: c.location }),
        time: t("alerts.time_now"),
      })),

    // Ferramentas em uso (levantadas)
    ...tools
      .filter(t => t.status === "IN_USE" || t.currentStatus === "IN_USE")
      .map(t => ({
        type: "warning",
        title: t("alerts.tool_in_use", { description: t.description }),
        sub: `ID: ${t.id}`,
        time: t("alerts.time_in_progress"),
      })),

    // Ferramentas desaparecidas
    ...tools
      .filter(t => t.status === "MISSING" || t.currentStatus === "MISSING")
      .map(t => ({
        type: "danger",
        title: t("alerts.tool_missing", { description: t.description }),
        sub: t("alerts.no_return", { id: t.id }),
        time: t("alerts.time_pending"),
      })),
  ];

  return (
    <>
      <div style={{marginBottom:22}}>
        <h2 style={{fontSize:22,fontWeight:900}}>{t("alerts.title")}</h2>
        <p style={{fontSize:13,color:"#aaa",marginTop:3,fontWeight:500}}>{t("alerts.subtitle")}</p>
      </div>

      {alerts.length === 0 ? (
        <div style={{background:"white",borderRadius:14,padding:48,textAlign:"center",boxShadow:"0 2px 8px rgba(0,0,0,.07)"}}>
          <div style={{fontSize:36,marginBottom:12,color:GREEN}}>✓</div>
          <div style={{fontSize:16,fontWeight:800}}>{t("alerts.no_alerts")}</div>
          <div style={{fontSize:13,color:"#aaa",marginTop:6}}>{t("alerts.compliance")}</div>
        </div>
      ) : (
        alerts.map((a, i) => {
          const c = ALERT_COLORS[a.type];
          return (
            <div key={i} style={{background:"white",borderRadius:14,boxShadow:"0 2px 8px rgba(0,0,0,.07)",padding:"20px 24px",marginBottom:12,display:"flex",alignItems:"center",gap:16,borderLeft:`4px solid ${c.dot}`}}>
              <div style={{width:44,height:44,borderRadius:12,background:c.bg,border:`1px solid ${c.border}`,display:"flex",alignItems:"center",justifyContent:"center",flexShrink:0}}>
                <div style={{width:10,height:10,borderRadius:"50%",background:c.dot}}/>
              </div>
              <div style={{flex:1}}>
                <div style={{fontSize:14,fontWeight:700}}>{a.title}</div>
                <div style={{fontSize:12,color:"#aaa",marginTop:3,fontWeight:500}}>{a.sub}</div>
              </div>
              <div style={{fontSize:11,fontWeight:700,color:"#bbb",whiteSpace:"nowrap"}}>{a.time}</div>
            </div>
          );
        })
      )}
    </>
  );
}