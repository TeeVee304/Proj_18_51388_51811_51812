import { useState, useEffect, useCallback } from "react";
import { getCabinets, getTools, getEmployees } from "./api";
import Dashboard from "./pages/Dashboard";
import Closets   from "./pages/Closets";
import Tools     from "./pages/Tools";
import Users     from "./pages/Users";
import Alerts    from "./pages/Alerts";
import History   from "./pages/History";
import Login     from "./pages/Login";
import ShiftScheduler from "./pages/ShiftScheduler/ShiftScheduler";

import TopNav from "./components/TopNav";
import HeroSection from "./components/HeroSection";
import SearchCard from "./components/SearchCard";
import QuickActionsBar from "./components/QuickActionsBar";

export default function App() {
  const [tools,     setTools]     = useState([]);
  const [cabinets,  setCabinets]  = useState([]);
  const [users,     setUsers]     = useState([]);
  const [tab,       setTab]       = useState("dashboard");
  const [apiOnline, setApiOnline] = useState(null);
  const [user,      setUser]      = useState(null);

  // Search bar filter state
  const [filterHangar,    setFilterHangar]    = useState("Todos");
  const [filterCabinetId, setFilterCabinetId] = useState("");
  const [filterStatus,    setFilterStatus]    = useState("Todos");

  // Derived filtered cabinets used by Dashboard and Closets
  const filteredCabinets = cabinets.filter(c => {
    if (filterHangar !== "Todos" && !c.location?.toLowerCase().includes(filterHangar.toLowerCase())) return false;
    if (filterCabinetId.trim() && !c.id?.toLowerCase().includes(filterCabinetId.trim().toLowerCase())) return false;
    if (filterStatus === "Disponível" && c.networkStatus !== "ONLINE") return false;
    if (filterStatus === "Offline"    && c.networkStatus !== "OFFLINE") return false;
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
      if (err?.message?.includes("401")) {
        handleLogout();
      } else {
        setApiOnline(false);
      }
    }
  }, [handleLogout]);

  useEffect(() => {
    if (user) reload();
  }, [reload, user]);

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
        @import url('https://fonts.googleapis.com/css2?family=Mulish:wght@400;500;600;700;800;900&display=swap');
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
      <QuickActionsBar go={go} />

      {/* ── PAGE BODY ── */}
      <div style={{width:"100%",padding:"36px 3% 80px"}}>
        {tab === "dashboard" && <Dashboard tools={tools} cabinets={filteredCabinets}/>}
        {tab === "shifts"    && <ShiftScheduler users={users}/>}
        {tab === "cabinets"  && <Closets   tools={tools} cabinets={filteredCabinets} setCabinets={setCabinets} reload={reload}/>}
        {tab === "tools"     && <Tools     tools={tools} setTools={setTools} cabinets={cabinets} reload={reload}/>}
        {tab === "users"     && <Users     tools={tools} users={users} setUsers={setUsers} reload={reload}/>}
        {tab === "alerts"    && <Alerts    tools={tools} cabinets={cabinets}/>}
        {tab === "history"   && <History/>}
      </div>
    </div>
  );
}