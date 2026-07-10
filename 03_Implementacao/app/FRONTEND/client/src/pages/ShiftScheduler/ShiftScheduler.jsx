import React, { useState, useEffect } from 'react';
import { useTranslation } from "react-i18next";
import { can } from "../../roles";
import './ShiftScheduler.css';

/**
 * Fallback Hardcoded Data for Testability
 */
const MOCK_EMPLOYEES = [
  { id: 'T001', name: 'Ana Silva', role: 'TECHNICIAN', avatar: 'AS' },
  { id: 'T002', name: 'Bruno Costa', role: 'TECHNICIAN', avatar: 'BC' },
  { id: 'T003', name: 'Diana Ferreira', role: 'TECHNICIAN', avatar: 'DF' },
  { id: 'T004', name: 'Rui Sousa', role: 'TECHNICIAN', avatar: 'RS' },
  { id: 'T005', name: 'Sofia Martins', role: 'TECHNICIAN', avatar: 'SM' },
];

const DAYS = [
  { id: 'mon', label: 'Segunda', date: '12 Jun' },
  { id: 'tue', label: 'Terça', date: '13 Jun' },
  { id: 'wed', label: 'Quarta', date: '14 Jun' },
  { id: 'thu', label: 'Quinta', date: '15 Jun' },
  { id: 'fri', label: 'Sexta', date: '16 Jun' },
  { id: 'sat', label: 'Sábado', date: '17 Jun' },
  { id: 'sun', label: 'Domingo', date: '18 Jun' },
];

const SHIFTS = [
  { id: 'morning', label: 'Manhã', time: '08:00 - 16:00', color: '#FFF4E5' },
  { id: 'afternoon', label: 'Tarde', time: '16:00 - 00:00', color: '#E8F5E9' },
  { id: 'night', label: 'Noite', time: '00:00 - 08:00', color: '#E3F2FD' },
];

/**
 * Pre-populated data so it looks appealing instantly
 */
const INITIAL_SCHEDULE = {
  mon: { morning: ['T001', 'T004'], afternoon: ['T002'], night: ['T003'] },
  tue: { morning: ['T001'], afternoon: ['T004', 'T005'], night: ['T002'] },
  wed: { morning: ['T005'], afternoon: ['T001'], night: ['T003', 'T004'] },
  thu: { morning: ['T002'], afternoon: ['T003'], night: ['T005'] },
  fri: { morning: ['T003', 'T004'], afternoon: ['T001'], night: [] },
  sat: { morning: ['T002'], afternoon: [], night: [] },
  sun: { morning: [], afternoon: [], night: ['T001'] },
};

export default function ShiftScheduler({ users, user }) {
  const { t } = useTranslation();
  const [schedule, setSchedule] = useState(INITIAL_SCHEDULE);
  const [draggedEmp, setDraggedEmp] = useState(null);
  const [showSaved, setShowSaved] = useState(false);

  const handleSave = () => {
    setShowSaved(true);
  };

  useEffect(() => {
    if (!showSaved) return;
    const timer = setTimeout(() => setShowSaved(false), 2500);
    return () => clearTimeout(timer);
  }, [showSaved]);

  /**
   * Only Supervisors/Admins may edit shifts. Technicians have view-only access.
   */
  const canManage = can(user, "manage:shifts");

  /**
   * Real employee data could be injected from backend via 'users' prop
   */
  const employees = users && users.length > 0 ? users.filter(u => u.role === 'TECHNICIAN') : MOCK_EMPLOYEES;
  
  /**
   * Transform backend users slightly for the UI if needed
   */
  const displayEmployees = employees.map(emp => ({
    ...emp,
    name: emp.name || `${emp.firstName} ${emp.lastName}`,
    avatar: emp.avatar || `${emp.firstName?.[0] || 'T'}${emp.lastName?.[0] || '?'}`
  }));

  const handleDragStart = (e, emp, sourceDay, sourceShift) => {
    if (!canManage) return;
    setDraggedEmp({ emp, sourceDay, sourceShift });
    e.dataTransfer.effectAllowed = 'move';
    e.target.style.opacity = '0.5';
  };

  const handleDragEnd = (e) => {
    if (!canManage) return;
    e.target.style.opacity = '1';
    setDraggedEmp(null);
  };

  const handleDragOver = (e) => {
    if (!canManage) return;
    e.preventDefault(); /** allow drop */
    e.dataTransfer.dropEffect = 'move';
  };

  const handleDrop = (e, targetDay, targetShift) => {
    if (!canManage) return;
    e.preventDefault();
    if (!draggedEmp) return;

    const { emp, sourceDay, sourceShift } = draggedEmp;

    setSchedule(prev => {
      const newSched = { ...prev };

      /**
       * Remove from source if it came from the grid
       */
      if (sourceDay && sourceShift) {
        newSched[sourceDay] = { ...newSched[sourceDay] };
        newSched[sourceDay][sourceShift] = newSched[sourceDay][sourceShift].filter(id => id !== emp.id);
      }

      /**
       * Add to target
       */
      newSched[targetDay] = { ...newSched[targetDay] };
      if (!newSched[targetDay][targetShift]) {
        newSched[targetDay][targetShift] = [];
      }
      
      /**
       * Avoid duplicates in the same shift
       */
      if (!newSched[targetDay][targetShift].includes(emp.id)) {
        newSched[targetDay][targetShift] = [...newSched[targetDay][targetShift], emp.id];
      }

      return newSched;
    });
    setDraggedEmp(null);
  };

  const renderEmployeeChip = (empId, dayId, shiftId) => {
    const emp = displayEmployees.find(e => e.id === empId);
    if (!emp) return null;
    return (
      <div
        key={`${empId}-${dayId}-${shiftId}`}
        className="emp-chip"
        draggable={canManage}
        onDragStart={(e) => handleDragStart(e, emp, dayId, shiftId)}
        onDragEnd={handleDragEnd}
      >
        <div className="emp-avatar">{emp.avatar}</div>
        <div className="emp-name">{emp.name}</div>
      </div>
    );
  };

  /**
   * Determine current day and shift
   */
  const currentHour = new Date().getHours();
  const currentDayIndex = new Date().getDay(); /** 0 = Sun, 1 = Mon, etc. */
  const dayMap = { 1: 'mon', 2: 'tue', 3: 'wed', 4: 'thu', 5: 'fri', 6: 'sat', 0: 'sun' };
  const currentDayId = dayMap[currentDayIndex];
  
  let currentShiftId = 'night';
  if (currentHour >= 8 && currentHour < 16) currentShiftId = 'morning';
  else if (currentHour >= 16) currentShiftId = 'afternoon';

  return (
    <div className="shift-scheduler-container">
      <div className="scheduler-header">
        <div>
          <h2 className="title">{t("shifts.title")}</h2>
          <p className="subtitle">{canManage ? t("shifts.subtitle") : t("shifts.read_only_subtitle")}</p>
        </div>
        {canManage && (
          <button className="save-btn" onClick={handleSave}>
            {t("shifts.save_btn")}
          </button>
        )}
      </div>

      <div className={`save-toast ${showSaved ? "show" : ""}`} role="status">
        <span className="save-toast-icon">✓</span>
        {t("shifts.save_demo")}
      </div>

      <div className="scheduler-layout">
        
        {/* Left Panel: Available Employees to Drag */}
        <div className="employee-pool">
          <h3>{t("shifts.tech_team")}</h3>
          <p>{canManage ? t("shifts.drag_instructions") : t("shifts.view_instructions")}</p>
          <div className="pool-list">
            {displayEmployees.map(emp => (
              <div
                key={emp.id}
                className="pool-chip"
                draggable={canManage}
                onDragStart={(e) => handleDragStart(e, emp, null, null)}
                onDragEnd={handleDragEnd}
              >
                <div className="emp-avatar">{emp.avatar}</div>
                <div className="emp-details">
                  <span className="emp-name">{emp.name}</span>
                  <span className="emp-role">{emp.role === "ADMIN" ? t("users.role_admin") : t("users.role_tech")}</span>
                </div>
              </div>
            ))}
          </div>
        </div>

        {/* Right Panel: The Grid */}
        <div className="scheduler-grid-container">
          <table className="scheduler-table">
            <thead>
              <tr>
                <th className="corner-cell">{t("shifts.shift_day")}</th>
                {DAYS.map(day => {
                  const isToday = day.id === currentDayId;
                  return (
                    <th key={day.id} className={`day-header ${isToday ? 'current-day' : ''}`}>
                      <div className="day-label">{t(`shifts.days.${day.id}`)}</div>
                      <div className="day-date">{day.date} {isToday && `(${t("shifts.today")})`}</div>
                    </th>
                  );
                })}
              </tr>
            </thead>
            <tbody>
              {SHIFTS.map(shift => {
                const isCurrentShiftBlock = shift.id === currentShiftId;
                return (
                  <tr key={shift.id}>
                    <td className={`shift-header ${isCurrentShiftBlock ? 'current-shift' : ''}`}>
                      <div className="shift-label">{t(`shifts.shifts.${shift.id}`)}</div>
                      <div className="shift-time">{shift.time} {isCurrentShiftBlock && '•'}</div>
                    </td>
                    {DAYS.map(day => {
                      const isCurrentCell = day.id === currentDayId && shift.id === currentShiftId;
                      return (
                        <td 
                          key={`${day.id}-${shift.id}`} 
                          className={`drop-cell ${isCurrentCell ? 'current-cell' : ''}`}
                          style={{ backgroundColor: shift.color }}
                          onDragOver={handleDragOver}
                          onDrop={(e) => handleDrop(e, day.id, shift.id)}
                        >
                          <div className="cell-content">
                            {schedule[day.id]?.[shift.id]?.map(empId => renderEmployeeChip(empId, day.id, shift.id))}
                            
                            {canManage && (!schedule[day.id]?.[shift.id] || schedule[day.id]?.[shift.id].length === 0) && (
                              <div className="empty-placeholder">+</div>
                            )}
                          </div>
                        </td>
                      );
                    })}
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
