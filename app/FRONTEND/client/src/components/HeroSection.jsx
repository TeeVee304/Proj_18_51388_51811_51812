import React from "react";
import { HERO_MAP } from "../Shared";

export default function HeroSection({ tab }) {
  const [heroTitle, heroSub] = HERO_MAP[tab] || ["", ""];
  return (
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
    </div>
  );
}
