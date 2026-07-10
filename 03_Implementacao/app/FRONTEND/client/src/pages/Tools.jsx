import { useState } from "react";
import { useTranslation } from "react-i18next";
import { GREEN, Modal, Field, inputStyle, btnGreen } from "../Shared";
import { createTool, deleteTool, allocateTool, forceToolStatus, getToolAllocation } from "../api";
import ToolStatusBadge from "../components/ToolStatusBadge";
import { can } from "../roles";

const btnOutline = {
  background:"none", border:"1.5px solid #E8E8E8", borderRadius:999,
  padding:"5px 12px", cursor:"pointer", fontSize:11, fontWeight:700,
  color:"#4A4A4A", fontFamily:"inherit", whiteSpace:"nowrap",
};

export default function Tools({ tools, cabinets, reload, user }) {
  const { t, i18n } = useTranslation();
  const [modal,   setModal]   = useState(false);
  const [loading, setLoading] = useState({});
  const [form, setForm] = useState({ id:"", description:"", cabinetId: cabinets[0]?.id || "" });

  /**
   * UC04 - Forcar Transicao de Estado
   */
  const [statusModal,      setStatusModal]      = useState(false);
  const [statusTarget,     setStatusTarget]     = useState(null);
  const [statusForm,       setStatusForm]       = useState({ newStatus:"IN_CABINET", reason:"" });
  const [statusSubmitting, setStatusSubmitting] = useState(false);

  /**
   * UC07 - Consultar Alocacao de Ferramenta
   */
  const [allocModal,  setAllocModal]  = useState(false);
  const [allocTarget, setAllocTarget] = useState(null);
  const [allocResult, setAllocResult] = useState(undefined); /** undefined=loading, null=none, {}=found */

  const setLoad = (key, val) => setLoading(l => ({...l, [key]:val}));

  const openForceStatus = (tool) => {
    setStatusTarget(tool);
    setStatusForm({ newStatus: tool.currentStatus || "IN_CABINET", reason: "" });
    setStatusModal(true);
  };

  const handleForceStatus = async () => {
    if (!statusForm.reason.trim()) return alert(t("tools.force_status_fill_required"));
    setStatusSubmitting(true);
    try {
      await forceToolStatus(statusTarget.id, statusForm.newStatus, statusForm.reason.trim());
      setStatusModal(false);
      await reload();
      /**
       * The override is processed asynchronously (same 202-Accepted pattern as the
       * cabinet close endpoint) — the read model converges shortly after, not
       * necessarily within this request, so refresh once more a moment later.
       */
      setTimeout(reload, 900);
    } catch (e) {
      alert(t("tools.error_force_status") + e.message);
    } finally {
      setStatusSubmitting(false);
    }
  };

  const openAllocation = async (tool) => {
    setAllocTarget(tool);
    setAllocResult(undefined);
    setAllocModal(true);
    try {
      const res = await getToolAllocation(tool.id);
      setAllocResult(res);
    } catch (e) {
      if (e.status === 404) {
        setAllocResult(null);
      } else {
        setAllocModal(false);
        alert(t("tools.error_allocation") + e.message);
      }
    }
  };

  const handleAdd = async () => {
    if (!form.id.trim() || !form.description.trim())
      return alert(t("tools.fill_required"));
    try {
      /**
       * 1. Criar ferramenta (o backend define sempre o estado inicial como
       * IN_CABINET — não é um campo que o cliente controle)
       */
      await createTool({
        id: form.id.trim().toUpperCase(),
        description: form.description.trim(),
      });
      /**
       * 2. Alocar ao armário selecionado (se existir algum)
       */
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
            {tools.map(tool => (
              <tr key={tool.id}>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5",fontSize:11,color:"#999",fontWeight:800,fontFamily:"monospace"}}>{tool.id}</td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5",fontSize:14,fontWeight:700}}>{tool.description}</td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5"}}><ToolStatusBadge status={tool.currentStatus}/></td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5",fontSize:12,color:"#aaa",fontWeight:600}}>
                  {tool.lastUpdated ? new Date(tool.lastUpdated).toLocaleString(i18n.language === "pt" ? "pt-PT" : "en-US") : "—"}
                </td>
                <td style={{padding:"12px 18px",borderTop:"1px solid #f5f5f5"}}>
                  <div style={{display:"flex",alignItems:"center",gap:8,flexWrap:"wrap"}}>
                    {can(user, "view:allocation") && (
                      <button className="btn-out" onClick={() => openAllocation(tool)} style={btnOutline}>
                        {t("tools.view_allocation_btn")}
                      </button>
                    )}
                    {can(user, "force:tool-status") && (
                      <button className="btn-out" onClick={() => openForceStatus(tool)} style={btnOutline}>
                        {t("tools.force_status_btn")}
                      </button>
                    )}
                    {can(user, "manage:tools") && (
                      <button className="bdel" onClick={() => handleDelete(tool.id)} disabled={loading[tool.id]}
                        style={{background:"none",border:"none",cursor:"pointer",color:"#ddd",fontSize:14,opacity:loading[tool.id]?.5:1}}>
                        {loading[tool.id] ? "..." : "✕"}
                      </button>
                    )}
                  </div>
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

      {/* UC04 - Forcar Transicao de Estado */}
      <Modal open={statusModal} onClose={() => setStatusModal(false)} title={`${t("tools.modal_force_status_title")} — ${statusTarget?.id ?? ""}`}>
        <Field label={t("tools.modal_force_status_field")}>
          <select value={statusForm.newStatus} onChange={e => setStatusForm(f => ({...f, newStatus:e.target.value}))} style={inputStyle}>
            <option value="IN_CABINET">{t("badge.available")}</option>
            <option value="IN_USE">{t("badge.out")}</option>
            <option value="MISSING">{t("badge.maintenance")}</option>
          </select>
        </Field>
        <Field label={t("tools.modal_force_reason_field")}>
          <input value={statusForm.reason} onChange={e => setStatusForm(f => ({...f, reason:e.target.value}))}
            placeholder={t("tools.modal_force_reason_placeholder")} style={inputStyle}/>
        </Field>
        <button onClick={handleForceStatus} disabled={statusSubmitting}
          style={{width:"100%",padding:13,fontSize:14,...btnGreen,opacity:statusSubmitting?.7:1}}>
          {statusSubmitting ? t("tools.force_status_pending") : t("tools.modal_force_submit_btn")}
        </button>
      </Modal>

      {/* UC07 - Consultar Alocacao de Ferramenta */}
      <Modal open={allocModal} onClose={() => setAllocModal(false)} title={`${t("tools.modal_allocation_title")} — ${allocTarget?.id ?? ""}`}>
        {allocResult === undefined ? (
          <p style={{fontSize:13,color:"#aaa",fontWeight:600}}>…</p>
        ) : allocResult === null ? (
          <p style={{fontSize:13,color:"#aaa",fontWeight:600}}>{t("tools.allocation_none")}</p>
        ) : (
          <>
            <Field label={t("tools.allocation_cabinet_field")}>
              <div style={{...inputStyle,background:"#F5F5F5"}}>{allocResult.cabinetId}</div>
            </Field>
            <Field label={t("tools.allocation_entry_field")}>
              <div style={{...inputStyle,background:"#F5F5F5"}}>
                {new Date(allocResult.entryDate).toLocaleString(i18n.language === "pt" ? "pt-PT" : "en-US")}
              </div>
            </Field>
          </>
        )}
      </Modal>
    </>
  );
}