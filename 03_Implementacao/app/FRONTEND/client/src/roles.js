export const ROLES = {
  TECHNICIAN: "TECHNICIAN",
  SUPERVISOR: "SUPERVISOR",
  ADMIN: "ADMIN",
};

export function can(user, action) {
  const role = user?.role;
  switch (action) {
    case "view:tools":
    case "view:cabinets":
    case "view:alerts":
    case "view:shifts":
      return ["TECHNICIAN", "SUPERVISOR", "ADMIN"].includes(role);

    case "manage:tools":
    case "manage:cabinets":
    case "manage:shifts":
      return ["SUPERVISOR", "ADMIN"].includes(role);

    /**
     * UC07: consulting a tool's current allocation is a read, same audience as
     * viewing the tools list.
     */
    case "view:allocation":
      return ["TECHNICIAN", "SUPERVISOR", "ADMIN"].includes(role);

    /**
     * UC04: forcing a tool's status bypasses the normal withdraw/return flow, so
     * it's a safety override kept to the same audience that already manages tools
     * (mirrors the backend's @PreAuthorize hasAnyRole('SUPERVISOR','ADMIN') on
     * PUT /tools/{id}/status).
     */
    case "force:tool-status":
      return ["SUPERVISOR", "ADMIN"].includes(role);

    /**
     * Clearance reports: emitting a facility release verdict is a
     * Supervisor/Admin responsibility (mirrors the backend endpoint's
     * @PreAuthorize hasAnyRole('SUPERVISOR','ADMIN')).
     */
    case "view:clearance":
      return ["SUPERVISOR", "ADMIN"].includes(role);

    /**
     * Supervisors and Admins may view the employee directory.
     * Technicians have no access to the Users page (they only see
     * technicians inside the shift scheduler pool).
     */
    case "view:users":
      return ["SUPERVISOR", "ADMIN"].includes(role);

    /**
     * Creating/editing/deleting employee accounts stays Admin-only.
     */
    case "view:history":
    case "manage:users":
      return role === "ADMIN";

    default:
      return role === "ADMIN";
  }
}
