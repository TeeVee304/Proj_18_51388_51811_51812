import React from "react";
import { IconTool, IconCabinet, IconUsers, IconClipboard } from "../Shared";

export default function QuickActionsBar({ go }) {
  const actions = [
    { label:"Adicionar Ferramenta", sub:"Registar nova ferramenta",     icon:<IconTool/>,      action:() => go("tools")    },
    { label:"Novo Armário",         sub:"Adicionar armário inteligente", icon:<IconCabinet/>,   action:() => go("cabinets") },
    { label:"Novo Técnico",         sub:"Adicionar utilizador",          icon:<IconUsers/>,     action:() => go("users")    },
    { label:"Ver Inventário",       sub:"Lista de ferramentas",          icon:<IconClipboard/>, action:() => go("tools")    },
  ];

  return (
    <div style={{background:"white",boxShadow:"0 1px 0 #E8E8E8,0 2px 10px rgba(0,0,0,.05)",marginTop:-1}}>
      <div style={{width:"100%",display:"flex"}}>
        {actions.map((q, i) => (
          <div key={i} className="qi" onClick={q.action} style={{flex:1,display:"flex",alignItems:"center",gap:12,padding:"18px 32px",cursor:"pointer",borderRight:i < 3 ? "1px solid #E8E8E8" : "none",transition:"background .15s"}}>
            <div style={{width:36,height:36,borderRadius:"50%",background:"#F5F5F5",display:"flex",alignItems:"center",justifyContent:"center",flexShrink:0}}>{q.icon}</div>
            <div>
              <div style={{fontSize:13,fontWeight:700,color:"#1A1A1A"}}>{q.label}</div>
              <div style={{fontSize:11,color:"#999",fontWeight:500,marginTop:1}}>{q.sub}</div>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
