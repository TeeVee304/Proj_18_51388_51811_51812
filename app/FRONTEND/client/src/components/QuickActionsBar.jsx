import React from "react";
import { useTranslation } from "react-i18next";
import { IconTool, IconCabinet, IconUsers, IconClipboard } from "../Shared";
import { can } from "../roles";

export default function QuickActionsBar({ go, user }) {
  const { t } = useTranslation();
  const actions = [
    { label: t("quickactions.add_tool"),     sub: t("quickactions.add_tool_sub"),     icon:<IconTool/>,      action:() => go("tools"),    requires:"manage:tools"    },
    { label: t("quickactions.new_cabinet"),  sub: t("quickactions.new_cabinet_sub"),  icon:<IconCabinet/>,   action:() => go("cabinets"), requires:"manage:cabinets" },
    { label: t("quickactions.new_tech"),     sub: t("quickactions.new_tech_sub"),     icon:<IconUsers/>,     action:() => go("users"),    requires:"manage:users"    },
    { label: t("quickactions.view_inv"),     sub: t("quickactions.view_inv_sub"),     icon:<IconClipboard/>, action:() => go("tools"),    requires:"view:tools"      },
  ].filter(q => !q.requires || can(user, q.requires));

  if (actions.length === 0) return null;

  return (
    <div style={{background:"white",boxShadow:"0 1px 0 #E8E8E8,0 2px 10px rgba(0,0,0,.05)",marginTop:-1}}>
      <div style={{width:"100%",display:"flex"}}>
        {actions.map((q, i) => (
          <div key={i} className="qi" onClick={q.action} style={{flex:1,display:"flex",alignItems:"center",gap:12,padding:"18px 32px",cursor:"pointer",borderRight:i < actions.length - 1 ? "1px solid #E8E8E8" : "none",transition:"background .15s"}}>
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
