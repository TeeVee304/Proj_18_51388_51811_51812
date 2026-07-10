import { useState } from "react";
import { useTranslation } from "react-i18next";
import { changePassword } from "../api";

/**
 * TAP Air Portugal official palette (flytap.com) — matches Login.jsx
 */
const GREEN = "#4CAF1A";
const GREEN_DARK = "#3A8E12";
const DARK = "#1A1A1A";
const GRAY_TEXT = "#6B7280";
const BORDER = "#E5E7EB";
const BG_LEFT = "#F0F7EB";

const styles = {
    body: {
        margin: 0, padding: 0, minHeight: "100vh", display: "flex",
        fontFamily: "'Mulish', sans-serif", background: "#FFFFFF",
    },
    leftPanel: {
        flex: 1, background: BG_LEFT, display: "flex", flexDirection: "column",
        justifyContent: "space-between", padding: "40px 56px", position: "relative", overflow: "hidden",
    },
    leftDecorCircle: {
        position: "absolute", bottom: "-120px", left: "-80px", width: "420px", height: "420px",
        borderRadius: "50%", background: "rgba(76,175,26,0.10)", pointerEvents: "none",
    },
    leftDecorCircle2: {
        position: "absolute", top: "-60px", right: "-100px", width: "280px", height: "280px",
        borderRadius: "50%", background: "rgba(76,175,26,0.07)", pointerEvents: "none",
    },
    leftBrand: { display: "flex", alignItems: "center", gap: "10px", position: "relative", zIndex: 1 },
    logoImg: { height: "44px", objectFit: "contain" },
    brandSeparator: { width: "1px", height: "28px", background: "#C8DFB8" },
    brandText: { display: "flex", flexDirection: "column", lineHeight: 1.2 },
    brandName: { fontSize: "12px", fontWeight: 800, color: DARK, letterSpacing: "1.5px", textTransform: "uppercase" },
    brandSub: { fontSize: "10px", fontWeight: 600, color: GREEN_DARK, letterSpacing: "1px", textTransform: "uppercase", marginTop: "1px" },
    leftHero: { flex: 1, display: "flex", flexDirection: "column", justifyContent: "center", position: "relative", zIndex: 1 },
    heroChip: {
        display: "inline-flex", alignItems: "center", gap: "6px", background: "rgba(76,175,26,0.14)",
        color: GREEN_DARK, fontSize: "11px", fontWeight: 800, letterSpacing: "1.5px", textTransform: "uppercase",
        padding: "5px 12px", borderRadius: "100px", marginBottom: "24px", width: "fit-content",
    },
    chipDot: { width: "6px", height: "6px", borderRadius: "50%", background: GREEN, flexShrink: 0 },
    heroTitle: { fontSize: "46px", fontWeight: 900, color: DARK, lineHeight: 1.1, marginBottom: "20px", letterSpacing: "-1px" },
    heroTitleAccent: { color: GREEN },
    heroDesc: { fontSize: "15px", color: GRAY_TEXT, fontWeight: 400, lineHeight: 1.7, maxWidth: "360px" },
    leftFooter: { fontSize: "11px", color: "#9CA3AF", fontWeight: 600, position: "relative", zIndex: 1 },

    rightPanel: {
        width: "460px", minHeight: "100vh", background: "#FFFFFF", display: "flex", flexDirection: "column",
        justifyContent: "center", padding: "56px 52px", borderLeft: "1px solid " + BORDER, position: "relative",
    },
    topBar: { position: "absolute", top: 0, left: 0, right: 0, height: "4px", background: GREEN },
    formHeader: { marginBottom: "28px" },
    formLabel: { fontSize: "11px", fontWeight: 800, color: GREEN, letterSpacing: "2px", textTransform: "uppercase", marginBottom: "8px" },
    formTitle: { fontSize: "26px", fontWeight: 900, color: DARK, lineHeight: 1.2, letterSpacing: "-0.5px" },
    formIntro: { fontSize: "13px", color: GRAY_TEXT, fontWeight: 500, lineHeight: 1.6, marginTop: "10px" },
    fieldGroup: { marginBottom: "18px" },
    label: {
        display: "block", fontSize: "11px", fontWeight: 800, color: "#9CA3AF",
        letterSpacing: "1.5px", textTransform: "uppercase", marginBottom: "8px",
    },
    input: {
        width: "100%", padding: "13px 16px", background: "#F9FAFB", border: "1.5px solid " + BORDER,
        borderRadius: "10px", fontFamily: "'Mulish', sans-serif", fontSize: "15px", fontWeight: 600,
        color: DARK, outline: "none", boxSizing: "border-box", transition: "border-color 0.2s, background 0.2s, box-shadow 0.2s",
    },
    inputFocus: { borderColor: GREEN, background: "#FFFFFF", boxShadow: "0 0 0 3px rgba(76,175,26,0.12)" },
    hint: { fontSize: "12px", color: "#9CA3AF", fontWeight: 600, marginTop: "6px" },
    errorBox: {
        background: "#FEF2F2", border: "1.5px solid #FECACA", borderLeft: "3px solid #EF4444",
        padding: "11px 14px", borderRadius: "8px", fontSize: "13px", color: "#B91C1C", fontWeight: 700, marginBottom: "4px",
    },
    btnSubmit: {
        width: "100%", padding: "15px 20px", background: GREEN, color: "#FFFFFF", border: "none", borderRadius: "10px",
        fontFamily: "'Mulish', sans-serif", fontSize: "15px", fontWeight: 900, letterSpacing: "0.5px", cursor: "pointer",
        marginTop: "22px", transition: "background 0.2s, transform 0.15s, box-shadow 0.2s", boxShadow: "0 4px 14px rgba(76,175,26,0.30)",
    },
    divider: { height: "1px", background: BORDER, margin: "26px 0" },
    logoutLink: {
        background: "none", border: "none", color: GRAY_TEXT, fontSize: "12px", fontWeight: 700,
        cursor: "pointer", fontFamily: "inherit", textDecoration: "underline", padding: 0,
    },
};

function ChangePassword({ user, onDone, onLogout }) {
    const { t, i18n } = useTranslation();
    const [current, setCurrent] = useState("");
    const [next, setNext] = useState("");
    const [confirm, setConfirm] = useState("");
    const [error, setError] = useState("");
    const [loading, setLoading] = useState(false);
    const [focusedField, setFocusedField] = useState(null);

    const handleSubmit = async (e) => {
        e.preventDefault();
        setError("");

        if (!current || !next || !confirm) {
            setError(t("changePassword.fill_fields"));
            return;
        }
        if (next !== confirm) {
            setError(t("changePassword.mismatch"));
            return;
        }
        /**
         * Client-side mirror of the backend policy (final say is the server's).
         */
        if (next.length < 12 || !/[a-zA-Z]/.test(next) || !/[0-9]/.test(next)) {
            setError(t("changePassword.policy"));
            return;
        }
        if (next === current) {
            setError(t("changePassword.same_as_current"));
            return;
        }

        setLoading(true);
        try {
            await changePassword(current, next);
            onDone();
        } catch (err) {
            setError(err.message || t("changePassword.error"));
        } finally {
            setLoading(false);
        }
    };

    const inputStyle = (field) => ({
        ...styles.input, ...(focusedField === field ? styles.inputFocus : {}),
    });

    return (<>
        <link
            href="https://fonts.googleapis.com/css2?family=Mulish:wght@400;600;700;800;900&display=swap"
            rel="stylesheet"
        />
        <div style={styles.body}>

            {/* ── Left panel ── */}
            <div style={styles.leftPanel}>
                <div style={styles.leftDecorCircle}/>
                <div style={styles.leftDecorCircle2}/>

                <div style={styles.leftBrand}>
                    <img src="/stc-sm-logo.png" alt="STCSM" style={styles.logoImg}/>
                    <div style={styles.brandSeparator}/>
                    <div style={styles.brandText}>
                        <span style={styles.brandName}>Air Portugal</span>
                        <span style={styles.brandSub}>Operations Platform</span>
                    </div>
                </div>

                <div style={styles.leftHero}>
                    <div style={styles.heroChip}>
                        <span style={styles.chipDot}/>
                        {t("changePassword.security_chip")}
                    </div>
                    <h1 style={styles.heroTitle}>
                        {t("changePassword.hero_line1")}<br/>
                        <span style={styles.heroTitleAccent}>{t("changePassword.hero_line2")}</span>
                    </h1>
                    <p style={styles.heroDesc}>{t("changePassword.hero_desc")}</p>
                </div>

                <div style={styles.leftFooter}>{t("login.copyright")}</div>
            </div>

            {/* ── Right panel ── */}
            <div style={styles.rightPanel}>
                <div style={styles.topBar}/>

                {/* Language select */}
                <div style={{ position: "absolute", top: 20, right: 20, zIndex: 10 }}>
                    <select
                        value={i18n.language || "en"}
                        onChange={(e) => {
                            const nextLng = e.target.value;
                            i18n.changeLanguage(nextLng);
                            localStorage.setItem("stcsm_lang", nextLng);
                        }}
                        style={{ border: "none", background: "transparent", fontSize: "13px", fontWeight: 800, color: GRAY_TEXT, cursor: "pointer", outline: "none", fontFamily: "inherit" }}
                    >
                        <option value="en">EN</option>
                        <option value="pt">PT</option>
                    </select>
                </div>

                <div style={styles.formHeader}>
                    <p style={styles.formLabel}>{t("changePassword.label")}</p>
                    <h2 style={styles.formTitle}>{t("changePassword.title")}</h2>
                    <p style={styles.formIntro}>
                        {t("changePassword.intro", { username: user?.username || "" })}
                    </p>
                </div>

                <form onSubmit={handleSubmit} noValidate>
                    <div style={styles.fieldGroup}>
                        <label htmlFor="current" style={styles.label}>{t("changePassword.current_field")}</label>
                        <input
                            id="current" type="password" value={current} autoComplete="current-password"
                            placeholder="••••••••••"
                            onChange={(e) => setCurrent(e.target.value)}
                            onFocus={() => setFocusedField("current")} onBlur={() => setFocusedField(null)}
                            style={inputStyle("current")}
                        />
                    </div>

                    <div style={styles.fieldGroup}>
                        <label htmlFor="next" style={styles.label}>{t("changePassword.new_field")}</label>
                        <input
                            id="next" type="password" value={next} autoComplete="new-password"
                            placeholder="••••••••••"
                            onChange={(e) => setNext(e.target.value)}
                            onFocus={() => setFocusedField("next")} onBlur={() => setFocusedField(null)}
                            style={inputStyle("next")}
                        />
                        <div style={styles.hint}>{t("changePassword.policy")}</div>
                    </div>

                    <div style={styles.fieldGroup}>
                        <label htmlFor="confirm" style={styles.label}>{t("changePassword.confirm_field")}</label>
                        <input
                            id="confirm" type="password" value={confirm} autoComplete="new-password"
                            placeholder="••••••••••"
                            onChange={(e) => setConfirm(e.target.value)}
                            onFocus={() => setFocusedField("confirm")} onBlur={() => setFocusedField(null)}
                            style={inputStyle("confirm")}
                        />
                    </div>

                    {error && <div style={styles.errorBox}>{error}</div>}

                    <button
                        type="submit" disabled={loading}
                        style={{
                            ...styles.btnSubmit,
                            background: loading ? "#9CA3AF" : GREEN,
                            cursor: loading ? "not-allowed" : "pointer",
                            boxShadow: loading ? "none" : "0 4px 14px rgba(76,175,26,0.30)",
                        }}
                        onMouseOver={(e) => { if (!loading) { e.currentTarget.style.background = GREEN_DARK; e.currentTarget.style.transform = "translateY(-1px)"; } }}
                        onMouseOut={(e) => { if (!loading) { e.currentTarget.style.background = GREEN; e.currentTarget.style.transform = "translateY(0)"; } }}
                    >
                        {loading ? t("changePassword.saving") : t("changePassword.submit_btn")}
                    </button>
                </form>

                <div style={styles.divider}/>

                <button type="button" style={styles.logoutLink} onClick={onLogout}>
                    {t("changePassword.logout_link")}
                </button>
            </div>

        </div>
    </>);
}
export default ChangePassword;
