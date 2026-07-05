import { useState } from "react";
import { useTranslation } from "react-i18next";
import { GREEN, ini, Modal, Field, inputStyle, btnGreen } from "../Shared";
import { createEmployee, deleteEmployee } from "../api";
import { can } from "../roles";

export default function Users({ users, reload, user }) {
  const { t } = useTranslation();
  const [modal,   setModal]   = useState(false);
  const [loading, setLoading] = useState({});
  const [form, setForm] = useState({ id:"", firstName:"", lastName:"", role:"TECHNICIAN" });
  // Holds the one-time temporary credentials to show the admin after creation.
  const [tempCreds, setTempCreds] = useState(null);

  const setLoad = (key, val) => setLoading(l => ({...l, [key]:val}));

  const handleAdd = async () => {
    if (!form.id.trim() || !form.firstName.trim() || !form.lastName.trim())
      return alert(t("users.fill_required"));
    try {
      const { employee, temporaryPassword } = await createEmployee({
        id: form.id.trim().toUpperCase(),
        firstName: form.firstName.trim(),
        lastName: form.lastName.trim(),
        role: form.role,
        suspended: false,
      });
      await reload();
      setForm({ id:"", firstName:"", lastName:"", role:"TECHNICIAN" });
      setModal(false);
      setTempCreds({ username: employee?.username, password: temporaryPassword });
    } catch (e) {
      alert(t("users.error_create") + e.message);
    }
  };

  const handleDelete = async (id) => {
    if (!confirm(t("users.confirm_remove", { id }))) return;
    setLoad(id, true);
    try {
      await deleteEmployee(id);
      await reload();
    } catch (e) {
      alert(t("users.error_remove") + e.message);
    } finally {
      setLoad(id, false);
    }
  };

  const roleLabel = (r) => {
    if (r === "ADMIN") return t("users.role_admin");
    if (r === "SUPERVISOR") return t("users.role_supervisor");
    return t("users.role_tech");
  };
  const roleBg    = (r) => r === "ADMIN" ? "#f0f4ff" : r === "SUPERVISOR" ? "#fff4eb" : "#f5f5f5";
  const roleColor = (r) => r === "ADMIN" ? "#3b5bdb" : r === "SUPERVISOR" ? "#c85a00" : "#555";

  return (
    <>
      <div style={{display:"flex",justifyContent:"space-between",alignItems:"center",marginBottom:22}}>
        <div>
          <h2 style={{fontSize:22,fontWeight:900}}>{t("users.title")}</h2>
          <p style={{fontSize:13,color:"#aaa",marginTop:3,fontWeight:500}}>{t("users.subtitle")}</p>
        </div>
        {can(user, "manage:users") && (
          <button onClick={() => setModal(true)} style={btnGreen}>{t("users.new_btn")}</button>
        )}
      </div>

      {users.length === 0 && (
        <div style={{background:"white",borderRadius:14,padding:48,textAlign:"center",boxShadow:"0 2px 8px rgba(0,0,0,.07)"}}>
          <div style={{fontSize:32,marginBottom:10,color:"#ddd"}}>👤</div>
          <div style={{fontSize:15,fontWeight:800,color:"#ccc"}}>{t("users.no_users")}</div>
        </div>
      )}

      <div style={{display:"grid",gridTemplateColumns:"repeat(auto-fit,minmax(260px,1fr))",gap:20}}>
        {users.map(u => {
          const fullName = `${u.firstName} ${u.lastName}`;
          return (
            <div key={u.id} className="ucard" style={{background:"white",borderRadius:14,boxShadow:"0 2px 8px rgba(0,0,0,.07)",padding:24,position:"relative"}}>
              {can(user, "manage:users") && (
                <button className="bdel" onClick={() => handleDelete(u.id)} disabled={loading[u.id]}
                  style={{position:"absolute",top:16,right:16,background:"none",border:"none",cursor:"pointer",color:"#ddd",fontSize:14,opacity:loading[u.id]?.5:1}}>
                  {loading[u.id] ? "..." : "✕"}
                </button>
              )}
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
                <span style={{fontSize:12,color:"#888",fontWeight:600}}>{t("users.status_lbl")}</span>
                <span style={{fontSize:12,fontWeight:800,color: u.suspended ? "#b81b1b" : "#3a8a0e"}}>
                  {u.suspended ? t("users.status_suspended") : t("users.status_active")}
                </span>
              </div>
            </div>
          );
        })}
      </div>

      <Modal open={modal} onClose={() => setModal(false)} title={t("users.modal_new_title")}>
        <Field label={t("users.modal_id_field")}>
          <input value={form.id} onChange={e => setForm(f => ({...f, id:e.target.value}))} placeholder="ex: T004" style={inputStyle}/>
        </Field>
        <Field label={t("users.modal_first_name_field")}>
          <input value={form.firstName} onChange={e => setForm(f => ({...f, firstName:e.target.value}))} placeholder="ex: Ana" style={inputStyle}/>
        </Field>
        <Field label={t("users.modal_last_name_field")}>
          <input value={form.lastName} onChange={e => setForm(f => ({...f, lastName:e.target.value}))} placeholder="ex: Rodrigues" style={inputStyle}/>
        </Field>
        <Field label={t("users.modal_role_field")}>
          <select value={form.role} onChange={e => setForm(f => ({...f, role:e.target.value}))} style={inputStyle}>
              <option value="TECHNICIAN">{t("users.role_tech")}</option>
              <option value="SUPERVISOR">{t("users.role_supervisor")}</option>
              <option value="ADMIN">{t("users.role_admin")}</option>
            </select>
        </Field>
        <button onClick={handleAdd} style={{width:"100%",padding:13,fontSize:14,...btnGreen}}>{t("users.modal_add_btn")}</button>
      </Modal>

      <Modal open={!!tempCreds} onClose={() => setTempCreds(null)} title={t("users.temp_title")}>
        <p style={{fontSize:13,color:"#666",fontWeight:600,lineHeight:1.6,marginBottom:18}}>
          {t("users.temp_desc")}
        </p>
        <div style={{background:"#F5F5F5",borderRadius:10,padding:"14px 16px",marginBottom:14}}>
          <div style={{fontSize:11,fontWeight:800,color:"#999",textTransform:"uppercase",letterSpacing:.6,marginBottom:4}}>
            {t("users.temp_username")}
          </div>
          <div style={{fontSize:14,fontWeight:700,color:"#1A1A1A",fontFamily:"monospace",wordBreak:"break-all"}}>
            {tempCreds?.username || "—"}
          </div>
        </div>
        <div style={{background:"#F0F7EB",border:"1.5px solid #C8DFB8",borderRadius:10,padding:"14px 16px",marginBottom:18}}>
          <div style={{fontSize:11,fontWeight:800,color:GREEN,textTransform:"uppercase",letterSpacing:.6,marginBottom:4}}>
            {t("users.temp_password")}
          </div>
          <div style={{fontSize:16,fontWeight:800,color:"#1A1A1A",fontFamily:"monospace",wordBreak:"break-all"}}>
            {tempCreds?.password || "—"}
          </div>
        </div>
        <button
          onClick={() => { if (tempCreds?.password) navigator.clipboard?.writeText(tempCreds.password); }}
          style={{width:"100%",padding:12,fontSize:13,marginBottom:10,...btnGreen}}
        >
          {t("users.temp_copy")}
        </button>
        <button
          onClick={() => setTempCreds(null)}
          style={{width:"100%",padding:12,fontSize:13,background:"#F5F5F5",color:"#555",border:"none",borderRadius:999,cursor:"pointer",fontWeight:800}}
        >
          {t("common.close")}
        </button>
      </Modal>
    </>
  );
}