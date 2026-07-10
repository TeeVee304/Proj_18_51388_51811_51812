const BASE = import.meta.env.VITE_API_URL || "http://localhost:8080";

/**
 * ── Utilitário ────────────────────────────────────────────────────────────────
 */
async function api(path, options = {}) {
  const headers = {
    "Content-Type": "application/json",
    /**
     * CSRF defence: a custom header cannot be set by a cross-site forged request
     * without a CORS pre-flight, which our CORS policy rejects (see CsrfHeaderFilter).
     */
    "X-STC-CSRF": "1",
  };

  const res = await fetch(`${BASE}${path}`, {
    ...options,
    credentials: "include",
    headers: { ...headers, ...options.headers }
  });

  if (res.status === 401) {
    window.dispatchEvent(new Event("stcsm:unauthorized"));
  }

  if (!res.ok) {
    const text = await res.text();
    /**
     * Surface the server's human-readable message (e.g. "Invalid credentials")
     * instead of the raw "HTTP 401: {json}" payload.
     */
    let message = text;
    try {
      const parsed = JSON.parse(text);
      message = parsed.error || parsed.message || text;
    } catch {
      /* body was not JSON — keep the raw text */
    }
    const err = new Error(message || `HTTP ${res.status}`);
    err.status = res.status;
    throw err;
  }
  if (res.status === 204) return null;
  return res.json();
}

/**
 * ── Auth ──────────────────────────────────────────────────────────────────────
 */
export const login = (username, password) =>
  api("/auth/login", { method: "POST", body: JSON.stringify({ username, password }) });

export const logout = () => api("/auth/logout", { method: "POST" });

/**
 * Self-service password change for the authenticated employee (first-login rotation).
 */
export const changePassword = (currentPassword, newPassword) =>
  api("/account/change-password", {
    method: "POST",
    body: JSON.stringify({ currentPassword, newPassword }),
  });

/**
 * ── Cabinets ──────────────────────────────────────────────────────────────────
 */
export const getCabinets        = ()           => api("/cabinets");
export const getCabinet         = (id)         => api(`/cabinets/${id}`);
export const createCabinet      = (body)       => api("/cabinets", { method:"POST", body:JSON.stringify(body) });
export const updateCabinet      = (id, body)   => api(`/cabinets/${id}`, { method:"PUT", body:JSON.stringify(body) });
export const deleteCabinet      = (id)         => api(`/cabinets/${id}`, { method:"DELETE" });
export const lockCabinet        = (id)         => api(`/cabinets/${id}/lock`, { method:"PUT" });
export const unlockCabinet      = (id)         => api(`/cabinets/${id}/unlock`, { method:"PUT" });
export const suspendCabinet     = (id)         => api(`/cabinets/${id}/suspend`, { method:"PUT" });
export const resumeCabinet      = (id)         => api(`/cabinets/${id}/resume`, { method:"PUT" });
export const getCabinetTools    = (id)         => api(`/cabinets/${id}/tools`);
export const clearanceReport    = (id)         => api(`/cabinets/${id}/clearance-report`);
export const facilityClearance  = ()           => api(`/cabinets/clearance-report`);

/**
 * ── Tools ─────────────────────────────────────────────────────────────────────
 */
export const getTools           = ()           => api("/tools");
export const getTool            = (id)         => api(`/tools/${id}`);
export const createTool         = (body)       => api("/tools", { method:"POST", body:JSON.stringify(body) });
export const updateTool         = (id, body)   => api(`/tools/${id}`, { method:"PUT", body:JSON.stringify(body) });
export const deleteTool         = (id)         => api(`/tools/${id}`, { method:"DELETE" });
/**
 * UC04 - Forcar Transicao de Estado (ADMIN only on the backend). Processed
 * asynchronously: a 202 here means accepted, not yet applied to the read model.
 */
export const forceToolStatus    = (id, newStatus, reason) =>
  api(`/tools/${id}/status`, { method:"PUT", body:JSON.stringify({ newStatus, reason }) });
/**
 * UC07 - Consultar Alocacao de Ferramenta. Throws a 404-tagged error (err.status === 404)
 * when the tool is not currently allocated to any cabinet — callers should treat that
 * as "no allocation", not as a failure.
 */
export const getToolAllocation   = (id)         => api(`/tools/${id}/allocation`);

/**
 * ── Allocations ───────────────────────────────────────────────────────────────
 */
export const allocateTool       = (toolId, cabinetId) =>
  api("/allocations", { method:"POST", body:JSON.stringify({ toolId, cabinetId }) });
export const deallocateTool     = (toolId, cabinetId) =>
  api(`/allocations/${toolId}/${cabinetId}`, { method:"DELETE" });

/**
 * ── Employees ─────────────────────────────────────────────────────────────────
 */
export const getEmployees       = ()           => api("/employees");
export const getEmployee        = (id)         => api(`/employees/${id}`);
/**
 * Returns { employee, temporaryPassword } — the one-time password the admin must
 * hand to the new employee (they are forced to change it on first login).
 */
export const createEmployee     = (body)       => api("/employees", { method:"POST", body:JSON.stringify(body) });
export const updateEmployee     = (id, body)   => api(`/employees/${id}`, { method:"PUT", body:JSON.stringify(body) });
export const deleteEmployee     = (id)         => api(`/employees/${id}`, { method:"DELETE" });
export const exitClearance      = (id)         => api(`/employees/${id}/exit-clearance`);

/**
 * ── Loans ─────────────────────────────────────────────────────────────────────
 */
export const getLoans           = ()           => api("/loans");
export const getOpenLoans       = ()           => api("/loans/open");

/**
 * ── Shifts ────────────────────────────────────────────────────────────────────
 */
export const getShifts          = ()           => api("/shifts");
export const createShift        = (body)       => api("/shifts", { method:"POST", body:JSON.stringify(body) });
export const deleteShift        = (id)         => api(`/shifts/${id}`, { method:"DELETE" });