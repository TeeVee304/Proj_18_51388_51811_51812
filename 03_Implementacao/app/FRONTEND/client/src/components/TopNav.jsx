import React from "react";
import { useTranslation } from "react-i18next";
import { GREEN, IconReload, IconUser } from "../Shared";
import { can } from "../roles";

const NAV_ITEMS = [
  { id:"dashboard" },
  { id:"shifts",  requires:"view:shifts"  },
  { id:"cabinets", requires:"view:cabinets" },
  { id:"tools",   requires:"view:tools"   },
  { id:"users",   requires:"view:users"   },
  { id:"alerts",  requires:"view:alerts"  },
  { id:"clearance", requires:"view:clearance" },
  { id:"history", requires:"view:history" },
];

export default function TopNav({ tab, go, user, reload, handleLogout, apiOnline }) {
  const { t, i18n } = useTranslation();

  return (
    <div style={{position:"fixed",top:12,left:"50%",transform:"translateX(-50%)",width:"calc(100% - 48px)",zIndex:9999}}>
      <div style={{background:"white",borderRadius:999,padding:"0 28px",height:58,display:"flex",alignItems:"center",justifyContent:"space-between",boxShadow:"0 4px 24px rgba(0,0,0,.18)"}}>

        {/* Logo */}
        <div style={{display:"flex",alignItems:"center",cursor:"pointer",flexShrink:0}} onClick={() => go("dashboard")}>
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
          {NAV_ITEMS.filter(n => !n.requires || can(user, n.requires)).map(n => (
            <button key={n.id} className={`topnav-btn${tab === n.id ? " active" : ""}`} onClick={() => go(n.id)} style={{
              background: tab === n.id ? GREEN : "none",
              color:      tab === n.id ? "white" : "#4A4A4A",
              border:"none",cursor:"pointer",padding:"7px 15px",borderRadius:999,
              fontSize:13,fontWeight: tab === n.id ? 700 : 600,whiteSpace:"nowrap",
            }}>{t(`nav.${n.id}`)}</button>
          ))}
        </nav>

        {/* Right — status API */}
        <div style={{display:"flex",alignItems:"center",gap:6,flexShrink:0}}>
          <div style={{marginRight:12,textAlign:"right"}}>
            <div style={{fontSize:12,fontWeight:800,color:"#1A1A1A"}}>{user.username}</div>
            <div style={{fontSize:10,fontWeight:700,color:GREEN,textTransform:"uppercase"}}>{t(`users.role_${user.role.toLowerCase()}`)}</div>
          </div>
          <button className="icon-btn" onClick={reload} title={t("topnav.reload_title")} style={{width:34,height:34,borderRadius:"50%",border:"none",background:"#f5f5f5",cursor:"pointer",display:"flex",alignItems:"center",justifyContent:"center"}}>
            <IconReload/>
          </button>
          <select
            value={i18n.language || "en"}
            onChange={(e) => {
              const nextLng = e.target.value;
              i18n.changeLanguage(nextLng);
              localStorage.setItem("stcsm_lang", nextLng);
            }}
            title="Change Language / Mudar Idioma"
            style={{
              height: 34,
              borderRadius: 17,
              border: "1.5px solid #E8E8E8",
              background: "#ffffff",
              cursor: "pointer",
              padding: "0 10px",
              fontSize: 12,
              fontWeight: 800,
              color: "#4A4A4A",
              outline: "none",
              fontFamily: "inherit",
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              textAlign: "center"
            }}
          >
            <option value="en">EN</option>
            <option value="pt">PT</option>
          </select>
          <button className="icon-btn" onClick={handleLogout} title={t("topnav.logout_title")} style={{width:34,height:34,borderRadius:"50%",border:"none",background:"#fdeaea",cursor:"pointer",display:"flex",alignItems:"center",justifyContent:"center",color:"#E53535"}}>
            <IconUser/>
          </button>
          {apiOnline === null && (
            <div style={{display:"flex",alignItems:"center",gap:6,padding:"5px 12px",background:"#f5f5f5",border:"1px solid #ddd",borderRadius:999,fontSize:11,fontWeight:700,color:"#999"}}>
              {t("topnav.api_verifying")}
            </div>
          )}
          {apiOnline === true && (
            <div style={{display:"flex",alignItems:"center",gap:6,padding:"5px 12px",background:"#f0fbe6",border:"1px solid #c3e8a0",borderRadius:999,fontSize:11,fontWeight:700,color:"#3a8a0e",whiteSpace:"nowrap"}}>
              <span className="blink"/>{t("topnav.api_online")}
            </div>
          )}
          {apiOnline === false && (
            <div style={{display:"flex",alignItems:"center",gap:6,padding:"5px 12px",background:"#fdeaea",border:"1px solid #fca5a5",borderRadius:999,fontSize:11,fontWeight:700,color:"#b81b1b",whiteSpace:"nowrap"}}>
              ● {t("topnav.api_offline")}
            </div>
          )}
        </div>

      </div>
    </div>
  );
}
