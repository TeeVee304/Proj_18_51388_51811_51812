import { useState } from "react";
import { GREEN, ORANGE, ini, Modal, Field, inputStyle, btnGreen } from "../Shared";

export default function Users({ users, setUsers, tools }) {
  const [modal, setModal] = useState(false);
  const [form, setForm]   = useState({ name: "", code: "", dept: "" });

  const addUser = () => {
    if (!form.name) return alert("Preenche o nome.");
    setUsers(us => [...us, { id: us.length + 1, name: form.name, code: form.code, dept: form.dept }]);
    setForm({ name: "", code: "", dept: "" });
    setModal(false);
  };

  return (
    <>
      <div style={{display:"flex",justifyContent:"space-between",alignItems:"center",marginBottom:22}}>
        <div>
          <h2 style={{fontSize:22,fontWeight:900}}>Técnicos</h2>
          <p style={{fontSize:13,color:"#aaa",marginTop:3,fontWeight:500}}>Gestão de utilizadores e rastreio de ferramentas</p>
        </div>
        <button onClick={() => setModal(true)} style={btnGreen}>+ Novo Técnico</button>
      </div>

      <div style={{display:"grid",gridTemplateColumns:"repeat(auto-fit,minmax(260px,1fr))",gap:20}}>
        {users.map(u => {
          const ut = tools.filter(t => t.user === u.name);
          return (
            <div key={u.id} className="ucard" style={{background:"white",borderRadius:14,boxShadow:"0 2px 8px rgba(0,0,0,.07)",padding:24}}>
              <div style={{display:"flex",alignItems:"center",gap:12,marginBottom:16}}>
                <div style={{width:46,height:46,borderRadius:"50%",background:GREEN,color:"white",fontSize:15,fontWeight:900,display:"flex",alignItems:"center",justifyContent:"center",flexShrink:0}}>
                  {ini(u.name)}
                </div>
                <div>
                  <div style={{fontSize:15,fontWeight:800}}>{u.name}</div>
                  <div style={{fontSize:12,color:"#aaa",fontWeight:600,marginTop:2}}>{u.dept}</div>
                  <div style={{display:"inline-block",background:"#F5F5F5",borderRadius:6,padding:"2px 8px",fontSize:11,fontWeight:800,marginTop:4,color:"#4A4A4A"}}>{u.code}</div>
                </div>
              </div>

              <div style={{display:"flex",justifyContent:"space-between",alignItems:"center",background:"#F5F5F5",borderRadius:10,padding:"12px 15px"}}>
                <span style={{fontSize:13,color:"#888",fontWeight:600}}>Ferramentas em uso</span>
                <span style={{fontSize:24,fontWeight:900,color:ut.length ? ORANGE : GREEN}}>{ut.length}</span>
              </div>

              {ut.length > 0 && (
                <div style={{marginTop:10}}>
                  {ut.map(t => (
                    <div key={t.id} style={{fontSize:12,color:ORANGE,fontWeight:700,padding:"5px 0",borderBottom:"1px solid #fff7ed"}}>
                      {t.name} ({t.cabinet})
                    </div>
                  ))}
                </div>
              )}
            </div>
          );
        })}
      </div>

      <Modal open={modal} onClose={() => setModal(false)} title="Novo Técnico">
        <Field label="Nome Completo">
          <input value={form.name} onChange={e => setForm(f => ({...f, name: e.target.value}))} placeholder="ex: Ana Rodrigues" style={inputStyle}/>
        </Field>
        <Field label="Código">
          <input value={form.code} onChange={e => setForm(f => ({...f, code: e.target.value}))} placeholder="ex: AR05" style={inputStyle}/>
        </Field>
        <Field label="Departamento">
          <input value={form.dept} onChange={e => setForm(f => ({...f, dept: e.target.value}))} placeholder="ex: Avionics" style={inputStyle}/>
        </Field>
        <button onClick={addUser} style={{width:"100%",padding:13,fontSize:14,...btnGreen}}>Adicionar Técnico</button>
      </Modal>
    </>
  );
}