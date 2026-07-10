import { useState } from "react";
import { useTranslation } from "react-i18next";
import { GREEN, ORANGE, Modal, Field, inputStyle, btnGreen } from "../Shared";
import { createCabinet, lockCabinet, unlockCabinet, deleteCabinet, getCabinetTools, updateCabinet, suspendCabinet, resumeCabinet } from "../api";
import ToolStatusBadge from "../components/ToolStatusBadge";
import { can } from "../roles";

export default function Closets({ cabinets, setCabinets, reload, user }) {
  const { t } = useTranslation();
  const [expanded,      setExpanded]      = useState({});
  const [cabinetTools,  setCabinetTools]  = useState({});
  const [modal,         setModal]         = useState(false);
  const [editModal,     setEditModal]     = useState(false);
  const [editTarget,    setEditTarget]    = useState(null);
  const [loading,       setLoading]       = useState({});
  const [lockResult,    setLockResult]    = useState({}); /** { cabinetId: "ok"|"unreachable"|... } */
  const [suspendMsg,    setSuspendMsg]    = useState({}); /** { cabinetId: { text, warning } } */
  const [form, setForm] = useState({ id:"", location:"", macAddress:"", capacity:"", ipAddress:"" });
  const [editForm, setEditForm] = useState({ ipAddress:"" });

  const setLoad = (key, val) => setLoading(l => ({...l, [key]: val}));

  const handleToggleLock = async (c) => {
    setLoad(c.id, true);
    setLockResult(r => ({...r, [c.id]: null}));
    try {
      let result;
      if (c.isLocked) {
        result = await unlockCabinet(c.id);
      } else {
        result = await lockCabinet(c.id);
      }
      const remote = result?.remoteLock || null;
      setLockResult(r => ({...r, [c.id]: remote}));
      await reload();
    } catch (e) {
      alert(t("cabinets.error_lock") + e.message);
    } finally {
      setLoad(c.id, false);
    }
  };

  const handleToggleSuspend = async (c) => {
    if (!c.suspended && !confirm(t("cabinets.confirm_suspend", { id: c.id }))) return;
    setLoad("suspend_" + c.id, true);
    try {
      const result = c.suspended ? await resumeCabinet(c.id) : await suspendCabinet(c.id);
      if (c.suspended) {
        setSuspendMsg(m => ({ ...m, [c.id]: { text: t("cabinets.resume_ok"), warning: false } }));
      } else if (result?.pendencies) {
        setSuspendMsg(m => ({ ...m, [c.id]: { text: t("cabinets.suspend_warning", { count: result.pendingTools.length }), warning: true } }));
      } else {
        setSuspendMsg(m => ({ ...m, [c.id]: { text: t("cabinets.suspend_ok"), warning: false } }));
      }
      await reload();
    } catch (e) {
      alert(t("cabinets.error_suspend") + e.message);
    } finally {
      setLoad("suspend_" + c.id, false);
    }
  };

  const handleDelete = async (id) => {
    if (!confirm(t("cabinets.confirm_remove", { id }))) return;
    setLoad("del_" + id, true);
    try {
      await deleteCabinet(id);
      await reload();
    } catch (e) {
      alert(t("cabinets.error_remove") + e.message);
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
      return alert(t("cabinets.fill_required"));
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
      alert(t("cabinets.error_create") + e.message);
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
      alert(t("cabinets.error_save") + e.message);
    }
  };

  const statusColor = (s) => s === "ONLINE" ? "#3a8a0e" : "#b81b1b";
  const statusBg    = (s) => s === "ONLINE" ? "#edfada"  : "#fdeaea";

  const remoteLockBadge = (result) => {
    if (!result) return null;
    if (result.startsWith("ok:")) {
      return <span style={{fontSize:10,fontWeight:800,padding:"2px 8px",borderRadius:999,background:"#edfada",color:"#3a8a0e",marginLeft:6}}>{t("cabinets.lock_cmd_success")}</span>;
    }
    if (result.startsWith("no_ip")) {
      return <span style={{fontSize:10,fontWeight:700,padding:"2px 8px",borderRadius:999,background:"#f5f5f5",color:"#999",marginLeft:6}}>{t("cabinets.no_ip_badge")}</span>;
    }
    return <span style={{fontSize:10,fontWeight:700,padding:"2px 8px",borderRadius:999,background:"#fff4eb",color:"#c85a00",marginLeft:6}}>{t("cabinets.unreachable_badge")}</span>;
  };

  return (
    <>
      <div style={{display:"flex",justifyContent:"space-between",alignItems:"center",marginBottom:22}}>
        <div>
          <h2 style={{fontSize:22,fontWeight:900}}>{t("cabinets.title")}</h2>
          <p style={{fontSize:13,color:"#aaa",marginTop:3,fontWeight:500}}>{t("cabinets.subtitle")}</p>
        </div>
        {can(user, "manage:cabinets") && (
          <button onClick={() => setModal(true)} style={btnGreen}>{t("cabinets.new_btn")}</button>
        )}
      </div>

      {cabinets.length === 0 && (
        <div style={{background:"white",borderRadius:14,padding:48,textAlign:"center",boxShadow:"0 2px 8px rgba(0,0,0,.07)"}}>
          <div style={{fontSize:32,marginBottom:10,color:"#ddd"}}>🗄️</div>
          <div style={{fontSize:15,fontWeight:800,color:"#ccc"}}>{t("cabinets.no_cabinets")}</div>
        </div>
      )}

      <div style={{display:"grid",gridTemplateColumns:"repeat(auto-fit,minmax(320px,1fr))",gap:20,alignItems:"start"}}>
        {cabinets.map(c => {
          const online = c.networkStatus === "ONLINE";
          const ct = cabinetTools[c.id] || [];
          const lResult = lockResult[c.id];
          const sMsg = suspendMsg[c.id];
          return (
            <div key={c.id} className="ccard" style={{background:"white",borderRadius:14,boxShadow:"0 2px 8px rgba(0,0,0,.07)",padding:24,border:`2px solid ${c.suspended ? "#fdba74" : (!online ? "#fca5a5" : "transparent")}`,transition:"all .2s"}}>
              <div style={{display:"flex",justifyContent:"space-between",alignItems:"flex-start",marginBottom:18}}>
                <div>
                  <div style={{fontSize:20,fontWeight:900}}>{t("cabinets.label")} {c.id}</div>
                  <div style={{fontSize:12,color:"#aaa",fontWeight:600,marginTop:2}}>{c.location}</div>
                  <div style={{marginTop:6,display:"flex",gap:6,alignItems:"center",flexWrap:"wrap"}}>
                    <span style={{fontSize:11,fontWeight:800,padding:"3px 10px",borderRadius:999,background:statusBg(c.networkStatus),color:statusColor(c.networkStatus)}}>
                      {online ? t("topnav.api_online") : t("topnav.api_offline")}
                    </span>
                    {c.suspended && (
                      <span style={{fontSize:11,fontWeight:800,padding:"3px 10px",borderRadius:999,background:"#fff4eb",color:ORANGE}}>
                        {t("cabinets.suspended_badge")}
                      </span>
                    )}
                    <span style={{fontSize:11,color:"#ccc",fontWeight:600}}>cap. {c.capacity}</span>
                    {lResult && remoteLockBadge(lResult)}
                  </div>
                  {sMsg && (
                    <div style={{marginTop:8,fontSize:11,fontWeight:700,color: sMsg.warning ? "#c85a00" : "#3a8a0e"}}>
                      {sMsg.warning ? "⚠ " : "✓ "}{sMsg.text}
                    </div>
                  )}
                </div>
                <div style={{display:"flex",gap:6,flexDirection:"column",alignItems:"flex-end"}}>
                  {online && can(user, "manage:cabinets") && (
                    <button className="btn-out" onClick={() => handleToggleLock(c)} disabled={loading[c.id]}
                      style={{background: c.isLocked ? "#fdeaea" : "none", border:`1.5px solid ${c.isLocked ? "#fca5a5" : "#E8E8E8"}`, borderRadius:999,padding:"6px 14px",cursor:"pointer",fontSize:12,fontWeight:700,color: c.isLocked ? "#b81b1b" : "#4A4A4A",fontFamily:"inherit",opacity:loading[c.id]?.5:1}}>
                      {loading[c.id] ? "..." : (c.isLocked ? t("cabinets.unlock") : t("cabinets.lock"))}
                    </button>
                  )}
                  {can(user, "manage:cabinets") && (
                    <button className="btn-out" onClick={() => handleToggleSuspend(c)} disabled={loading["suspend_"+c.id]}
                      style={{background: c.suspended ? "#fff4eb" : "none", border:`1.5px solid ${c.suspended ? "#fdba74" : "#E8E8E8"}`, borderRadius:999,padding:"6px 14px",cursor:"pointer",fontSize:12,fontWeight:700,color: c.suspended ? ORANGE : "#4A4A4A",fontFamily:"inherit",opacity:loading["suspend_"+c.id]?.5:1}}>
                      {loading["suspend_"+c.id] ? "..." : (c.suspended ? t("cabinets.resume") : t("cabinets.suspend"))}
                    </button>
                  )}
                  {can(user, "manage:cabinets") && (
                    <button className="btn-out" onClick={() => openEdit(c)}
                      style={{background:"none",border:"1.5px solid #E8E8E8",borderRadius:999,padding:"6px 14px",cursor:"pointer",fontSize:12,fontWeight:700,color:"#4A4A4A",fontFamily:"inherit"}}>
                      {t("cabinets.edit_ip")}
                    </button>
                  )}
                  {can(user, "manage:cabinets") && (
                    <button className="bdel" onClick={() => handleDelete(c.id)} disabled={loading["del_"+c.id]}
                      style={{background:"none",border:"none",cursor:"pointer",color:"#ddd",fontSize:13,fontWeight:700,fontFamily:"inherit"}}>
                      {loading["del_"+c.id] ? "..." : t("cabinets.remove")}
                    </button>
                  )}
                </div>
              </div>

              <div style={{display:"grid",gridTemplateColumns:"1fr 1fr",gap:10,marginBottom:10}}>
                <div style={{background:"#F5F5F5",borderRadius:10,padding:"12px 14px"}}>
                  <div style={{fontSize:22,fontWeight:900,color:"#555"}}>{c.capacity}</div>
                  <div style={{fontSize:10,color:"#aaa",fontWeight:700,textTransform:"uppercase",letterSpacing:.5,marginTop:2}}>{t("cabinets.capacity")}</div>
                </div>
                <div style={{background:"#F5F5F5",borderRadius:10,padding:"12px 14px",fontFamily:"monospace"}}>
                  <div style={{fontSize:11,fontWeight:700,color:"#777",wordBreak:"break-all"}}>{c.macAddress}</div>
                  <div style={{fontSize:10,color:"#aaa",fontWeight:700,textTransform:"uppercase",letterSpacing:.5,marginTop:2}}>{t("cabinets.mac")}</div>
                </div>
              </div>

              {/* IP Address badge */}
              <div style={{background:"#f5f5f5",borderRadius:8,padding:"8px 12px",marginBottom:12,display:"flex",alignItems:"center",gap:8}}>
                <span style={{fontSize:10,fontWeight:800,color:"#aaa",textTransform:"uppercase",letterSpacing:.5}}>{t("cabinets.ip")}</span>
                <span style={{fontSize:12,fontWeight:700,color: c.ipAddress ? "#1a1a1a" : "#ccc",fontFamily:"monospace"}}>
                  {c.ipAddress || t("cabinets.not_configured")}
                </span>
                {c.ipAddress && (
                  <span style={{fontSize:10,fontWeight:700,padding:"2px 6px",borderRadius:6,background: c.isLocked ? "#fdeaea" : "#edfada",color: c.isLocked ? "#b81b1b" : "#3a8a0e",marginLeft:"auto"}}>
                    {c.isLocked ? t("cabinets.locked_badge") : t("cabinets.remote_active")}
                  </span>
                )}
              </div>

              <button className="expbtn" onClick={() => handleExpand(c.id)} style={{width:"100%",background:"none",border:"1.5px solid #E8E8E8",borderRadius:8,padding:8,cursor:"pointer",fontSize:13,fontWeight:700,color:"#4A4A4A",fontFamily:"inherit"}}>
                {expanded[c.id] ? t("cabinets.close_btn") : t("cabinets.view_tools_btn")}
              </button>

              {expanded[c.id] && (
                <div style={{marginTop:12,paddingTop:12,borderTop:"1px solid #E8E8E8"}}>
                  {ct.length === 0
                    ? <p style={{fontSize:13,color:"#ccc",fontWeight:600}}>{t("tools.no_tools")}</p>
                    : ct.map(t => (
                        <div key={t.id} style={{display:"flex",justifyContent:"space-between",alignItems:"center",padding:"7px 0",fontSize:13,fontWeight:600,borderBottom:"1px solid #f8f8f8"}}>
                          <span>{t.description}</span>
                          <ToolStatusBadge status={t.currentStatus}/>
                        </div>
                      ))
                  }
                </div>
              )}
            </div>
          );
        })}
      </div>

      {/* Modal Novo Armário */}
      <Modal open={modal} onClose={() => setModal(false)} title={t("cabinets.modal_new_title")}>
        <Field label={t("cabinets.modal_id_field")}>
          <input value={form.id} onChange={e => setForm(f => ({...f, id:e.target.value}))} placeholder="ex: C1" style={inputStyle}/>
        </Field>
        <Field label={t("cabinets.modal_location_field")}>
          <input value={form.location} onChange={e => setForm(f => ({...f, location:e.target.value}))} placeholder="ex: Hangar 3" style={inputStyle}/>
        </Field>
        <Field label={t("cabinets.modal_mac_field")}>
          <input value={form.macAddress} onChange={e => setForm(f => ({...f, macAddress:e.target.value}))} placeholder="ex: AA:BB:CC:DD:EE:FF" style={inputStyle}/>
        </Field>
        <Field label={t("cabinets.modal_capacity_field")}>
          <input type="number" value={form.capacity} onChange={e => setForm(f => ({...f, capacity:e.target.value}))} placeholder="ex: 20" style={inputStyle}/>
        </Field>
        <Field label={t("cabinets.modal_ip_field")}>
          <input value={form.ipAddress} onChange={e => setForm(f => ({...f, ipAddress:e.target.value}))} placeholder="ex: 192.168.1.50" style={inputStyle}/>
        </Field>
        <p style={{fontSize:11,color:"#aaa",marginBottom:16}}>
          {t("cabinets.ip_description", "The IP is used for remote locking. Leave blank if the cabinet does not have a static IP.")}
        </p>
        <button onClick={handleAdd} style={{width:"100%",padding:13,fontSize:14,...btnGreen}}>{t("cabinets.modal_add_btn")}</button>
      </Modal>

      {/* Modal Editar IP */}
      <Modal open={editModal} onClose={() => setEditModal(false)} title={`${t("cabinets.modal_edit_title")} — ${t("cabinets.label")} ${editTarget?.id}`}>
        <Field label={t("cabinets.modal_ip_edit_field")}>
          <input value={editForm.ipAddress} onChange={e => setEditForm(f => ({...f, ipAddress:e.target.value}))} placeholder="ex: 192.168.1.50 ou 127.0.0.1" style={inputStyle}/>
        </Field>
        <p style={{fontSize:11,color:"#aaa",marginBottom:16}}>
          {t("cabinets.ip_edit_description", "When clicking 'Lock/Unlock', the backend will send the command to the simulator/Raspberry Pi at the configured IP.")}
        </p>
        <button onClick={handleEditSave} style={{width:"100%",padding:13,fontSize:14,...btnGreen}}>{t("cabinets.modal_save_btn")}</button>
      </Modal>
    </>
  );
}
