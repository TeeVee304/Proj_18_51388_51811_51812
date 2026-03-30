import { useState } from "react";
import { GREEN, Badge, Modal, Field, inputStyle, btnGreen } from "../Shared";

export default function Tools({ tools, setTools, cabinets }) {
  const [modal, setModal] = useState(false);
  const [nid, setNid]     = useState(tools.length + 1);
  const [form, setForm]   = useState({ name: "", cabinet: cabinets[0]?.id || "", slot: "" });

  const deleteTool = (id) => {
    if (confirm("Remover ferramenta?")) setTools(ts => ts.filter(t => t.id !== id));
  };

  const addTool = () => {
    if (!form.name || !form.cabinet) return alert("Preenche os campos.");
    setTools(ts => [...ts, {
      id: nid,
      name: form.name,
      cabinet: form.cabinet,
      slot: parseInt(form.slot) || ts.length + 1,
      status: "available",
      user: null,
    }]);
    setNid(n => n + 1);
    setForm({ name: "", cabinet: cabinets[0]?.id || "", slot: "" });
    setModal(false);
  };

  return (
    <>
      <div style={{display:"flex",justifyContent:"space-between",alignItems:"center",marginBottom:22}}>
        <div>
          <h2 style={{fontSize:22,fontWeight:900}}>Inventário de Ferramentas</h2>
          <p style={{fontSize:13,color:"#aaa",marginTop:3,fontWeight:500}}>Rastreio completo do inventário</p>
        </div>
        <button onClick={() => setModal(true)} style={btnGreen}>+ Adicionar Ferramenta</button>
      </div>

      <div style={{background:"white",borderRadius:14,boxShadow:"0 2px 8px rgba(0,0,0,.07)",overflow:"auto"}}>
        <table style={{width:"100%",borderCollapse:"collapse",minWidth:560}}>
          <thead>
            <tr style={{background:"#fafafa"}}>
              {["ID","Nome","Armário","Slot","Estado","Técnico",""].map((h, i) => (
                <th key={i} style={{padding:"13px 18px",textAlign:"left",fontSize:10,fontWeight:800,color:"#aaa",textTransform:"uppercase",letterSpacing:.8}}>
                  {h}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {tools.map(t => (
              <tr key={t.id}>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5",fontSize:11,color:"#ccc",fontWeight:700}}>#{String(t.id).padStart(3,"0")}</td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5",fontSize:14,fontWeight:700}}>{t.name}</td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5",fontSize:14}}>{t.cabinet}</td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5",fontSize:14}}>{t.slot}</td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5"}}><Badge status={t.status}/></td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5",fontSize:14,color:"#aaa",fontWeight:600}}>{t.user || "—"}</td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5"}}>
                  <button className="bdel" onClick={() => deleteTool(t.id)} style={{background:"none",border:"none",cursor:"pointer",color:"#ddd",fontSize:14}}>✕</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <Modal open={modal} onClose={() => setModal(false)} title="Nova Ferramenta">
        <Field label="Nome">
          <input value={form.name} onChange={e => setForm(f => ({...f, name: e.target.value}))} placeholder="ex: Chave de Caixa 19mm" style={inputStyle}/>
        </Field>
        <Field label="Armário">
          <select value={form.cabinet} onChange={e => setForm(f => ({...f, cabinet: e.target.value}))} style={inputStyle}>
            {cabinets.map(c => <option key={c.id} value={c.id}>{c.id} — {c.hangar}</option>)}
          </select>
        </Field>
        <Field label="Slot">
          <input type="number" value={form.slot} onChange={e => setForm(f => ({...f, slot: e.target.value}))} placeholder="ex: 4" style={inputStyle}/>
        </Field>
        <button onClick={addTool} style={{width:"100%",padding:13,fontSize:14,...btnGreen}}>Adicionar Ferramenta</button>
      </Modal>
    </>
  );
}