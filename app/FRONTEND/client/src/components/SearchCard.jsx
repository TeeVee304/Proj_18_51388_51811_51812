import React from "react";
import { GREEN, IconSwap } from "../Shared";

export default function SearchCard({
  filterHangar,
  setFilterHangar,
  filterCabinetId,
  setFilterCabinetId,
  filterStatus,
  setFilterStatus,
  count,
}) {
  return (
    <div style={{background:"white"}}>
      <div style={{width:"100%",padding:"0 3%",transform:"translateY(-50%)",position:"relative",zIndex:10}}>
        <div style={{background:"white",borderRadius:16,padding:"20px 28px 22px",boxShadow:"0 8px 40px rgba(0,0,0,.14)"}}>
          <div style={{display:"flex",alignItems:"center",justifyContent:"space-between",marginBottom:16}}>
            <div style={{display:"flex",gap:22,alignItems:"center"}}>
              {["Todos os Armários", "Disponíveis", "Com Alertas"].map((label, i) => (
                <label key={i} style={{display:"flex",alignItems:"center",gap:8,cursor:"pointer",fontSize:13,fontWeight:600,color:"#4A4A4A",userSelect:"none"}}>
                  <div style={{width:18,height:18,borderRadius:"50%",border:`2px solid ${i === 0 ? GREEN : "#ccc"}`,display:"flex",alignItems:"center",justifyContent:"center",flexShrink:0}}>
                    {i === 0 && <div style={{width:9,height:9,borderRadius:"50%",background:GREEN}}/>}
                  </div>
                  {label}
                </label>
              ))}
            </div>
            <div style={{fontSize:12,fontWeight:700,color:"#999"}}>
              <strong style={{color:GREEN,fontSize:15}}>{count}</strong> armários ativos
            </div>
          </div>
          <div style={{display:"grid",gridTemplateColumns:"1fr 36px 1fr 1fr auto",alignItems:"center",gap:"0 4px",minWidth:0,overflowX:"auto"}}>
            <div style={{padding:"0 20px",paddingLeft:0,borderRight:"1px solid #E8E8E8"}}>
              <div style={{fontSize:10,fontWeight:800,color:"#aaa",textTransform:"uppercase",letterSpacing:.6,marginBottom:4}}>Hangar</div>
              <div style={{fontSize:14,fontWeight:700,color:"#1A1A1A"}}>
                <div style={{display:"flex",alignItems:"center",gap:6}}>
                  <span style={{background:GREEN,color:"white",fontSize:10,fontWeight:800,padding:"2px 6px",borderRadius:5,flexShrink:0}}>H</span>
                  <select value={filterHangar} onChange={e => setFilterHangar(e.target.value)} style={{border:"none",outline:"none",fontSize:14,fontWeight:700,color:"#1A1A1A",background:"none",width:"100%",fontFamily:"inherit"}}>
                    <option>Todos</option>
                    <option>Hangar 1</option>
                    <option>Hangar 2</option>
                  </select>
                </div>
              </div>
            </div>

            <button className="swap-btn" style={{width:32,height:32,borderRadius:"50%",border:"1.5px solid #E8E8E8",background:"white",cursor:"pointer",display:"flex",alignItems:"center",justifyContent:"center"}}>
              <IconSwap/>
            </button>

            <div style={{padding:"0 20px",borderRight:"1px solid #E8E8E8"}}>
              <div style={{fontSize:10,fontWeight:800,color:"#aaa",textTransform:"uppercase",letterSpacing:.6,marginBottom:4}}>Armário</div>
              <div style={{fontSize:14,fontWeight:700,color:"#1A1A1A"}}>
                <input value={filterCabinetId} onChange={e => setFilterCabinetId(e.target.value)} placeholder="ex: A1, B2..." style={{border:"none",outline:"none",fontSize:14,fontWeight:700,color:"#1A1A1A",background:"none",width:"100%"}}/>
              </div>
            </div>

            <div style={{padding:"0 20px"}}>
              <div style={{fontSize:10,fontWeight:800,color:"#aaa",textTransform:"uppercase",letterSpacing:.6,marginBottom:4}}>Estado</div>
              <div style={{fontSize:14,fontWeight:700,color:"#1A1A1A"}}>
                <select value={filterStatus} onChange={e => setFilterStatus(e.target.value)} style={{border:"none",outline:"none",fontSize:14,fontWeight:700,color:"#1A1A1A",background:"none",width:"100%",fontFamily:"inherit"}}>
                  <option>Todos</option>
                  <option>Disponível</option>
                  <option>Offline</option>
                </select>
              </div>
            </div>

            <div>
              <button className="btn-g" onClick={() => {}} style={{background:GREEN,color:"white",border:"none",borderRadius:999,padding:"12px 28px",cursor:"pointer",fontSize:14,fontWeight:800,marginLeft:14}}>Pesquisar</button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
