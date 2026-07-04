import { useState } from "react";
import { useTranslation } from "react-i18next";
import { GREEN, Modal, Field, inputStyle, btnGreen } from "../Shared";
import { createTool, deleteTool, allocateTool } from "../api";
import ToolStatusBadge from "../components/ToolStatusBadge";
import { can } from "../roles";

export default function Tools({ tools, cabinets, reload, user }) {
  const { t, i18n } = useTranslation();
  const [modal,   setModal]   = useState(false);
  const [loading, setLoading] = useState({});
  const [form, setForm] = useState({ id:"", description:"", cabinetId: cabinets[0]?.id || "" });

  const setLoad = (key, val) => setLoading(l => ({...l, [key]:val}));

  const handleAdd = async () => {
    if (!form.id.trim() || !form.description.trim())
      return alert(t("tools.fill_required"));
    try {
      // 1. Criar ferramenta (o backend define sempre o estado inicial como
      // IN_CABINET — não é um campo que o cliente controle)
      await createTool({
        id: form.id.trim().toUpperCase(),
        description: form.description.trim(),
      });
      // 2. Alocar ao armário selecionado (se existir algum)
      if (form.cabinetId) {
        await allocateTool(form.id.trim().toUpperCase(), form.cabinetId);
      }
      await reload();
      setForm({ id:"", description:"", cabinetId: cabinets[0]?.id || "" });
      setModal(false);
    } catch (e) {
      alert(t("tools.error_create") + e.message);
    }
  };

  const handleDelete = async (id) => {
    if (!confirm(t("tools.confirm_remove", { id }))) return;
    setLoad(id, true);
    try {
      await deleteTool(id);
      await reload();
    } catch (e) {
      alert(t("tools.error_remove") + e.message);
    } finally {
      setLoad(id, false);
    }
  };

  return (
    <>
      <div style={{display:"flex",justifyContent:"space-between",alignItems:"center",marginBottom:22}}>
        <div>
          <h2 style={{fontSize:22,fontWeight:900}}>{t("tools.title")}</h2>
          <p style={{fontSize:13,color:"#aaa",marginTop:3,fontWeight:500}}>{t("tools.subtitle")}</p>
        </div>
        {can(user, "manage:tools") && (
          <button onClick={() => setModal(true)} style={btnGreen}>{t("tools.add_btn")}</button>
        )}
      </div>

      <div style={{background:"white",borderRadius:14,boxShadow:"0 2px 8px rgba(0,0,0,.07)",overflow:"auto"}}>
        <table style={{width:"100%",borderCollapse:"collapse",minWidth:500}}>
          <thead>
            <tr style={{background:"#fafafa"}}>
              {["id_header","desc_header","status_header","last_updated_header",""].map((h,i) => (
                <th key={i} style={{padding:"13px 18px",textAlign:"left",fontSize:10,fontWeight:800,color:"#aaa",textTransform:"uppercase",letterSpacing:.8}}>{h ? t(`tools.${h}`) : ""}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {tools.length === 0 && (
              <tr><td colSpan={5} style={{padding:32,textAlign:"center",color:"#ccc",fontSize:14,fontWeight:600}}>{t("tools.no_tools")}</td></tr>
            )}
            {tools.map(t => (
              <tr key={t.id}>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5",fontSize:11,color:"#999",fontWeight:800,fontFamily:"monospace"}}>{t.id}</td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5",fontSize:14,fontWeight:700}}>{t.description}</td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5"}}><ToolStatusBadge status={t.currentStatus}/></td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5",fontSize:12,color:"#aaa",fontWeight:600}}>
                  {t.lastUpdated ? new Date(t.lastUpdated).toLocaleString(i18n.language === "pt" ? "pt-PT" : "en-US") : "—"}
                </td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5"}}>
                  {can(user, "manage:tools") && (
                    <button className="bdel" onClick={() => handleDelete(t.id)} disabled={loading[t.id]}
                      style={{background:"none",border:"none",cursor:"pointer",color:"#ddd",fontSize:14,opacity:loading[t.id]?.5:1}}>
                      {loading[t.id] ? "..." : "✕"}
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <Modal open={modal} onClose={() => setModal(false)} title={t("tools.modal_new_title")}>
        <Field label={t("tools.modal_id_field")}>
          <input value={form.id} onChange={e => setForm(f => ({...f, id:e.target.value}))} placeholder="ex: TOOL-011" style={inputStyle}/>
        </Field>
        <Field label={t("tools.modal_desc_field")}>
          <input value={form.description} onChange={e => setForm(f => ({...f, description:e.target.value}))} placeholder="ex: Chave de Caixa 19mm" style={inputStyle}/>
        </Field>
        {cabinets.length > 0 && (
          <Field label={t("tools.modal_allocate_field")}>
            <select value={form.cabinetId} onChange={e => setForm(f => ({...f, cabinetId:e.target.value}))} style={inputStyle}>
              {cabinets.map(c => <option key={c.id} value={c.id}>{c.id} — {c.location}</option>)}
            </select>
          </Field>
        )}
        <button onClick={handleAdd} style={{width:"100%",padding:13,fontSize:14,...btnGreen}}>{t("tools.modal_add_btn")}</button>
      </Modal>
    </>
  );
}