import { useState, useEffect, useCallback } from "react";
import { Client } from "@stomp/stompjs";
import SockJS from "sockjs-client/dist/sockjs.js";
import { getCabinets, getTools, getEmployees } from "./api";
import Dashboard from "./pages/Dashboard";
import Closets   from "./pages/Closets";
import Tools     from "./pages/Tools";
import Users     from "./pages/Users";
import Alerts    from "./pages/Alerts";
import History   from "./pages/History";
import ClearanceReport from "./pages/ClearanceReport";
import Login     from "./pages/Login";
import ShiftScheduler from "./pages/ShiftScheduler/ShiftScheduler";

import TopNav from "./components/TopNav";
import HeroSection from "./components/HeroSection";
import SearchCard from "./components/SearchCard";
import QuickActionsBar from "./components/QuickActionsBar";
import { can } from "./roles";

export default function App() {
  const [tools,     setTools]     = useState([]);
  const [cabinets,  setCabinets]  = useState([]);
  const [users,     setUsers]     = useState([]);
  const [tab,       setTab]       = useState("dashboard");
  const [apiOnline, setApiOnline] = useState(null);
  const [user,      setUser]      = useState(null);

  // Search bar filter state
  const [filterHangar,    setFilterHangar]    = useState("All");
  const [filterCabinetId, setFilterCabinetId] = useState("");
  const [filterStatus,    setFilterStatus]    = useState("All");

  // Derived filtered cabinets used by Dashboard and Closets
  const filteredCabinets = cabinets.filter(c => {
    if (filterHangar !== "All" && !c.location?.toLowerCase().includes(filterHangar.toLowerCase())) return false;
    if (filterCabinetId.trim() && !c.id?.toLowerCase().includes(filterCabinetId.trim().toLowerCase())) return false;
    if (filterStatus === "Available" && c.networkStatus !== "ONLINE") return false;
    if (filterStatus === "Offline"   && c.networkStatus !== "OFFLINE") return false;
    return true;
  });

  useEffect(() => {
    const saved = localStorage.getItem("stcsm_user");
    if (saved) setUser(JSON.parse(saved));
  }, []);

  const handleLogout = useCallback(() => {
    localStorage.removeItem("stcsm_token");
    localStorage.removeItem("stcsm_user");
    setUser(null);
  }, []);

  useEffect(() => {
    const handleUnauth = () => handleLogout();
    window.addEventListener("stcsm:unauthorized", handleUnauth);
    return () => window.removeEventListener("stcsm:unauthorized", handleUnauth);
  }, [handleLogout]);

  const reload = useCallback(async () => {
    if (!localStorage.getItem("stcsm_token")) return;
    try {
      const [t, c, u] = await Promise.all([getTools(), getCabinets(), getEmployees()]);
      setTools(t);
      setCabinets(c);
      setUsers(u);
      setApiOnline(true);
    } catch (err) {
      if (err?.status === 401 || err?.message?.includes("401")) {
        handleLogout();
      } else {
        setApiOnline(false);
      }
    }
  }, [handleLogout]);

  useEffect(() => {
    if (user) reload();
  }, [reload, user]);

  useEffect(() => {
    if (!user) return;
    const token = localStorage.getItem("stcsm_token");
    if (!token) return;

    const BASE = import.meta.env.VITE_API_URL || "http://localhost:8080";

    const client = new Client({
      webSocketFactory: () => new SockJS(`${BASE}/ws`),
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 5000,
      onConnect: () => {
        client.subscribe('/topic/updates', (message) => {
          const event = message.body;

          // Build the minimal set of fetches this event actually requires.
          const fetches = [];

          // Tool state changes — reload tools.
          // TOOL_ALLOCATED / TOOL_DEALLOCATED are included here because they
          // change tool status; cabinet content is also refreshed below.
          if (event.startsWith('TOOL_')) {
            fetches.push(getTools().then(setTools));
          }

          // Cabinet state changes — reload cabinets.
          // CABINET_OPEN / CABINET_CLOSE also mutate tool statuses (loans),
          // so tools need a refresh in those cases too.
          if (event.startsWith('CABINET_')) {
            fetches.push(getCabinets().then(setCabinets));
            if (event === 'CABINET_OPEN' || event === 'CABINET_CLOSE') {
              fetches.push(getTools().then(setTools));
            }
          }

          // Allocation events affect both tool status and cabinet occupancy.
          if (event === 'TOOL_ALLOCATED' || event === 'TOOL_DEALLOCATED') {
            fetches.push(getCabinets().then(setCabinets));
          }

          // Employee changes — reload users.
          if (event.startsWith('EMPLOYEE_')) {
            fetches.push(getEmployees().then(setUsers));
          }

          // SHIFT_* events: ShiftScheduler fetches its own data on mount;
          // no global state update is needed.

          if (fetches.length > 0) {
            Promise.all(fetches).catch(err => {
              if (err?.status === 401 || err?.message?.includes("401")) handleLogout();
            });
          }
        });
      },
      onStompError: (frame) => {
        console.error('Broker reported error: ' + frame.headers['message']);
        console.error('Additional details: ' + frame.body);
      }
    });

    client.activate();
    return () => client.deactivate();
  }, [user, handleLogout, setTools, setCabinets, setUsers]);

  const handleLoginSuccess = (userData) => {
    setUser({ username: userData.username, role: userData.role });
  };

  const go = (id) => { setTab(id); window.scrollTo({ top: 0, behavior: "smooth" }); };

  if (!user) {
    return <Login onLoginSuccess={handleLoginSuccess} />;
  }

  return (
    <div style={{fontFamily:"'Mulish',sans-serif",background:"#f2f2f2",minHeight:"100vh",color:"#1a1a1a",width:"100%",overflowX:"hidden"}}>
      <style>{`
        html,body{width:100%;overflow-x:hidden;margin:0;padding:0}
        *{box-sizing:border-box;margin:0;padding:0}
        button,input,select{font-family:'Mulish',sans-serif}
        .blink{width:6px;height:6px;border-radius:50%;background:#6DC02E;animation:blink 2s infinite;display:inline-block;flex-shrink:0}
        @keyframes blink{0%,100%{opacity:1}50%{opacity:.3}}
        .scard:hover{box-shadow:0 4px 24px rgba(0,0,0,.11)!important;transform:translateY(-2px)}
        .card:hover{box-shadow:0 4px 24px rgba(0,0,0,.11)!important}
        .ccard:hover{box-shadow:0 4px 24px rgba(0,0,0,.11)!important}
        .ucard:hover{box-shadow:0 4px 24px rgba(0,0,0,.11)!important}
        .qi:hover{background:#fafafa!important}
        .topnav-btn:hover{background:#f5f5f5!important}
        .btn-out:hover{background:#F5F5F5!important}
        .expbtn:hover{background:#F5F5F5!important}
        .bdel:hover{color:#E53535!important}
        .icon-btn:hover{background:#e8e8e8!important}
        .btn-g:hover{background:#5aaa22!important;transform:translateY(-1px)}
        .swap-btn:hover{background:#F5F5F5!important}
        tbody tr:hover{background:#fafafa}
      `}</style>

      {/* ── TOPBAR NAV PILL & HERO ── */}
      <TopNav
        tab={tab}
        go={go}
        user={user}
        reload={reload}
        handleLogout={handleLogout}
        apiOnline={apiOnline}
      />
      <HeroSection tab={tab} />

      {/* ── SEARCH CARD ── */}
      <SearchCard
        filterHangar={filterHangar}
        setFilterHangar={setFilterHangar}
        filterCabinetId={filterCabinetId}
        setFilterCabinetId={setFilterCabinetId}
        filterStatus={filterStatus}
        setFilterStatus={setFilterStatus}
        count={filteredCabinets.length}
      />

      {/* ── QUICK ACTIONS BAR ── */}
      <QuickActionsBar go={go} user={user} />

      {/* ── PAGE BODY ── */}
      {/*
        Defense-in-depth: each tab renders only if the user holds the required
        permission. A tab the user isn't authorized for falls back to Dashboard,
        so manipulating `tab` state can't expose a restricted page.
      */}
      <div style={{width:"100%",padding:"36px 3% 80px"}}>
        {(() => {
          const PAGE_PERMISSIONS = {
            shifts:   "view:shifts",
            cabinets: "view:cabinets",
            tools:    "view:tools",
            users:    "view:users",
            alerts:   "view:alerts",
            clearance:"view:clearance",
            history:  "view:history",
          };
          const required = PAGE_PERMISSIONS[tab];
          const activeTab = (!required || can(user, required)) ? tab : "dashboard";

          switch (activeTab) {
            case "shifts":   return <ShiftScheduler users={users} user={user}/>;
            case "cabinets": return <Closets tools={tools} cabinets={filteredCabinets} setCabinets={setCabinets} reload={reload} user={user}/>;
            case "tools":    return <Tools tools={tools} setTools={setTools} cabinets={cabinets} reload={reload} user={user}/>;
            case "users":    return <Users tools={tools} users={users} setUsers={setUsers} reload={reload} user={user}/>;
            case "alerts":   return <Alerts tools={tools} cabinets={cabinets}/>;
            case "clearance":return <ClearanceReport user={user}/>;
            case "history":  return <History/>;
            default:         return <Dashboard tools={tools} cabinets={filteredCabinets}/>;
          }
        })()}
      </div>
    </div>
  );
}