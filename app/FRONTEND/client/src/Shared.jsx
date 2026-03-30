// ── Cores globais ─────────────────────────────────────────────────────────────
export const GREEN  = "#6DC02E";
export const ORANGE = "#F97316";

// ── Dados iniciais ────────────────────────────────────────────────────────────
export const INITIAL_TOOLS = [
  {id:1,name:"Chave de Caixa 13mm",status:"available",cabinet:"A1",slot:1,user:null},
  {id:2,name:"Chave de Caixa 17mm",status:"out",cabinet:"A1",slot:2,user:"J. Santos"},
  {id:3,name:"Alicate Universal",status:"available",cabinet:"A1",slot:3,user:null},
  {id:4,name:"Roquete 3/8",status:"out",cabinet:"A2",slot:1,user:"M. Costa"},
  {id:5,name:"Chave de Torque",status:"available",cabinet:"A2",slot:2,user:null},
  {id:6,name:"Lanterna LED",status:"available",cabinet:"A2",slot:3,user:null},
  {id:7,name:"Alicate de Corte",status:"maintenance",cabinet:"B1",slot:1,user:null},
  {id:8,name:"Chave de Fendas PH2",status:"available",cabinet:"B1",slot:2,user:null},
  {id:9,name:"Chave Estrela T40",status:"available",cabinet:"B2",slot:1,user:null},
  {id:10,name:"Espelho de Inspecção",status:"out",cabinet:"B2",slot:2,user:"P. Ferreira"},
];

export const INITIAL_CABINETS = [
  {id:"A1",hangar:"Hangar 1",locked:true},
  {id:"A2",hangar:"Hangar 1",locked:true},
  {id:"B1",hangar:"Hangar 2",locked:false},
  {id:"B2",hangar:"Hangar 2",locked:true},
];

export const INITIAL_USERS = [
  {id:1,name:"João Santos",code:"JS01",dept:"Airframe"},
  {id:2,name:"Maria Costa",code:"MC02",dept:"Engines"},
  {id:3,name:"Pedro Ferreira",code:"PF03",dept:"Avionics"},
];

export const HERO_MAP = {
  dashboard: ["Gestão de\nFerramentas", "Sistema centralizado de armários inteligentes TAP Maintenance"],
  cabinets:  ["Armários\nInteligentes", "Gestão e monitorização em tempo real"],
  tools:     ["Inventário de\nFerramentas", "Rastreio completo de ferramentas e equipamentos"],
  users:     ["Gestão de\nTécnicos", "Rastreio de ferramentas por utilizador"],
  alerts:    ["Alertas do\nSistema", "Notificações e avisos em tempo real"],
  history:   ["Histórico de\nOperações", "Registo completo de todas as atividades nos armários"],
};

// ── Funções utilitárias ───────────────────────────────────────────────────────
export const ini = n => n.split(" ").map(x => x[0]).join("").slice(0,2).toUpperCase();

export const cabStats = (tools, id) => {
  const t = tools.filter(x => x.cabinet === id);
  return { total: t.length, avail: t.filter(x => x.status === "available").length };
};

// ── Ícones SVG ────────────────────────────────────────────────────────────────
export const IconSearch    = () => <svg viewBox="0 0 24 24" fill="none" stroke="#555" strokeWidth="2" width="16" height="16" style={{display:"block"}}><circle cx="11" cy="11" r="7"/><line x1="16.5" y1="16.5" x2="22" y2="22"/></svg>;
export const IconUser      = () => <svg viewBox="0 0 24 24" fill="none" stroke="#555" strokeWidth="2" width="16" height="16" style={{display:"block"}}><circle cx="12" cy="8" r="4"/><path d="M4 20c0-4 3.6-7 8-7s8 3 8 7"/></svg>;
export const IconTool      = () => <svg viewBox="0 0 24 24" fill="none" stroke="#666" strokeWidth="1.8" width="18" height="18" style={{display:"block"}}><path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"/></svg>;
export const IconCabinet   = () => <svg viewBox="0 0 24 24" fill="none" stroke="#666" strokeWidth="1.8" width="18" height="18" style={{display:"block"}}><rect x="3" y="4" width="18" height="18" rx="2"/><path d="M3 9h18M9 4v5M15 4v5"/></svg>;
export const IconUsers     = () => <svg viewBox="0 0 24 24" fill="none" stroke="#666" strokeWidth="1.8" width="18" height="18" style={{display:"block"}}><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75"/></svg>;
export const IconClipboard = () => <svg viewBox="0 0 24 24" fill="none" stroke="#666" strokeWidth="1.8" width="18" height="18" style={{display:"block"}}><path d="M9 5H7a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2h-2"/><rect x="9" y="3" width="6" height="4" rx="1"/><path d="M9 12h6M9 16h4"/></svg>;
export const IconSwap      = () => <svg viewBox="0 0 24 24" fill="none" stroke="#888" strokeWidth="2.2" width="15" height="15" style={{display:"block"}}><path d="M7 16V4m0 0L3 8m4-4 4 4M17 8v12m0 0 4-4m-4 4-4-4"/></svg>;
export const IconClock     = () => <svg viewBox="0 0 24 24" fill="none" stroke={GREEN} strokeWidth="2" width="16" height="16" style={{display:"block"}}><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>;
export const IconGrid      = () => <svg viewBox="0 0 24 24" fill="none" stroke={GREEN} strokeWidth="2" width="16" height="16" style={{display:"block"}}><rect x="3" y="4" width="18" height="18" rx="2"/><path d="M3 9h18"/></svg>;
export const IconCheck     = () => <svg viewBox="0 0 24 24" fill="none" stroke="#3a8a0e" strokeWidth="1.8" width="22" height="22" style={{display:"block"}}><polyline points="20 6 9 17 4 12"/></svg>;
export const IconWarning   = () => <svg viewBox="0 0 24 24" fill="none" stroke="#b81b1b" strokeWidth="1.8" width="22" height="22" style={{display:"block"}}><path d="M10.29 3.86 1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>;

// ── Componentes pequenos reutilizáveis ────────────────────────────────────────
export const Badge = ({ status }) => {
  const map = {
    available:   ["#edfada","#3a8a0e","Disponível"],
    out:         ["#fff4eb","#c85a00","Em Uso"],
    maintenance: ["#fdeaea","#b81b1b","Manutenção"],
  };
  const [bg, color, label] = map[status] || ["#eee","#999","?"];
  return (
    <span style={{fontSize:11,fontWeight:800,padding:"4px 10px",borderRadius:999,whiteSpace:"nowrap",background:bg,color}}>
      {label}
    </span>
  );
};

export const Modal = ({ open, onClose, title, children }) => {
  if (!open) return null;
  return (
    <div
      onClick={e => e.target === e.currentTarget && onClose()}
      style={{position:"fixed",inset:0,background:"rgba(0,0,0,.45)",zIndex:99999,display:"flex",alignItems:"center",justifyContent:"center",backdropFilter:"blur(3px)"}}
    >
      <div style={{background:"white",borderRadius:20,padding:36,width:"100%",maxWidth:460,boxShadow:"0 24px 64px rgba(0,0,0,.2)"}}>
        <div style={{display:"flex",justifyContent:"space-between",alignItems:"center",marginBottom:26}}>
          <h3 style={{fontSize:20,fontWeight:900}}>{title}</h3>
          <button onClick={onClose} style={{background:"none",border:"none",fontSize:18,cursor:"pointer",color:"#bbb",width:32,height:32,borderRadius:"50%",display:"flex",alignItems:"center",justifyContent:"center"}}>✕</button>
        </div>
        {children}
      </div>
    </div>
  );
};

export const Field = ({ label, children }) => (
  <div style={{marginBottom:16}}>
    <label style={{display:"block",fontSize:11,fontWeight:800,color:"#999",marginBottom:6,textTransform:"uppercase",letterSpacing:.6}}>
      {label}
    </label>
    {children}
  </div>
);

export const inputStyle = {
  width:"100%", padding:"11px 14px", border:"1.5px solid #E8E8E8",
  borderRadius:10, fontSize:14, fontWeight:600, color:"#1A1A1A",
  outline:"none", background:"white", fontFamily:"inherit",
};

export const btnGreen = {
  background:GREEN, color:"white", border:"none", borderRadius:999,
  padding:"11px 24px", cursor:"pointer", fontSize:13, fontWeight:800,
};