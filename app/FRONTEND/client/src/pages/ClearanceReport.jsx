import { useState, useEffect, useCallback } from "react";
import { useTranslation } from "react-i18next";
import { facilityClearance } from "../api";

const GREEN = "#6DC02E";
const GREEN_DARK = "#3a8a0e";
const RED = "#b81b1b";

/**
 * Facility Clearance Report.
 *
 * Renders the live release verdict aggregated across every active smart
 * cabinet — the tool-accountability snapshot that answers whether the aircraft
 * may be released to service — and lets a Supervisor/Admin emit a formal,
 * printable clearance certificate that cites the governing standards.
 */
export default function ClearanceReport() {
  const { t } = useTranslation();
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const generate = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await facilityClearance();
      setReport(data);
    } catch (e) {
      setError(e?.message || "error");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { generate(); }, [generate]);

  const fmt = (iso) => {
    if (!iso) return "—";
    const d = new Date(iso);
    return isNaN(d) ? iso : d.toLocaleString();
  };

  const cleared = report?.cleared;

  const card = {
    background: "#fff", borderRadius: 14, padding: 24,
    boxShadow: "0 2px 10px rgba(0,0,0,.06)", border: "1px solid #ececec",
  };

  return (
    <div style={{ maxWidth: 1100, margin: "0 auto" }}>

      {/* Action row */}
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 18, flexWrap: "wrap", gap: 12 }}>
        <div>
          <div style={{ fontSize: 22, fontWeight: 900, color: "#1a1a1a" }}>
            {t("clearance.title", "Facility Clearance Report")}
          </div>
          <div style={{ fontSize: 13, color: "#888", fontWeight: 600, marginTop: 2 }}>
            {t("clearance.subtitle", "Tool-accountability snapshot — aircraft release verdict")}
          </div>
        </div>
        <div style={{ display: "flex", gap: 10 }}>
          <button className="btn-out" onClick={generate} disabled={loading} style={{
            background: "#fff", border: "1.5px solid #E0E0E0", borderRadius: 999,
            padding: "10px 20px", fontSize: 13, fontWeight: 700, color: "#4A4A4A",
            cursor: loading ? "default" : "pointer",
          }}>
            {loading ? t("clearance.generating", "Generating…") : t("clearance.regenerate", "Regenerate")}
          </button>
          <button className="btn-g" onClick={() => printCertificate(report, t)} disabled={!report} style={{
            background: report ? GREEN : "#bcbcbc", border: "none", borderRadius: 999,
            padding: "10px 22px", fontSize: 13, fontWeight: 800, color: "#fff",
            cursor: report ? "pointer" : "default",
          }}>
            {t("clearance.download_pdf", "Download PDF certificate")}
          </button>
        </div>
      </div>

      {error && (
        <div style={{ ...card, borderColor: "#fca5a5", background: "#fdeaea", color: RED, fontWeight: 700, marginBottom: 18 }}>
          {t("clearance.error", "Could not generate the report.")} ({error})
        </div>
      )}

      {report && (
        <>
          {/* Verdict banner */}
          <div style={{
            ...card, marginBottom: 18, display: "flex", alignItems: "center", gap: 20,
            borderLeft: `8px solid ${cleared ? GREEN : RED}`,
          }}>
            <div style={{
              width: 64, height: 64, borderRadius: "50%", flexShrink: 0,
              display: "flex", alignItems: "center", justifyContent: "center",
              background: cleared ? "#f0fbe6" : "#fdeaea", color: cleared ? GREEN_DARK : RED,
              fontSize: 34, fontWeight: 900,
            }}>{cleared ? "✓" : "✕"}</div>
            <div style={{ flex: 1 }}>
              <div style={{ fontSize: 24, fontWeight: 900, color: cleared ? GREEN_DARK : RED, letterSpacing: -.3 }}>
                {cleared
                  ? t("clearance.verdict_cleared", "CLEARED FOR RELEASE")
                  : t("clearance.verdict_blocked", "NOT CLEARED — RELEASE BLOCKED")}
              </div>
              <div style={{ fontSize: 13, color: "#666", fontWeight: 600, marginTop: 4 }}>
                {cleared
                  ? t("clearance.verdict_cleared_sub", "All tools accounted for. No FOD risk from tooling.")
                  : t("clearance.verdict_blocked_sub", "{{n}} tool(s) unaccounted for. Aircraft must not be released until located.").replace("{{n}}", report.totalMissing)}
              </div>
            </div>
          </div>

          {/* Summary stats */}
          <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit,minmax(150px,1fr))", gap: 14, marginBottom: 18 }}>
            <Stat label={t("clearance.stat_cabinets", "Cabinets inspected")} value={report.totalCabinets} />
            <Stat label={t("clearance.stat_cleared", "Cabinets cleared")} value={`${report.cabinetsCleared}/${report.totalCabinets}`}
                  color={report.cabinetsCleared === report.totalCabinets ? GREEN_DARK : "#c85a00"} />
            <Stat label={t("clearance.stat_allocated", "Tools allocated")} value={report.totalAllocated} />
            <Stat label={t("clearance.stat_missing", "Tools unaccounted")} value={report.totalMissing}
                  color={report.totalMissing === 0 ? GREEN_DARK : RED} />
          </div>

          <div style={{ ...card, marginBottom: 18, fontSize: 12.5, color: "#777", fontWeight: 600 }}>
            {t("clearance.meta", "Report ID {{id}} · generated {{at}} by {{by}}")
              .replace("{{id}}", report.id)
              .replace("{{at}}", fmt(report.generatedAt))
              .replace("{{by}}", report.generatedBy)}
          </div>

          {/* Per-cabinet breakdown */}
          <div style={{ ...card, padding: 0, overflow: "hidden" }}>
            <div style={{ padding: "16px 24px", fontSize: 15, fontWeight: 800, color: "#1a1a1a", borderBottom: "1px solid #eee" }}>
              {t("clearance.breakdown", "Per-cabinet breakdown")}
            </div>
            {report.cabinets.length === 0 && (
              <div style={{ padding: 24, color: "#999", fontWeight: 600 }}>
                {t("clearance.no_cabinets", "No active cabinets to inspect.")}
              </div>
            )}
            {report.cabinets.map((c, i) => (
              <div key={c.cabinetId} style={{ padding: "16px 24px", borderTop: i ? "1px solid #f0f0f0" : "none" }}>
                <div style={{ display: "flex", alignItems: "center", gap: 12, flexWrap: "wrap" }}>
                  <span style={{
                    fontSize: 11, fontWeight: 800, padding: "3px 10px", borderRadius: 999,
                    background: c.cleared ? "#f0fbe6" : "#fdeaea", color: c.cleared ? GREEN_DARK : RED,
                  }}>{c.cleared ? t("clearance.ok", "CLEARED") : t("clearance.blocked", "BLOCKED")}</span>
                  <span style={{ fontSize: 15, fontWeight: 800, color: "#1a1a1a" }}>{c.cabinetId}</span>
                  <span style={{ fontSize: 13, color: "#888", fontWeight: 600 }}>{c.location}</span>
                  <span style={{ marginLeft: "auto", fontSize: 12.5, color: "#999", fontWeight: 600 }}>
                    {t("clearance.tools_count", "{{a}} allocated · {{m}} missing")
                      .replace("{{a}}", c.totalAllocated).replace("{{m}}", c.missingTools.length)}
                  </span>
                </div>
                {c.missingTools.length > 0 && (
                  <div style={{ marginTop: 10, display: "flex", flexDirection: "column", gap: 6 }}>
                    {c.missingTools.map(m => (
                      <div key={m.toolId} style={{ display: "flex", alignItems: "center", gap: 10, fontSize: 13 }}>
                        <span style={{ color: RED, fontWeight: 800, minWidth: 90 }}>{m.toolId}</span>
                        <span style={{ color: "#333", fontWeight: 600 }}>{m.description}</span>
                        <span style={{ color: "#c85a00", fontWeight: 700, fontSize: 11 }}>[{m.status}]</span>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            ))}
          </div>

          {/* Legal basis */}
          <div style={{ ...card, marginTop: 18, fontSize: 12.5, color: "#666", lineHeight: 1.6 }}>
            <strong style={{ color: "#1a1a1a" }}>{t("clearance.legal_title", "Regulatory basis")}</strong>
            <p style={{ marginTop: 6 }}>{t("clearance.legal_body", LEGAL_BODY_EN)}</p>
          </div>
        </>
      )}

      {!report && loading && (
        <div style={{ ...card, color: "#999", fontWeight: 600 }}>{t("clearance.generating", "Generating…")}</div>
      )}
    </div>
  );
}

function Stat({ label, value, color = "#1a1a1a" }) {
  return (
    <div style={{ background: "#fff", borderRadius: 14, padding: "18px 20px", boxShadow: "0 2px 10px rgba(0,0,0,.06)", border: "1px solid #ececec" }}>
      <div style={{ fontSize: 28, fontWeight: 900, color, lineHeight: 1 }}>{value}</div>
      <div style={{ fontSize: 12, color: "#888", fontWeight: 700, marginTop: 6 }}>{label}</div>
    </div>
  );
}

const LEGAL_BODY_EN =
  "This report is a deterministic tool-accountability snapshot supporting the release-to-service decision. " +
  "Full accountability of tooling is required to mitigate Foreign Object Debris (FOD) risk under EASA Part-145 " +
  "(145.A.48 — Performance of Maintenance) and FOD-prevention guidance including NAS412 and AS9100. The facility " +
  "is cleared only when every tool allocated to a smart cabinet is accounted for (status IN_CABINET). Any " +
  "unaccounted tool blocks clearance until located. This document does not itself constitute a Certificate of " +
  "Release to Service; it supports the certifying staff's decision.";

/**
 * Builds a self-contained, print-ready A4 clearance certificate and opens the
 * browser print dialog (which offers "Save as PDF" on every platform).
 */
function printCertificate(report, t) {
  if (!report) return;
  const cleared = report.cleared;
  const now = new Date(report.generatedAt || Date.now()).toLocaleString();
  const esc = (s) => String(s ?? "").replace(/[&<>]/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;" }[c]));

  const cabinetRows = report.cabinets.map(c => {
    const missing = c.missingTools.length
      ? c.missingTools.map(m => `${esc(m.toolId)} — ${esc(m.description)} [${esc(m.status)}]`).join("<br/>")
      : "<span style='color:#3a8a0e'>All tools accounted for</span>";
    return `<tr>
      <td style="font-weight:700">${esc(c.cabinetId)}</td>
      <td>${esc(c.location)}</td>
      <td style="text-align:center;font-weight:700;color:${c.cleared ? "#3a8a0e" : "#b81b1b"}">${c.cleared ? "CLEARED" : "BLOCKED"}</td>
      <td style="text-align:center">${c.totalAllocated}</td>
      <td>${missing}</td>
    </tr>`;
  }).join("");

  const html = `<!doctype html><html><head><meta charset="utf-8"><title>Clearance Certificate ${esc(report.id)}</title>
  <style>
    @page { size: A4; margin: 18mm; }
    * { font-family: 'Helvetica Neue', Arial, sans-serif; box-sizing: border-box; }
    body { color: #1a1a1a; margin: 0; }
    .band { height: 6px; background: ${cleared ? "#6DC02E" : "#b81b1b"}; }
    .hdr { display: flex; justify-content: space-between; align-items: flex-start; margin-top: 18px; }
    h1 { font-size: 20px; margin: 0; }
    .sub { color: #666; font-size: 12px; margin-top: 2px; }
    .verdict { margin: 22px 0; padding: 16px 20px; border: 2px solid ${cleared ? "#6DC02E" : "#b81b1b"};
               border-radius: 8px; background: ${cleared ? "#f4fbec" : "#fdf0f0"}; }
    .verdict .v { font-size: 22px; font-weight: 800; color: ${cleared ? "#2f7a0c" : "#b81b1b"}; }
    .grid { display: flex; gap: 24px; margin: 16px 0; font-size: 13px; }
    .grid div span { display: block; color: #888; font-size: 11px; }
    table { width: 100%; border-collapse: collapse; margin-top: 8px; font-size: 11.5px; }
    th, td { border: 1px solid #ddd; padding: 6px 8px; text-align: left; vertical-align: top; }
    th { background: #f4f4f4; font-size: 11px; text-transform: uppercase; letter-spacing: .4px; }
    .legal { font-size: 10.5px; color: #555; line-height: 1.55; margin-top: 20px; border-top: 1px solid #ddd; padding-top: 12px; }
    .sign { display: flex; justify-content: space-between; margin-top: 40px; font-size: 12px; }
    .sign .line { border-top: 1px solid #333; width: 45%; padding-top: 6px; color: #666; }
    .meta { font-size: 11px; color: #999; margin-top: 6px; }
  </style></head><body>
  <div class="band"></div>
  <div class="hdr">
    <div>
      <h1>TAP Maintenance — Tool Clearance Certificate</h1>
      <div class="sub">Smart Tool Cabinet Central Management System · FOD Accountability Snapshot</div>
    </div>
    <div style="text-align:right;font-size:11px;color:#666">
      <div><strong>Report ID</strong></div>
      <div>${esc(report.id)}</div>
    </div>
  </div>

  <div class="verdict">
    <div class="v">${cleared ? "CLEARED FOR RELEASE" : "NOT CLEARED — RELEASE BLOCKED"}</div>
    <div style="font-size:12px;color:#444;margin-top:4px">
      ${cleared
        ? "All tools allocated to smart cabinets are accounted for. No tooling-related FOD constraint on release."
        : `${report.totalMissing} tool(s) unaccounted for across ${report.totalCabinets - report.cabinetsCleared} cabinet(s). The aircraft must not be released to service until every tool is located.`}
    </div>
  </div>

  <div class="grid">
    <div><span>Cabinets inspected</span>${report.totalCabinets}</div>
    <div><span>Cabinets cleared</span>${report.cabinetsCleared}/${report.totalCabinets}</div>
    <div><span>Tools allocated</span>${report.totalAllocated}</div>
    <div><span>Tools unaccounted</span>${report.totalMissing}</div>
    <div><span>Generated</span>${esc(now)}</div>
    <div><span>Generated by</span>${esc(report.generatedBy)}</div>
  </div>

  <table>
    <thead><tr><th>Cabinet</th><th>Location</th><th>Status</th><th>Allocated</th><th>Unaccounted tools</th></tr></thead>
    <tbody>${cabinetRows || "<tr><td colspan='5'>No active cabinets.</td></tr>"}</tbody>
  </table>

  <div class="sign">
    <div class="line">Certifying staff (name / stamp / licence no.)</div>
    <div class="line">Signature &amp; date</div>
  </div>

  <div class="legal">
    <strong>Regulatory basis.</strong> ${LEGAL_BODY_EN}
  </div>
  <div class="meta">Generated by the STCSM Central Management System. Electronic snapshot — verify against live inventory before signing.</div>

  <script>window.onload = function(){ window.print(); }</script>
  </body></html>`;

  const w = window.open("", "_blank", "width=900,height=1000");
  if (!w) return;
  w.document.open();
  w.document.write(html);
  w.document.close();
}
