import { useState } from "react";
import { GREEN, Modal, Field, inputStyle, btnGreen } from "../Shared";
import { createTool, deleteTool, allocateTool } from "../api";

const STATUS_MAP = {
  IN_CABINET: ["#edfada","#3a8a0e","Disponível"],
  IN_USE:     ["#fff4eb","#c85a00","Em Uso"],
  MISSING:    ["#fdeaea","#b81b1b","Desaparecida"],
};

function Badge({ status }) {
  const [bg, color, label] = STATUS_MAP[status] || ["#eee","#999","?"];
  return <span style={{fontSize:11,fontWeight:800,padding:"4px 10px",borderRadius:999,whiteSpace:"nowrap",background:bg,color}}>{label}</span>;
}

export default function Tools({ tools, cabinets, reload }) {
  const [modal,   setModal]   = useState(false);
  const [loading, setLoading] = useState({});
  const [form, setForm] = useState({ id:"", description:"", cabinetId: cabinets[0]?.id || "" });

  const setLoad = (key, val) => setLoading(l => ({...l, [key]:val}));

  const handleAdd = async () => {
    if (!form.id.trim() || !form.description.trim())
      return alert("Preenche ID e descrição.");
    try {
      // 1. Criar ferramenta
      await createTool({
        id: form.id.trim().toUpperCase(),
        description: form.description.trim(),
        currentStatus: "IN_CABINET",
        lastUpdated: new Date().toISOString(),
      });
      // 2. Alocar ao armário selecionado (se existir algum)
      if (form.cabinetId) {
        await allocateTool(form.id.trim().toUpperCase(), form.cabinetId);
      }
      await reload();
      setForm({ id:"", description:"", cabinetId: cabinets[0]?.id || "" });
      setModal(false);
    } catch (e) {
      alert("Erro: " + e.message);
    }
  };

  const handleDelete = async (id) => {
    if (!confirm("Remover ferramenta " + id + "?")) return;
    setLoad(id, true);
    try {
      await deleteTool(id);
      await reload();
    } catch (e) {
      alert("Erro ao remover: " + e.message);
    } finally {
      setLoad(id, false);
    }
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
        <table style={{width:"100%",borderCollapse:"collapse",minWidth:500}}>
          <thead>
            <tr style={{background:"#fafafa"}}>
              {["ID","Descrição","Estado","Última Atualização",""].map((h,i) => (
                <th key={i} style={{padding:"13px 18px",textAlign:"left",fontSize:10,fontWeight:800,color:"#aaa",textTransform:"uppercase",letterSpacing:.8}}>{h}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {tools.length === 0 && (
              <tr><td colSpan={5} style={{padding:32,textAlign:"center",color:"#ccc",fontSize:14,fontWeight:600}}>Sem ferramentas registadas.</td></tr>
            )}
            {tools.map(t => (
              <tr key={t.id}>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5",fontSize:11,color:"#999",fontWeight:800,fontFamily:"monospace"}}>{t.id}</td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5",fontSize:14,fontWeight:700}}>{t.description}</td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5"}}><Badge status={t.currentStatus}/></td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5",fontSize:12,color:"#aaa",fontWeight:600}}>
                  {t.lastUpdated ? new Date(t.lastUpdated).toLocaleString("pt-PT") : "—"}
                </td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5"}}>
                  <button className="bdel" onClick={() => handleDelete(t.id)} disabled={loading[t.id]}
                    style={{background:"none",border:"none",cursor:"pointer",color:"#ddd",fontSize:14,opacity:loading[t.id]?.5:1}}>
                    {loading[t.id] ? "..." : "✕"}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <Modal open={modal} onClose={() => setModal(false)} title="Nova Ferramenta">
        <Field label="ID da Ferramenta">
          <input value={form.id} onChange={e => setForm(f => ({...f, id:e.target.value}))} placeholder="ex: TOOL-011" style={inputStyle}/>
        </Field>
        <Field label="Descrição">
          <input value={form.description} onChange={e => setForm(f => ({...f, description:e.target.value}))} placeholder="ex: Chave de Caixa 19mm" style={inputStyle}/>
        </Field>
        {cabinets.length > 0 && (
          <Field label="Alocar ao Armário">
            <select value={form.cabinetId} onChange={e => setForm(f => ({...f, cabinetId:e.target.value}))} style={inputStyle}>
              {cabinets.map(c => <option key={c.id} value={c.id}>{c.id} — {c.location}</option>)}
            </select>
          </Field>
        )}
        <button onClick={handleAdd} style={{width:"100%",padding:13,fontSize:14,...btnGreen}}>Adicionar Ferramenta</button>
      </Modal>
    </>
  );
}