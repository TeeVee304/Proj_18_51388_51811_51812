import { useState } from "react";
import { GREEN, ORANGE, ini, Modal, Field, inputStyle, btnGreen } from "../Shared";
import { createCollaborator, deleteCollaborator } from "../api";

export default function Users({ users, tools, reload }) {
  const [modal,   setModal]   = useState(false);
  const [loading, setLoading] = useState({});
  const [form, setForm] = useState({ id:"", firstName:"", lastName:"", role:"TECHNICIAN" });

  const setLoad = (key, val) => setLoading(l => ({...l, [key]:val}));

  const handleAdd = async () => {
    if (!form.id.trim() || !form.firstName.trim() || !form.lastName.trim())
      return alert("Preenche ID, nome e apelido.");
    try {
      await createCollaborator({
        id: form.id.trim().toUpperCase(),
        firstName: form.firstName.trim(),
        lastName: form.lastName.trim(),
        role: form.role,
        suspended: false,
      });
      await reload();
      setForm({ id:"", firstName:"", lastName:"", role:"TECHNICIAN" });
      setModal(false);
    } catch (e) {
      alert("Erro ao criar técnico: " + e.message);
    }
  };

  const handleDelete = async (id) => {
    if (!confirm("Remover colaborador " + id + "?")) return;
    setLoad(id, true);
    try {
      await deleteCollaborator(id);
      await reload();
    } catch (e) {
      alert("Erro ao remover: " + e.message);
    } finally {
      setLoad(id, false);
    }
  };

  const roleLabel = (r) => r === "SUPERVISOR" ? "Supervisor" : "Técnico";
  const roleBg    = (r) => r === "SUPERVISOR" ? "#f0f4ff" : "#f5f5f5";
  const roleColor = (r) => r === "SUPERVISOR" ? "#3b5bdb" : "#555";

  return (
    <>
      <div style={{display:"flex",justifyContent:"space-between",alignItems:"center",marginBottom:22}}>
        <div>
          <h2 style={{fontSize:22,fontWeight:900}}>Técnicos e Supervisores</h2>
          <p style={{fontSize:13,color:"#aaa",marginTop:3,fontWeight:500}}>Gestão de colaboradores</p>
        </div>
        <button onClick={() => setModal(true)} style={btnGreen}>+ Novo Técnico</button>
      </div>

      {users.length === 0 && (
        <div style={{background:"white",borderRadius:14,padding:48,textAlign:"center",boxShadow:"0 2px 8px rgba(0,0,0,.07)"}}>
          <div style={{fontSize:32,marginBottom:10,color:"#ddd"}}>👤</div>
          <div style={{fontSize:15,fontWeight:800,color:"#ccc"}}>Sem colaboradores registados</div>
        </div>
      )}

      <div style={{display:"grid",gridTemplateColumns:"repeat(auto-fit,minmax(260px,1fr))",gap:20}}>
        {users.map(u => {
          // Ferramentas IN_USE associadas a este colaborador via loans (não disponível aqui sem /loans)
          // O dashboard de ferramentas em uso usa currentStatus no backend
          const fullName = `${u.firstName} ${u.lastName}`;
          return (
            <div key={u.id} className="ucard" style={{background:"white",borderRadius:14,boxShadow:"0 2px 8px rgba(0,0,0,.07)",padding:24,position:"relative"}}>
              <button className="bdel" onClick={() => handleDelete(u.id)} disabled={loading[u.id]}
                style={{position:"absolute",top:16,right:16,background:"none",border:"none",cursor:"pointer",color:"#ddd",fontSize:14,opacity:loading[u.id]?.5:1}}>
                {loading[u.id] ? "..." : "✕"}
              </button>
              <div style={{display:"flex",alignItems:"center",gap:12,marginBottom:16}}>
                <div style={{width:46,height:46,borderRadius:"50%",background:GREEN,color:"white",fontSize:15,fontWeight:900,display:"flex",alignItems:"center",justifyContent:"center",flexShrink:0}}>
                  {ini(fullName)}
                </div>
                <div>
                  <div style={{fontSize:15,fontWeight:800}}>{fullName}</div>
                  <div style={{display:"flex",alignItems:"center",gap:6,marginTop:4}}>
                    <span style={{fontSize:11,fontWeight:800,padding:"2px 8px",borderRadius:6,background:roleBg(u.role),color:roleColor(u.role)}}>{roleLabel(u.role)}</span>
                    <span style={{fontSize:11,fontWeight:700,color:"#ccc",fontFamily:"monospace"}}>{u.id}</span>
                  </div>
                </div>
              </div>
              <div style={{display:"flex",justifyContent:"space-between",alignItems:"center",background:"#F5F5F5",borderRadius:10,padding:"10px 14px"}}>
                <span style={{fontSize:12,color:"#888",fontWeight:600}}>Estado</span>
                <span style={{fontSize:12,fontWeight:800,color: u.suspended ? "#b81b1b" : "#3a8a0e"}}>
                  {u.suspended ? "Suspenso" : "Ativo"}
                </span>
              </div>
            </div>
          );
        })}
      </div>

      <Modal open={modal} onClose={() => setModal(false)} title="Novo Colaborador">
        <Field label="ID">
          <input value={form.id} onChange={e => setForm(f => ({...f, id:e.target.value}))} placeholder="ex: T004" style={inputStyle}/>
        </Field>
        <Field label="Primeiro Nome">
          <input value={form.firstName} onChange={e => setForm(f => ({...f, firstName:e.target.value}))} placeholder="ex: Ana" style={inputStyle}/>
        </Field>
        <Field label="Apelido">
          <input value={form.lastName} onChange={e => setForm(f => ({...f, lastName:e.target.value}))} placeholder="ex: Rodrigues" style={inputStyle}/>
        </Field>
        <Field label="Função">
          <select value={form.role} onChange={e => setForm(f => ({...f, role:e.target.value}))} style={inputStyle}>
            <option value="TECHNICIAN">Técnico</option>
            <option value="SUPERVISOR">Supervisor</option>
          </select>
        </Field>
        <button onClick={handleAdd} style={{width:"100%",padding:13,fontSize:14,...btnGreen}}>Adicionar Colaborador</button>
      </Modal>
    </>
  );
}