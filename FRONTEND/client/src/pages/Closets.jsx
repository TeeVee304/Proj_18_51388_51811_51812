import { useState } from "react";
import { GREEN, ORANGE, cabStats, Badge, Modal, Field, inputStyle, btnGreen } from "../Shared";

export default function Closets({ cabinets, setCabinets, tools }) {
  const [expanded, setExpanded] = useState({});
  const [modal, setModal]       = useState(false);
  const [form, setForm]         = useState({ id: "", hangar: "" });

  const toggleLock   = (id) => setCabinets(cs => cs.map(c => c.id === id ? {...c, locked: !c.locked} : c));
  const toggleExpand = (id) => setExpanded(e => ({...e, [id]: !e[id]}));

  const addCabinet = () => {
    const cid = form.id.trim().toUpperCase();
    if (!cid || !form.hangar) return alert("Preenche os campos.");
    if (cabinets.find(c => c.id === cid)) return alert("ID já existe.");
    setCabinets(cs => [...cs, { id: cid, hangar: form.hangar, locked: true }]);
    setForm({ id: "", hangar: "" });
    setModal(false);
  };

  return (
    <>
      <div style={{display:"flex",justifyContent:"space-between",alignItems:"center",marginBottom:22}}>
        <div>
          <h2 style={{fontSize:22,fontWeight:900}}>Armários Inteligentes</h2>
          <p style={{fontSize:13,color:"#aaa",marginTop:3,fontWeight:500}}>Gestão e monitorização em tempo real</p>
        </div>
        <button onClick={() => setModal(true)} style={btnGreen}>+ Novo Armário</button>
      </div>

      <div style={{display:"grid",gridTemplateColumns:"repeat(auto-fit,minmax(320px,1fr))",gap:20}}>
        {cabinets.map(c => {
          const { total: t, avail: a } = cabStats(tools, c.id);
          const ct = tools.filter(x => x.cabinet === c.id);
          return (
            <div key={c.id} className="ccard" style={{background:"white",borderRadius:14,boxShadow:"0 2px 8px rgba(0,0,0,.07)",padding:24,border:`2px solid ${!c.locked ? "#fca5a5" : "transparent"}`,transition:"all .2s"}}>
              <div style={{display:"flex",justifyContent:"space-between",alignItems:"flex-start",marginBottom:18}}>
                <div>
                  <div style={{fontSize:20,fontWeight:900}}>Armário {c.id}</div>
                  <div style={{fontSize:12,color:"#aaa",fontWeight:600,marginTop:2}}>{c.hangar}</div>
                </div>
                <button className="btn-out" onClick={() => toggleLock(c.id)} style={{background:"none",border:"1.5px solid #E8E8E8",borderRadius:999,padding:"6px 14px",cursor:"pointer",fontSize:12,fontWeight:700,color:"#4A4A4A",fontFamily:"inherit"}}>
                  {c.locked ? "Destrancar" : "Trancar"}
                </button>
              </div>

              <div style={{display:"grid",gridTemplateColumns:"1fr 1fr",gap:10,marginBottom:14}}>
                <div style={{background:"#F5F5F5",borderRadius:10,padding:"12px 14px"}}>
                  <div style={{fontSize:22,fontWeight:900,color:GREEN}}>{a}</div>
                  <div style={{fontSize:10,color:"#aaa",fontWeight:700,textTransform:"uppercase",letterSpacing:.5,marginTop:2}}>Disponíveis</div>
                </div>
                <div style={{background:"#F5F5F5",borderRadius:10,padding:"12px 14px"}}>
                  <div style={{fontSize:22,fontWeight:900,color:ORANGE}}>{t - a}</div>
                  <div style={{fontSize:10,color:"#aaa",fontWeight:700,textTransform:"uppercase",letterSpacing:.5,marginTop:2}}>Em Uso</div>
                </div>
              </div>

              <button className="expbtn" onClick={() => toggleExpand(c.id)} style={{width:"100%",background:"none",border:"1.5px solid #E8E8E8",borderRadius:8,padding:8,cursor:"pointer",fontSize:13,fontWeight:700,color:"#4A4A4A",fontFamily:"inherit"}}>
                {expanded[c.id] ? "Fechar" : "Ver ferramentas"}
              </button>

              {expanded[c.id] && (
                <div style={{marginTop:12,paddingTop:12,borderTop:"1px solid #E8E8E8"}}>
                  {ct.length === 0
                    ? <p style={{fontSize:13,color:"#ccc",fontWeight:600}}>Sem ferramentas.</p>
                    : ct.map(t => (
                      <div key={t.id} style={{display:"flex",justifyContent:"space-between",alignItems:"center",padding:"7px 0",fontSize:13,fontWeight:600,borderBottom:"1px solid #f8f8f8"}}>
                        <span>{t.name}</span>
                        <Badge status={t.status}/>
                      </div>
                    ))
                  }
                </div>
              )}
            </div>
          );
        })}
      </div>

      <Modal open={modal} onClose={() => setModal(false)} title="Novo Armário">
        <Field label="ID do Armário">
          <input value={form.id} onChange={e => setForm(f => ({...f, id: e.target.value}))} placeholder="ex: C1" style={inputStyle}/>
        </Field>
        <Field label="Hangar">
          <input value={form.hangar} onChange={e => setForm(f => ({...f, hangar: e.target.value}))} placeholder="ex: Hangar 3" style={inputStyle}/>
        </Field>
        <button onClick={addCabinet} style={{width:"100%",padding:13,fontSize:14,...btnGreen}}>Adicionar Armário</button>
      </Modal>
    </>
  );
}