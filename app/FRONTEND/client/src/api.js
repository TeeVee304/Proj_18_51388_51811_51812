const BASE = "http://localhost:8080";

// ── Utilitário ────────────────────────────────────────────────────────────────
async function api(path, options = {}) {
  const token = localStorage.getItem("stcsm_token");
  const headers = { 
    "Content-Type": "application/json",
    ...(token && { "Authorization": `Bearer ${token}` })
  };

  const res = await fetch(`${BASE}${path}`, {
    ...options,
    headers: { ...headers, ...options.headers }
  });

  if (res.status === 401) {
    // Se o token expirar ou for inválido, redireciona para login ou remove token
    localStorage.removeItem("stcsm_token");
  }

  if (!res.ok) {
    const text = await res.text();
    throw new Error(`HTTP ${res.status}: ${text}`);
  }
  if (res.status === 204) return null;
  return res.json();
}

// ── Auth ──────────────────────────────────────────────────────────────────────
export const login = (username, password) => 
  api("/auth/login", { method: "POST", body: JSON.stringify({ username, password }) });

// ── Cabinets ──────────────────────────────────────────────────────────────────
export const getCabinets        = ()           => api("/cabinets");
export const getCabinet         = (id)         => api(`/cabinets/${id}`);
export const createCabinet      = (body)       => api("/cabinets", { method:"POST", body:JSON.stringify(body) });
export const updateCabinet      = (id, body)   => api(`/cabinets/${id}`, { method:"PUT", body:JSON.stringify(body) });
export const deleteCabinet      = (id)         => api(`/cabinets/${id}`, { method:"DELETE" });
export const lockCabinet        = (id)         => api(`/cabinets/${id}/lock`, { method:"PUT" });
export const getCabinetTools    = (id)         => api(`/cabinets/${id}/tools`);
export const clearanceReport    = (id)         => api(`/cabinets/${id}/clearance-report`);

// ── Tools ─────────────────────────────────────────────────────────────────────
export const getTools           = ()           => api("/tools");
export const getTool            = (id)         => api(`/tools/${id}`);
export const createTool         = (body)       => api("/tools", { method:"POST", body:JSON.stringify(body) });
export const updateTool         = (id, body)   => api(`/tools/${id}`, { method:"PUT", body:JSON.stringify(body) });
export const deleteTool         = (id)         => api(`/tools/${id}`, { method:"DELETE" });

// ── Allocations ───────────────────────────────────────────────────────────────
export const allocateTool       = (toolId, cabinetId) =>
  api("/allocations", { method:"POST", body:JSON.stringify({ toolId, cabinetId }) });
export const deallocateTool     = (toolId, cabinetId) =>
  api(`/allocations/${toolId}/${cabinetId}`, { method:"DELETE" });

// ── Collaborators ─────────────────────────────────────────────────────────────
export const getCollaborators   = ()           => api("/collaborators");
export const getCollaborator    = (id)         => api(`/collaborators/${id}`);
export const createCollaborator = (body)       => api("/collaborators", { method:"POST", body:JSON.stringify(body) });
export const updateCollaborator = (id, body)   => api(`/collaborators/${id}`, { method:"PUT", body:JSON.stringify(body) });
export const deleteCollaborator = (id)         => api(`/collaborators/${id}`, { method:"DELETE" });
export const exitClearance      = (id)         => api(`/collaborators/${id}/exit-clearance`);

// ── Loans ─────────────────────────────────────────────────────────────────────
export const getLoans           = ()           => api("/loans");
export const getOpenLoans       = ()           => api("/loans/open");

// ── Shifts ────────────────────────────────────────────────────────────────────
export const getShifts          = ()           => api("/shifts");
export const createShift        = (body)       => api("/shifts", { method:"POST", body:JSON.stringify(body) });
export const deleteShift        = (id)         => api(`/shifts/${id}`, { method:"DELETE" });