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

    case "view:users":
    case "view:history":
    case "manage:users":
      return role === "ADMIN";

    default:
      return role === "ADMIN";
  }
}
