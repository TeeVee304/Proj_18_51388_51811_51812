import { useState, useEffect, useCallback } from "react";
import {
  GREEN, HERO_MAP,
  IconSearch, IconUser, IconTool, IconCabinet, IconUsers, IconClipboard, IconSwap,
} from "./Shared";
import { getCabinets, getTools, getEmployees } from "./api";
import Dashboard from "./pages/Dashboard";
import Closets   from "./pages/Closets";
import Tools     from "./pages/Tools";
import Users     from "./pages/Users";
import Alerts    from "./pages/Alerts";
import History   from "./pages/History";
import Login     from "./pages/Login";

const NAV_ITEMS = [
  { id:"dashboard", label:"Dashboard"   },
  { id:"cabinets",  label:"Armários"    },
  { id:"tools",     label:"Ferramentas" },
  { id:"users",     label:"Técnicos"    },
  { id:"alerts",    label:"Alertas"     },
  { id:"history",   label:"Histórico"   },
];

export default function App() {
  const [tools,     setTools]     = useState([]);
  const [cabinets,  setCabinets]  = useState([]);
  const [users,     setUsers]     = useState([]);
  const [tab,       setTab]       = useState("dashboard");
  const [apiOnline, setApiOnline] = useState(null);
  const [user,      setUser]      = useState(null);

  // Search bar filter state
  const [filterHangar,    setFilterHangar]    = useState("Todos");
  const [filterCabinetId, setFilterCabinetId] = useState("");
  const [filterStatus,    setFilterStatus]    = useState("Todos");

  // Derived filtered cabinets used by Dashboard and Closets
  const filteredCabinets = cabinets.filter(c => {
    if (filterHangar !== "Todos" && !c.location?.toLowerCase().includes(filterHangar.toLowerCase())) return false;
    if (filterCabinetId.trim() && !c.id?.toLowerCase().includes(filterCabinetId.trim().toLowerCase())) return false;
    if (filterStatus === "Disponível" && c.networkStatus !== "ONLINE") return false;
    if (filterStatus === "Offline"    && c.networkStatus !== "OFFLINE") return false;
    return true;
  });

  useEffect(() => {
    const saved = localStorage.getItem("stcsm_user");
    if (saved) setUser(JSON.parse(saved));
  }, []);

  const handleLogout = useCallback(() => {
    localStorage.removeItem("stcsm_token");
    localStorage.removeItem("stcsm_user");
    setUser(null);
  }, []);

  useEffect(() => {
    const handleUnauth = () => handleLogout();
    window.addEventListener("stcsm:unauthorized", handleUnauth);
    return () => window.removeEventListener("stcsm:unauthorized", handleUnauth);
  }, [handleLogout]);

  const reload = useCallback(async () => {
    if (!localStorage.getItem("stcsm_token")) return;
    try {
      const [t, c, u] = await Promise.all([getTools(), getCabinets(), getEmployees()]);
      setTools(t);
      setCabinets(c);
      setUsers(u);
      setApiOnline(true);
    } catch (err) {
      if (err?.message?.includes("401")) {
        handleLogout();
      } else {
        setApiOnline(false);
      }
    }
  }, [handleLogout]);

  useEffect(() => {
    if (user) reload();
  }, [reload, user]);

  const handleLoginSuccess = (userData) => {
    setUser({ username: userData.username, role: userData.role });
  };

  const go = (id) => { setTab(id); window.scrollTo({ top: 0, behavior: "smooth" }); };

  if (!user) {
    return <Login onLoginSuccess={handleLoginSuccess} />;
  }

  const [heroTitle, heroSub] = HERO_MAP[tab];

  return (
    <div style={{fontFamily:"'Mulish',sans-serif",background:"#f2f2f2",minHeight:"100vh",color:"#1a1a1a",width:"100%",overflowX:"hidden"}}>
      <style>{`
        @import url('https://fonts.googleapis.com/css2?family=Mulish:wght@400;500;600;700;800;900&display=swap');
        html,body{width:100%;overflow-x:hidden;margin:0;padding:0}
        *{box-sizing:border-box;margin:0;padding:0}
        button,input,select{font-family:'Mulish',sans-serif}
        .blink{width:6px;height:6px;border-radius:50%;background:#6DC02E;animation:blink 2s infinite;display:inline-block;flex-shrink:0}
        @keyframes blink{0%,100%{opacity:1}50%{opacity:.3}}
        .scard:hover{box-shadow:0 4px 24px rgba(0,0,0,.11)!important;transform:translateY(-2px)}
        .card:hover{box-shadow:0 4px 24px rgba(0,0,0,.11)!important}
        .ccard:hover{box-shadow:0 4px 24px rgba(0,0,0,.11)!important}
        .ucard:hover{box-shadow:0 4px 24px rgba(0,0,0,.11)!important}
        .qi:hover{background:#fafafa!important}
        .topnav-btn:hover{background:#f5f5f5!important}
        .btn-out:hover{background:#F5F5F5!important}
        .expbtn:hover{background:#F5F5F5!important}
        .bdel:hover{color:#E53535!important}
        .icon-btn:hover{background:#e8e8e8!important}
        .btn-g:hover{background:#5aaa22!important;transform:translateY(-1px)}
        .swap-btn:hover{background:#F5F5F5!important}
        tbody tr:hover{background:#fafafa}
      `}</style>

      {/* ── HERO ── */}
      <div style={{position:"relative",height:340,background:"linear-gradient(150deg,#2d6010 0%,#163008 55%,#0a1a04 100%)",overflow:"visible"}}>
        <div style={{position:"absolute",top:0,left:0,width:"42%",height:"100%",background:"linear-gradient(158deg,#6DC02E 52%,transparent 53%)",zIndex:1,overflow:"hidden"}}/>
        <div style={{position:"absolute",inset:0,display:"flex",alignItems:"center",paddingLeft:"6%",zIndex:2}}>
          <div>
            <div style={{fontSize:40,fontWeight:900,color:"white",lineHeight:1.08,letterSpacing:-.5}}>
              {heroTitle.split("\n").map((l,i) => <span key={i}>{l}{i===0 && <br/>}</span>)}
            </div>
            <div style={{fontSize:14,color:"rgba(255,255,255,.82)",marginTop:10,fontWeight:600}}>{heroSub}</div>
          </div>
        </div>

        {/* ── TOPBAR PILL fixa ── */}
        <div style={{position:"fixed",top:12,left:"50%",transform:"translateX(-50%)",width:"calc(100% - 48px)",zIndex:9999}}>
          <div style={{background:"white",borderRadius:999,padding:"0 28px",height:58,display:"flex",alignItems:"center",justifyContent:"space-between",boxShadow:"0 4px 24px rgba(0,0,0,.18)"}}>

            {/* Logo */}
            <div style={{display:"flex",alignItems:"center",cursor:"pointer",flexShrink:0}}>
              <img
                src="https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEhI3nCEjr5r7Q44CgrE6rAWzW7kgXsxtBQ-bnwk6GNdrY6Fg18VpkJ5RynIa4iQPIKbW4tlFndnODJdILrHLNhe-Z_bMoVHLcd7AySxUqcZeBQTjiyMC9Kg-q1X3X8pepA8Vb3KkxOzpN8/s1600/logo_TAP_ME.gif"
                style={{height:36}} alt="TAP"
                onError={e => { e.target.style.display="none"; e.target.nextSibling.style.display="flex"; }}
              />
              <div style={{display:"none",alignItems:"center"}}>
                <div style={{background:GREEN,color:"white",fontSize:15,fontWeight:900,letterSpacing:-1,padding:"4px 6px 4px 9px",borderRadius:"4px 0 0 4px",fontStyle:"italic",lineHeight:1}}>TP</div>
                <div style={{display:"flex",flexDirection:"column",lineHeight:1,padding:"3px 8px",border:"1.5px solid #ddd",borderLeft:"none",borderRadius:"0 4px 4px 0"}}>
                  <span style={{fontSize:7,fontWeight:800,letterSpacing:2,color:GREEN,textTransform:"uppercase"}}>Air</span>
                  <span style={{fontSize:10,fontWeight:800,letterSpacing:1.5,color:"#1A1A1A",textTransform:"uppercase",marginTop:1}}>Portugal</span>
                </div>
              </div>
              <div style={{width:1,height:28,background:"#e0e0e0",margin:"0 16px"}}/>
              <span style={{fontSize:11,fontWeight:700,color:"#888",letterSpacing:.3,whiteSpace:"nowrap"}}>Maintenance</span>
            </div>

            {/* Nav */}
            <nav style={{display:"flex",alignItems:"center",gap:2}}>
              {NAV_ITEMS.map(n => (
                <button key={n.id} className="topnav-btn" onClick={() => go(n.id)} style={{
                  background: tab === n.id ? GREEN : "none",
                  color:      tab === n.id ? "white" : "#4A4A4A",
                  border:"none",cursor:"pointer",padding:"7px 15px",borderRadius:999,
                  fontSize:13,fontWeight: tab === n.id ? 700 : 600,whiteSpace:"nowrap",
                }}>{n.label}</button>
              ))}
            </nav>

            {/* Right — status API */}
            <div style={{display:"flex",alignItems:"center",gap:6,flexShrink:0}}>
              <div style={{marginRight:12,textAlign:"right"}}>
                <div style={{fontSize:12,fontWeight:800,color:"#1A1A1A"}}>{user.username}</div>
                <div style={{fontSize:10,fontWeight:700,color:GREEN,textTransform:"uppercase"}}>{user.role}</div>
              </div>
              <button className="icon-btn" onClick={reload} title="Recarregar dados" style={{width:34,height:34,borderRadius:"50%",border:"none",background:"#f5f5f5",cursor:"pointer",display:"flex",alignItems:"center",justifyContent:"center"}}>
                <IconSearch/>
              </button>
              <button className="icon-btn" onClick={handleLogout} title="Sair da sessão" style={{width:34,height:34,borderRadius:"50%",border:"none",background:"#fdeaea",cursor:"pointer",display:"flex",alignItems:"center",justifyContent:"center",color:"#E53535"}}>
                <IconUser/>
              </button>
              {apiOnline === null && (
                <div style={{display:"flex",alignItems:"center",gap:6,padding:"5px 12px",background:"#f5f5f5",border:"1px solid #ddd",borderRadius:999,fontSize:11,fontWeight:700,color:"#999"}}>
                  A verificar...
                </div>
              )}
              {apiOnline === true && (
                <div style={{display:"flex",alignItems:"center",gap:6,padding:"5px 12px",background:"#f0fbe6",border:"1px solid #c3e8a0",borderRadius:999,fontSize:11,fontWeight:700,color:"#3a8a0e",whiteSpace:"nowrap"}}>
                  <span className="blink"/>Online
                </div>
              )}
              {apiOnline === false && (
                <div style={{display:"flex",alignItems:"center",gap:6,padding:"5px 12px",background:"#fdeaea",border:"1px solid #fca5a5",borderRadius:999,fontSize:11,fontWeight:700,color:"#b81b1b",whiteSpace:"nowrap"}}>
                  ● API offline
                </div>
              )}
            </div>

          </div>
        </div>
      </div>

      {/* ── SEARCH CARD ── */}
      <div style={{background:"white"}}>
        <div style={{width:"100%",padding:"0 3%",transform:"translateY(-50%)",position:"relative",zIndex:10}}>
          <div style={{background:"white",borderRadius:16,padding:"20px 28px 22px",boxShadow:"0 8px 40px rgba(0,0,0,.14)"}}>
            <div style={{display:"flex",alignItems:"center",justifyContent:"space-between",marginBottom:16}}>
              <div style={{display:"flex",gap:22,alignItems:"center"}}>
                {["Todos os Armários","Disponíveis","Com Alertas"].map((label,i) => (
                  <label key={i} style={{display:"flex",alignItems:"center",gap:8,cursor:"pointer",fontSize:13,fontWeight:600,color:"#4A4A4A",userSelect:"none"}}>
                    <div style={{width:18,height:18,borderRadius:"50%",border:`2px solid ${i===0?GREEN:"#ccc"}`,display:"flex",alignItems:"center",justifyContent:"center",flexShrink:0}}>
                      {i===0 && <div style={{width:9,height:9,borderRadius:"50%",background:GREEN}}/>}
                    </div>
                    {label}
                  </label>
                ))}
              </div>
              <div style={{fontSize:12,fontWeight:700,color:"#999"}}>
                <strong style={{color:GREEN,fontSize:15}}>{filteredCabinets.length}</strong> armários ativos
              </div>
            </div>
            <div style={{display:"grid",gridTemplateColumns:"1fr 36px 1fr 1fr auto",alignItems:"center",gap:"0 4px",minWidth:0,overflowX:"auto"}}>
              {[
                { lbl:"Hangar",  el:<div style={{display:"flex",alignItems:"center",gap:6}}><span style={{background:GREEN,color:"white",fontSize:10,fontWeight:800,padding:"2px 6px",borderRadius:5,flexShrink:0}}>H</span><select value={filterHangar} onChange={e=>setFilterHangar(e.target.value)} style={{border:"none",outline:"none",fontSize:14,fontWeight:700,color:"#1A1A1A",background:"none",width:"100%",fontFamily:"inherit"}}><option>Todos</option><option>Hangar 1</option><option>Hangar 2</option></select></div> },
                null,
                { lbl:"Armário", el:<input value={filterCabinetId} onChange={e=>setFilterCabinetId(e.target.value)} placeholder="ex: A1, B2..." style={{border:"none",outline:"none",fontSize:14,fontWeight:700,color:"#1A1A1A",background:"none",width:"100%"}}/> },
                { lbl:"Estado",  el:<select value={filterStatus} onChange={e=>setFilterStatus(e.target.value)} style={{border:"none",outline:"none",fontSize:14,fontWeight:700,color:"#1A1A1A",background:"none",width:"100%",fontFamily:"inherit"}}><option>Todos</option><option>Disponível</option><option>Offline</option></select> },
              ].map((f, i) => f === null
                ? <button key={i} className="swap-btn" style={{width:32,height:32,borderRadius:"50%",border:"1.5px solid #E8E8E8",background:"white",cursor:"pointer",display:"flex",alignItems:"center",justifyContent:"center"}}><IconSwap/></button>
                : <div key={i} style={{padding:"0 20px",borderRight:i<3?"1px solid #E8E8E8":"none",...(i===0?{paddingLeft:0}:{})}}>
                    <div style={{fontSize:10,fontWeight:800,color:"#aaa",textTransform:"uppercase",letterSpacing:.6,marginBottom:4}}>{f.lbl}</div>
                    <div style={{fontSize:14,fontWeight:700,color:"#1A1A1A"}}>{f.el}</div>
                  </div>
              )}
              <div>
                <button className="btn-g" onClick={()=>{setFilterHangar(filterHangar);setFilterCabinetId(filterCabinetId);setFilterStatus(filterStatus);}} style={{background:GREEN,color:"white",border:"none",borderRadius:999,padding:"12px 28px",cursor:"pointer",fontSize:14,fontWeight:800,marginLeft:14}}>Pesquisar</button>
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* ── QUICK BAR ── */}
      <div style={{background:"white",boxShadow:"0 1px 0 #E8E8E8,0 2px 10px rgba(0,0,0,.05)",marginTop:-1}}>
        <div style={{width:"100%",display:"flex"}}>
          {[
            { label:"Adicionar Ferramenta", sub:"Registar nova ferramenta",     icon:<IconTool/>,      action:() => go("tools")    },
            { label:"Novo Armário",         sub:"Adicionar armário inteligente", icon:<IconCabinet/>,   action:() => go("cabinets") },
            { label:"Novo Técnico",         sub:"Adicionar utilizador",          icon:<IconUsers/>,     action:() => go("users")    },
            { label:"Ver Inventário",       sub:"Lista de ferramentas",          icon:<IconClipboard/>, action:() => go("tools")    },
          ].map((q, i) => (
            <div key={i} className="qi" onClick={q.action} style={{flex:1,display:"flex",alignItems:"center",gap:12,padding:"18px 32px",cursor:"pointer",borderRight:i<3?"1px solid #E8E8E8":"none",transition:"background .15s"}}>
              <div style={{width:36,height:36,borderRadius:"50%",background:"#F5F5F5",display:"flex",alignItems:"center",justifyContent:"center",flexShrink:0}}>{q.icon}</div>
              <div>
                <div style={{fontSize:13,fontWeight:700,color:"#1A1A1A"}}>{q.label}</div>
                <div style={{fontSize:11,color:"#999",fontWeight:500,marginTop:1}}>{q.sub}</div>
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* ── PAGE BODY ── */}
      <div style={{width:"100%",padding:"36px 3% 80px"}}>
        {tab === "dashboard" && <Dashboard tools={tools} cabinets={filteredCabinets}/>}
        {tab === "cabinets"  && <Closets   tools={tools} cabinets={filteredCabinets} setCabinets={setCabinets} reload={reload}/>}
        {tab === "tools"     && <Tools     tools={tools} setTools={setTools} cabinets={cabinets} reload={reload}/>}
        {tab === "users"     && <Users     tools={tools} users={users} setUsers={setUsers} reload={reload}/>}
        {tab === "alerts"    && <Alerts    tools={tools} cabinets={cabinets}/>}
        {tab === "history"   && <History/>}
      </div>
    </div>
  );
}