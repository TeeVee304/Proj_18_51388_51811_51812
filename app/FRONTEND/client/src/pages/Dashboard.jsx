import { GREEN, cabStats, IconTool, IconCheck, IconUser, IconWarning, IconGrid, IconClock } from "../Shared";

export default function Dashboard({ tools, cabinets }) {
  const total = tools.length;
  const avail = tools.filter(t => t.status === "available").length;
  const inUse = tools.filter(t => t.status === "out").length;
  const maint = tools.filter(t => t.status === "maintenance").length;

  return (
    <>
      {/* ── Cards de estatísticas ── */}
      <div style={{display:"grid",gridTemplateColumns:"repeat(auto-fit,minmax(180px,1fr))",gap:16,marginBottom:28}}>
        {[
          { icon:<IconTool/>,    bg:"#edfada", val:total, lbl:"Total" },
          { icon:<IconCheck/>,   bg:"#edfada", val:avail, lbl:"Disponíveis" },
          { icon:<IconUser/>,    bg:"#fff4eb", val:inUse, lbl:"Em Uso" },
          { icon:<IconWarning/>, bg:"#fdeaea", val:maint, lbl:"Manutenção" },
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
            <IconGrid/>Estado dos Armários
          </div>
          {cabinets.map(c => {
            const { total: t, avail: a } = cabStats(tools, c.id);
            const pct = t ? Math.round(a / t * 100) : 0;
            return (
              <div key={c.id} style={{display:"flex",alignItems:"center",padding:"12px 0",borderBottom:"1px solid #E8E8E8"}}>
                <div style={{width:36,height:36,borderRadius:8,fontSize:12,fontWeight:900,display:"flex",alignItems:"center",justifyContent:"center",marginRight:12,flexShrink:0,background:c.locked?"#edfada":"#fdeaea",color:c.locked?"#3a8a0e":"#b81b1b"}}>
                  {c.id}
                </div>
                <div style={{flex:1}}>
                  <div style={{fontSize:14,fontWeight:700}}>Armário {c.id} — {c.hangar}</div>
                  <div style={{fontSize:12,color:"#aaa",marginTop:2,fontWeight:500}}>{a}/{t} disponíveis</div>
                </div>
                <div style={{width:72,margin:"0 14px"}}>
                  <div style={{height:4,background:"#eee",borderRadius:999,overflow:"hidden"}}>
                    <div style={{height:"100%",background:GREEN,borderRadius:999,width:`${pct}%`}}/>
                  </div>
                </div>
                <div style={{fontSize:11,fontWeight:800,minWidth:64,textAlign:"right",color:c.locked?"#3a8a0e":"#b81b1b"}}>
                  {c.locked ? "Trancado" : "Aberto"}
                </div>
              </div>
            );
          })}
        </div>

        <div className="card" style={{background:"white",borderRadius:14,boxShadow:"0 2px 8px rgba(0,0,0,.07)",padding:24}}>
          <div style={{fontSize:14,fontWeight:800,marginBottom:18,display:"flex",alignItems:"center",gap:8}}>
            <IconClock/>Ferramentas em Uso
          </div>
          {tools.filter(t => t.status === "out").length === 0
            ? <p style={{fontSize:13,color:"#ccc",fontWeight:600}}>Nenhuma ferramenta em uso.</p>
            : tools.filter(t => t.status === "out").map(t => (
              <div key={t.id} style={{padding:"10px 0",borderBottom:"1px solid #E8E8E8"}}>
                <div style={{fontSize:13,fontWeight:700}}>{t.name}</div>
                <div style={{fontSize:12,color:"#aaa",marginTop:2,fontWeight:500}}>{t.user} · Armário {t.cabinet}</div>
              </div>
            ))
          }
        </div>

      </div>
    </>
  );
}