import { useState } from "react";
import { GREEN, ORANGE, Modal, Field, inputStyle, btnGreen } from "../Shared";
import { createCabinet, lockCabinet, deleteCabinet, getCabinetTools, updateCabinet } from "../api";

export default function Closets({ cabinets, setCabinets, reload }) {
  const [expanded,      setExpanded]      = useState({});
  const [cabinetTools,  setCabinetTools]  = useState({});
  const [modal,         setModal]         = useState(false);
  const [editModal,     setEditModal]     = useState(false);
  const [editTarget,    setEditTarget]    = useState(null);
  const [loading,       setLoading]       = useState({});
  const [lockResult,    setLockResult]    = useState({}); // { cabinetId: "ok"|"unreachable"|... }
  const [form, setForm] = useState({ id:"", location:"", macAddress:"", capacity:"", ipAddress:"" });
  const [editForm, setEditForm] = useState({ ipAddress:"" });

  const setLoad = (key, val) => setLoading(l => ({...l, [key]: val}));

  const handleLock = async (c) => {
    setLoad(c.id, true);
    setLockResult(r => ({...r, [c.id]: null}));
    try {
      const result = await lockCabinet(c.id);
      // result pode ser { cabinet, remoteLock } ou apenas o Cabinet (compatibilidade)
      const remote = result?.remoteLock || null;
      setLockResult(r => ({...r, [c.id]: remote}));
      await reload();
    } catch (e) {
      alert("Erro ao trancar: " + e.message);
    } finally {
      setLoad(c.id, false);
    }
  };

  const handleDelete = async (id) => {
    if (!confirm(`Remover armário ${id}?`)) return;
    setLoad("del_" + id, true);
    try {
      await deleteCabinet(id);
      await reload();
    } catch (e) {
      alert("Erro ao remover: " + e.message);
    } finally {
      setLoad("del_" + id, false);
    }
  };

  const handleExpand = async (id) => {
    const isOpen = expanded[id];
    setExpanded(e => ({...e, [id]: !isOpen}));
    if (!isOpen && !cabinetTools[id]) {
      try {
        const tools = await getCabinetTools(id);
        setCabinetTools(ct => ({...ct, [id]: tools}));
      } catch {
        setCabinetTools(ct => ({...ct, [id]: []}));
      }
    }
  };

  const handleAdd = async () => {
    const cid = form.id.trim().toUpperCase();
    if (!cid || !form.location || !form.macAddress || !form.capacity)
      return alert("Preenche todos os campos obrigatórios.");
    try {
      await createCabinet({
        id: cid,
        location: form.location,
        macAddress: form.macAddress,
        capacity: parseInt(form.capacity),
        networkStatus: "ONLINE",
        ipAddress: form.ipAddress.trim() || null,
      });
      await reload();
      setForm({ id:"", location:"", macAddress:"", capacity:"", ipAddress:"" });
      setModal(false);
    } catch (e) {
      alert("Erro ao criar armário: " + e.message);
    }
  };

  const openEdit = (c) => {
    setEditTarget(c);
    setEditForm({ ipAddress: c.ipAddress || "" });
    setEditModal(true);
  };

  const handleEditSave = async () => {
    if (!editTarget) return;
    try {
      await updateCabinet(editTarget.id, {
        ...editTarget,
        ipAddress: editForm.ipAddress.trim() || null,
      });
      await reload();
      setEditModal(false);
      setEditTarget(null);
    } catch (e) {
      alert("Erro ao guardar: " + e.message);
    }
  };

  const statusColor = (s) => s === "ONLINE" ? "#3a8a0e" : "#b81b1b";
  const statusBg    = (s) => s === "ONLINE" ? "#edfada"  : "#fdeaea";

  const remoteLockBadge = (result) => {
    if (!result) return null;
    if (result.startsWith("ok:")) {
      return <span style={{fontSize:10,fontWeight:800,padding:"2px 8px",borderRadius:999,background:"#edfada",color:"#3a8a0e",marginLeft:6}}>🔒 Trancado remotamente</span>;
    }
    if (result.startsWith("no_ip")) {
      return <span style={{fontSize:10,fontWeight:700,padding:"2px 8px",borderRadius:999,background:"#f5f5f5",color:"#999",marginLeft:6}}>Sem IP configurado</span>;
    }
    return <span style={{fontSize:10,fontWeight:700,padding:"2px 8px",borderRadius:999,background:"#fff4eb",color:"#c85a00",marginLeft:6}}>⚠ Armário inacessível</span>;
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

      {cabinets.length === 0 && (
        <div style={{background:"white",borderRadius:14,padding:48,textAlign:"center",boxShadow:"0 2px 8px rgba(0,0,0,.07)"}}>
          <div style={{fontSize:32,marginBottom:10,color:"#ddd"}}>🗄️</div>
          <div style={{fontSize:15,fontWeight:800,color:"#ccc"}}>Sem armários registados</div>
        </div>
      )}

      <div style={{display:"grid",gridTemplateColumns:"repeat(auto-fit,minmax(320px,1fr))",gap:20}}>
        {cabinets.map(c => {
          const online = c.networkStatus === "ONLINE";
          const ct = cabinetTools[c.id] || [];
          const lResult = lockResult[c.id];
          return (
            <div key={c.id} className="ccard" style={{background:"white",borderRadius:14,boxShadow:"0 2px 8px rgba(0,0,0,.07)",padding:24,border:`2px solid ${!online ? "#fca5a5" : "transparent"}`,transition:"all .2s"}}>
              <div style={{display:"flex",justifyContent:"space-between",alignItems:"flex-start",marginBottom:18}}>
                <div>
                  <div style={{fontSize:20,fontWeight:900}}>Armário {c.id}</div>
                  <div style={{fontSize:12,color:"#aaa",fontWeight:600,marginTop:2}}>{c.location}</div>
                  <div style={{marginTop:6,display:"flex",gap:6,alignItems:"center",flexWrap:"wrap"}}>
                    <span style={{fontSize:11,fontWeight:800,padding:"3px 10px",borderRadius:999,background:statusBg(c.networkStatus),color:statusColor(c.networkStatus)}}>
                      {online ? "Online" : "Offline"}
                    </span>
                    <span style={{fontSize:11,color:"#ccc",fontWeight:600}}>cap. {c.capacity}</span>
                    {lResult && remoteLockBadge(lResult)}
                  </div>
                </div>
                <div style={{display:"flex",gap:6,flexDirection:"column",alignItems:"flex-end"}}>
                  {online && (
                    <button className="btn-out" onClick={() => handleLock(c)} disabled={loading[c.id]}
                      style={{background:"none",border:"1.5px solid #E8E8E8",borderRadius:999,padding:"6px 14px",cursor:"pointer",fontSize:12,fontWeight:700,color:"#4A4A4A",fontFamily:"inherit",opacity:loading[c.id]?.5:1}}>
                      {loading[c.id] ? "..." : "Trancar"}
                    </button>
                  )}
                  <button className="btn-out" onClick={() => openEdit(c)}
                    style={{background:"none",border:"1.5px solid #E8E8E8",borderRadius:999,padding:"6px 14px",cursor:"pointer",fontSize:12,fontWeight:700,color:"#4A4A4A",fontFamily:"inherit"}}>
                    Editar IP
                  </button>
                  <button className="bdel" onClick={() => handleDelete(c.id)} disabled={loading["del_"+c.id]}
                    style={{background:"none",border:"none",cursor:"pointer",color:"#ddd",fontSize:13,fontWeight:700,fontFamily:"inherit"}}>
                    {loading["del_"+c.id] ? "..." : "remover"}
                  </button>
                </div>
              </div>

              <div style={{display:"grid",gridTemplateColumns:"1fr 1fr",gap:10,marginBottom:10}}>
                <div style={{background:"#F5F5F5",borderRadius:10,padding:"12px 14px"}}>
                  <div style={{fontSize:22,fontWeight:900,color:"#555"}}>{c.capacity}</div>
                  <div style={{fontSize:10,color:"#aaa",fontWeight:700,textTransform:"uppercase",letterSpacing:.5,marginTop:2}}>Capacidade</div>
                </div>
                <div style={{background:"#F5F5F5",borderRadius:10,padding:"12px 14px",fontFamily:"monospace"}}>
                  <div style={{fontSize:11,fontWeight:700,color:"#777",wordBreak:"break-all"}}>{c.macAddress}</div>
                  <div style={{fontSize:10,color:"#aaa",fontWeight:700,textTransform:"uppercase",letterSpacing:.5,marginTop:2}}>MAC Address</div>
                </div>
              </div>

              {/* IP Address badge */}
              <div style={{background:"#f5f5f5",borderRadius:8,padding:"8px 12px",marginBottom:12,display:"flex",alignItems:"center",gap:8}}>
                <span style={{fontSize:10,fontWeight:800,color:"#aaa",textTransform:"uppercase",letterSpacing:.5}}>IP</span>
                <span style={{fontSize:12,fontWeight:700,color: c.ipAddress ? "#1a1a1a" : "#ccc",fontFamily:"monospace"}}>
                  {c.ipAddress || "não configurado"}
                </span>
                {c.ipAddress && (
                  <span style={{fontSize:10,fontWeight:700,padding:"2px 6px",borderRadius:6,background:"#edfada",color:"#3a8a0e",marginLeft:"auto"}}>
                    Trancagem remota ativa
                  </span>
                )}
              </div>

              <button className="expbtn" onClick={() => handleExpand(c.id)} style={{width:"100%",background:"none",border:"1.5px solid #E8E8E8",borderRadius:8,padding:8,cursor:"pointer",fontSize:13,fontWeight:700,color:"#4A4A4A",fontFamily:"inherit"}}>
                {expanded[c.id] ? "Fechar" : "Ver ferramentas alocadas"}
              </button>

              {expanded[c.id] && (
                <div style={{marginTop:12,paddingTop:12,borderTop:"1px solid #E8E8E8"}}>
                  {ct.length === 0
                    ? <p style={{fontSize:13,color:"#ccc",fontWeight:600}}>Sem ferramentas alocadas.</p>
                    : ct.map(t => {
                        const statusMap = { IN_CABINET:["#edfada","#3a8a0e","Disponível"], IN_USE:["#fff4eb","#c85a00","Em Uso"], MISSING:["#fdeaea","#b81b1b","Desaparecida"] };
                        const [bg, color, label] = statusMap[t.currentStatus] || ["#eee","#999","?"];
                        return (
                          <div key={t.id} style={{display:"flex",justifyContent:"space-between",alignItems:"center",padding:"7px 0",fontSize:13,fontWeight:600,borderBottom:"1px solid #f8f8f8"}}>
                            <span>{t.description}</span>
                            <span style={{fontSize:11,fontWeight:800,padding:"3px 10px",borderRadius:999,background:bg,color}}>{label}</span>
                          </div>
                        );
                      })
                  }
                </div>
              )}
            </div>
          );
        })}
      </div>

      {/* Modal Novo Armário */}
      <Modal open={modal} onClose={() => setModal(false)} title="Novo Armário">
        <Field label="ID do Armário">
          <input value={form.id} onChange={e => setForm(f => ({...f, id:e.target.value}))} placeholder="ex: C1" style={inputStyle}/>
        </Field>
        <Field label="Localização">
          <input value={form.location} onChange={e => setForm(f => ({...f, location:e.target.value}))} placeholder="ex: Hangar 3" style={inputStyle}/>
        </Field>
        <Field label="MAC Address">
          <input value={form.macAddress} onChange={e => setForm(f => ({...f, macAddress:e.target.value}))} placeholder="ex: AA:BB:CC:DD:EE:FF" style={inputStyle}/>
        </Field>
        <Field label="Capacidade">
          <input type="number" value={form.capacity} onChange={e => setForm(f => ({...f, capacity:e.target.value}))} placeholder="ex: 20" style={inputStyle}/>
        </Field>
        <Field label="IP Address (opcional)">
          <input value={form.ipAddress} onChange={e => setForm(f => ({...f, ipAddress:e.target.value}))} placeholder="ex: 192.168.1.50" style={inputStyle}/>
        </Field>
        <p style={{fontSize:11,color:"#aaa",marginBottom:16}}>
          O IP é usado para trancagem remota via PUT http://IP:5000/lock. Deixa em branco se o armário não tiver IP fixo.
        </p>
        <button onClick={handleAdd} style={{width:"100%",padding:13,fontSize:14,...btnGreen}}>Adicionar Armário</button>
      </Modal>

      {/* Modal Editar IP */}
      <Modal open={editModal} onClose={() => setEditModal(false)} title={`Editar IP — Armário ${editTarget?.id}`}>
        <Field label="IP Address do Armário (Raspberry Pi)">
          <input value={editForm.ipAddress} onChange={e => setEditForm(f => ({...f, ipAddress:e.target.value}))} placeholder="ex: 192.168.1.50 ou 127.0.0.1" style={inputStyle}/>
        </Field>
        <p style={{fontSize:11,color:"#aaa",marginBottom:16}}>
          Quando premir "Trancar", o backend enviará PUT http://{editForm.ipAddress || "IP"}:5000/lock ao simulador/Raspberry Pi.
        </p>
        <button onClick={handleEditSave} style={{width:"100%",padding:13,fontSize:14,...btnGreen}}>Guardar IP</button>
      </Modal>
    </>
  );
}
