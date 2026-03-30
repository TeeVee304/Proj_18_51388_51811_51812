import { GREEN } from "../Shared";

const ALERT_COLORS = {
  danger:  { bg:"#fdeaea", border:"#fca5a5", dot:"#E53535" },
  warning: { bg:"#fff9f0", border:"#fed7aa", dot:"#F97316" },
  info:    { bg:"#f0fbe6", border:"#c3e8a0", dot:"#6DC02E" },
};

export default function Alerts({ tools, cabinets }) {
  const alerts = [
    ...cabinets.filter(c => !c.locked).map(c => ({
      type: "danger",
      title: `Armário ${c.id} está aberto`,
      sub: `${c.hangar} — Nenhum técnico registado como responsável`,
      time: "Agora",
    })),
    ...tools.filter(t => t.status === "out").map(t => ({
      type: "warning",
      title: `Ferramenta em uso: ${t.name}`,
      sub: `Técnico: ${t.user} · Armário ${t.cabinet} · Slot ${t.slot}`,
      time: "Em curso",
    })),
    ...tools.filter(t => t.status === "maintenance").map(t => ({
      type: "info",
      title: `Em manutenção: ${t.name}`,
      sub: `Armário ${t.cabinet} · Slot ${t.slot}`,
      time: "Pendente",
    })),
  ];

  return (
    <>
      <div style={{marginBottom:22}}>
        <h2 style={{fontSize:22,fontWeight:900}}>Alertas do Sistema</h2>
        <p style={{fontSize:13,color:"#aaa",marginTop:3,fontWeight:500}}>Notificações e avisos em tempo real</p>
      </div>

      {alerts.length === 0 ? (
        <div style={{background:"white",borderRadius:14,padding:48,textAlign:"center",boxShadow:"0 2px 8px rgba(0,0,0,.07)"}}>
          <div style={{fontSize:36,marginBottom:12,color:GREEN}}>✓</div>
          <div style={{fontSize:16,fontWeight:800}}>Sem alertas activos</div>
          <div style={{fontSize:13,color:"#aaa",marginTop:6}}>Todos os armários e ferramentas estão em conformidade</div>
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